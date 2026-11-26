const html = document.documentElement;
const dialog = document.querySelector('.screen');
const screenBody = dialog.querySelector('[data-screen-body]');
const home = document.querySelector('.screens');
const SCREENS = ['download', 'modrinth', 'versions', 'install', 'rules', 'pack', 'modpacks', 'changelog', 'source'];
const slots = [...document.querySelectorAll('.hotbar .slot')];
const world = document.getElementById('world');
let current = null;
let returnTimer = 0;

function putBack(section) {
  if (!section || section.parentElement === home) return;
  const after = SCREENS.slice(SCREENS.indexOf(section.id) + 1).map((id) => document.getElementById(id)).find((el) => el && el.parentElement === home);
  home.insertBefore(section, after || null);
}

function openScreen(id, { face = true, instant = false } = {}) {
  const section = SCREENS.includes(id) ? document.getElementById(id) : null;
  if (!section || !html.classList.contains('is-world')) return false;
  clearTimeout(returnTimer);
  if (current && current !== section) putBack(current);
  current = section;
  screenBody.replaceChildren(section);
  dialog.dataset.screen = id;
  dialog.setAttribute('aria-labelledby', section.getAttribute('aria-labelledby'));
  if (face) document.dispatchEvent(new CustomEvent('redy:face', { detail: { id, instant } }));
  if (!dialog.open) dialog.showModal();
  screenBody.scrollTop = 0;
  section.querySelector('h2').focus({ preventScroll: true });
  history.replaceState(null, '', `#${id}`);
  document.dispatchEvent(new CustomEvent('redy:screen', { detail: { open: true, id } }));
  return true;
}

dialog.addEventListener('close', () => {
  if (!html.classList.contains('is-world')) return;
  history.replaceState(null, '', location.pathname + location.search);
  document.dispatchEvent(new CustomEvent('redy:screen', { detail: { open: false } }));
  const section = current;
  current = null;
  returnTimer = setTimeout(() => putBack(section), 200);
  if (document.activeElement === document.body || !document.activeElement) world.focus({ preventScroll: true });
});

document.addEventListener('redy:static', () => {
  const section = current;
  current = null;
  clearTimeout(returnTimer);
  putBack(section);
  if (dialog.open) dialog.close();
  if (!section) return;
  section.scrollIntoView({ block: 'start' });
  section.querySelector('h2').focus({ preventScroll: true });
});

dialog.querySelector('[data-done]').addEventListener('click', () => dialog.close());
dialog.addEventListener('click', (event) => {
  if (event.target === dialog) dialog.close();
});

