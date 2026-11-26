const TICK = 0.05;
const REACH = 3;
const SWORD_TICKS = 12.5;
const TEXELS = 24;
const INK = "#1c1a16";
const PAPER = "#f6f2e7";
const STATE_COLOR = { normal: "#ffffff", target: "#ff0000", crit: "#0080ff" };
const CROSS = [[7, 3, 1, 9], [3, 7, 9, 1]];
const MODRINTH = "https://modrinth.com/mod/redy-crosshair";
const JAR = "https://cdn.modrinth.com/data/moTEoCrK/versions/LroQZz1Z/redy-crosshair-1.0.3.jar";

function createSim() {
  const sim = {
    y: 0,
    vy: 0,
    onGround: true,
    fallDistance: 0,
    ticksSinceSwing: 100,
    t: 0,
    distance: 2.4,
    sprinting: false,
    water: false,
    ladder: false,
    blind: false,
    riding: false,
  };

  sim.charge = () => Math.max(0, Math.min(1, (sim.ticksSinceSwing + 0.5) / SWORD_TICKS));

  sim.tick = () => {
    sim.t++;
    sim.ticksSinceSwing++;
    if (!sim.onGround) {
      const prevY = sim.y;
      sim.y += sim.vy;
      sim.vy = (sim.vy - 0.08) * 0.98;
      const dy = sim.y - prevY;
      if (dy < 0) sim.fallDistance -= dy;
      if (sim.y <= 0) {
        sim.y = 0;
        sim.vy = 0;
        sim.onGround = true;
        sim.fallDistance = 0;
      }
    }
  };

  sim.jump = () => {
    if (!sim.onGround) return false;
    sim.onGround = false;
    sim.vy = 0.42;
    sim.fallDistance = 0;
    return true;
  };

  sim.checks = () => ({
    charged: sim.charge() > 0.9,
    falling: sim.fallDistance > 0,
    airborne: !sim.onGround,
    notClimbing: !sim.ladder,
    notInWater: !sim.water,
    notBlind: !sim.blind,
    notRiding: !sim.riding,
    notSprinting: !sim.sprinting,
  });

  sim.evaluate = () => {
    if (sim.distance > REACH) {
      return { state: "normal", text: `Too far: ${(Math.ceil(sim.distance * 10 - 1e-9) / 10).toFixed(1)} blocks (reach 3.0)` };
    }
    const scale = sim.charge();
    const reason = sim.onGround
      ? "on the ground"
      : sim.fallDistance <= 0
        ? "still rising"
        : scale <= 0.9
          ? `charging ${scale.toFixed(2)}`
          : sim.ladder
            ? "on a ladder"
            : sim.water
              ? "in water"
              : sim.blind
                ? "Blindness"
                : sim.riding
                  ? "riding"
                  : sim.sprinting
                    ? "sprinting"
                    : null;
    if (reason) return { state: "target", text: `No crit: ${reason}` };
    return { state: "crit", text: "Crit: falling, charged, not sprinting" };
  };

  sim.sample = () => ({ t: sim.t, y: sim.y, charge: sim.charge(), state: sim.evaluate().state, mark: null });

  sim.swing = () => {
    const result = sim.evaluate();
    const checks = sim.checks();
    sim.ticksSinceSwing = 0;
    return { ...result, checks };
  };

  return sim;
}

const MARK_LABEL = { crit: "crit", target: "hit, no crit", normal: "too far" };

