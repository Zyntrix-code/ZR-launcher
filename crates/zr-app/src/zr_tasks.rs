//! Background work for the Zr account: signing in, managing it, and sync.

use std::sync::Arc;
use std::sync::atomic::{AtomicBool, Ordering};
use std::time::{Duration, Instant};

use zr_core::zr_account::{
    self as account, AccountInfo, CloudInstance, Logout, SignIn, SyncOwner, Synced, TotpSetup,
};
use zr_core::auth::Account;
use zr_core::cosmetics;
use zr_core::settings::Settings;
use zr_core::storage::DataDirs;

use crate::tasks::{Event, Outcome, Tasks};
use crate::ui::zr_access::Request;

/// What came back from the account's background work.
pub enum ZrEvent {
    /// Signing in, signing up or a password reset finished (or needs a code).
    SignedIn(Request, SignInReply),
    /// The account as the server has it now.
    Info(Outcome<AccountInfo>),
    /// A reset code was asked for.
    ResetSent(Request, Outcome<()>),
    CodeResent(Request, Outcome<()>),
    #[cfg(feature = "offline-accounts")]
    NameAdded(zr_core::Result<account::Identity>),
    #[cfg(feature = "offline-accounts")]
    NameClaimed(String, zr_core::Result<account::Identity>),
    /// A change to the account went through (the text to show) or didn't.
    Changed(Outcome<&'static str>, Option<SharedLookRequest>),
    Totp(Outcome<TotpSetup>),
    Synced(SyncOwner, Request, Box<zr_core::Result<Synced>>),
    IdentityRemoved(String, zr_core::Result<()>),
    /// One of the account's instances was installed here: its name and the mods left out.
    CloudInstalled(Outcome<(String, Vec<String>)>),
    SignedOut {
        saved: bool,
        result: Outcome<()>,
    },
}

/// Keep ownership of the server session until the UI has accepted and remembered it.
pub struct SignInReply(Option<Outcome<SignIn>>);

impl SignInReply {
    pub fn accept(mut self, dirs: &DataDirs) -> Outcome<(SignIn, bool)> {
        let remembered = match self.0.as_ref() {
            Some(Ok(SignIn::Done(session))) => session.remember(dirs).map_err(|e| e.to_string())?,
            _ => true,
        };
        self.0.take().unwrap().map(|result| (result, remembered))
    }
}

impl Drop for SignInReply {
    fn drop(&mut self) {
        if let Some(Ok(SignIn::Done(session))) = self.0.take() {
            let _ = std::thread::Builder::new().spawn(move || session.revoke());
        }
    }
}

/// Holds the launcher-wide gate until a session-creating job settles.
struct PendingSignIn(Arc<AtomicBool>);

impl Drop for PendingSignIn {
    fn drop(&mut self) {
        self.0.store(false, Ordering::Release);
    }
}

#[cfg(test)]
#[test]
fn sign_in_gate_survives_the_ui_deadline_and_profile_switch() {
    use std::sync::mpsc;

    let (events, replies) = mpsc::channel();
    let dirs = DataDirs::new("unused");
    let mut tasks = Tasks::new(events, Default::default(), dirs.with_profile("first"));
    let (started, wait_for_start) = mpsc::channel();
    let (finish, wait_for_finish) = mpsc::channel();
    let request = Request::start();
    let wait = Duration::from_secs(5);
    assert!(tasks.run_zr_sign_in(request, move |_| {
        started.send(()).unwrap();
        wait_for_finish.recv().unwrap();
        Err("HTTP timeout".into())
    }));
    wait_for_start.recv_timeout(wait).unwrap();

    assert!(request.expired_at(request.deadline()));
    tasks.zr_generation.advance();
    let switched = tasks.with_dirs(dirs.with_profile("second"));
    assert!(switched.zr_sign_in_pending());
    let retry = Request::start();
    assert!(!switched.run_zr_sign_in(retry, |_| Ok(SignIn::NeedTotp)));

    finish.send(()).unwrap();
    let Event::Zr(generation, ZrEvent::SignedIn(..)) = replies.recv_timeout(wait).unwrap()
    else {
        panic!("expected a sign-in reply");
    };
    assert!(!generation.is_current());
    assert!(!switched.zr_sign_in_pending());
    assert!(switched.run_zr_sign_in(retry, |_| Ok(SignIn::NeedTotp)));
    assert!(replies.recv_timeout(wait).is_ok());
}

/// A change to the signed-in account.
pub enum AccountChange {
    Password { old: String, new: String },
    Email { email: String, password: String },
    VerifyEmail(String),
    RemoveEmail { password: String },
    TotpEnable(String),
    TotpDisable { password: String, code: String },
    SharedLook(SharedLookRequest),
    SignOutOthers,
}

#[derive(Clone, Debug, PartialEq, Eq)]
pub struct SharedLookRequest {
    pub on: bool,
    /// Identity whose look the server should copy.
    pub from: Option<String>,
}

impl Tasks {
    fn zr(&self, event: ZrEvent) {
        self.send(Event::Zr(self.zr_generation.clone(), event));
    }