document.addEventListener('click', (event) => {
  if (event.defaultPrevented || event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
  const link = event.target instanceof Element ? event.target.closest('a[href^="#"]') : null;
  if (!link) return;
  const id = link.getAttribute('href').slice(1);
  if (openScreen(id)) event.preventDefault();
});

window.addEventListener('hashchange', () => {
  const id = location.hash.slice(1);
  if (id && id !== current?.id) openScreen(id);
});

document.addEventListener('redy:open', ({ detail }) => {
  if (!document.querySelector('dialog[open]')) openScreen(detail.id, { face: false });
});

document.addEventListener('redy:aim', ({ detail }) => {
  for (const slot of slots) slot.toggleAttribute('data-aimed', slot.dataset.slot === detail.id);
});

document.addEventListener('keydown', (event) => {
  if (event.defaultPrevented || event.altKey || event.ctrlKey || event.metaKey || event.repeat) return;
  if (document.querySelector('dialog[open]')) return;
  const target = event.target;
  if (target instanceof Element && target.closest('input, textarea, select, [contenteditable]')) return;
  const n = /^Digit([1-9])$/.exec(event.code) || /^Numpad([1-9])$/.exec(event.code);
  if (!n) return;
  event.preventDefault();
  slots[Number(n[1]) - 1].click();
});

const initial = location.hash.slice(1);
if (SCREENS.includes(initial) && openScreen(initial, { instant: true })) {
  const refocus = () => {
    if (dialog.open && !dialog.contains(document.activeElement)) current.querySelector('h2').focus({ preventScroll: true });
  };
  requestAnimationFrame(refocus);
  addEventListener('load', refocus, { once: true });
}

fetch('https://api.modrinth.com/v2/project/redy-crosshair')
  .then((response) => (response.ok ? response.json() : Promise.reject(response.status)))
  .then((project) => {
    if (!Number.isFinite(project.downloads)) return;
    for (const downloads of document.querySelectorAll('[data-downloads]')) {
      downloads.textContent = `${project.downloads.toLocaleString('en-US')} downloads on Modrinth`;
    }
  })
  .catch(() => {});

for (const button of document.querySelectorAll('[data-copy]')) {
  const source = document.getElementById(button.dataset.copy);
  const status = button.parentElement.querySelector('[data-copy-status]');
  let timer = 0;
  button.addEventListener('click', async () => {
    try {
      await navigator.clipboard.writeText(source.textContent);
      button.textContent = 'Copied';
      button.setAttribute('data-copied', '');
      if (status) status.textContent = 'Copied to clipboard';
    } catch {
      button.textContent = 'Select it';
      getSelection().selectAllChildren(source);
    }
    clearTimeout(timer);
    timer = setTimeout(() => {
      button.textContent = 'Copy';
      button.removeAttribute('data-copied');
      if (status) status.textContent = '';
    }, 1500);
  });
}

const lastSwing = document.querySelector('[data-last-swing]');
const ruleItems = document.querySelectorAll('.rule-list li[data-check]');

document.addEventListener('redy:swing', ({ detail }) => {
  const picked = Boolean(detail.target);
  const reached = picked && detail.inReach;
  const target = {
    inReach: reached,
    alive: reached ? detail.alive : null,
    attackable: reached ? true : null,
    accepts: reached ? true : null,
    notSpectator: true,
  };
  const onTarget = detail.state !== 'normal';
  for (const item of ruleItems) {
    const key = item.dataset.check;
    const held = key in target ? target[key] : onTarget && detail.living ? detail.checks[key] : null;
    if (held === null) item.removeAttribute('data-held');
    else item.dataset.held = String(held);
  }

  let line;
  if (!picked) line = 'nothing picked, so white';
  else if (!detail.inReach) line = `${detail.target} too far, so white`;
  else if (!detail.alive) line = `${detail.target} not alive, so white`;
  else if (detail.state === 'crit') line = `${detail.target} in reach and all eight crit checks held, so blue`;
  else line = `${detail.target} in reach, so red. No crit: ${detail.reason}`;
  lastSwing.textContent = `Your last swing in this page's world: ${line}.`;
  lastSwing.hidden = false;
});

const touchLayout = matchMedia('(max-width: 53.75em) and (pointer: coarse)');
const hotbarList = document.querySelector('.hotbar ol');
const downloadSlot = hotbarList.querySelector('[data-slot="download"]');
const modrinthSlot = hotbarList.querySelector('[data-slot="modrinth"]');

function orderActions() {
  const touch = touchLayout.matches;
  for (const actions of document.querySelectorAll('.actions')) {
    const jar = actions.querySelector('[data-action="jar"]');
    const modrinth = actions.querySelector('[data-action="modrinth"]');
    if (!jar || !modrinth) continue;
    actions.prepend(touch ? modrinth : jar);
    jar.classList.toggle('btn-primary', !touch);
    jar.classList.toggle('btn-secondary', touch);
    modrinth.classList.toggle('btn-primary', touch);
    modrinth.classList.toggle('btn-secondary', !touch);
  }
  hotbarList.prepend((touch ? modrinthSlot : downloadSlot).parentElement);
  downloadSlot.toggleAttribute('data-primary', !touch);
  modrinthSlot.toggleAttribute('data-primary', touch);
}

orderActions();
touchLayout.addEventListener('change', orderActions);
