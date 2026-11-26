const GUTTER = [42, 44, 49];
const EMPTY = [22, 24, 29];
const RED = [255, 0, 0];
const BLUE = [0, 128, 255];
const WHITE = [255, 255, 255];

function maskFrom(cells) {
  const mask = new Uint8Array(225);
  for (const [row, col] of cells) mask[row * 15 + col] = 1;
  return mask;
}

const vanillaCells = [];
for (let i = 3; i <= 11; i++) vanillaCells.push([7, i], [i, 7]);
const VANILLA = maskFrom(vanillaCells);

const downloads = document.querySelector("[data-downloads]");
fetch("https://api.modrinth.com/v2/project/redy-crosshair")
  .then((response) => (response.ok ? response.json() : Promise.reject(response.status)))
  .then((project) => {
    if (Number.isFinite(project.downloads)) {
      downloads.textContent = `${project.downloads.toLocaleString("en-US")} downloads on Modrinth`;
    }
  })
  .catch(() => {});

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

const touchLayout = matchMedia("(max-width: 53.75em) and (pointer: coarse)");

function orderActions() {
  for (const actions of document.querySelectorAll(".actions")) {
    const jar = actions.querySelector('[data-action="jar"]');
    const modrinth = actions.querySelector('[data-action="modrinth"]');
    if (touchLayout.matches) actions.prepend(modrinth);
    else actions.prepend(jar);
  }
}

orderActions();
touchLayout.addEventListener("change", orderActions);

async function loadPixels(src) {
  const image = new Image();
  image.src = src;
  await image.decode();
  const canvas = document.createElement("canvas");
  canvas.width = image.naturalWidth;
  canvas.height = image.naturalHeight;
  const context = canvas.getContext("2d", { willReadFrequently: true });
  context.drawImage(image, 0, 0);
  return { size: canvas.width, data: context.getImageData(0, 0, canvas.width, canvas.height).data };
}

function covered(mask, x, y) {
  return mask[Math.floor(y / 2) * 15 + Math.floor(x / 2)] === 1;
}

function composite(background, layers) {
  const data = new Uint8ClampedArray(background);
  for (const { mask, color } of layers) {
    for (let y = 0; y < 30; y++) {
      for (let x = 0; x < 30; x++) {
        if (!covered(mask, x, y)) continue;
        const i = (y * 30 + x) * 4;
        if (color) {
          data[i] = color[0];
          data[i + 1] = color[1];
          data[i + 2] = color[2];
        } else {
          data[i] = 255 - background[i];
          data[i + 1] = 255 - background[i + 1];
          data[i + 2] = 255 - background[i + 2];
        }
      }
    }
  }
  return { size: 30, sub: 2, data };
}

function wholeCssStep(dpr) {
  for (let step = 1; step <= 40; step++) {
    if (Math.abs(step / dpr - Math.round(step / dpr)) < 0.001) return step;
  }
  return 1;
}

function drawLoupe(loupe, scene) {
  const canvas = loupe.querySelector("canvas");
  const dpr = devicePixelRatio || 1;
  const cells = scene.size / scene.sub;
  const rulerX = loupe.querySelector(".ruler-x");
  const inset = parseFloat(getComputedStyle(loupe).paddingLeft) || 0;
  let room = Math.min(loupe.clientWidth - inset, Number(loupe.dataset.max)) - 4;
  if (loupe.dataset.loupe === "arrival" && wide.matches) room = Math.min(room, innerHeight - 300);
  const scale = Math.max(1, Math.floor((room * dpr - cells - 1) / scene.size));
  const device = scene.size * scale + cells + 1;
  const step = wholeCssStep(dpr);
  canvas.width = Math.ceil(device / step) * step;
  canvas.height = canvas.width;
  canvas.style.width = `${canvas.width / dpr}px`;
  canvas.style.height = `${canvas.height / dpr}px`;

  const context = canvas.getContext("2d");
  context.imageSmoothingEnabled = false;
  context.clearRect(0, 0, canvas.width, canvas.height);
  context.fillStyle = `rgb(${GUTTER})`;
  context.fillRect(0, 0, device, device);
  for (let y = 0; y < scene.size; y++) {
    for (let x = 0; x < scene.size; x++) {
      const i = (y * scene.size + x) * 4;
      context.fillStyle = `rgb(${scene.data[i]},${scene.data[i + 1]},${scene.data[i + 2]})`;
      context.fillRect(x * scale + Math.floor(x / scene.sub) + 1, y * scale + Math.floor(y / scene.sub) + 1, scale, scale);
    }
  }

  if (rulerX) {
    loupe.style.setProperty("--cell", `${(scale * scene.sub + 1) / dpr}px`);
    loupe.style.setProperty("--hair", `${1 / dpr}px`);
  }
  return scale;
}

