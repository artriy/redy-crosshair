const downloads = document.querySelector("[data-downloads]");

if (downloads) {
  fetch("https://api.modrinth.com/v2/project/redy-crosshair")
    .then((response) => (response.ok ? response.json() : Promise.reject(response.status)))
    .then((project) => {
      if (Number.isFinite(project.downloads)) {
        downloads.textContent = `${project.downloads.toLocaleString("en-US")} downloads on Modrinth`;
      }
    })
    .catch(() => {});
}

for (const button of document.querySelectorAll("[data-copy]")) {
  const source = document.getElementById(button.dataset.copy);
  const status = button.parentElement.querySelector("[data-copy-status]");
  let timer = 0;
  button.addEventListener("click", async () => {
    try {
      await navigator.clipboard.writeText(source.textContent);
      button.textContent = "Copied";
      button.setAttribute("data-copied", "");
      if (status) status.textContent = "Copied to clipboard";
    } catch {
      button.textContent = "Select it";
      getSelection().selectAllChildren(source);
    }
    clearTimeout(timer);
    timer = setTimeout(() => {
      button.textContent = "Copy";
      button.removeAttribute("data-copied");
      if (status) status.textContent = "";
    }, 1500);
  });
}

const lastSwing = document.querySelector("[data-last-swing]");
const ruleItems = document.querySelectorAll(".rule-list li[data-check]");

document.addEventListener("redy:swing", ({ detail }) => {
  const picked = Boolean(detail.target);
  const target = {
    inReach: picked ? detail.inReach : false,
    alive: picked && detail.inReach ? detail.alive : null,
    attackable: picked && detail.inReach ? true : null,
    accepts: picked && detail.inReach ? true : null,
    notSpectator: picked ? true : null,
  };
  const onTarget = detail.state !== "normal";
  for (const item of ruleItems) {
    const key = item.dataset.check;
    const held = key in target ? target[key] : onTarget ? detail.checks[key] : null;
    if (held === null) item.removeAttribute("data-held");
    else item.dataset.held = String(held);
  }

  let line;
  if (!picked) line = "nothing picked, white";
  else if (!detail.inReach) line = `too far, ${(Math.ceil(detail.distance * 10) / 10).toFixed(1)} blocks, white`;
  else if (!detail.alive) line = "not alive, white";
  else if (detail.state === "crit") line = `${detail.target} in reach, all eight crit checks held, blue`;
  else line = `${detail.target} in reach, red. No crit: ${detail.reason}`;
  lastSwing.textContent = `Your last swing in the world above: ${line}.`;
  lastSwing.hidden = false;
});

const touchLayout = matchMedia("(max-width: 53.75em) and (pointer: coarse)");

function orderActions() {
  for (const actions of document.querySelectorAll(".actions")) {
    const jar = actions.querySelector('[data-action="jar"]');
    const modrinth = actions.querySelector('[data-action="modrinth"]');
    if (!jar || !modrinth) continue;
    if (touchLayout.matches) actions.prepend(modrinth);
    else actions.prepend(jar);
  }
}

orderActions();
touchLayout.addEventListener("change", orderActions);
