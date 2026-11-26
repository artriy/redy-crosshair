const DEG = Math.PI / 180;
const TICK = 0.05;
const EYE = 1.62;
const REACH = 3;
const BLOCK_REACH = 4.5;
const FOV = 70 * DEG;
const NEAR = 0.05;
const FAR = 96;
const LOOK_TAU = 0.07;
const GLIDE_TAU = 0.11;
const PITCH_MIN = -55 * DEG;
const PITCH_MAX = 40 * DEG;
const YAW_LIMIT = 125 * DEG;
const EDGE = 0.8;
const EDGE_SPEED = 75 * DEG;
const TRACK_NEAR = 0;
const TRACK_FAR = -8;
const ATLAS = 512;
const HORIZON = [0xf2 / 255, 0xda / 255, 0xbc / 255];
const ZENITH = [0x84 / 255, 0xa1 / 255, 0xd4 / 255];
const PLAZA = { minX: -5, maxX: 5, minZ: -12, maxZ: 2 };
const NO_TINT = [0, 0, 0, 0];
const WORLD_LABEL = 'Practice world. Mouse or drag to look, click or tap what turns red to open it, W, S or scroll to walk, Space to jump, double-tap W to sprint. Number keys 1 to 9 open sections.';

const CLOUDS = [
  [-22, -58, 14, 10],
  [4, -66, 12, 8],
  [26, -52, 16, 12],
  [-40, -74, 10, 6],
  [12, -30, 8, 7],
];

const HUSK_PARTS = [
  { kind: 'head', pivot: [0, 24, 0], box: [-4, 0, -4, 4, 8, 4], uv: [0, 0] },
  { kind: 'body', pivot: [0, 12, 0], box: [-4, 0, -2, 4, 12, 2], uv: [16, 16] },
  { kind: 'arm', pivot: [-6, 22, 0], box: [-2, -10, -2, 2, 2, 2], uv: [40, 16] },
  { kind: 'arm', pivot: [6, 22, 0], box: [-2, -10, -2, 2, 2, 2], uv: [40, 16] },
  { kind: 'leg', pivot: [-2, 12, 0], box: [-2, -12, -2, 2, 0, 2], uv: [0, 16] },
  { kind: 'leg', pivot: [2, 12, 0], box: [-2, -12, -2, 2, 0, 2], uv: [0, 16] },
];

const NAMES = {
  download: 'Download 1.0.3',
  modrinth: 'Modrinth',
  versions: 'Versions',
  install: 'Install',
  rules: 'Rules',
  pack: 'Pack colors',
  modpacks: 'Modpacks',
  changelog: 'Changelog',
  husk: 'Husk',
};

const SLOT_KEYS = { download: '1', modrinth: '2', versions: '3', install: '4', rules: '5', pack: '6', modpacks: '7', changelog: '8' };

const STANDS = [
  { id: 'download', x: 0.9, z: -2.3, tunic: 0xd9dde2, held: 'jar' },
  { id: 'modrinth', x: -1.1, z: -2.1, tunic: 0x3f8f4a },
  { id: 'versions', x: -1.1, z: -4.5, tunic: 0x3a7a86 },
  { id: 'install', x: 1.1, z: -4.4, tunic: 0xa06540 },
  { id: 'changelog', x: -1.1, z: -6.6, tunic: 0xb59a5a, held: 'book' },
  { id: 'modpacks', x: 1.1, z: -6.4, tunic: 0x6b6f78 },
  { id: 'rules', x: -1.1, z: -8.7, tunic: 0x6a4f7e },
];

const HUSK_SPOT = { x: 0, z: -10.4 };

const PACK_SHAPES = {
  plus: [[7, 0, 1, 15], [0, 7, 15, 1]],
  ring: [[6, 3, 3, 1], [4, 4, 2, 1], [9, 4, 2, 1], [3, 5, 1, 5], [11, 5, 1, 5], [4, 10, 2, 1], [9, 10, 2, 1], [6, 11, 3, 1], [7, 7, 1, 1]],
  chevron: [[3, 5, 1, 1], [4, 6, 1, 1], [5, 7, 1, 1], [6, 8, 1, 1], [7, 9, 1, 1], [8, 8, 1, 1], [9, 7, 1, 1], [10, 6, 1, 1], [11, 5, 1, 1]],
  brackets: [[7, 0, 1, 15], [0, 7, 15, 1], [4, 4, 2, 1], [4, 5, 1, 1], [9, 4, 2, 1], [10, 5, 1, 1], [4, 9, 1, 1], [4, 10, 2, 1], [10, 9, 1, 1], [9, 10, 2, 1]],
};

const FRAMES = [
  { shape: 'plus', y: 1.5, z: -8.5 },
  { shape: 'ring', y: 1.5, z: -9.5 },
  { shape: 'chevron', y: 0.5, z: -8.5 },
  { shape: 'brackets', y: 0.5, z: -9.5 },
];

const VERSIONS = ['1.21', '1.21.1', '1.21.2', '1.21.3', '1.21.4', '1.21.5', '1.21.6', '1.21.7', '1.21.8', '1.21.9', '1.21.10', '1.21.11', '26.1', '26.1.1', '26.1.2', '26.2', '26.3'];

const SIGN_FACES = [
  ['17 versions', 'one jar'],
  ['Install', '3 steps'],
];

const TILE = {
  birch: [0, 0],
  oak: [16, 0],
  stone: [32, 0],
  stick: [48, 0],
  brick: [64, 0],
  frame: [80, 0],
  backing: [96, 0],
  book: [112, 0],
  jar: [0, 16],
};
const TUNIC_TILE = (i) => [128 + i * 16, 0];
const VERSION_FACE = (k) => [(k % 8) * 64, 64 + Math.floor(k / 8) * 64, 64, 64];
const SIGN_FACE = (k) => [k * 144, 256, 144, 72];
const FRAME_FACE = (k) => [k * 48, 336, 48, 48];

const SIGN_LOW = 1 + 4.5 / 16;
const SIGN_HIGH = 1 + 12.5 / 16;
const SIGN_DEPTH = 2 / 16;

const BLOCKS = [
  { kind: 'block', min: [-3, 0, -10], max: [-2, 2, -1] },
  { kind: 'sign', min: [-2, SIGN_LOW, -5], max: [-2 + SIGN_DEPTH, SIGN_HIGH, -4] },
  { kind: 'block', min: [2, 0, -4], max: [3, 2, -3] },
  { kind: 'sign', min: [2 - SIGN_DEPTH, SIGN_LOW, -4], max: [2, SIGN_HIGH, -3] },
  { kind: 'block', min: [2, 0, -10], max: [3, 2, -8] },
];

const WORLD_VS = `#version 300 es
layout(location=0) in vec3 aPos;
layout(location=1) in vec2 aUv;
layout(location=2) in vec3 aNormal;
uniform mat4 uVP;
uniform mat4 uModel;
out vec3 vWorld;
out vec2 vUv;
out vec3 vNormal;
void main() {
  vec4 w = uModel * vec4(aPos, 1.0);
  vWorld = w.xyz;
  vUv = aUv;
  vNormal = mat3(uModel) * aNormal;
  gl_Position = uVP * w;
}`;

const WORLD_FS = `#version 300 es
precision highp float;
in vec3 vWorld;
in vec2 vUv;
in vec3 vNormal;
uniform sampler2D uTex;
uniform vec4 uTint;
uniform float uAlpha;
uniform float uShadeAmount;
uniform float uGround;
uniform vec3 uEye;
uniform vec3 uFogColor;
uniform vec2 uFog;
out vec4 outColor;
float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
void main() {
  vec4 t = texture(uTex, uGround > 0.5 ? vWorld.xz : vUv);
  if (t.a < 0.5) discard;
  vec3 c = t.rgb;
  if (uGround > 0.5) {
    vec2 b = floor(vWorld.xz);
    c *= 0.95 + 0.1 * hash(b);
    c.rb *= 0.96 + 0.08 * hash(b + 17.31);
  }
  vec3 n = normalize(vNormal);
  float s = n.x * n.x * 0.6 + n.z * n.z * 0.8 + n.y * n.y * (n.y > 0.0 ? 1.0 : 0.5);
  c *= mix(1.0, s, uShadeAmount);
  c = mix(c, uTint.rgb, uTint.a);
  float f = clamp((length(vWorld.xz - uEye.xz) - uFog.x) / (uFog.y - uFog.x), 0.0, 1.0);
  outColor = vec4(mix(c, uFogColor, f), uAlpha);
}`;

const SKY_VS = `#version 300 es
out vec2 vNdc;
void main() {
  vNdc = vec2(float((gl_VertexID & 1) << 2) - 1.0, float((gl_VertexID & 2) << 1) - 1.0);
  gl_Position = vec4(vNdc, 0.0, 1.0);
}`;

const SKY_FS = `#version 300 es
precision highp float;
in vec2 vNdc;
uniform vec3 uForward;
uniform vec3 uRight;
uniform vec3 uUp;
uniform vec2 uOffset;
uniform vec2 uScale;
uniform vec3 uHorizon;
uniform vec3 uZenith;
out vec4 outColor;
void main() {
  vec3 d = normalize(uForward + uRight * (vNdc.x - uOffset.x) * uScale.x + uUp * (vNdc.y - uOffset.y) * uScale.y);
  outColor = vec4(mix(uHorizon, uZenith, smoothstep(0.0, 0.5, d.y)), 1.0);
}`;

function mat() {
  return new Float32Array(16);
}

function identity() {
  const m = mat();
  m[0] = m[5] = m[10] = m[15] = 1;
  return m;
}

