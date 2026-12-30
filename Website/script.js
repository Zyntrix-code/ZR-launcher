const menuButton = document.querySelector(".menu-toggle");
const navigation = document.querySelector(".nav-links");

menuButton?.addEventListener("click", () => {
  const open = menuButton.getAttribute("aria-expanded") !== "true";
  menuButton.setAttribute("aria-expanded", String(open));
  navigation?.classList.toggle("is-open", open);
});

navigation?.querySelectorAll("a").forEach((link) => {
  link.addEventListener("click", () => {
    menuButton?.setAttribute("aria-expanded", "false");
    navigation.classList.remove("is-open");
  });
});

document.querySelector("#year").textContent = new Date().getFullYear();

const releaseLabel = document.querySelector("#release-label");
const versionTag = document.querySelector("#version-tag");
const downloadButton = document.querySelector("#download-button");
const releasesUrl = "https://github.com/Zyntrix-code/ZR-launcher/releases/latest";

fetch("https://api.github.com/repos/Zyntrix-code/ZR-launcher/releases/latest", {
  headers: { Accept: "application/vnd.github+json" },
})
  .then((response) => {
    if (!response.ok) throw new Error("No public release found");
    return response.json();
  })
  .then((release) => {
    const version = release.tag_name || "Latest";
    const windowsAsset = release.assets?.find((asset) => /windows.*x64.*\.exe$/i.test(asset.name));
    releaseLabel.textContent = `Latest release · ${version}`;
    versionTag.textContent = version;
    if (windowsAsset) downloadButton.href = windowsAsset.browser_download_url;
    downloadButton.setAttribute("aria-label", `Download Moon Launcher ${version} for Windows`);
  })
  .catch(() => {
    releaseLabel.textContent = "Made for your next world";
    versionTag.textContent = "Open source";
    downloadButton.href = releasesUrl;
  });

const skinGrid = document.querySelector("#skin-grid");
const skinSearch = document.querySelector("#skin-search");
const skinStatus = document.querySelector("#skin-status");
const skinCount = document.querySelector("#skin-count");
const skinMore = document.querySelector("#skin-more");
let skinNext = null;
let skinRequest = 0;
let skinTimer;

function skinCard(skin) {
  const card = document.createElement("a");
  card.className = "skin-card";
  card.href = skin.page || `https://mosaicary.com/models/${encodeURIComponent(skin.id)}`;
  card.target = "_blank";
  card.rel = "noreferrer";

  const picture = document.createElement("span");
  picture.className = "skin-picture";
  const image = document.createElement("img");
  image.src = skin.picture || skin.render;
  image.alt = `${skin.name} Minecraft skin preview`;
  image.loading = "lazy";
  image.width = 178;
  image.height = 178;
  picture.append(image);

  const caption = document.createElement("span");
  caption.className = "skin-caption";
  const name = document.createElement("strong");
  name.textContent = skin.name || "Community skin";
  caption.append(name);
  if (skin.by) {
    const creator = document.createElement("small");
    creator.textContent = `by ${skin.by}`;
    caption.append(creator);
  }
  card.append(picture, caption);
  return card;
}

async function loadSkins(url, append = false) {
  const request = ++skinRequest;
  skinMore.disabled = true;
  skinStatus.textContent = append ? "Loading more skins…" : "Loading the public catalogue…";
  if (!append) {
    skinGrid.replaceChildren();
    skinCount.textContent = "";
    skinNext = null;
    skinMore.hidden = true;
  }
  try {
    const response = await fetch(url, { headers: { Accept: "application/json" } });
    if (!response.ok) throw new Error(`Catalogue returned ${response.status}`);
    const page = await response.json();
    if (request !== skinRequest) return;
    for (const skin of page.skins || []) skinGrid.append(skinCard(skin));
    skinNext = typeof page.next === "string" && new URL(page.next).origin === "https://mosaicary.com" ? page.next : null;
    skinCount.textContent = `${Number(page.total || 0).toLocaleString()} public skins`;
    skinStatus.textContent = skinGrid.childElementCount ? "" : "No skins matched. Try another search.";
    skinMore.hidden = !skinNext;
  } catch {
    if (request !== skinRequest) return;
    skinStatus.textContent = "The skin catalogue could not load. Try again in a moment.";
  } finally {
    if (request === skinRequest) skinMore.disabled = false;
  }
}

function skinSearchUrl(query) {
  const url = new URL("https://mosaicary.com/api/skins");
  url.searchParams.set("size", "64");
  url.searchParams.set("per", "12");
  url.searchParams.set("sort", "popular");
  if (query.trim()) url.searchParams.set("q", query.trim());
  return url.toString();
}

skinSearch?.addEventListener("input", () => {
  clearTimeout(skinTimer);
  skinTimer = setTimeout(() => loadSkins(skinSearchUrl(skinSearch.value)), 350);
});
skinMore?.addEventListener("click", () => {
  if (skinNext) loadSkins(skinNext, true);
});
loadSkins(skinSearchUrl(""));