function drawChart(canvas, samples, capacity, { notes = [], headScale = 3 } = {}) {
  const w = canvas.width;
  const h = canvas.height;
  if (!w || !h) return;
  const dpr = w / canvas.clientWidth;
  const px = (v) => Math.max(1, Math.round(v * dpr));
  const ctx = canvas.getContext("2d");
  ctx.imageSmoothingEnabled = false;
  const left = px(62);
  const right = px(40);
  const top = px(38);
  const chargeH = px(26);
  const gap = px(24);
  const bottom = px(12);
  const laneH = h - top - gap - chargeH - bottom;
  const texel = Math.max(1, Math.floor(laneH / TEXELS));
  const ground = top + texel * TEXELS;
  const step = Math.max(1, Math.floor((w - left - right) / capacity));
  const span = step * capacity;
  const hair = 1;
  const font = (size, weight = 520) => `${weight} ${px(size)}px Archivo, "Archivo Fallback", Arial, sans-serif`;

  ctx.fillStyle = PAPER;
  ctx.fillRect(0, 0, w, h);

  const shown = samples.slice(-capacity);
  const t0 = shown.length ? shown[0].t : 0;
  const yAt = (y) => ground - Math.round(y * 16) * texel;
  const xAt = (i) => left + i * step;

  ctx.fillStyle = "rgba(28, 26, 22, 0.07)";
  for (let k = 0; k <= TEXELS; k += 4) ctx.fillRect(left, ground - k * texel, span, hair);
  for (let i = 0; i <= capacity; i++) {
    const t = t0 + i;
    if (t % 4 !== 0) continue;
    ctx.fillStyle = t % 20 === 0 ? "rgba(28, 26, 22, 0.2)" : "rgba(28, 26, 22, 0.07)";
    ctx.fillRect(xAt(i), top - texel * 2, hair, ground - top + texel * 2);
  }
  ctx.fillStyle = "rgba(28, 26, 22, 0.35)";
  ctx.fillRect(left, yAt(1), span, hair);
  ctx.fillStyle = INK;
  ctx.fillRect(left, ground + Math.ceil(texel / 2) + px(2), span, hair);

  ctx.font = font(14);
  ctx.textBaseline = "middle";
  ctx.textAlign = "right";
  ctx.fillStyle = "rgba(28, 26, 22, 0.8)";
  ctx.fillText("1 block", left - px(8), yAt(1));
  ctx.fillText("ground", left - px(8), ground);
  ctx.fillText("charge", left - px(8), ground + gap + chargeH / 2);

  const laneBottom = ground + gap + chargeH;
  const chargeY = (c) => laneBottom - Math.round(c * chargeH);
  ctx.fillStyle = "rgba(28, 26, 22, 0.25)";
  ctx.fillRect(left, laneBottom, span, hair);
  for (let i = 0; i < shown.length; i++) {
    const y = chargeY(shown[i].charge);
    ctx.fillStyle = "rgba(28, 26, 22, 0.08)";
    ctx.fillRect(xAt(i), y, step, laneBottom - y);
    ctx.fillStyle = "rgba(28, 26, 22, 0.55)";
    ctx.fillRect(xAt(i), y, step, hair);
    if (i) {
      const prev = chargeY(shown[i - 1].charge);
      ctx.fillRect(xAt(i), Math.min(prev, y), hair, Math.abs(prev - y) + hair);
    }
  }
  const line9 = chargeY(0.9);
  ctx.fillStyle = "rgba(28, 26, 22, 0.5)";
  for (let x = left; x < left + span; x += px(6)) ctx.fillRect(x, line9, px(3), hair);
  ctx.fillStyle = "rgba(28, 26, 22, 0.8)";
  ctx.textAlign = "left";
  ctx.fillText("0.9", left + span + px(6), line9);

  const thick = Math.max(px(3), Math.min(texel, px(5)));
  const half = Math.floor(thick / 2);
  const rim = px(1);
  const segs = shown.map((s, i) => {
    const y = yAt(s.y) - half;
    const prev = i ? yAt(shown[i - 1].y) - half : y;
    return { s, x: xAt(i), y, top: Math.min(y, prev), bottom: Math.max(y, prev) + thick };
  });
  ctx.fillStyle = INK;
  for (const g of segs) {
    if (g.s.state !== "normal") continue;
    ctx.fillRect(g.x - rim, g.y - rim, step + rim * 2, thick + rim * 2);
    ctx.fillRect(g.x - rim, g.top - rim, thick + rim * 2, g.bottom - g.top + rim * 2);
  }
  for (const g of segs) {
    ctx.fillStyle = STATE_COLOR[g.s.state];
    ctx.fillRect(g.x, g.y, step, thick);
    ctx.fillRect(g.x, g.top, thick, g.bottom - g.top);
  }

  ctx.textBaseline = "alphabetic";
  for (const note of notes) {
    const i = shown.findIndex((s) => s.t === note.t);
    if (i < 0) continue;
    const x = xAt(i) + step / 2;
    const y = yAt(shown[i].y);
    ctx.fillStyle = "rgba(28, 26, 22, 0.6)";
    ctx.fillRect(Math.round(x), y - px(18), hair, px(10));
    ctx.font = font(13);
    ctx.textAlign = "center";
    ctx.fillText(note.text, x, y - px(22));
    ctx.textAlign = "left";
  }

  let latest = -1;
  for (let i = 0; i < shown.length; i++) {
    const mark = shown[i].mark;
    if (!mark) continue;
    latest = i;
    const x = xAt(i) + Math.floor(step / 2);
    const y = yAt(shown[i].y);
    const tall = px(14);
    const clear = half + thick;
    const stem = mark === "crit" ? px(3) : px(2);
    ctx.fillStyle = mark === "crit" ? STATE_COLOR.crit : INK;
    ctx.fillRect(x - Math.floor(stem / 2), y - tall, stem, tall - clear);
    ctx.fillRect(x - Math.floor(stem / 2), y + clear, stem, tall - clear);
    ctx.fillRect(x - px(5), y - tall, px(10), stem);
    ctx.fillRect(x - px(5), y + tall - stem, px(10), stem);
  }
  if (latest >= 0) {
    const mark = shown[latest].mark;
    const text = MARK_LABEL[mark];
    ctx.font = font(14, 680);
    const tw = ctx.measureText(text).width;
    const box = px(10);
    const sw = box + px(6);
    const x = xAt(latest) + Math.floor(step / 2) + px(10);
    const lx = Math.round(Math.min(w - px(4) - tw - sw, x));
    const ly = Math.max(px(16), yAt(shown[latest].y) - px(8));
    ctx.fillStyle = PAPER;
    ctx.fillRect(lx - px(3), ly - px(14), tw + sw + px(6), px(19));
    ctx.fillStyle = INK;
    ctx.fillRect(lx, ly - px(11), box, box);
    ctx.fillStyle = STATE_COLOR[mark];
    ctx.fillRect(lx + rim, ly - px(11) + rim, box - rim * 2, box - rim * 2);
    ctx.fillStyle = INK;
    ctx.fillText(text, lx + sw, ly);
  }

  if (shown.length) {
    const last = shown[shown.length - 1];
    const prev = shown[shown.length - 2];
    const entering = last.state === "crit" && prev && prev.state !== "crit";
    const scale = Math.round((headScale + (entering ? 1 : 0)) * dpr);
    const cx = xAt(shown.length - 1) + step;
    const cy = yAt(last.y);
    const ox = cx - Math.round(7.5 * scale);
    const oy = cy - Math.round(7.5 * scale);
    ctx.fillStyle = INK;
    for (const [x, y, rw, rh] of CROSS) ctx.fillRect(ox + x * scale - rim, oy + y * scale - rim, rw * scale + rim * 2, rh * scale + rim * 2);
    ctx.fillStyle = STATE_COLOR[last.state];
    for (const [x, y, rw, rh] of CROSS) ctx.fillRect(ox + x * scale, oy + y * scale, rw * scale, rh * scale);
  }
}

