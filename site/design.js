const storageKey = "redy-site-design";
const siteRoot = new URL("./", import.meta.url);

const designs = [
  { id: "mouse-look", path: "", name: "Mouse-look", note: "Point at a recreated world. The crosshair stays put and the world turns under it." },
  { id: "crit", path: "crit/", name: "Crit Window", note: "Jump and swing on chart paper. The crit window is drawn as a line." },
  { id: "loupe", path: "loupe/", name: "Loupe", note: "The crosshair's 225 pixels, magnified until you can check each one." },
  { id: "point-blank", path: "point-blank/", name: "Point Blank", note: "A world you browse by hitting things in reach." },
];

const sectionIds = new Set(["rules", "crit-rules", "toy", "fair", "look", "pack", "parts", "plates", "in-game", "versions", "install", "modpacks", "changelog"]);

const sameSection = {
  look: { loupe: "parts", "point-blank": "pack" },
  pack: { "mouse-look": "look", crit: "look", loupe: "parts" },
  parts: { "mouse-look": "look", crit: "look", "point-blank": "pack" },
  plates: { "mouse-look": "look", crit: "look", "point-blank": "pack" },
  "in-game": { "mouse-look": "look", crit: "look", "point-blank": "pack" },
  fair: { "point-blank": "rules" },
  toy: { "mouse-look": "rules", loupe: "rules", "point-blank": "rules" },
  "crit-rules": { "mouse-look": "rules", crit: "rules", "point-blank": "rules" },
  versions: { "mouse-look": "install", crit: "install", loupe: "install" },
};

function sectionHashFor(design) {
  const id = location.hash.slice(1);
  if (!sectionIds.has(id)) return "";
  return "#" + (sameSection[id]?.[design.id] ?? id);
}

const here = location.pathname;
const current = designs
  .filter((design) => here.startsWith(new URL(design.path, siteRoot).pathname))
  .sort((a, b) => b.path.length - a.path.length)[0];

let dialog;

function tag(name, text) {
  const el = document.createElement(name);
  el.textContent = text;
  return el;
}

function buildDialog() {
  dialog = document.createElement("dialog");
  dialog.className = "design-dialog";
  dialog.setAttribute("aria-labelledby", "design-title");

  const head = document.createElement("div");
  head.className = "design-head";
  const title = tag("h2", "Settings");
  title.id = "design-title";
  const done = tag("button", "Done");
  done.type = "button";
  done.className = "design-done";
  done.addEventListener("click", () => dialog.close());
  head.append(title, done);

  const label = tag("p", "Site design");
  label.className = "design-label";
  label.id = "design-label";

  const list = document.createElement("ul");
  list.className = "design-list";
  list.setAttribute("aria-labelledby", "design-label");

  for (const design of designs) {
    const item = document.createElement("li");
    const link = document.createElement("a");
    link.href = new URL(design.path, siteRoot).href;
    const preview = document.createElement("img");
    preview.src = new URL(`img/design-${design.id}.webp`, siteRoot).href;
    preview.width = 240;
    preview.height = 150;
    preview.alt = "";
    preview.loading = "lazy";
    const name = tag("b", design.name);
    if (design.path === "") name.append(tag("small", "Default"));
    if (design === current) {
      link.setAttribute("aria-current", "page");
      name.append(tag("em", "Current"));
    }
    const text = document.createElement("span");
    text.className = "design-text";
    text.append(name, tag("span", design.note));
    link.append(preview, text);
    link.addEventListener("click", (event) => {
      if (event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
      event.preventDefault();
      localStorage.setItem(storageKey, design.id);
      if (design === current) dialog.close();
      else location.assign(link.href + sectionHashFor(design));
    });
    item.append(link);
    list.append(item);
  }

  const note = tag("p", "Your choice is remembered on this device.");
  note.className = "design-note";

  dialog.append(head, label, list, note);
  dialog.addEventListener("click", (event) => {
    if (event.target === dialog) dialog.close();
  });
  document.body.append(dialog);
}

for (const toggle of document.querySelectorAll("[data-design-toggle]")) {
  toggle.setAttribute("aria-haspopup", "dialog");
  toggle.addEventListener("click", () => {
    if (!dialog) buildDialog();
    dialog.showModal();
    dialog.querySelector('[aria-current="page"]')?.focus();
  });
}