function mul(a, b) {
  const o = mat();
  for (let c = 0; c < 4; c++) {
    for (let r = 0; r < 4; r++) {
      o[c * 4 + r] = a[r] * b[c * 4] + a[4 + r] * b[c * 4 + 1] + a[8 + r] * b[c * 4 + 2] + a[12 + r] * b[c * 4 + 3];
    }
  }
  return o;
}

function translation(x, y, z) {
  return new Float32Array([1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, x, y, z, 1]);
}

function scaling(x, y, z) {
  return new Float32Array([x, 0, 0, 0, 0, y, 0, 0, 0, 0, z, 0, 0, 0, 0, 1]);
}

function rotX(a) {
  const c = Math.cos(a);
  const s = Math.sin(a);
  return new Float32Array([1, 0, 0, 0, 0, c, s, 0, 0, -s, c, 0, 0, 0, 0, 1]);
}

function rotY(a) {
  const c = Math.cos(a);
  const s = Math.sin(a);
  return new Float32Array([c, 0, -s, 0, 0, 1, 0, 0, s, 0, c, 0, 0, 0, 0, 1]);
}

function rotZ(a) {
  const c = Math.cos(a);
  const s = Math.sin(a);
  return new Float32Array([c, s, 0, 0, -s, c, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1]);
}

function compose(...ms) {
  return ms.reduce(mul);
}

function cameraBasis(yaw, pitch) {
  const cp = Math.cos(pitch);
  const forward = [Math.sin(yaw) * cp, Math.sin(pitch), -Math.cos(yaw) * cp];
  const right = [Math.cos(yaw), 0, Math.sin(yaw)];
  const up = [
    right[1] * forward[2] - right[2] * forward[1],
    right[2] * forward[0] - right[0] * forward[2],
    right[0] * forward[1] - right[1] * forward[0],
  ];
  return { forward, right, up };
}

function viewMatrix(eye, { forward: f, right: r, up: u }) {
  const m = mat();
  m[0] = r[0]; m[4] = r[1]; m[8] = r[2];
  m[1] = u[0]; m[5] = u[1]; m[9] = u[2];
  m[2] = -f[0]; m[6] = -f[1]; m[10] = -f[2];
  m[12] = -(r[0] * eye[0] + r[1] * eye[1] + r[2] * eye[2]);
  m[13] = -(u[0] * eye[0] + u[1] * eye[1] + u[2] * eye[2]);
  m[14] = f[0] * eye[0] + f[1] * eye[1] + f[2] * eye[2];
  m[15] = 1;
  return m;
}

function projection(aspect, offsetX, offsetY) {
  const f = 1 / Math.tan(FOV / 2);
  const m = mat();
  m[0] = f / aspect;
  m[5] = f;
  m[8] = -offsetX;
  m[9] = -offsetY;
  m[10] = (FAR + NEAR) / (NEAR - FAR);
  m[11] = -1;
  m[14] = (2 * FAR * NEAR) / (NEAR - FAR);
  return m;
}