function fitCanvas(canvas) {
  const dpr = window.devicePixelRatio || 1;
  const width = Math.round(canvas.clientWidth * dpr);
  const height = Math.round(canvas.clientHeight * dpr);
  if (canvas.width === width && canvas.height === height) return false;
  canvas.width = width;
  canvas.height = height;
  return true;
}

function seededRandom(seed) {
  let s = seed >>> 0;
  return () => {
    s = (s + 0x6d2b79f5) >>> 0;
    let t = s;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

const ZOMBIE_SKIN = [0x4e, 0x8a, 0x3e];
const ZOMBIE_SHIRT = [0x2f, 0x8c, 0x8c];
const ZOMBIE_PANTS = [0x3b, 0x3b, 0x9a];
const ZOMBIE_SHOES = [0x4a, 0x54, 0x68];
const ZOMBIE_DARK = [0x16, 0x1a, 0x16];

function zombieFront() {
  const random = seededRandom(1307);
  const texels = new Array(16 * 32).fill(null);
  const paint = (x0, y0, w, h, colorAt) => {
    for (let y = 0; y < h; y++) {
      for (let x = 0; x < w; x++) {
        const base = colorAt(x, y, h);
        const r = random();
        let k = 1 + (random() * 2 - 1) * 0.08;
        if (r < 0.07) k *= 0.86;
        else if (r > 0.95) k *= 1.1;
        const [cr, cg, cb] = base.map((c) => Math.min(255, Math.round(c * k)));
        texels[(y0 + y) * 16 + x0 + x] = `rgb(${cr} ${cg} ${cb})`;
      }
    }
  };
  paint(4, 0, 8, 8, (x, y) => {
    if (y === 4 && (x === 1 || x === 2 || x === 5 || x === 6)) return ZOMBIE_DARK;
    if (y === 6 && x >= 2 && x <= 5) return ZOMBIE_SKIN.map((c) => c * 0.62);
    return ZOMBIE_SKIN;
  });
  paint(4, 8, 8, 12, (x, y) => (y <= 1 && (x === 3 || x === 4) ? ZOMBIE_SKIN : ZOMBIE_SHIRT));
  paint(0, 8, 4, 4, () => ZOMBIE_SKIN);
  paint(12, 8, 4, 4, () => ZOMBIE_SKIN);
  const leg = (x, y, h) => (y >= h - 2 ? ZOMBIE_SHOES : ZOMBIE_PANTS);
  paint(4, 20, 4, 12, leg);
  paint(8, 20, 4, 12, leg);
  return texels;
}

const SPARK_COLORS = ["#ffffff", "#f1ead0", "#d9cfa8"];

function initPeak(canvas) {
  const sim = createSim();
  const samples = [sim.sample()];
  const notes = [];
  for (let i = 0; i < 4; i++) {
    sim.tick();
    samples.push(sim.sample());
  }
  sim.jump();
  let apexNoted = false;
  let swung = false;
  while (!sim.onGround || samples.length < 26) {
    sim.tick();
    samples.push(sim.sample());
    if (!apexNoted && sim.fallDistance > 0) {
      apexNoted = true;
      notes.push({ t: sim.t, text: "apex" });
    }
    if (!swung && !sim.onGround && sim.y + sim.vy <= 0) {
      swung = true;
      samples[samples.length - 1].mark = sim.swing().state;
    }
  }
  const draw = () => drawChart(canvas, samples, samples.length + 1, { notes, headScale: canvas.clientWidth >= 520 ? 3 : 2 });
  new ResizeObserver(() => {
    fitCanvas(canvas);
    draw();
  }).observe(canvas);
  document.fonts.ready.then(draw);
}

function initToy(root) {
  const stage = root.querySelector("[data-stage]");
  const canvas = root.querySelector("[data-chart]");
  const view = root.querySelector("[data-view]");
  const mobCanvas = root.querySelector("[data-mob]");
  const readout = root.querySelector("[data-readout]");
  const distanceInput = root.querySelector("[data-distance]");
  const distanceOut = root.querySelector("[data-distance-out]");
  const jumpButton = root.querySelector('[data-do="jump"]');
  const swingButton = root.querySelector('[data-do="swing"]');
  const sprintButton = root.querySelector('[data-do="sprint"]');
  const halfButton = root.querySelector("[data-half]");
  const lastSwing = document.querySelector("[data-last-swing]");
  const checkItems = document.querySelectorAll(".rule-list li[data-check]");
  const zombie = zombieFront();

  const sim = createSim();
  let capacity = 120;
  const samples = [];
  let ctrlHeld = false;
  let sprintToggle = false;
  let halfSpeed = false;
  let pointerOver = false;
  let raf = 0;
  let lastTime = null;
  let accumulator = 0;
  let lastInput = -Infinity;
  let onScreen = false;
  let dirty = true;
  let viewState = view.dataset.state;
  let sparks = [];
  let sparkRaf = 0;
  let hurtUntil = 0;

  for (let i = 0; i < 16; i++) {
    sim.tick();
    samples.push(sim.sample());
  }

  const headScale = () => (canvas.clientWidth >= 520 ? 3 : 2);
  const draw = () => drawChart(canvas, samples, capacity, { headScale: headScale() });

  function drawMob(now) {
    const w = mobCanvas.width;
    const h = mobCanvas.height;
    if (!w || !h) return;
    const ctx = mobCanvas.getContext("2d");
    ctx.clearRect(0, 0, w, h);
    const s = Math.max(1, Math.round((h * 0.58 * 2.4) / sim.distance / 32));
    const cx = Math.round(w / 2);
    const cy = Math.round(h / 2);
    const ox = cx - 8 * s;
    const oy = cy - 11 * s;
    for (let i = 0; i < zombie.length; i++) {
      const color = zombie[i];
      if (!color) continue;
      ctx.fillStyle = color;
      ctx.fillRect(ox + (i % 16) * s, oy + Math.floor(i / 16) * s, s, s);
    }
    if (now < hurtUntil) {
      ctx.globalCompositeOperation = "source-atop";
      ctx.fillStyle = "rgba(255, 0, 0, 0.45)";
      ctx.fillRect(0, 0, w, h);
      ctx.globalCompositeOperation = "source-over";
    }
    sparks = sparks.filter((p) => now - p.born < p.life);
    const cell = Math.max(1, Math.round(s / 2));
    for (const p of sparks) {
      const t = (now - p.born) / 1000;
      const x = cx + Math.round((p.vx * t) * s);
      const y = cy + Math.round((p.vy * t + 20 * t * t) * s);
      ctx.fillStyle = p.color;
      ctx.fillRect(x - Math.floor(cell / 2), y - Math.floor(cell / 2), cell, cell);
      if ((now - p.born) / p.life < 0.55) {
        ctx.fillRect(x - Math.floor(cell / 2) - cell, y - Math.floor(cell / 2), cell, cell);
        ctx.fillRect(x - Math.floor(cell / 2) + cell, y - Math.floor(cell / 2), cell, cell);
        ctx.fillRect(x - Math.floor(cell / 2), y - Math.floor(cell / 2) - cell, cell, cell);
        ctx.fillRect(x - Math.floor(cell / 2), y - Math.floor(cell / 2) + cell, cell, cell);
      }
    }
  }

  function animateSparks(now) {
    sparkRaf = 0;
    drawMob(now);
    if (sparks.length || now < hurtUntil) sparkRaf = requestAnimationFrame(animateSparks);
  }

  function hurt() {
    hurtUntil = performance.now() + 500;
    if (!sparkRaf) sparkRaf = requestAnimationFrame(animateSparks);
  }

  function burst() {
    const now = performance.now();
    for (let i = 0; i < 16; i++) {
      const angle = (i / 16) * Math.PI * 2 + Math.random() * 0.4;
      const speed = 14 + Math.random() * 18;
      sparks.push({
        vx: Math.cos(angle) * speed,
        vy: Math.sin(angle) * speed - 6,
        born: now,
        life: 320 + Math.random() * 260,
        color: SPARK_COLORS[i % SPARK_COLORS.length],
      });
    }
    if (!sparkRaf) sparkRaf = requestAnimationFrame(animateSparks);
  }

  const updateSprint = () => {
    sim.sprinting = ctrlHeld || sprintToggle;
  };

  function updateView() {
    const { state } = sim.evaluate();
    if (state === viewState) return;
    if (state === "crit") {
      view.classList.remove("is-entering");
      void view.offsetWidth;
      view.classList.add("is-entering");
    }
    view.dataset.state = viewState = state;
  }

  function wake() {
    lastInput = performance.now();
    dirty = true;
    updateView();
    schedule();
  }

  function schedule() {
    if (raf || !onScreen || document.hidden) return;
    raf = requestAnimationFrame(frame);
  }

  function frame(now) {
    raf = 0;
    const tickLength = halfSpeed ? TICK * 2 : TICK;
    const dt = lastTime === null ? tickLength : Math.min(0.25, (now - lastTime) / 1000);
    lastTime = now;
    accumulator += dt;
    while (accumulator >= tickLength) {
      accumulator -= tickLength;
      sim.tick();
      samples.push(sim.sample());
      dirty = true;
    }
    if (samples.length > capacity * 2) samples.splice(0, samples.length - capacity);
    updateView();
    if (dirty) {
      draw();
      dirty = false;
    }
    const busy = !sim.onGround || sim.charge() < 1 || now - lastInput < 1500;
    if (busy) schedule();
    else {
      lastTime = null;
      accumulator = 0;
    }
  }

  function press(button) {
    button.dataset.pressed = "";
    setTimeout(() => delete button.dataset.pressed, 110);
  }

  function jump() {
    sim.jump();
    wake();
  }

  function swing() {
    const result = sim.swing();
    samples[samples.length - 1].mark = result.state;
    const color = { normal: "white", target: "red", crit: "blue" }[result.state];
    readout.textContent = `Last swing, ${color}. ${result.text}.`;
    readout.dataset.state = result.state;
    const inReach = result.state !== "normal";
    for (const item of checkItems) {
      const key = item.dataset.check;
      const held = key === "inReach" ? inReach : inReach ? result.checks[key] : null;
      if (held === null) item.removeAttribute("data-held");
      else item.dataset.held = String(held);
    }
    lastSwing.textContent = `Your last swing in the crit window: ${color}. ${result.text}.`;
    lastSwing.hidden = false;
    if (result.state !== "normal") hurt();
    if (result.state === "crit") burst();
    wake();
  }

  function setDistance() {
    sim.distance = Number(distanceInput.value);
    distanceOut.textContent = `${sim.distance.toFixed(1)} blocks`;
    root.toggleAttribute("data-far", sim.distance > REACH);
    drawMob(performance.now());
  }

  function resize() {
    fitCanvas(canvas);
    capacity = Math.max(40, Math.min(160, Math.round((canvas.clientWidth - 102) / 6)));
    draw();
  }

  stage.addEventListener("pointerdown", (event) => {
    if (event.pointerType !== "mouse" || event.button !== 0) return;
    stage.focus({ preventScroll: true });
    press(swingButton);
    swing();
  });
  stage.addEventListener("click", (event) => {
    if (event.pointerType === "mouse" || event.detail === 0) return;
    swing();
  });
  root.addEventListener("pointerenter", (event) => {
    if (event.pointerType === "mouse") pointerOver = true;
  });
  root.addEventListener("pointerleave", () => {
    pointerOver = false;
  });

  const ownsKeys = (event) => root.contains(event.target) || (pointerOver && !(event.target instanceof Element && event.target.closest("input, textarea, select, [contenteditable], dialog")));

  document.addEventListener("keydown", (event) => {
    if (!ownsKeys(event)) return;
    if (event.key === "Control") {
      ctrlHeld = true;
      updateSprint();
      sprintButton.dataset.pressed = "";
      wake();
      return;
    }
    if (event.code === "Space") {
      event.preventDefault();
      if (!event.repeat || sim.onGround) {
        press(jumpButton);
        jump();
      }
    } else if (event.key === "Enter" && event.target === stage) {
      event.preventDefault();
      if (!event.repeat) {
        press(swingButton);
        swing();
      }
    }
  });
  document.addEventListener("keyup", (event) => {
    if (event.code === "Space" && root.contains(event.target)) event.preventDefault();
  });
  const releaseCtrl = () => {
    if (!ctrlHeld) return;
    ctrlHeld = false;
    updateSprint();
    if (sprintButton.getAttribute("aria-pressed") !== "true") delete sprintButton.dataset.pressed;
    wake();
  };
  document.addEventListener("keyup", (event) => {
    if (event.key === "Control") releaseCtrl();
  });
  window.addEventListener("blur", releaseCtrl);

  for (const link of document.querySelectorAll('a[href="#toy"]')) {
    link.addEventListener("click", () => requestAnimationFrame(() => stage.focus({ preventScroll: true })));
  }

  jumpButton.addEventListener("click", jump);
  swingButton.addEventListener("click", swing);
  sprintButton.addEventListener("click", () => {
    sprintToggle = !sprintToggle;
    sprintButton.setAttribute("aria-pressed", String(sprintToggle));
    updateSprint();
    wake();
  });
  halfButton.addEventListener("click", () => {
    halfSpeed = !halfSpeed;
    halfButton.setAttribute("aria-pressed", String(halfSpeed));
    wake();
  });
  for (const chip of root.querySelectorAll("[data-cond]")) {
    chip.addEventListener("click", () => {
      const key = chip.dataset.cond;
      sim[key] = !sim[key];
      chip.setAttribute("aria-pressed", String(sim[key]));
      view.toggleAttribute(`data-${key}`, sim[key]);
      wake();
    });
  }
  distanceInput.addEventListener("input", () => {
    setDistance();
    wake();
  });
  view.addEventListener("animationend", () => view.classList.remove("is-entering"));

  new ResizeObserver(resize).observe(canvas);
  new ResizeObserver(() => {
    fitCanvas(mobCanvas);
    drawMob(performance.now());
  }).observe(mobCanvas);
  new IntersectionObserver(([entry]) => {
    onScreen = entry.isIntersecting;
    if (onScreen) schedule();
  }).observe(root);
  document.addEventListener("visibilitychange", () => {
    lastTime = null;
    schedule();
  });
  document.fonts.ready.then(draw);
  setDistance();
}

const peak = document.querySelector("[data-peak]");
if (peak) initPeak(peak);
const toy = document.querySelector("[data-toy]");
if (toy) initToy(toy);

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

const headGet = document.querySelector("[data-head-get]");
const touchLayout = matchMedia("(max-width: 53.75em) and (pointer: coarse)");
function orderActions() {
  const touch = touchLayout.matches;
  for (const actions of document.querySelectorAll(".actions")) {
    const jar = actions.querySelector('[data-action="jar"]');
    const modrinth = actions.querySelector('[data-action="modrinth"]');
    actions.prepend(touch ? modrinth : jar);
  }
  headGet.href = touch ? MODRINTH : JAR;
  headGet.toggleAttribute("download", !touch);
  headGet.textContent = touch ? "Modrinth" : "Download 1.0.3";
  if (touch) headGet.setAttribute("aria-label", "Open on Modrinth");
  else headGet.removeAttribute("aria-label");
}
orderActions();
touchLayout.addEventListener("change", orderActions);

const arrivalActions = document.querySelector(".arrival .actions");
new IntersectionObserver(([entry]) => {
  const show = !entry.isIntersecting && entry.boundingClientRect.top < 0;
  headGet.classList.toggle("is-shown", show);
  headGet.tabIndex = show ? 0 : -1;
  headGet.toggleAttribute("aria-hidden", !show);
}).observe(arrivalActions);

const menuButton = document.querySelector("[data-menu]");
const siteNav = document.getElementById("site-nav");
function setMenu(open) {
  menuButton.setAttribute("aria-expanded", String(open));
  siteNav.toggleAttribute("data-open", open);
}
menuButton.addEventListener("click", () => setMenu(menuButton.getAttribute("aria-expanded") !== "true"));
siteNav.addEventListener("click", (event) => {
  if (event.target instanceof Element && event.target.closest("a")) setMenu(false);
});
document.addEventListener("keydown", (event) => {
  if (event.key !== "Escape" || menuButton.getAttribute("aria-expanded") !== "true") return;
  setMenu(false);
  menuButton.focus();
});
document.addEventListener("pointerdown", (event) => {
  if (menuButton.getAttribute("aria-expanded") !== "true") return;
  if (event.target instanceof Element && event.target.closest("[data-menu], #site-nav")) return;
  setMenu(false);
});