    fn run_zr(&self, job: impl FnOnce(&Tasks) + Send + 'static) {
        self.run(move |t| {
            if t.zr_generation.is_current() {
                job(t);
            }
        });
    }

    pub(crate) fn zr_sign_in_pending(&self) -> bool {
        self.zr_sign_in_pending.load(Ordering::Acquire)
    }

    fn run_zr_sign_in(
        &self,
        request: Request,
        job: impl FnOnce(&Tasks) -> Outcome<SignIn> + Send + 'static,
    ) -> bool {
        if self.zr_sign_in_pending.swap(true, Ordering::AcqRel) {
            return false;
        }
        let pending = PendingSignIn(Arc::clone(&self.zr_sign_in_pending));
        self.run(move |t| {
            let result = t.zr_generation.is_current().then(|| job(t));
            drop(pending);
            if let Some(result) = result {
                t.zr(ZrEvent::SignedIn(request, SignInReply(Some(result))));
            } else {
                t.wake();
            }
        });
        true
    }

    pub fn zr_sign_in(
        &self,
        request: Request,
        login: String,
        password: String,
        totp: Option<String>,
        email_code: Option<String>,
    ) -> bool {
        self.run_zr_sign_in(request, move |t| {
            let base = cosmetics::base_url();
            account::sign_in(
                t.dirs(),
                &base,
                &login,
                &password,
                totp.as_deref(),
                email_code.as_deref(),
            )
            .map_err(|e| e.to_string())
        })
    }

    pub fn zr_register(
        &self,
        request: Request,
        login: String,
        password: String,
        email: Option<String>,
        owner_code: String,
    ) -> bool {
        self.run_zr_sign_in(request, move |t| {
            let base = cosmetics::base_url();
            account::register(
                t.dirs(),
                &base,
                &login,
                &password,
                email.as_deref(),
                Some(&owner_code),
            )
            .map(Box::new)
            .map(SignIn::Done)
            .map_err(|e| e.to_string())
        })
    }

    pub fn zr_reset_start(&self, request: Request, login: String) {
        self.run_zr(move |t| {
            let result =
                account::reset_start(&cosmetics::base_url(), &login).map_err(|e| e.to_string());
            t.zr(ZrEvent::ResetSent(request, result));
        });
    }

    pub fn zr_resend_email(&self, request: Request) {
        self.run_zr(move |t| {
            let result = t
                .with_zr_session(&t.zr_generation, |session| session.resend_email())
                .and_then(|available| {
                    available
                        .then_some(())
                        .ok_or_else(|| crate::t!("accounts.could_not_resend_code").to_owned())
                });
            t.zr(ZrEvent::CodeResent(request, result));
        });
    }

    pub fn zr_reset_finish(
        &self,
        request: Request,
        login: String,
        code: String,
        password: String,
    ) -> bool {
        self.run_zr_sign_in(request, move |t| {
            let base = cosmetics::base_url();
            account::reset_finish(t.dirs(), &base, &login, &code, &password)
                .map(Box::new)
                .map(SignIn::Done)
                .map_err(|e| e.to_string())
        })
    }

    pub fn zr_refresh(&self) {
        self.run_zr(|t| {
            let result = account::refresh(t.dirs(), &cosmetics::base_url(), &t.zr_generation)
                .map_err(|e| e.to_string());
            t.zr(ZrEvent::Info(result));
        });
    }

    pub fn zr_sign_out(&self, logout: Logout, saved: bool) {
        self.run(move |t| {
            let result = logout.revoke(t.dirs()).map_err(|e| e.to_string());
            t.zr(ZrEvent::SignedOut { saved, result });
        });
    }

    pub fn zr_forget_tokens(&self, base: String, ids: Vec<String>) {
        self.run(move |t| cosmetics::forget_zr_tokens(t.dirs(), &base, &ids));
    }

    pub fn zr_remove_identity(&self, id: String) {
        self.run_zr(move |t| {
            let result =
                account::account_session(t.dirs(), &cosmetics::base_url(), &t.zr_generation)
                    .and_then(|session| session.remove_identity(&id));
            t.zr(ZrEvent::IdentityRemoved(id, result));
        });
    }

    #[cfg(feature = "offline-accounts")]
    pub fn zr_add_name(&self, name: String) {
        self.run_zr(move |t| {
            let result =
                account::account_session(t.dirs(), &cosmetics::base_url(), &t.zr_generation)
                    .and_then(|session| session.add_name(&name));
            t.zr(ZrEvent::NameAdded(result));
        });
    }

    #[cfg(feature = "offline-accounts")]
    pub fn zr_claim_name(&self, local: Account) {
        self.run_zr(move |t| {
            let base = cosmetics::base_url();
            let result = account::account_session(t.dirs(), &base, &t.zr_generation).and_then(
                |session| match session.claim_offline_name(&local) {
                    Err(zr_core::Error::ZrNameOwned) => {
                        // A legacy identity has one owner. Reuse or create a scoped name.
                        let existing = account::signed_in(t.dirs(), &base).and_then(|info| {
                            info.identities
                                .into_iter()
                                .find(|i| i.kind == "name" && i.name == local.username)
                        });
                        existing.map_or_else(|| session.add_name(&local.username), Ok)
                    }
                    result => result,
                },
            );
            t.zr(ZrEvent::NameClaimed(local.id, result));
        });
    }