const wide = matchMedia("(min-width: 60em)");
const [arm, ground, bracketsImage] = await Promise.all([
  loadPixels("img/arm-26.3.png"),
  loadPixels("img/ground-26.3.png"),
  loadPixels("img/crosshair_indicator.png"),
]);

const BRACKETS = new Uint8Array(225);
const spriteData = new Uint8ClampedArray(225 * 4);
for (let i = 0; i < 225; i++) {
  const lit = bracketsImage.data[i * 4 + 3] > 0;
  BRACKETS[i] = lit ? 1 : 0;
  const color = lit ? WHITE : EMPTY;
  spriteData.set([color[0], color[1], color[2], 255], i * 4);
}

const arrivalScenes = {
  normal: composite(arm.data, [{ mask: VANILLA }]),
  target: composite(arm.data, [{ mask: VANILLA, color: RED }]),
  crit: composite(arm.data, [{ mask: VANILLA, color: BLUE }]),
};

const partScenes = {
  crosshair: composite(arm.data, [{ mask: VANILLA, color: RED }]),
  brackets: composite(arm.data, [{ mask: BRACKETS, color: RED }]),
  "crit-crosshair": composite(arm.data, [{ mask: VANILLA, color: BLUE }]),
  "crit-brackets": composite(arm.data, [{ mask: BRACKETS, color: BLUE }]),
};

const scenes = {
  "grey-never": composite(ground.data, [{ mask: VANILLA }]),
  "grey-target": composite(ground.data, [{ mask: VANILLA, color: RED }]),
  "grey-always": composite(ground.data, [{ mask: VANILLA, color: WHITE }]),
  sprite: { size: 15, sub: 1, data: spriteData },
};

const arrival = document.querySelector('[data-loupe="arrival"]');
const partLoupe = document.querySelector('[data-loupe="part"]');
const magnification = document.querySelector("[data-mag]");
const spriteMag = document.querySelector("[data-sprite-mag]");
const loupes = [...document.querySelectorAll("[data-loupe]")];

for (const ruler of arrival.querySelectorAll(".ruler")) {
  for (let i = 0; i < 15; i++) ruler.append(Object.assign(document.createElement("span"), { textContent: i }));
}

function checked(name) {
  return document.querySelector(`input[name="${name}"]:checked`).value;
}

function renderArrival() {
  const state = checked("state");
  const scale = drawLoupe(arrival, arrivalScenes[state]);
  magnification.textContent = `x${scale * 2}`;
  for (const line of document.querySelectorAll("[data-cause]")) line.hidden = line.dataset.cause !== state;
}

function renderPart() {
  const part = checked("part");
  drawLoupe(partLoupe, partScenes[part]);
  for (const line of document.querySelectorAll("[data-part]")) line.hidden = line.dataset.part !== part;
}

function wholeDeviceOffset(position, dpr) {
  for (let shift = 0; shift < 8; shift++) {
    const target = Math.ceil(position - 0.001) + shift;
    if (Math.abs(target * dpr - Math.round(target * dpr)) < 0.001) return target - position;
  }
  return (Math.ceil(position * dpr - 0.001) - position * dpr) / dpr;
}

function alignToDevicePixels() {
  const dpr = devicePixelRatio || 1;
  for (const loupe of loupes) {
    const canvas = loupe.querySelector("canvas");
    canvas.style.margin = "";
    const rect = canvas.getBoundingClientRect();
    const left = wholeDeviceOffset(rect.left + scrollX, dpr);
    const top = wholeDeviceOffset(rect.top + scrollY, dpr);
    canvas.style.margin = `${top}px 0 0 ${left}px`;
  }
}

function renderAll() {
  renderArrival();
  renderPart();
  for (const loupe of loupes) {
    const scene = scenes[loupe.dataset.loupe];
    if (!scene) continue;
    const scale = drawLoupe(loupe, scene);
    if (loupe.dataset.loupe === "sprite") spriteMag.textContent = `x${scale}`;
  }
  alignToDevicePixels();
}

renderAll();
document.documentElement.dataset.loupes = "ready";

let lastBodyHeight = 0;
new ResizeObserver(() => {
  const height = document.body.offsetHeight;
  if (height === lastBodyHeight) return;
  lastBodyHeight = height;
  alignToDevicePixels();
}).observe(document.body);

for (const input of document.querySelectorAll('input[name="state"]')) input.addEventListener("change", renderArrival);
for (const input of document.querySelectorAll('input[name="part"]')) input.addEventListener("change", renderPart);

let lastWidth = innerWidth;
let lastHeight = innerHeight;
let lastRatio = devicePixelRatio;
addEventListener("resize", () => {
  if (innerWidth === lastWidth && innerHeight === lastHeight && devicePixelRatio === lastRatio) return;
  lastWidth = innerWidth;
  lastHeight = innerHeight;
  lastRatio = devicePixelRatio;
  renderAll();
});