function rayBox(origin, dir, min, max) {
  let near = -Infinity;
  let far = Infinity;
  for (let i = 0; i < 3; i++) {
    if (Math.abs(dir[i]) < 1e-9) {
      if (origin[i] < min[i] || origin[i] > max[i]) return -1;
      continue;
    }
    let t1 = (min[i] - origin[i]) / dir[i];
    let t2 = (max[i] - origin[i]) / dir[i];
    if (t1 > t2) [t1, t2] = [t2, t1];
    near = Math.max(near, t1);
    far = Math.min(far, t2);
  }
  return near <= far && near >= 0 ? near : -1;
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

function hex(h) {
  return [(h >> 16) & 255, (h >> 8) & 255, h & 255];
}

function shadeColor(c, k) {
  return [c[0] * k, c[1] * k, c[2] * k];
}

const HUSK_SKIN = hex(0xb59a6a);
const HUSK_SHIRT = hex(0x7d6748);
const HUSK_PANTS = hex(0x5a4733);
const HUSK_SHOES = hex(0x3f3226);
const DARK = hex(0x2a1d12);
const HUSK_SCALE = 1.0625;
const HUSK_HALF = 0.3 * HUSK_SCALE;
const HUSK_HEIGHT = 1.95 * HUSK_SCALE;

function mottle(c, x, y) {
  const n = (x * 7 + y * 13 + x * y) % 6;
  return n === 0 ? shadeColor(c, 0.84) : n === 3 ? shadeColor(c, 1.08) : c;
}

function paintHusk(kind, face, x, y, w, h) {
  if (kind === 'head') {
    if (face === 'front' && y === 4 && (x === 1 || x === 2 || x === 5 || x === 6)) return DARK;
    if (face === 'front' && y === 6 && x >= 2 && x <= 5) return shadeColor(HUSK_SKIN, 0.58);
    if (face === 'front' && y === 5 && (x === 3 || x === 4)) return shadeColor(HUSK_SKIN, 0.74);
    return mottle(face === 'top' ? shadeColor(HUSK_SKIN, 0.9) : HUSK_SKIN, x, y);
  }
  if (kind === 'body') {
    if (face === 'front' && y <= 1 && (x === 3 || x === 4)) return HUSK_SKIN;
    return mottle(HUSK_SHIRT, x, y);
  }
  if (kind === 'arm') {
    if (face === 'top') return HUSK_SHIRT;
    if (face === 'bottom') return HUSK_SKIN;
    return mottle(y < 4 ? HUSK_SHIRT : HUSK_SKIN, x, y);
  }
  if (face === 'bottom' || (face !== 'top' && y >= h - 2)) return HUSK_SHOES;
  return mottle(HUSK_PANTS, x, y);
}

function faceRegions(uv, size) {
  const [u, v] = uv;
  const [w, h, d] = size;
  return {
    top: [u + d, v, w, d],
    bottom: [u + d + w, v, w, d],
    left: [u, v + d, d, h],
    front: [u + d, v + d, w, h],
    right: [u + d + w, v + d, d, h],
    back: [u + 2 * d + w, v + d, w, h],
  };
}

function partSize(part) {
  const b = part.box;
  return [b[3] - b[0], b[4] - b[1], b[5] - b[2]];
}

function noiseFactor(random) {
  const r = random();
  let k = 1 + (random() * 2 - 1) * 0.08;
  if (r < 0.07) k *= 0.86;
  else if (r > 0.95) k *= 1.1;
  return k;
}

function mobTexture(parts, paint, seed) {
  const size = 64;
  const pixels = new Uint8Array(size * size * 4);
  const random = seededRandom(seed);
  const painted = new Set();
  for (const part of parts) {
    const key = part.uv.join();
    if (painted.has(key)) continue;
    painted.add(key);
    const regions = faceRegions(part.uv, partSize(part));
    for (const face in regions) {
      const [rx, ry, rw, rh] = regions[face];
      for (let y = 0; y < rh; y++) {
        for (let x = 0; x < rw; x++) {
          const base = paint(part.kind, face, x, y, rw, rh);
          const k = noiseFactor(random);
          const i = ((ry + y) * size + rx + x) * 4;
          pixels[i] = Math.min(255, base[0] * k);
          pixels[i + 1] = Math.min(255, base[1] * k);
          pixels[i + 2] = Math.min(255, base[2] * k);
          pixels[i + 3] = 255;
        }
      }
    }
  }
  return { size, pixels };
}

function grassTexture() {
  const size = 16;
  const pixels = new Uint8Array(size * size * 4);
  const random = seededRandom(7);
  const base = hex(0x5d9b3a);
  for (let i = 0; i < size * size; i++) {
    const r = random();
    let k = 1 + (random() * 2 - 1) * 0.08;
    if (r < 0.08) k *= 0.82;
    else if (r > 0.95) k *= 1.12;
    const warm = random() < 0.12 ? 1.06 : 1;
    pixels[i * 4] = Math.min(255, base[0] * k * warm);
    pixels[i * 4 + 1] = Math.min(255, base[1] * k);
    pixels[i * 4 + 2] = Math.min(255, base[2] * k);
    pixels[i * 4 + 3] = 255;
  }
  return { size, pixels };
}

function plazaTexture() {
  const size = 16;
  const pixels = new Uint8Array(size * size * 4);
  const random = seededRandom(29);
  for (let y = 0; y < size; y++) {
    for (let x = 0; x < size; x++) {
      const mortar = y % 8 === 7 || ((y < 8 ? x : x + 8) % 16) === 15;
      const c = shadeColor(hex(mortar ? 0x77706a : 0xaba398), noiseFactor(random));
      const i = (y * size + x) * 4;
      pixels[i] = Math.min(255, c[0]);
      pixels[i + 1] = Math.min(255, c[1]);
      pixels[i + 2] = Math.min(255, c[2]);
      pixels[i + 3] = 255;
    }
  }
  return { size, pixels };
}

function glass(x, y, random) {
  const label = y >= 6 && y <= 10 && x >= 2 && x <= 13;
  const rim = x === 0 || x === 15 || y === 0 || y === 15;
  return shadeColor(hex(label ? 0xf4f1e6 : rim ? 0x7fa9b4 : 0xc6e4ea), noiseFactor(random));
}

function planks(base) {
  const c = hex(base);
  return (x, y, random) => {
    let k = noiseFactor(random);
    if (y % 4 === 3) k *= 0.8;
    else if ((x + (Math.floor(y / 4) % 2) * 8) % 16 === 0) k *= 0.86;
    return shadeColor(c, k);
  };
}

function speckled(base, spread) {
  const c = hex(base);
  return (x, y, random) => shadeColor(c, 1 + (random() * 2 - 1) * spread);
}

function bricks(x, y, random) {
  const mortar = y % 8 === 7 || ((y < 8 ? x : x + 8) % 16) === 15;
  return shadeColor(hex(mortar ? 0x5d5d5d : 0x8a8a8a), noiseFactor(random));
}

function framed(base, rim) {
  const c = hex(base);
  const r = hex(rim);
  return (x, y, random) => shadeColor(x === 0 || y === 0 || x === 15 || y === 15 ? r : c, noiseFactor(random));
}

function buildAtlas(withText) {
  const canvas = document.createElement('canvas');
  canvas.width = canvas.height = ATLAS;
  const g = canvas.getContext('2d');
  const image = g.createImageData(ATLAS, ATLAS);
  const tile = ([tx, ty], paint, seed) => {
    const random = seededRandom(seed);
    for (let y = 0; y < 16; y++) {
      for (let x = 0; x < 16; x++) {
        const c = paint(x, y, random);
        const i = ((ty + y) * ATLAS + tx + x) * 4;
        image.data[i] = c[0];
        image.data[i + 1] = c[1];
        image.data[i + 2] = c[2];
        image.data[i + 3] = 255;
      }
    }
  };
  tile(TILE.birch, planks(0xd2bd82), 3);
  tile(TILE.oak, planks(0xa2824e), 5);
  tile(TILE.stone, speckled(0x9c9c9c, 0.06), 9);
  tile(TILE.stick, speckled(0x8f6a3a, 0.07), 13);
  tile(TILE.brick, bricks, 17);
  tile(TILE.frame, speckled(0x8b6a3e, 0.08), 19);
  tile(TILE.backing, speckled(0x7a4f2a, 0.06), 21);
  tile(TILE.book, framed(0x7a3a1c, 0xd9cfb4), 25);
  tile(TILE.jar, glass, 27);
  STANDS.forEach((stand, i) => tile(TUNIC_TILE(i), framed(stand.tunic, (stand.tunic >> 1) & 0x7f7f7f), 31 + i));
  g.putImageData(image, 0, 0);
  g.imageSmoothingEnabled = false;
  g.textBaseline = 'alphabetic';
  g.textAlign = 'center';
  g.fillStyle = '#1c1712';

  VERSIONS.forEach((version, k) => {
    const [fx, fy] = VERSION_FACE(k);
    g.drawImage(canvas, TILE.birch[0], TILE.birch[1], 16, 16, fx, fy, 64, 64);
    if (withText) {
      g.font = '9px Monocraft';
      g.fillText(version, fx + 32, fy + 36);
    }
  });

  SIGN_FACES.forEach((lines, k) => {
    const [fx, fy] = SIGN_FACE(k);
    g.drawImage(canvas, TILE.oak[0], TILE.oak[1], 16, 8, fx, fy, 144, 72);
    if (withText) {
      g.font = '18px Monocraft';
      g.fillText(lines[0], fx + 72, fy + 32);
      g.fillText(lines[1], fx + 72, fy + 56);
    }
  });

  FRAMES.forEach((frame, k) => {
    const [fx, fy] = FRAME_FACE(k);
    g.drawImage(canvas, TILE.frame[0], TILE.frame[1], 16, 16, fx, fy, 48, 48);
    g.drawImage(canvas, TILE.backing[0], TILE.backing[1], 16, 16, fx + 4, fy + 4, 40, 40);
    g.fillStyle = '#ff0000';
    for (const [x, y, w, h] of PACK_SHAPES[frame.shape]) g.fillRect(fx + 9 + x * 2, fy + 9 + y * 2, w * 2, h * 2);
  });

  return canvas;
}

const FACE_CORNERS = {
  front: [[0, 1, 1], [1, 1, 1], [1, 0, 1], [0, 0, 1]],
  back: [[1, 1, 0], [0, 1, 0], [0, 0, 0], [1, 0, 0]],
  right: [[1, 1, 1], [1, 1, 0], [1, 0, 0], [1, 0, 1]],
  left: [[0, 1, 0], [0, 1, 1], [0, 0, 1], [0, 0, 0]],
  top: [[0, 1, 0], [1, 1, 0], [1, 1, 1], [0, 1, 1]],
  bottom: [[0, 0, 1], [1, 0, 1], [1, 0, 0], [0, 0, 0]],
};

const FACE_NORMALS = {
  front: [0, 0, 1],
  back: [0, 0, -1],
  right: [1, 0, 0],
  left: [-1, 0, 0],
  top: [0, 1, 0],
  bottom: [0, -1, 0],
};

function pushFace(out, box, face, rect, texSize) {
  const pad = 0.02;
  const corners = FACE_CORNERS[face];
  const n = FACE_NORMALS[face];
  const [rx, ry, rw, rh] = rect;
  const u0 = (rx + pad) / texSize;
  const u1 = (rx + rw - pad) / texSize;
  const v0 = (ry + pad) / texSize;
  const v1 = (ry + rh - pad) / texSize;
  const uvs = [[u0, v0], [u1, v0], [u1, v1], [u0, v1]];
  for (const i of [0, 2, 1, 0, 3, 2]) {
    const c = corners[i];
    out.push(c[0] ? box[3] : box[0], c[1] ? box[4] : box[1], c[2] ? box[5] : box[2], uvs[i][0], uvs[i][1], n[0], n[1], n[2]);
  }
}

function boxVertices(out, box, regions, texSize) {
  for (const face in FACE_CORNERS) pushFace(out, box, face, regions ? regions[face] : [0, 0, texSize, texSize], texSize);
}

function faceSpan(face, box, unit) {
  const sx = (box[3] - box[0]) * unit;
  const sy = (box[4] - box[1]) * unit;
  const sz = (box[5] - box[2]) * unit;
  if (face === 'front' || face === 'back') return [sx, sy];
  if (face === 'left' || face === 'right') return [sz, sy];
  return [sx, sz];
}

function addBox(out, box, faces, unit) {
  for (const face in FACE_CORNERS) {
    const spec = face in faces ? faces[face] : faces.all;
    if (!spec) continue;
    if (spec.length === 4) {
      pushFace(out, box, face, spec, ATLAS);
      continue;
    }
    const [w, h] = faceSpan(face, box, unit);
    const rw = Math.max(1, Math.min(16, Math.round(w)));
    const rh = Math.max(1, Math.min(16, Math.round(h)));
    pushFace(out, box, face, [spec[0], spec[1], rw, rh], ATLAS);
  }
}

function standVertices(index, held) {
  const out = [];
  const stick = { all: TILE.stick };
  addBox(out, [-6, 0, -6, 6, 1, 6], { all: TILE.stone }, 1);
  addBox(out, [-3, 1, -1, -1, 12, 1], stick, 1);
  addBox(out, [1, 1, -1, 3, 12, 1], stick, 1);
  addBox(out, [-6, 21, -1.5, 6, 23.5, 1.5], stick, 1);
  addBox(out, [-4.5, 12, -2.5, 4.5, 24, 2.5], { all: TUNIC_TILE(index) }, 1);
  addBox(out, [-1, 24, -1, 1, 25, 1], stick, 1);
  addBox(out, [-4, 25, -4, 4, 31.5, 4], { all: TUNIC_TILE(index), bottom: null }, 1);
  if (held) {
    const tile = TILE[held];
    addBox(out, [-6.5, 21, -1, -4.5, 23, 8], stick, 1);
    addBox(out, [4.5, 21, -1, 6.5, 23, 8], stick, 1);
    if (held === 'book') addBox(out, [-4.5, 16, 6.5, 4.5, 24, 8.5], { all: tile, front: [tile[0], tile[1], 16, 16] }, 1);
    else addBox(out, [-2.5, 17, 6, 2.5, 23, 9], { all: tile, front: [tile[0], tile[1], 16, 16], back: [tile[0], tile[1], 16, 16] }, 1);
  }
  return new Float32Array(out);
}

function frameVertices(index) {
  const out = [];
  addBox(out, [-6, -6, 0, 6, 6, 1], { all: TILE.frame, front: FRAME_FACE(index), back: null }, 1);
  return new Float32Array(out);
}

function propVertices() {
  const out = [];
  const birch = TILE.birch;
  const top = [];
  const bottom = [];
  for (let col = 0; col < 9; col++) if (col !== 3) top.push(col);
  let k = 0;
  const faceFor = new Map();
  for (const col of top) faceFor.set(`1:${col}`, k++);
  for (let col = 0; col < 9; col++) faceFor.set(`0:${col}`, k++);
  for (let row = 0; row < 2; row++) {
    for (let col = 0; col < 9; col++) {
      const box = [-3, row, -2 - col, -2, row + 1, -1 - col];
      const version = faceFor.get(`${row}:${col}`);
      addBox(out, box, {
        right: version === undefined ? birch : VERSION_FACE(version),
        top: row === 1 ? birch : null,
        front: col === 0 ? birch : null,
        back: col === 8 ? birch : null,
      }, 16);
    }
  }
  addBox(out, [-2, SIGN_LOW, -5, -2 + SIGN_DEPTH, SIGN_HIGH, -4], { all: TILE.oak, right: SIGN_FACE(0), left: null }, 16);

  const brick = TILE.brick;
  for (let row = 0; row < 2; row++) {
    addBox(out, [2, row, -4, 3, row + 1, -3], { left: brick, front: brick, back: brick, top: row === 1 ? brick : null }, 16);
    for (let col = 0; col < 2; col++) {
      addBox(out, [2, row, -9 - col, 3, row + 1, -8 - col], {
        left: brick,
        top: row === 1 ? brick : null,
        front: col === 0 ? brick : null,
        back: col === 1 ? brick : null,
      }, 16);
    }
  }
  addBox(out, [2 - SIGN_DEPTH, SIGN_LOW, -4, 2, SIGN_HIGH, -3], { all: TILE.oak, left: SIGN_FACE(1), right: null }, 16);
  return new Float32Array(out);
}

function compileProgram(gl, vsSource, fsSource) {
  const program = gl.createProgram();
  for (const [type, source] of [[gl.VERTEX_SHADER, vsSource], [gl.FRAGMENT_SHADER, fsSource]]) {
    const shader = gl.createShader(type);
    gl.shaderSource(shader, source);
    gl.compileShader(shader);
    if (!gl.getShaderParameter(shader, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(shader));
    gl.attachShader(program, shader);
  }
  gl.linkProgram(program);
  if (!gl.getProgramParameter(program, gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(program));
  const uniforms = {};
  const count = gl.getProgramParameter(program, gl.ACTIVE_UNIFORMS);
  for (let i = 0; i < count; i++) {
    const name = gl.getActiveUniform(program, i).name;
    uniforms[name] = gl.getUniformLocation(program, name);
  }
  return { program, uniforms };
}

function createMesh(gl, vertices, dynamic) {
  const vao = gl.createVertexArray();
  const buffer = gl.createBuffer();
  gl.bindVertexArray(vao);
  gl.bindBuffer(gl.ARRAY_BUFFER, buffer);
  gl.bufferData(gl.ARRAY_BUFFER, vertices, dynamic ? gl.DYNAMIC_DRAW : gl.STATIC_DRAW);
  gl.enableVertexAttribArray(0);
  gl.vertexAttribPointer(0, 3, gl.FLOAT, false, 32, 0);
  gl.enableVertexAttribArray(1);
  gl.vertexAttribPointer(1, 2, gl.FLOAT, false, 32, 12);
  gl.enableVertexAttribArray(2);
  gl.vertexAttribPointer(2, 3, gl.FLOAT, false, 32, 20);
  gl.bindVertexArray(null);
  return { vao, buffer, count: vertices.length / 8 };
}

function setFilters(gl, repeat) {
  const wrap = repeat ? gl.REPEAT : gl.CLAMP_TO_EDGE;
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, wrap);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, wrap);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.NEAREST);
  if (repeat) {
    gl.generateMipmap(gl.TEXTURE_2D);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.NEAREST_MIPMAP_NEAREST);
  } else {
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.NEAREST);
  }
}