    fn with_zr_session<T>(
        &self,
        generation: &account::Generation,
        action: impl FnOnce(account::AccountSession<'_>) -> zr_core::Result<T>,
    ) -> Outcome<T> {
        let base = cosmetics::base_url();
        account::account_session(self.dirs(), &base, generation)
            .and_then(action)
            .map_err(|e| e.to_string())
    }

    pub fn zr_change(&self, change: AccountChange) {
        let deadline = Instant::now() + Duration::from_secs(30);
        self.run_zr(move |t| {
            let shared_look = match &change {
                AccountChange::SharedLook(request) => Some(request.clone()),
                _ => None,
            };
            let generation = if shared_look.is_some() {
                t.zr_generation.before(deadline)
            } else {
                t.zr_generation.clone()
            };
            let result = t.with_zr_session(&generation, |session| match change {
                AccountChange::Password { old, new } => session
                    .change_password(&old, &new)
                    .map(|()| crate::t!("accounts.password_changed")),
                AccountChange::Email { email, password } => session
                    .set_email(&email, &password)
                    .map(|()| crate::t!("accounts.code_sent_to_that_address")),
                AccountChange::VerifyEmail(code) => session
                    .verify_email(&code)
                    .map(|()| crate::t!("accounts.recovery_address_confirmed")),
                AccountChange::RemoveEmail { password } => session
                    .remove_email(&password)
                    .map(|()| crate::t!("accounts.recovery_address_removed")),
                AccountChange::TotpEnable(code) => session
                    .totp_enable(&code)
                    .map(|()| crate::t!("accounts.two_step_sign_in_is_on")),
                AccountChange::TotpDisable { password, code } => session
                    .totp_disable(&password, &code)
                    .map(|()| crate::t!("accounts.two_step_sign_in_is_off")),
                AccountChange::SharedLook(SharedLookRequest { on, from }) => {
                    let _write = t.look_write_lock(deadline)?;
                    session.set_shared_look(on, from.as_deref()).map(|()| {
                        if on {
                            crate::t!("accounts.one_look_for_every_name")
                        } else {
                            crate::t!("accounts.each_name_has_its_own_look")
                        }
                    })
                }
                AccountChange::SignOutOthers => session
                    .sign_out_others()
                    .map(|()| crate::t!("accounts.signed_out_everywhere_else")),
            });
            t.zr(ZrEvent::Changed(result, shared_look));
        });
    }

    pub fn zr_totp_setup(&self) {
        self.run_zr(|t| {
            let result =
                t.with_zr_session(&t.zr_generation, |session| session.totp_setup());
            t.zr(ZrEvent::Totp(result));
        });
    }

    /// Sync settings and the instance list, as the Zr account or, with none signed in, as
    /// the active Microsoft account.
    pub fn zr_sync(
        &self,
        owner: SyncOwner,
        request: Request,
        settings: Settings,
        active: Option<Account>,
    ) {
        self.run(move |t| {
            if !t.sync_generation.is_current() {
                return;
            }
            let _content = t.content_lock();
            if request.expired() || !t.sync_generation.is_current() {
                return;
            }
            let base = cosmetics::base_url();
            let result = (|| {
                let session = if let Some(session) = account::zr_sync_session(t.dirs(), &base) {
                    session
                } else {
                    let active = active.filter(Account::is_microsoft).ok_or_else(|| {
                        zr_core::Error::Other("no account to sync with".into())
                    })?;
                    let active = t.fresh_account(active)?;
                    account::microsoft_sync_session(t.dirs(), &base, &active)?
                };
                if session.owner != owner {
                    return Err(zr_core::Error::Other(
                        "the active sync account changed".into(),
                    ));
                }
                let generation = t.sync_generation.before(request.deadline());
                account::sync_all(t.dirs(), &session, &generation, &settings)
            })();
            t.send(Event::Zr(
                t.sync_generation.clone(),
                ZrEvent::Synced(owner, request, Box::new(result)),
            ));
        });
    }

    pub fn zr_install_instance(&self, owner: SyncOwner, cloud: CloudInstance) {
        self.run(move |t| {
            let _content = t.content_lock();
            let result = account::install_cloud_instance(
                t.dirs(),
                &owner,
                &t.sync_generation,
                &cloud,
                &|_| {},
            )
            .map(|(instance, skipped)| {
                (
                    instance.name,
                    skipped.into_iter().map(|s| s.title).collect::<Vec<_>>(),
                )
            })
            .map_err(|e| e.to_string());
            t.send(Event::Zr(
                t.sync_generation.clone(),
                ZrEvent::CloudInstalled(result),
            ));
        });
    }
}
