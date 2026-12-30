# Command line (`zr`)

`zr.exe` is a headless companion to the launcher. It uses the same data folder,
accounts, settings and downloads as the GUI, so you can script installs and launches,
make desktop shortcuts, or run Minecraft on a machine you only reach over SSH.

```powershell
zr launch                       # latest release as the active account
zr launch 1.21.4
zr launch latest --account Alex --memory 6G --wait
zr launch --instance fabric     # an instance, with its own version and mods
zr open --launch 1.20.1         # open the launcher window and start 1.20.1
```

Download `zr-windows-x64.exe` or `zr-linux-x64` from the
[latest release](https://github.com/brksfrb/zr-launcher/releases/latest) and put it on
your `PATH` as `zr`.

## Global options

| Option | Meaning |
|---|---|
| `-p, --profile <NAME>` | Work in this profile instead of the active one (also `ZR_PROFILE`) |
| `--data-dir <DIR>` | Use another data folder (also `ZR_DATA_DIR`) |
| `--json` | Machine-readable output: one JSON object per line on stdout |
| `-v, --verbose` | Print launcher log messages to stderr |

**Exit codes:** `0` success, `1` error, `2` bad usage. `launch --wait` returns the game's own
exit code.

## Commands

### `zr versions`

```text
zr versions [--all] [--installed] [-n <LIMIT>]
```

Lists releases, newest first. `--all` includes snapshots and old alpha/beta versions.
`--installed` shows only downloaded versions.

```text
26.3                   2026-09-15  installed  latest
26.2                   2026-06-16
```

JSON: `{"id","type","released","installed","latest"}` per version.

### `zr install [VERSION]`

Downloads everything a version needs (Java runtime, libraries, assets) without starting it.
It uses the same parallel downloader as the launcher. `VERSION` may be an id, `latest`
(default) or `latest-snapshot`.

### `zr launch [VERSION] [options]`

Downloads whatever is missing, then starts Minecraft.

| Option | Meaning |
|---|---|
| `-i, --instance <NAME>` | Launch an instance (id or name). Custom instances use their own Minecraft version |
| `-a, --account <NAME>` | Saved account by username, UUID or id (default: the active account) |
| `-m, --memory <SIZE>` | Max heap, e.g. `4G`, `6144M`, `6144` |
| `--width <PX>` / `--height <PX>` | Window size |
| `--fullscreen` | Start fullscreen |
| `--server <ADDRESS>` | Join this server right away (`host` or `host:port`) |
| `--world <FOLDER>` | Open this singleplayer world right away (Minecraft 1.20+) |
| `--java <PATH>` | Use this `java(w).exe` instead of the managed runtime |
| `-w, --wait` | Stay attached: print the game log, exit with the game's code |
| `--dry-run` | Prepare everything and print the command line (token redacted) |

Without `--wait`, the game is started **detached**: it keeps running after `zr` exits,
and its output goes to `profiles\<profile>\logs\game-vanilla.log`. Microsoft sessions are refreshed
automatically when needed.

### `zr instances`

```text
zr instances list
zr instances create <NAME> [--version <VERSION>] [--loader <LOADER>] [--loader-version <V>]
zr instances show <INSTANCE>
zr instances edit <INSTANCE> [--name N] [--version V] [--loader L] [--loader-version V]
    [--memory 4G|default] [--icon classic|stellar|dendrite|plate|star|crystal] [--color #rrggbb|default]
    [--zr-client on|off] [--java PATH|default] [--jvm-args "FLAGS"] [--performance on|off] [--shaders on|off]
    [--game-dir FOLDER|default [--keep-files]]
zr instances remove <INSTANCE>
```

`edit` changes only what's given. Changing the version or loader picks the newest stable
loader build unless `--loader-version` says otherwise. The built-in Zr instance follows
the version picked to play, so its version and loader can't be pinned (make another instance).
It always plays with the Zr Client; `--zr-client` is for Fabric, Quilt and Forge
instances (Vanilla instances stay vanilla).

`--loader` is `vanilla` (default), `fabric`, `quilt`, `neoforge` or `forge`. Without
`--loader-version`, the newest stable loader build for that Minecraft version is used.
Removing an instance moves its folder (worlds included) to `instances/.trash`.

`--game-dir` puts the instance's game (worlds, mods, packs, options) in a folder on any drive.
Its files move there (the folder must be empty) unless `--keep-files`, which uses the folder as
it is, for one that already holds a game. `default` brings it back inside the instance's folder.
A game folder elsewhere is left alone when the instance is removed.

```text
zr instances create "Fabric" --version 26.3 --loader fabric
Created Fabric (Fabric 0.19.5, Minecraft 26.3). Start it with: zr launch --instance fabric
```

JSON (`list`): `{"id","name","version","loader","loader_version"}` per instance.

### `zr mods`

Mods come from [Modrinth](https://modrinth.com) and are matched to the instance's
Minecraft version and loader. Required dependencies are installed too.

```text
zr mods search <QUERY> --instance <INSTANCE> [-n <LIMIT>]
zr mods install <SLUG_OR_ID> --instance <INSTANCE>
zr mods list --instance <INSTANCE>
zr mods toggle <FILE> on|off --instance <INSTANCE>
zr mods remove <FILE> --instance <INSTANCE>
zr mods check --instance <INSTANCE>
```

```text
zr mods install sodium-extra --instance fabric
Installed Sodium Extra 0.6.1
Installed Sodium 0.6.13 (dependency)
```

JSON: `search` prints `{"id","slug","title","author","downloads","description"}`,
`install` prints one `{"event":"installed",...}` per file, `list` prints
`{"file","enabled","title","size"}`.

`check` lists what would stop the game while loading (the same mod twice, a mod that
breaks another, a missing or too old requirement, a mod for another Minecraft version)
with the fixes the launcher offers, and exits with 1 when it finds any. The launcher runs
the same check when you press Play. JSON: one `{"event":"clash","problem","fixes"}` each,
or `{"event":"clean"}`.

### `zr modpacks`

```text
zr modpacks search [QUERY] [-n <LIMIT>]
zr modpacks install <SLUG_OR_ID | FILE.mrpack>
```

Each modpack becomes a new instance with its loader, mods and config.

```text
zr modpacks install fabulously-optimized
Installed Fabulously Optimized (Fabric 26.3). Start it with: zr launch --instance fabulously-optimized
```

### `zr skins`

Your skin library (the skins in the launcher's Cosmetics tab) and the community gallery.

```text
zr skins list
zr skins add <PNG> [--name N] [--model classic|slim]
zr skins rename <SKIN> <NAME> | model <SKIN> classic|slim | remove <SKIN> | export <SKIN> <PNG>
zr skins wear <SKIN|none> [--account A]      (your Zr look; `none` = your Minecraft skin)
zr skins gallery [QUERY] [--new] [--page N]
zr skins take <GALLERY_ID> [--wear] | share <SKIN> [--name N] | report <GALLERY_ID>
```

`SKIN` is a library skin's id (or its first characters) or name.

### `zr screenshots`, `replays`, `logs`

```text
zr screenshots list [--instance I] [-n N] | remove <FILE>
zr replays list [--instance I] | remove <NAME> [--instance I]
zr logs [--instance I | --launcher] [-n N] [--level warn|error] [--follow] [--path]
```

Removed screenshots and replays go to a `.trash` folder next to them. Watch a replay with
`zr launch --instance I --replay FILE`. `logs` shows an instance's last game log
(`--follow` keeps printing new lines while the game runs).

### `zr accounts`

```text
zr accounts list
zr accounts login [--browser]     # device code by default (works over SSH)
zr accounts use <ACCOUNT>
zr accounts remove <ACCOUNT>
```

`<ACCOUNT>` is a username (case-insensitive), a Minecraft UUID (with or without dashes),
or the internal id.

### `zr profiles`

```text
zr profiles list
zr profiles create <NAME> [--switch]
zr profiles use <PROFILE>
zr profiles rename <PROFILE> <NEW_NAME>
zr profiles remove <PROFILE>        # folder moves to profiles/.trash
```

Every command works on the active profile unless you pass `-p, --profile <NAME>` (or set
`ZR_PROFILE`), e.g. `zr -p Speedruns launch 1.16.1`.

### `zr migrate`

Brings instances over from other launchers and clients: version, loader, mods, configs,
worlds, resource and shader packs, options and servers. Originals are never changed and
accounts never come along. Supported: Minecraft Launcher, TLauncher, Prism, PolyMC,
MultiMC (with `--folder`), Modrinth App, ATLauncher, GDLauncher (new and
old), and the own mods of LabyMod, Lunar and Feather. LabyMod and Lunar HUD layouts and
keys can be applied too.

```text
zr migrate list [--folder <DIR>]
zr migrate instance <KEY_OR_NAME> [--skip mods,worlds,resourcepacks,shaderpacks,settings,screenshots] [--name <NAME>]
zr migrate all [--skip ...]
zr migrate hud <KEY> [--instance <INSTANCE>] [--on fps,coords,...]
```

While importing, mods are checked the way the loaders check them: mods their own files
say won't run on that Minecraft version come switched off, a required mod the pack is
missing is fetched from Modrinth, and mods are matched to Modrinth by hash so they can be
updated and shared. Lunar saves only settings that differ from its defaults, so widgets
without a saved on/off state are listed; `--on` picks them (default: the ones that were
moved somewhere).

### `zr share` and `zr import`

Share an instance (version, loader and the exact Modrinth versions of its mods, no jar
files), a HUD layout, a crosshair, all Zr Client settings, or a whole profile.

```text
zr share instance|hud|crosshair|client|profile [--instance <INSTANCE>] [--as code|text|file] [--out <FILE>]
zr import <CODE | TEXT | FILE> [--instance <INSTANCE>]
```

A code (`abcd-efgh`) is stored on the Zr server and needs a signed-in account; text
(`zr1.…`) and `.json` files work without it. Accounts, the proxy, Java paths and JVM
arguments are never included, and everything imported is checked value by value first.

### `zr bedrock`

Minecraft: Bedrock Edition (Minecraft for Windows). `--preview` works on Minecraft Preview
instead, and `--account <ID>` picks an Xbox account's folder for worlds and servers (the ids
are in `status`; the default is the one played last).

```text
zr bedrock status | play
zr bedrock versions [--all] | install <VERSION|latest>
zr bedrock worlds list | import <MCWORLD_OR_FOLDER> | export <WORLD> [--to FILE] | backup <WORLD> | remove <WORLD>
zr bedrock packs list | import <MCPACK_OR_MCADDON> | remove <NAME|UUID>
zr bedrock servers list [--no-ping] | ping <ADDRESS> | add <ADDRESS> [--name N] | remove <ADDRESS>
```

`install` switches the installed game to any version since 1.21.120, older or newer: Windows
downloads the package from Microsoft and installs it over the current one, keeping worlds,
packs and settings. The game must be owned on the Microsoft account signed in to the
Microsoft Store, and the Store may update it again later. Removed worlds and packs go to
`com.mojang\zr-trash`; backups go to `bedrock\backups` in Zr's folder.

### `zr worlds`, `waypoints`, `servers`, `friends`, `defaults`, `skin`, `look`, `proxy`, `settings`, `crash`, `together`

```text
zr worlds list|sources [--instance <I>]
zr servers list [--instance <I>] [--no-ping] | ping <ADDRESS> | add <ADDRESS> [--name N] [--instance <I>]
zr servers move <ADDRESS> [--before <ADDRESS>] [--instance <I>]
zr servers browse [--premium|--cracked] [--random]
zr servers submit <ADDRESS> --name N [--description D] [--tag T]... | verify <ID>
    (submit goes straight to review; verify only reports that state)
zr servers review [--state pending] [--approve|--reject|--remove <ID>]   (needs ZR_ADMIN_KEY)
zr friends list | add <CODE|NAME> | accept <NAME> | remove <NAME> [--account A]
zr friends recovery | restore <RECOVERY_CODE> [--account A]
zr friends chat <NAME> [--send TEXT]
zr defaults show | set <KEY> <VALUE> | unset <KEY> | capture [--instance I] | apply [--instance I] | clear
zr share options   (default game settings as a code)
zr friends invite <NAME> --server <ADDRESS> | --together <CODE>
zr friends profile [--name N] [--share-online B] [--share-server B] [--invites B] [--show-accounts B] [--link ACCOUNT] [--unlink ACCOUNT]
zr worlds import <FOLDER_OR_ZIP> | backup <WORLD> | remove <WORLD> [--instance <I>]
zr waypoints list [--world W] | add <NAME> <X> <Y> <Z> --world W [--dim D] | remove <NAME> --world W [--instance <I>]
    (W is a server address, or sp:<world name>; the game's Compass and Minimap show them)
zr skin show | set <PNG> [--model classic|slim] | reset | cape <NAME|none>
zr look show | skin <PNG|none> | cape <PRESET|PNG|none> | wear [IDS...] | fit <ID> [--up N] [--forward N] [--mirror]
zr proxy show | set <HOST> [PORT] [--username U] [--password P] | off | test
zr settings show | get <KEY> | set <KEY> <VALUE>
zr crash [FILE] [--instance <I>]
zr together host [--port N] | join <CODE>
```

### `zr java <VERSION>`

Prints the Java executable that version uses, installing the runtime if needed. This is
handy for running tools against the same JVM.

### `zr paths`

Shows the data folder layout: settings, accounts, versions, libraries, assets, runtimes,
instances and logs.

### `zr storage`

```text
zr storage show
zr storage move <FOLDER|default>
zr storage use <FOLDER>
```

Where Zr keeps everything (Settings → Storage in the launcher). `move` copies it all to an
empty folder (another drive, say) and uses it from then on; the old copy is removed the next
time the launcher starts. Close the launcher first. `default` moves back to the usual place.
`use` switches to a folder that already holds Zr's files, copying nothing. Not available
when `ZR_DATA_DIR`, `--data-dir` or portable mode (`portable.txt`) sets the folder.

### `zr update [--beta]`

Checks GitHub Releases for a newer launcher. It only checks; installing happens in the
GUI.

### `zr open [options]`

Starts the launcher window, detached. Options are passed through to the GUI:

| Option | Meaning |
|---|---|
| `--launch <VERSION>` | Start that version as soon as the version list loads |
| `--account <NAME>` | Select this account first |
| `--tab <TAB>` | `play`, `accounts`, `instances`, `logs`, `settings`, `about` |
| `--no-intro` | Skip the intro animation |
| `--profile <NAME>` | Open in this profile |

The launcher exe is looked up next to `zr.exe` (as `zr-launcher.exe` or
`Moon Launcher.exe`) or via `ZR_LAUNCHER_EXE`.

## GUI flags

The same flags work on the launcher itself, which is useful for desktop shortcuts:

```text
"Moon Launcher.exe" --launch 1.21.4 --account Steve --profile Speedruns --no-intro
```

## JSON output

With `--json`, every line on stdout is one JSON object. Long operations emit progress
events:

```json
{"event":"progress","stage":"Downloading game files","files_done":812,"files_total":5634,"bytes_done":201326592,"bytes_total":695500800}
{"event":"launched","version":"26.3","account":"Steve","pid":12345,"log":"C:\\...\\logs\\game-vanilla.log"}
```

With `launch --wait --json` you also get the parsed game output and the exit:

```json
{"event":"log","level":"info","text":"[Render thread/INFO] Setting user: Steve"}
{"event":"window_ready"}
{"event":"exited","code":0}
```

Errors are reported as `{"event":"error","message":"…"}` with exit code 1.