function createTexture(gl, { size, pixels }, repeat) {
  const texture = gl.createTexture();
  gl.bindTexture(gl.TEXTURE_2D, texture);
  gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, size, size, 0, gl.RGBA, gl.UNSIGNED_BYTE, pixels);
  setFilters(gl, repeat);
  return texture;
}

function createRenderer(gl, atlasCanvas) {
  const world = compileProgram(gl, WORLD_VS, WORLD_FS);
  const sky = compileProgram(gl, SKY_VS, SKY_FS);
  const skyVao = gl.createVertexArray();

  const huskVertices = [];
  for (const part of HUSK_PARTS) boxVertices(huskVertices, part.box, faceRegions(part.uv, partSize(part)), 64);
  const husk = {
    mesh: createMesh(gl, new Float32Array(huskVertices)),
    texture: createTexture(gl, mobTexture(HUSK_PARTS, paintHusk, 11), false),
  };

  const props = createMesh(gl, propVertices());
  const standMeshes = STANDS.map((stand, i) => createMesh(gl, standVertices(i, stand.held)));
  const frameMeshes = FRAMES.map((frame, i) => createMesh(gl, frameVertices(i)));
  const cubeVertices = [];
  boxVertices(cubeVertices, [0, 0, 0, 1, 1, 1], null, 1);
  const cube = createMesh(gl, new Float32Array(cubeVertices));
  const ground = createMesh(gl, new Float32Array([
    -48, -0.001, -48, 0, 0, 0, 1, 0,
    -48, -0.001, 48, 0, 0, 0, 1, 0,
    48, -0.001, 48, 0, 0, 0, 1, 0,
    -48, -0.001, -48, 0, 0, 0, 1, 0,
    48, -0.001, 48, 0, 0, 0, 1, 0,
    48, -0.001, -48, 0, 0, 0, 1, 0,
  ]));
  const plaza = createMesh(gl, new Float32Array([
    PLAZA.minX, 0, PLAZA.minZ, 0, 0, 0, 1, 0,
    PLAZA.minX, 0, PLAZA.maxZ, 0, 0, 0, 1, 0,
    PLAZA.maxX, 0, PLAZA.maxZ, 0, 0, 0, 1, 0,
    PLAZA.minX, 0, PLAZA.minZ, 0, 0, 0, 1, 0,
    PLAZA.maxX, 0, PLAZA.maxZ, 0, 0, 0, 1, 0,
    PLAZA.maxX, 0, PLAZA.minZ, 0, 0, 0, 1, 0,
  ]));
  const plazaStone = createTexture(gl, plazaTexture(), true);
  const maxPuffs = 40;
  const particleData = new Float32Array(maxPuffs * 6 * 8);
  const particles = createMesh(gl, particleData, true);
  const grass = createTexture(gl, grassTexture(), true);
  const white = createTexture(gl, { size: 1, pixels: new Uint8Array([255, 255, 255, 255]) }, false);
  const atlas = gl.createTexture();

  function uploadAtlas(source) {
    gl.bindTexture(gl.TEXTURE_2D, atlas);
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, source);
    setFilters(gl, false);
  }
  uploadAtlas(atlasCanvas);

  gl.enable(gl.CULL_FACE);
  gl.enable(gl.DEPTH_TEST);
  gl.depthFunc(gl.LEQUAL);
  gl.blendFunc(gl.SRC_ALPHA, gl.ONE_MINUS_SRC_ALPHA);

  const u = world.uniforms;

  function setMaterial(texture, tint, alpha, shadeAmount, groundFlag, fog) {
    gl.bindTexture(gl.TEXTURE_2D, texture);
    gl.uniform4fv(u.uTint, tint);
    gl.uniform1f(u.uAlpha, alpha);
    gl.uniform1f(u.uShadeAmount, shadeAmount);
    gl.uniform1f(u.uGround, groundFlag);
    gl.uniform2f(u.uFog, fog[0], fog[1]);
  }

  function drawMesh(mesh, matrix) {
    gl.uniformMatrix4fv(u.uModel, false, matrix);
    gl.bindVertexArray(mesh.vao);
    gl.drawArrays(gl.TRIANGLES, 0, mesh.count);
  }

  function draw(frame) {
    const { width, height, camera, stands, frames, mob, clouds, puffs } = frame;
    gl.viewport(0, 0, width, height);
    gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);

    const { basis, eye, offset, aspect, viewProjection } = camera;
    const tanHalf = Math.tan(FOV / 2);
    gl.disable(gl.DEPTH_TEST);
    gl.useProgram(sky.program);
    gl.uniform3fv(sky.uniforms.uForward, basis.forward);
    gl.uniform3fv(sky.uniforms.uRight, basis.right);
    gl.uniform3fv(sky.uniforms.uUp, basis.up);
    gl.uniform2f(sky.uniforms.uOffset, offset[0], offset[1]);
    gl.uniform2f(sky.uniforms.uScale, tanHalf * aspect, tanHalf);
    gl.uniform3fv(sky.uniforms.uHorizon, HORIZON);
    gl.uniform3fv(sky.uniforms.uZenith, ZENITH);
    gl.bindVertexArray(skyVao);
    gl.drawArrays(gl.TRIANGLES, 0, 3);
    gl.enable(gl.DEPTH_TEST);

    gl.useProgram(world.program);
    gl.uniformMatrix4fv(u.uVP, false, viewProjection);
    gl.uniform3fv(u.uEye, eye);
    gl.uniform3fv(u.uFogColor, HORIZON);
    gl.uniform1i(u.uTex, 0);
    gl.activeTexture(gl.TEXTURE0);

    const fog = [14, 52];
    setMaterial(grass, NO_TINT, 1, 1, 1, fog);
    drawMesh(ground, identity());
    setMaterial(plazaStone, NO_TINT, 1, 1, 1, fog);
    drawMesh(plaza, identity());

    setMaterial(atlas, NO_TINT, 1, 1, 0, fog);
    drawMesh(props, identity());
    stands.forEach((stand, i) => drawMesh(standMeshes[i], stand.matrix));
    frames.forEach((item, i) => {
      gl.uniform4fv(u.uTint, item.tint);
      drawMesh(frameMeshes[i], item.matrix);
    });

    if (mob) {
      setMaterial(husk.texture, mob.tint, 1, 1, 0, fog);
      gl.bindVertexArray(husk.mesh.vao);
      mob.partMatrices.forEach((matrix, i) => {
        gl.uniformMatrix4fv(u.uModel, false, matrix);
        gl.drawArrays(gl.TRIANGLES, i * 36, 36);
      });
    }

    if (puffs.length) {
      let n = 0;
      const { right: r, up } = basis;
      for (const p of puffs.slice(0, maxPuffs)) {
        const s = p.size;
        const normal = p.light ? [0, 1, 0] : [0, 0, 1];
        for (const [a, b] of [[-s, s], [s, -s], [s, s], [-s, s], [-s, -s], [s, -s]]) {
          particleData.set([
            p.x + r[0] * a + up[0] * b,
            p.y + r[1] * a + up[1] * b,
            p.z + r[2] * a + up[2] * b,
            0.5, 0.5, normal[0], normal[1], normal[2],
          ], n * 8);
          n++;
        }
      }
      setMaterial(white, NO_TINT, 1, 1, 0, fog);
      gl.uniformMatrix4fv(u.uModel, false, identity());
      gl.bindVertexArray(particles.vao);
      gl.bindBuffer(gl.ARRAY_BUFFER, particles.buffer);
      gl.bufferSubData(gl.ARRAY_BUFFER, 0, particleData, 0, n * 8);
      gl.disable(gl.CULL_FACE);
      gl.drawArrays(gl.TRIANGLES, 0, n);
      gl.enable(gl.CULL_FACE);
    }

    gl.enable(gl.BLEND);
    gl.depthMask(false);
    for (const cloud of clouds) {
      setMaterial(white, NO_TINT, cloud.alpha, 0.35, 0, [30, 120]);
      drawMesh(cube, cloud.matrix);
    }
    gl.depthMask(true);
    gl.disable(gl.BLEND);
    gl.bindVertexArray(null);
  }

  return { draw, uploadAtlas };
}

function createHusk() {
  const { x, z } = HUSK_SPOT;
  return { id: 'husk', kind: 'husk', living: true, x, z, health: 20, alive: true, hurt: 0, death: 0 };
}

function poseHusk(mob, alpha, t, playerZ) {
  const yaw = Math.atan2(-mob.x, playerZ - mob.z);
  const tilt = mob.alive ? 0 : Math.min(1, (mob.death + alpha) / 20) * 90 * DEG;
  const base = compose(translation(mob.x, 0, mob.z), rotY(yaw), rotZ(tilt), scaling(HUSK_SCALE / 16, HUSK_SCALE / 16, HUSK_SCALE / 16));
  const sway = 3 * DEG * Math.sin(t * 2 * Math.PI * 0.35);
  const headYaw = 6 * DEG * Math.sin(t * 2 * Math.PI * 0.18);
  const rotations = [rotY(headYaw), identity(), rotX(-90 * DEG + sway), rotX(-90 * DEG - sway), identity(), identity()];
  return {
    tint: mob.hurt > 0 || !mob.alive ? [1, 0, 0, 0.45] : NO_TINT,
    partMatrices: HUSK_PARTS.map((part, i) => compose(base, translation(...part.pivot), rotations[i])),
  };
}

function initWorld(root) {
  const html = document.documentElement;
  const canvas = root.querySelector('.world-canvas');
  const reticle = root.querySelector('.reticle');
  const tagLayer = root.querySelector('.tags');
  const caption = document.querySelector('[data-caption]');
  const hint = document.querySelector('[data-hint]');
  const pad = document.querySelector('.pad');
  const hudCard = document.querySelector('.hud-card');
  const pageToggle = document.querySelector('[data-page-toggle]');
  const still = new URLSearchParams(location.search).has('still');
  const coarse = matchMedia('(pointer: coarse)');

  let output = { state: null, caption: null, charge: null, charging: null };
  function setOutputs(state, text, charge) {
    if (state !== output.state) reticle.dataset.state = output.state = state;
    if (text !== output.caption) caption.textContent = output.caption = text;
    const rounded = Math.round(charge * 1000) / 1000;
    if (rounded !== output.charge) reticle.style.setProperty('--charge', String(output.charge = rounded));
    const charging = charge < 1;
    if (charging !== output.charging) reticle.toggleAttribute('data-charging', output.charging = charging);
  }

  function setWorldSemantics(on) {
    if (on) {
      root.setAttribute('role', 'application');
      root.tabIndex = 0;
      root.setAttribute('aria-label', WORLD_LABEL);
    } else {
      root.removeAttribute('role');
      root.removeAttribute('tabindex');
      root.removeAttribute('aria-label');
    }
  }

  let stopped = false;
  let raf = 0;
  function goStatic() {
    stopped = true;
    cancelAnimationFrame(raf);
    raf = 0;
    root.classList.remove('is-live');
    html.classList.remove('is-world');
    setWorldSemantics(false);
    pageToggle.hidden = true;
    reticle.dataset.state = 'target';
    reticle.removeAttribute('data-charging');
    document.dispatchEvent(new CustomEvent('redy:static'));
  }

  let gl;
  let renderer;
  const fontReady = document.fonts.check('18px Monocraft');
  try {
    gl = canvas.getContext('webgl2', { antialias: false, alpha: false, powerPreference: 'low-power' });
    if (!gl) throw new Error('WebGL2 unavailable');
    renderer = createRenderer(gl, buildAtlas(fontReady));
  } catch {
    goStatic();
    return;
  }
  if (!fontReady) {
    document.fonts.load('18px Monocraft').then(() => {
      if (!stopped) renderer.uploadAtlas(buildAtlas(true));
    }, () => {});
  }

  const entities = [];
  const stands = STANDS.map((def) => {
    const stand = {
      id: def.id,
      kind: 'stand',
      living: true,
      alive: true,
      x: def.x,
      z: def.z,
      facing: Math.atan2(-def.x, 1.6),
      lastHit: -100,
      min: [def.x - 0.25, 0, def.z - 0.25],
      max: [def.x + 0.25, 1.975, def.z + 0.25],
      aim: [def.x, 1.15, def.z],
      tagAt: [def.x, 2.04, def.z],
    };
    entities.push(stand);
    return stand;
  });
  const frames = FRAMES.map((def) => {
    const frame = {
      id: 'pack',
      kind: 'frame',
      living: false,
      alive: true,
      flash: 0,
      matrix: compose(translation(2, def.y, def.z), rotY(-90 * DEG), scaling(1 / 16, 1 / 16, 1 / 16)),
      min: [2 - 1 / 16, def.y - 0.375, def.z - 0.375],
      max: [2, def.y + 0.375, def.z + 0.375],
      aim: [1.97, def.y, def.z],
    };
    entities.push(frame);
    return frame;
  });
  let husk = createHusk();
  let respawnIn = 0;
  const huskBox = () => ({ min: [husk.x - HUSK_HALF, 0, husk.z - HUSK_HALF], max: [husk.x + HUSK_HALF, HUSK_HEIGHT, husk.z + HUSK_HALF] });

  const tags = [
    ...stands.map((s) => ({ id: s.id, at: s.tagAt, near: [s] })),
    { id: 'pack', at: [2, 1.95, -9], near: frames },
  ].map((tag) => {
    const el = document.createElement('span');
    el.className = 'tag';
    el.textContent = NAMES[tag.id];
    tagLayer.append(el);
    return { ...tag, el, shown: false, faded: false, x: 0, y: 0 };
  });
  function setTagKeys() {
    for (const tag of tags) {
      if (!coarse.matches && SLOT_KEYS[tag.id]) tag.el.dataset.key = SLOT_KEYS[tag.id];
      else delete tag.el.dataset.key;
    }
  }
  setTagKeys();
  coarse.addEventListener('change', setTagKeys);

  setWorldSemantics(true);
  pageToggle.hidden = false;
  let pageMode = false;
  pageToggle.addEventListener('click', () => {
    pageMode = !pageMode;
    html.classList.toggle('is-world', !pageMode);
    setWorldSemantics(!pageMode);
    pageToggle.textContent = pageMode ? 'Back to the world' : 'Read as a page';
    move.w = move.s = move.padForward = move.padBack = false;
    move.wheel = 0;
    scrollTo(0, 0);
    if (!pageMode) history.replaceState(null, '', location.pathname + location.search);
    if (pageMode) {
      cancelAnimationFrame(raf);
      raf = 0;
      aimedId = null;
      document.dispatchEvent(new CustomEvent('redy:aim', { detail: { id: null } }));
    } else {
      lastTime = null;
      schedule();
    }
  });

  const player = { z: TRACK_NEAR, prevZ: TRACK_NEAR, v: 0, y: 0, prevY: 0, vy: 0, onGround: true, fallDistance: 0 };
  const move = { w: false, s: false, padForward: false, padBack: false, wheel: 0 };
  const look = { yaw: 0, pitch: 0, targetYaw: 0, targetPitch: 0 };
  const base = { yaw: 0, pitch: 0 };
  const pointer = { yaw: 0, pitch: 0, nx: 0, inside: false };
  let glide = null;
  let sprinting = false;
  let ctrlHeld = false;
  let touchSprint = false;
  let lastForwardTap = -100;
  let ticksSinceSwing = 100;
  let ticks = 0;
  let puffs = [];
  let jumpAim = null;
  let touchDrag = null;
  let lastTouch = -Infinity;
  let openTimer = 0;
  let aimedId = null;
  const view = { cssWidth: 0, cssHeight: 0, width: 0, height: 0, offset: [0, 0], hud: [] };
  let lastFrame = { hit: null, scale: 1, state: 'target', reason: 'on the ground' };
  let ambientTime = 0;
  let lastInput = performance.now();
  let accumulator = 0;
  let lastTime = null;
  let drawnOnce = false;
  let hintGone = false;
  let afterimage = null;
  let mouseTravel = 0;
  let mouseLast = null;

  const clamp = (v, lo, hi) => Math.max(lo, Math.min(hi, v));
  const noteInput = () => {
    lastInput = performance.now();
  };
  function firstInput() {
    noteInput();
    if (hintGone) return;
    hintGone = true;
    hint.setAttribute('data-gone', '');
  }

  function aimTarget(id) {
    if (id === 'pack') return frames[0].aim;
    const stand = stands.find((s) => s.id === id);
    return stand ? stand.aim : null;
  }

  function facing(id, z) {
    const aim = aimTarget(id);
    if (!aim) return null;
    let at = z;
    if (at === undefined) {
      const ahead = Math.sqrt(Math.max(0, 2.2 * 2.2 - aim[0] * aim[0]));
      at = clamp(aim[2] + ahead, TRACK_FAR, TRACK_NEAR);
    }
    const dx = aim[0];
    const dz = aim[2] - at;
    return { z: at, yaw: Math.atan2(dx, -dz), pitch: Math.atan2(aim[1] - EYE, Math.hypot(dx, dz)) };
  }

  function faceNow(target) {
    player.z = player.prevZ = target.z;
    player.v = 0;
    base.yaw = look.yaw = look.targetYaw = target.yaw;
    base.pitch = look.pitch = look.targetPitch = target.pitch;
    pointer.yaw = pointer.pitch = pointer.nx = 0;
    glide = null;
  }

  faceNow(facing('download', TRACK_NEAR));

  function spawnPuffs(x, y, z, count, spread, rise, size) {
    for (let i = 0; i < count; i++) {
      puffs.push({
        x: x + (Math.random() - 0.5) * spread,
        y: y + Math.random() * spread * 0.6,
        z: z + (Math.random() - 0.5) * spread,
        vx: (Math.random() - 0.5) * 1.4,
        vy: rise + Math.random() * 0.8,
        vz: (Math.random() - 0.5) * 1.4,
        born: ticks * TICK,
        light: Math.random() < 0.5,
        size,
      });
    }
  }

  function walkInput() {
    let f = 0;
    if (move.w || move.padForward || move.wheel > 0) f += 1;
    if (move.s || move.padBack || move.wheel < 0) f -= 1;
    return f;
  }

  function tick() {
    ticks++;
    ticksSinceSwing++;
    const input = glide ? 0 : walkInput();
    if (move.wheel > 0) move.wheel = Math.max(0, move.wheel - 1);
    else if (move.wheel < 0) move.wheel = Math.min(0, move.wheel + 1);
    if (input > 0 && (ctrlHeld || touchSprint)) sprinting = true;
    if (input <= 0) sprinting = false;

    player.prevZ = player.z;
    if (!glide) {
      const accel = player.onGround ? (sprinting ? 0.13 : 0.1) : sprinting ? 0.026 : 0.02;
      player.v += input * 0.98 * accel;
      player.z -= player.v;
      if (player.z > TRACK_NEAR || player.z < TRACK_FAR) {
        player.z = clamp(player.z, TRACK_FAR, TRACK_NEAR);
        player.v = 0;
      }
      player.v *= player.onGround ? 0.546 : 0.91;
      if (Math.abs(player.v) < 0.003) player.v = 0;
    }

    player.prevY = player.y;
    if (!player.onGround) {
      player.y += player.vy;
      player.vy = (player.vy - 0.08) * 0.98;
      const dy = player.y - player.prevY;
      if (dy < 0) player.fallDistance -= dy;
      if (player.y <= 0) {
        player.y = 0;
        player.vy = 0;
        player.onGround = true;
        player.fallDistance = 0;
        jumpAim = null;
      }
    }

    if (husk.hurt > 0) husk.hurt--;
    if (!husk.alive) {
      husk.death++;
      if (husk.death === 20) {
        spawnPuffs(husk.x, 0.3, husk.z, 12, 0.9, 0.6, 1 / 16);
        respawnIn = 30;
      }
    }
    if (respawnIn > 0 && --respawnIn === 0) husk = createHusk();
    for (const frame of frames) if (frame.flash > 0) frame.flash--;
    puffs = puffs.filter((p) => ticks * TICK - p.born < 0.6);
  }

  function attackScale() {
    return clamp((ticksSinceSwing + 0.5) / 12.5, 0, 1);
  }

  function pick(eye, dir) {
    let block = null;
    for (const b of BLOCKS) {
      const t = rayBox(eye, dir, b.min, b.max);
      if (t >= 0 && (!block || t < block.t)) block = { t, kind: b.kind };
    }
    if (dir[1] < -1e-6) {
      const t = -eye[1] / dir[1];
      const x = eye[0] + dir[0] * t;
      const z = eye[2] + dir[2] * t;
      const onPlaza = x >= PLAZA.minX && x <= PLAZA.maxX && z >= PLAZA.minZ && z <= PLAZA.maxZ;
      if (!block || t < block.t) block = { t, kind: onPlaza ? 'plaza' : 'ground' };
    }
    let entity = null;
    const candidates = husk.death < 20 ? [...entities, husk] : entities;
    for (const e of candidates) {
      const box = e === husk ? huskBox() : e;
      const t = rayBox(eye, dir, box.min, box.max);
      if (t >= 0 && (!entity || t < entity.t)) entity = { t, e };
    }
    const entityFirst = entity && (!block || entity.t < block.t);
    const limit = block ? Math.min(block.t, BLOCK_REACH) : BLOCK_REACH;
    const picked = !!entity && entity.t < limit && entity.t <= REACH;
    return {
      entity: entityFirst ? entity.e : null,
      t: entityFirst ? entity.t : block ? block.t : null,
      point: entityFirst ? [eye[0] + dir[0] * entity.t, eye[1] + dir[1] * entity.t, eye[2] + dir[2] * entity.t] : null,
      picked: picked && entityFirst,
      block: entityFirst ? null : block ? block.kind : null,
    };
  }

  function evaluate(hit, scale) {
    const touch = coarse.matches;
    if (!hit.entity) {
      if (!hit.block) return { state: 'normal', text: 'Sky: nothing to hit, so the crosshair stays white.' };
      if (hit.block === 'sign') return { state: 'normal', text: 'A sign. Signs and blocks never turn the crosshair red.' };
      if (hit.block === 'plaza') return { state: 'normal', text: 'Stone bricks are blocks. Blocks never turn the crosshair red.' };
      if (hit.block === 'ground') return { state: 'normal', text: 'Grass is a block. Blocks never turn the crosshair red.' };
      return { state: 'normal', text: 'A block. Only an entity you can hit turns the crosshair red.' };
    }
    const e = hit.entity;
    const name = NAMES[e.id];
    if (!hit.picked) {
      const key = SLOT_KEYS[e.id];
      const walk = touch ? 'Walk closer with Forward' : 'Walk closer with W or scroll';
      const slot = key ? (touch ? ', or tap its slot below.' : `, or press ${key}.`) : '.';
      return { state: 'normal', text: `${name}: too far to hit, so white. ${walk}${slot}` };
    }
    if (!e.alive) return { state: 'normal', text: `${name}: not alive, so white.` };
    const dummy = e.kind === 'husk';
    const open = dummy ? 'Hit it to test.' : touch ? 'Tap to open it.' : 'Click or press Enter to open it.';
    const crit = e.living && scale > 0.9 && player.fallDistance > 0 && !player.onGround && !sprinting;
    if (crit) return { state: 'crit', text: `${name}: falling, charged and not sprinting, so blue. ${open}` };
    if (player.onGround) {
      const text = dummy ? `${name}: in reach, so red. Jump, then hit on the way down for blue.` : `${name}: in reach, so red. ${open}`;
      return { state: 'target', text, reason: 'on the ground' };
    }
    if (!e.living) return { state: 'target', text: `${name}: red, never blue. An item frame is not a living entity.`, reason: 'an item frame is not living' };
    if (player.fallDistance <= 0) return { state: 'target', text: `${name}: red while you rise. Blue starts past the top of the jump.`, reason: 'still rising' };
    if (scale <= 0.9) return { state: 'target', text: `${name}: red. Blue waits for a charged attack.`, reason: 'still charging' };
    return { state: 'target', text: `${name}: red. Sprinting cancels the crit.`, reason: 'sprinting' };
  }

  function swing() {
    if (still || stopped) return;
    firstInput();
    const { hit, scale, state, reason, checks } = lastFrame;
    const e = hit && hit.entity;
    const detail = {
      target: e ? NAMES[e.id] : null,
      id: e ? e.id : null,
      inReach: !!hit && hit.picked,
      alive: !!e && e.alive,
      living: !!e && e.living,
      state,
      reason: reason || null,
      checks: { ...checks, notClimbing: true, notInWater: true, notBlind: true, notRiding: true },
    };
    ticksSinceSwing = 0;
    if (state !== 'normal') {
      if (e.kind === 'husk') {
        const damage = 6 * (0.2 + scale * scale * 0.8) * (state === 'crit' ? 1.5 : 1);
        e.health -= damage;
        e.hurt = 10;
        if (e.health <= 0) {
          e.alive = false;
          e.death = 0;
        }
        const result = state === 'crit' ? 'blue, a critical hit' : `red, no crit: ${reason}`;
        afterimage = { text: `Husk hit: ${result}.`, until: performance.now() + 1800 };
      } else {
        if (e.kind === 'stand') e.lastHit = ticks;
        else e.flash = 4;
        clearTimeout(openTimer);
        openTimer = setTimeout(() => {
          document.dispatchEvent(new CustomEvent('redy:open', { detail: { id: e.id } }));
        }, 170);
      }
      if (state === 'crit') spawnPuffs(hit.point[0], hit.point[1] - 0.2, hit.point[2], 14, 0.5, 0.4, 1 / 24);
    }
    document.dispatchEvent(new CustomEvent('redy:swing', { detail }));
    schedule();
  }

  function jump() {
    if (still || stopped || !player.onGround) return;
    firstInput();
    player.onGround = false;
    player.vy = 0.42;
    player.fallDistance = 0;
    if (sprinting) player.v += 0.2 * Math.cos(look.yaw);
    jumpAim = lastFrame.hit && lastFrame.hit.point ? lastFrame.hit.point : null;
    schedule();
  }

  function project(vp, p) {
    const x = vp[0] * p[0] + vp[4] * p[1] + vp[8] * p[2] + vp[12];
    const y = vp[1] * p[0] + vp[5] * p[1] + vp[9] * p[2] + vp[13];
    const w = vp[3] * p[0] + vp[7] * p[1] + vp[11] * p[2] + vp[15];
    if (w < 0.2) return null;
    return [((x / w) * 0.5 + 0.5) * view.cssWidth, (0.5 - (y / w) * 0.5) * view.cssHeight];
  }

  const overlaps = (a, b, margin = 0) => a.left < b.right + margin && a.right > b.left - margin && a.top < b.bottom + margin && a.bottom > b.top - margin;
  const boxDistance = (eye, min, max) => Math.hypot(...[0, 1, 2].map((i) => Math.max(min[i] - eye[i], 0, eye[i] - max[i])));

  function boxRect(vp, min, max) {
    let left = Infinity;
    let top = Infinity;
    let right = -Infinity;
    let bottom = -Infinity;
    for (let i = 0; i < 8; i++) {
      const p = project(vp, [i & 1 ? max[0] : min[0], i & 2 ? max[1] : min[1], i & 4 ? max[2] : min[2]]);
      if (!p) return null;
      left = Math.min(left, p[0]);
      right = Math.max(right, p[0]);
      top = Math.min(top, p[1]);
      bottom = Math.max(bottom, p[1]);
    }
    return { left, top, right, bottom };
  }

  function placeTags(vp, eye, subject) {
    const silhouette = (min, max) => {
      const cx = (min[0] + max[0]) / 2;
      const cz = (min[2] + max[2]) / 2;
      const low = project(vp, [cx, min[1], cz]);
      const high = project(vp, [cx, max[1], cz]);
      if (!low || !high) return null;
      const half = ((low[1] - high[1]) * (max[0] - min[0])) / (max[1] - min[1]) / 2;
      return { left: low[0] - half, right: low[0] + half, top: high[1], bottom: low[1] };
    };
    const models = stands.map((s) => ({
      id: s.id,
      d: boxDistance(eye, s.min, s.max),
      rect: silhouette(s.min, s.max),
      head: boxRect(vp, [s.x - 0.25, 1.5625, s.z - 0.25], [s.x + 0.25, 1.975, s.z + 0.25]),
    }));
    if (husk.death < 20) {
      const { min, max } = huskBox();
      const half = 0.25 * HUSK_SCALE;
      models.push({
        id: 'husk',
        d: boxDistance(eye, min, max),
        rect: silhouette(min, max),
        head: boxRect(vp, [husk.x - half, 1.5 * HUSK_SCALE, husk.z - half], [husk.x + half, 2 * HUSK_SCALE, husk.z + half]),
      });
    }
    const order = tags
      .map((tag) => ({ tag, d: Math.min(...tag.near.map((e) => boxDistance(eye, e.min, e.max))) }))
      .sort((a, b) => (a.tag.id === subject ? -1 : b.tag.id === subject ? 1 : a.d - b.d));
    const placed = [];
    for (const { tag, d } of order) {
      const p = d < 16 ? project(vp, tag.at) : null;
      let show = !!p;
      if (show) {
        const width = tag.el.offsetWidth;
        const height = tag.el.offsetHeight;
        const x = Math.round(p[0] - width / 2);
        let y = Math.round(p[1] - height);
        for (const hud of view.hud) {
          if (!overlaps({ left: x, top: y, right: x + width, bottom: y + height }, hud, 6)) continue;
          if (tag.id === subject) y = Math.round(hud.bottom + 6);
          else show = false;
        }
        const rect = { left: x, top: y, right: x + width, bottom: y + height };
        if (x < 4 || rect.right > view.cssWidth - 4 || y < 4 || rect.bottom > view.cssHeight) show = false;
        if (show && tag.id !== subject) {
          if (placed.some((r) => overlaps(rect, r, 4))) show = false;
          else if (models.some((m) => m.id !== tag.id && m.head && overlaps(rect, m.head, 2))) show = false;
          else if (models.some((m) => m.id !== tag.id && m.rect && m.d < d - 0.25 && overlaps(rect, m.rect))) show = false;
        }
        if (show) {
          placed.push(rect);
          if (x !== tag.x || y !== tag.y) {
            tag.x = x;
            tag.y = y;
            tag.el.style.transform = `translate(${x}px, ${y}px)`;
          }
        }
      }
      if (show !== tag.shown) {
        tag.shown = show;
        tag.el.style.visibility = show ? 'visible' : 'hidden';
      }
      const faded = d > REACH;
      if (faded !== tag.faded) {
        tag.faded = faded;
        tag.el.style.opacity = faded ? '0.4' : '1';
      }
    }
  }

  function frame(now) {
    raf = 0;
    const dt = still || lastTime === null ? 0 : Math.min(0.25, (now - lastTime) / 1000);
    lastTime = now;
    accumulator += dt;
    while (accumulator >= TICK) {
      tick();
      accumulator -= TICK;
    }
    const alpha = accumulator / TICK;
    const t = (ticks + alpha) * TICK;
    if (now - lastInput < 5000) ambientTime += dt;

    if (glide) {
      const k = 1 - Math.exp(-dt / GLIDE_TAU);
      player.z += (glide.z - player.z) * k;
      player.prevZ = player.z;
      base.yaw += (glide.yaw - base.yaw) * k;
      base.pitch += (glide.pitch - base.pitch) * k;
      if (Math.abs(glide.z - player.z) < 0.002 && Math.abs(glide.yaw - base.yaw) < 0.0005 && Math.abs(glide.pitch - base.pitch) < 0.0005) {
        player.z = player.prevZ = glide.z;
        base.yaw = glide.yaw;
        base.pitch = glide.pitch;
        glide = null;
      }
    } else if (pointer.inside && Math.abs(pointer.nx) > EDGE) {
      base.yaw = clamp(base.yaw + Math.sign(pointer.nx) * EDGE_SPEED * dt * ((Math.abs(pointer.nx) - EDGE) / (1 - EDGE)), -YAW_LIMIT, YAW_LIMIT);
      noteInput();
    }

    const eyeZ = player.prevZ + (player.z - player.prevZ) * alpha;
    const eye = [0, EYE + player.prevY + (player.y - player.prevY) * alpha, eyeZ];

    look.targetYaw = base.yaw + pointer.yaw;
    look.targetPitch = clamp(base.pitch + pointer.pitch, PITCH_MIN, PITCH_MAX);
    if (jumpAim && !player.onGround) {
      const dx = jumpAim[0] - eye[0];
      const dy = jumpAim[1] - eye[1];
      const dz = jumpAim[2] - eye[2];
      look.yaw = Math.atan2(dx, -dz);
      look.pitch = Math.atan2(dy, Math.hypot(dx, dz));
    } else {
      const k = 1 - Math.exp(-dt / LOOK_TAU);
      look.yaw += (look.targetYaw - look.yaw) * k;
      look.pitch += (look.targetPitch - look.pitch) * k;
      if (still) {
        look.yaw = look.targetYaw;
        look.pitch = look.targetPitch;
      }
    }

    const basis = cameraBasis(look.yaw, look.pitch);
    const hit = pick(eye, basis.forward);
    const scale = attackScale();
    const result = evaluate(hit, scale);
    lastFrame = {
      hit,
      scale,
      state: result.state,
      reason: result.reason,
      checks: { charged: scale > 0.9, falling: player.fallDistance > 0, airborne: !player.onGround, notSprinting: !sprinting },
    };
    const charge = clamp((ticksSinceSwing + alpha) / 12.5, 0, 1);
    const caption = afterimage && performance.now() < afterimage.until ? afterimage.text : result.text;
    setOutputs(result.state, caption, charge);
    const aimed = result.state !== 'normal' ? hit.entity.id : null;
    if (aimed !== aimedId) {
      aimedId = aimed;
      document.dispatchEvent(new CustomEvent('redy:aim', { detail: { id: aimed } }));
    }

    if (view.width > 0) {
      const aspect = view.cssWidth / view.cssHeight;
      const viewProjection = mul(projection(aspect, view.offset[0], view.offset[1]), viewMatrix(eye, basis));
      const clouds = CLOUDS.map(([x0, z, w, d]) => {
        const x = ((((x0 + 0.5 * ambientTime + 48) % 96) + 96) % 96) - 48;
        const center = Math.abs(x + w / 2);
        return {
          matrix: compose(translation(x, 22, z), scaling(w, 1, d)),
          alpha: 0.8 * clamp((48 - center) / 8, 0, 1),
        };
      });
      const age = (p) => t - p.born;
      renderer.draw({
        width: view.width,
        height: view.height,
        camera: { basis, eye, offset: view.offset, aspect, viewProjection },
        stands: stands.map((s) => {
          const f = ticks - s.lastHit + alpha;
          const wobble = f < 5 ? Math.sin((f / 1.5) * Math.PI) * 3 * DEG : 0;
          return { matrix: compose(translation(s.x, 0, s.z), rotY(s.facing + wobble), scaling(1 / 16, 1 / 16, 1 / 16)) };
        }),
        frames: frames.map((f) => ({ matrix: f.matrix, tint: f.flash > 0 ? [1, 1, 1, 0.35] : NO_TINT })),
        mob: husk.death < 20 ? poseHusk(husk, alpha, ambientTime, eyeZ) : null,
        clouds,
        puffs: puffs.filter((p) => age(p) < 0.6).map((p) => ({
          x: p.x + p.vx * age(p),
          y: p.y + p.vy * age(p),
          z: p.z + p.vz * age(p),
          light: p.light,
          size: p.size,
        })),
      });
      placeTags(viewProjection, eye, hit.entity ? hit.entity.id : null);
      if (!drawnOnce) {
        drawnOnce = true;
        root.classList.add('is-live');
      }
    }
    if (!still) schedule();
  }

  function schedule() {
    if (raf || stopped) return;
    if (document.hidden || pageMode || (dialogOpen() && !glide && drawnOnce)) {
      lastTime = null;
      return;
    }
    raf = requestAnimationFrame((now) => {
      try {
        frame(now);
      } catch (error) {
        goStatic();
        throw error;
      }
    });
  }

  function resize() {
    const cssWidth = canvas.clientWidth;
    const cssHeight = canvas.clientHeight;
    if (!cssWidth || !cssHeight) return;
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    view.cssWidth = cssWidth;
    view.cssHeight = cssHeight;
    view.width = canvas.width = Math.round(cssWidth * dpr);
    view.height = canvas.height = Math.round(cssHeight * dpr);
    const cx = Math.round((cssWidth * dpr) / 2) / dpr;
    const cy = Math.round((cssHeight * dpr) / 2) / dpr;
    view.offset = [(2 * cx) / cssWidth - 1, 1 - (2 * cy) / cssHeight];
    reticle.style.transform = `translate(${cx - reticle.offsetWidth / 2}px, ${cy - reticle.offsetHeight / 2}px)`;
    view.hud = [hudCard, pageToggle].map((el) => el.getBoundingClientRect()).filter((r) => r.width > 0);
    if (still) {
      lastTime = null;
      for (const tag of tags) tag.shown = false;
    }
    schedule();
  }

  function lookFromPointer(event) {
    const rect = root.getBoundingClientRect();
    const nx = ((event.clientX - rect.left) / rect.width) * 2 - 1;
    const ny = ((event.clientY - rect.top) / rect.height) * 2 - 1;
    const tanHalf = Math.tan(FOV / 2);
    pointer.nx = nx;
    pointer.yaw = Math.atan(nx * tanHalf * (rect.width / rect.height));
    pointer.pitch = -Math.atan(ny * tanHalf);
  }

  const fromTouch = (event) => {
    if (event.pointerType === 'touch') {
      lastTouch = performance.now();
      return true;
    }
    return performance.now() - lastTouch < 1000 || !!event.sourceCapabilities?.firesTouchEvents;
  };
  const typing = (target) => target instanceof Element && !!target.closest('input, textarea, select, [contenteditable]');
  const dialogOpen = () => !!document.querySelector('dialog[open]');

  if (!still) {
    root.addEventListener('pointermove', (event) => {
      if (fromTouch(event)) {
        if (!touchDrag || event.pointerType !== 'touch') return;
        noteInput();
        const dx = event.clientX - touchDrag.x;
        const dy = event.clientY - touchDrag.y;
        touchDrag.moved = Math.max(touchDrag.moved, Math.hypot(dx, dy));
        if (touchDrag.moved > 8) {
          jumpAim = null;
          glide = null;
        }
        base.yaw = clamp(touchDrag.yaw + dx * 0.3 * DEG, -YAW_LIMIT, YAW_LIMIT);
        base.pitch = clamp(touchDrag.pitch - dy * 0.3 * DEG, PITCH_MIN, PITCH_MAX);
        return;
      }
      noteInput();
      if (mouseLast) mouseTravel += Math.hypot(event.clientX - mouseLast[0], event.clientY - mouseLast[1]);
      mouseLast = [event.clientX, event.clientY];
      if (mouseTravel > 24) firstInput();
      pointer.inside = true;
      jumpAim = null;
      lookFromPointer(event);
      schedule();
    });
    root.addEventListener('pointerleave', (event) => {
      if (fromTouch(event)) return;
      pointer.inside = false;
      pointer.yaw = pointer.pitch = pointer.nx = 0;
    });
    root.addEventListener('pointerdown', (event) => {
      if (pageMode) return;
      noteInput();
      if (event.pointerType === 'touch') {
        fromTouch(event);
        touchDrag = { x: event.clientX, y: event.clientY, time: performance.now(), yaw: base.yaw, pitch: base.pitch, moved: 0 };
        firstInput();
        return;
      }
      if (!fromTouch(event) && event.button === 0) swing();
    });
    root.addEventListener('pointerup', (event) => {
      if (event.pointerType !== 'touch' || !touchDrag) return;
      const moved = Math.max(touchDrag.moved, Math.hypot(event.clientX - touchDrag.x, event.clientY - touchDrag.y));
      if (moved < 8 && performance.now() - touchDrag.time < 300) swing();
      touchDrag = null;
    });
    root.addEventListener('pointercancel', () => {
      touchDrag = null;
    });
    root.addEventListener('wheel', (event) => {
      if (stopped || pageMode) return;
      event.preventDefault();
      const scaleBy = event.deltaMode === 1 ? 33 : event.deltaMode === 2 ? 800 : 1;
      move.wheel = clamp(move.wheel + ((event.deltaY * scaleBy) / 100) * 3, -12, 12);
      glide = null;
      firstInput();
      schedule();
    }, { passive: false });

    document.addEventListener('keydown', (event) => {
      if (event.code === 'ControlLeft' || event.code === 'ControlRight') {
        ctrlHeld = true;
        noteInput();
        return;
      }
      if (stopped || pageMode || dialogOpen() || typing(event.target) || event.altKey || event.metaKey) return;
      const onControl = event.target instanceof Element && event.target !== root && !!event.target.closest('a, button');
      const step = { ArrowLeft: [-6, 0], ArrowRight: [6, 0], ArrowUp: [0, 4], ArrowDown: [0, -4] }[event.key];
      if (step && !onControl) {
        event.preventDefault();
        firstInput();
        jumpAim = null;
        glide = null;
        base.yaw = clamp(base.yaw + step[0] * DEG, -YAW_LIMIT, YAW_LIMIT);
        base.pitch = clamp(base.pitch + step[1] * DEG, PITCH_MIN, PITCH_MAX);
      } else if (event.code === 'KeyW') {
        if (event.ctrlKey) event.preventDefault();
        if (!move.w && !event.repeat) {
          if (ticks - lastForwardTap <= 7) sprinting = true;
          lastForwardTap = ticks;
        }
        move.w = true;
        glide = null;
        firstInput();
      } else if (event.code === 'KeyS') {
        if (event.ctrlKey) event.preventDefault();
        move.s = true;
        glide = null;
        firstInput();
      } else if (event.code === 'Space' && !onControl) {
        event.preventDefault();
        jump();
      } else if (event.key === 'Enter' && event.target === root) {
        event.preventDefault();
        swing();
      } else {
        return;
      }
      schedule();
    });
    document.addEventListener('keyup', (event) => {
      if (event.code === 'ControlLeft' || event.code === 'ControlRight') ctrlHeld = false;
      else if (event.code === 'KeyW') move.w = false;
      else if (event.code === 'KeyS') move.s = false;
    });
    window.addEventListener('blur', () => {
      ctrlHeld = false;
      move.w = move.s = move.padForward = move.padBack = false;
    });

    for (const button of pad.querySelectorAll('[data-pad]')) {
      const kind = button.dataset.pad;
      if (kind === 'forward' || kind === 'back') {
        const field = kind === 'forward' ? 'padForward' : 'padBack';
        const release = () => {
          move[field] = false;
          button.removeAttribute('data-held');
        };
        button.addEventListener('pointerdown', (event) => {
          event.preventDefault();
          button.setPointerCapture?.(event.pointerId);
          move[field] = true;
          glide = null;
          button.setAttribute('data-held', '');
          firstInput();
          schedule();
        });
        button.addEventListener('pointerup', release);
        button.addEventListener('pointercancel', release);
        button.addEventListener('lostpointercapture', release);
        button.addEventListener('contextmenu', (event) => event.preventDefault());
      } else if (kind === 'jump') {
        button.addEventListener('pointerdown', (event) => {
          event.preventDefault();
          jump();
        });
        button.addEventListener('click', (event) => {
          if (event.detail === 0) jump();
        });
      } else {
        button.addEventListener('click', () => {
          touchSprint = !touchSprint;
          button.setAttribute('aria-pressed', String(touchSprint));
          firstInput();
        });
      }
    }
  }

  document.addEventListener('redy:face', ({ detail }) => {
    if (stopped) return;
    const target = facing(detail.id);
    if (!target) return;
    jumpAim = null;
    pointer.yaw = pointer.pitch = pointer.nx = 0;
    pointer.inside = false;
    if (detail.instant || still) faceNow(target);
    else {
      glide = target;
      player.v = 0;
    }
    schedule();
  });

  document.addEventListener('redy:screen', () => {
    move.w = move.s = move.padForward = move.padBack = false;
    move.wheel = 0;
  });
  document.addEventListener('close', () => {
    lastTime = null;
    schedule();
  }, true);

  canvas.addEventListener('webglcontextlost', (event) => {
    event.preventDefault();
    goStatic();
  });
  new ResizeObserver(resize).observe(root);
  new ResizeObserver(resize).observe(reticle);
  new ResizeObserver(resize).observe(hudCard);
  document.addEventListener('visibilitychange', schedule);
  resize();
  schedule();
}

const worldRoot = document.querySelector('.world');
if (worldRoot) initWorld(worldRoot);
