const DEG = Math.PI / 180;
const TICK = 0.05;
const EYE = 1.62;
const REACH = 3;
const FOV = 70 * DEG;
const NEAR = 0.05;
const FAR = 96;
const BASE_PITCH = -13 * DEG;
const MAX_YAW = 38 * DEG;
const PITCH_RANGE = 12 * DEG;
const LOOK_TAU = 0.07;
const ZOMBIE_STOP = 2.6;
const HORIZON = [0xc3 / 255, 0xd8 / 255, 1];
const ZENITH = [0x78 / 255, 0xa7 / 255, 1];

const CLOUDS = [
  [-22, -58, 14, 10],
  [4, -66, 12, 8],
  [26, -52, 16, 12],
  [-40, -74, 10, 6],
  [12, -30, 8, 7],
];

const ZOMBIE_PARTS = [
  { kind: 'head', pivot: [0, 24, 0], box: [-4, 0, -4, 4, 8, 4], uv: [0, 0] },
  { kind: 'body', pivot: [0, 12, 0], box: [-4, 0, -2, 4, 12, 2], uv: [16, 16] },
  { kind: 'arm', pivot: [-6, 22, 0], box: [-2, -10, -2, 2, 2, 2], uv: [40, 16] },
  { kind: 'arm', pivot: [6, 22, 0], box: [-2, -10, -2, 2, 2, 2], uv: [40, 16] },
  { kind: 'leg', pivot: [-2, 12, 0], box: [-2, -12, -2, 2, 0, 2], uv: [0, 16] },
  { kind: 'leg', pivot: [2, 12, 0], box: [-2, -12, -2, 2, 0, 2], uv: [0, 16] },
];

const SKELETON_PARTS = [
  { kind: 'head', pivot: [0, 24, 0], box: [-4, 0, -4, 4, 8, 4], uv: [0, 0] },
  { kind: 'body', pivot: [0, 12, 0], box: [-4, 0, -2, 4, 12, 2], uv: [16, 16] },
  { kind: 'arm', pivot: [-5, 22, 0], box: [-1, -10, -1, 1, 2, 1], uv: [40, 16] },
  { kind: 'arm', pivot: [5, 22, 0], box: [-1, -10, -1, 1, 2, 1], uv: [40, 16] },
  { kind: 'leg', pivot: [-2, 12, 0], box: [-1, -12, -1, 1, 0, 1], uv: [0, 16] },
  { kind: 'leg', pivot: [2, 12, 0], box: [-1, -12, -1, 1, 0, 1], uv: [0, 16] },
];

const HITBOX = { zombie: 1.95, skeleton: 1.99 };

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

const ZOMBIE_SKIN = hex(0x4e8a3e);
const ZOMBIE_SHIRT = hex(0x2f8c8c);
const ZOMBIE_PANTS = hex(0x3b3b9a);
const ZOMBIE_SHOES = hex(0x4a5468);
const BONE = hex(0xbdbdbd);
const BONE_LIGHT = hex(0xc8c8c8);
const BONE_BODY = hex(0xa8a8a8);
const DARK = hex(0x161a16);

function paintZombie(kind, face, x, y, w, h) {
  if (kind === 'head') {
    if (face === 'front' && y === 4 && (x === 1 || x === 2 || x === 5 || x === 6)) return DARK;
    if (face === 'front' && y === 6 && x >= 2 && x <= 5) return shadeColor(ZOMBIE_SKIN, 0.62);
    return face === 'top' ? shadeColor(ZOMBIE_SKIN, 0.88) : ZOMBIE_SKIN;
  }
  if (kind === 'body') {
    if (face === 'front' && y <= 1 && (x === 3 || x === 4)) return ZOMBIE_SKIN;
    return ZOMBIE_SHIRT;
  }
  if (kind === 'arm') {
    if (face === 'top') return ZOMBIE_SHIRT;
    if (face === 'bottom') return ZOMBIE_SKIN;
    return y < 5 ? ZOMBIE_SHIRT : ZOMBIE_SKIN;
  }
  if (face === 'bottom' || (face !== 'top' && y >= h - 2)) return ZOMBIE_SHOES;
  return ZOMBIE_PANTS;
}

function paintSkeleton(kind, face, x, y, w, h) {
  if (kind === 'head') {
    if (face === 'front' && (y === 3 || y === 4) && (x === 1 || x === 2 || x === 5 || x === 6)) return hex(0x2a2a2a);
    if (face === 'front' && y === 5 && (x === 3 || x === 4)) return hex(0x4a4a4a);
    if (face === 'front' && y === 6 && x >= 1 && x <= 6) return hex(0x3c3c3c);
    return BONE;
  }
  if (kind === 'body') {
    const spine = x === Math.floor(w / 2) - 1 || x === Math.floor(w / 2);
    if ((face === 'front' || face === 'back') && y >= 1 && y <= 9 && y % 2 === 1 && !spine) return hex(0x5e5e5e);
    return BONE_BODY;
  }
  return y === 6 && face !== 'top' && face !== 'bottom' ? shadeColor(BONE_LIGHT, 0.82) : BONE_LIGHT;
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
          const r = random();
          let k = 1 + (random() * 2 - 1) * 0.08;
          if (r < 0.07) k *= 0.86;
          else if (r > 0.95) k *= 1.1;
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

function boxVertices(out, box, regions, texSize) {
  const pad = 0.02;
  for (const face in FACE_CORNERS) {
    const corners = FACE_CORNERS[face];
    const n = FACE_NORMALS[face];
    const [rx, ry, rw, rh] = regions ? regions[face] : [0, 0, texSize, texSize];
    const u0 = (rx + pad) / texSize;
    const u1 = (rx + rw - pad) / texSize;
    const v0 = (ry + pad) / texSize;
    const v1 = (ry + rh - pad) / texSize;
    const uvs = [[u0, v0], [u1, v0], [u1, v1], [u0, v1]];
    for (const i of [0, 2, 1, 0, 3, 2]) {
      const c = corners[i];
      out.push(
        c[0] ? box[3] : box[0],
        c[1] ? box[4] : box[1],
        c[2] ? box[5] : box[2],
        uvs[i][0],
        uvs[i][1],
        n[0],
        n[1],
        n[2],
      );
    }
  }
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
  return { vao, buffer };
}

function createTexture(gl, { size, pixels }, repeat) {
  const texture = gl.createTexture();
  gl.bindTexture(gl.TEXTURE_2D, texture);
  gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, size, size, 0, gl.RGBA, gl.UNSIGNED_BYTE, pixels);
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
  return texture;
}

function createRenderer(gl) {
  const world = compileProgram(gl, WORLD_VS, WORLD_FS);
  const sky = compileProgram(gl, SKY_VS, SKY_FS);
  const skyVao = gl.createVertexArray();

  const mobModels = {};
  for (const [name, parts, paint, seed] of [
    ['zombie', ZOMBIE_PARTS, paintZombie, 11],
    ['skeleton', SKELETON_PARTS, paintSkeleton, 23],
  ]) {
    const vertices = [];
    for (const part of parts) boxVertices(vertices, part.box, faceRegions(part.uv, partSize(part)), 64);
    mobModels[name] = {
      mesh: createMesh(gl, new Float32Array(vertices)),
      texture: createTexture(gl, mobTexture(parts, paint, seed), false),
      parts,
    };
  }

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
  const particleData = new Float32Array(14 * 6 * 8);
  const particles = createMesh(gl, particleData, true);
  const grass = createTexture(gl, grassTexture(), true);
  const white = createTexture(gl, { size: 1, pixels: new Uint8Array([255, 255, 255, 255]) }, false);

  gl.enable(gl.CULL_FACE);
  gl.enable(gl.DEPTH_TEST);
  gl.depthFunc(gl.LEQUAL);
  gl.blendFunc(gl.SRC_ALPHA, gl.ONE_MINUS_SRC_ALPHA);

  const u = world.uniforms;

  function setMaterial(texture, tint, alpha, shadeAmount, groundFlag, fog) {
    gl.bindTexture(gl.TEXTURE_2D, texture);
    gl.uniform4f(u.uTint, 1, 0, 0, tint);
    gl.uniform1f(u.uAlpha, alpha);
    gl.uniform1f(u.uShadeAmount, shadeAmount);
    gl.uniform1f(u.uGround, groundFlag);
    gl.uniform2f(u.uFog, fog[0], fog[1]);
  }

  function draw(frame) {
    const { width, height, camera, mobs, clouds, puffs } = frame;
    gl.viewport(0, 0, width, height);
    gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);

    const { basis, eye, offset, aspect } = camera;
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

    const viewProjection = mul(projection(aspect, offset[0], offset[1]), viewMatrix(eye, basis));
    gl.useProgram(world.program);
    gl.uniformMatrix4fv(u.uVP, false, viewProjection);
    gl.uniform3fv(u.uEye, eye);
    gl.uniform3fv(u.uFogColor, HORIZON);
    gl.uniform1i(u.uTex, 0);
    gl.activeTexture(gl.TEXTURE0);

    gl.uniformMatrix4fv(u.uModel, false, identity());
    setMaterial(grass, 0, 1, 1, 1, [14, 52]);
    gl.bindVertexArray(ground.vao);
    gl.drawArrays(gl.TRIANGLES, 0, 6);

    for (const mob of mobs) {
      const model = mobModels[mob.kind];
      setMaterial(model.texture, mob.tint, 1, 1, 0, [14, 52]);
      gl.bindVertexArray(model.mesh.vao);
      model.parts.forEach((part, i) => {
        gl.uniformMatrix4fv(u.uModel, false, mob.partMatrices[i]);
        gl.drawArrays(gl.TRIANGLES, i * 36, 36);
      });
    }

    if (puffs.length) {
      let n = 0;
      const { right: r, up: up } = basis;
      const s = 1 / 16;
      for (const p of puffs) {
        const normal = p.light ? [0, 1, 0] : [0, 0, 1];
        const corners = [[-s, s], [s, -s], [s, s], [-s, s], [-s, -s], [s, -s]];
        for (const [a, b] of corners) {
          particleData.set([
            p.x + r[0] * a + up[0] * b,
            p.y + r[1] * a + up[1] * b,
            p.z + r[2] * a + up[2] * b,
            0.5, 0.5, normal[0], normal[1], normal[2],
          ], n * 8);
          n++;
        }
      }
      gl.uniformMatrix4fv(u.uModel, false, identity());
      setMaterial(white, 0, 1, 1, 0, [14, 52]);
      gl.bindVertexArray(particles.vao);
      gl.bindBuffer(gl.ARRAY_BUFFER, particles.buffer);
      gl.bufferSubData(gl.ARRAY_BUFFER, 0, particleData, 0, n * 8);
      gl.disable(gl.CULL_FACE);
      gl.drawArrays(gl.TRIANGLES, 0, n);
      gl.enable(gl.CULL_FACE);
    }

    gl.enable(gl.BLEND);
    gl.depthMask(false);
    gl.bindVertexArray(cube.vao);
    for (const cloud of clouds) {
      gl.uniformMatrix4fv(u.uModel, false, cloud.matrix);
      setMaterial(white, 0, cloud.alpha, 0.35, 0, [30, 120]);
      gl.drawArrays(gl.TRIANGLES, 0, 36);
    }
    gl.depthMask(true);
    gl.disable(gl.BLEND);
    gl.bindVertexArray(null);
  }

  return { draw };
}

function createMob(kind, distance, yawDeg) {
  const x = distance * Math.sin(yawDeg * DEG);
  const z = -distance * Math.cos(yawDeg * DEG);
  return {
    kind,
    x, z, prevX: x, prevZ: z,
    health: 20,
    alive: true,
    hurt: 0,
    death: 0,
    knockback: 0,
    walking: false,
    walkTime: 0,
  };
}

function headLookAround(t) {
  const period = 3.5;
  const angles = [0, 28, -6, -30, 12, -18, 34, 4];
  const k = Math.floor(t / period);
  const from = angles[((k - 1) % 8 + 8) % 8];
  const to = angles[k % 8];
  const s = Math.min(1, (t - k * period) / 0.6);
  return (from + (to - from) * s * s * (3 - 2 * s)) * DEG;
}

function poseMob(mob, alpha, t) {
  const x = mob.prevX + (mob.x - mob.prevX) * alpha;
  const z = mob.prevZ + (mob.z - mob.prevZ) * alpha;
  const yaw = Math.atan2(-x, -z);
  const tilt = mob.alive ? 0 : Math.min(1, (mob.death + alpha) / 20) * 90 * DEG;
  const base = compose(translation(x, 0, z), rotY(yaw), rotZ(tilt), scaling(1 / 16, 1 / 16, 1 / 16));
  let headYaw = 0;
  let arms = [0, 0];
  let legs = [0, 0];
  if (mob.kind === 'zombie') {
    if (mob.walking) {
      const w = Math.sin((mob.walkTime + alpha * TICK) * 2 * Math.PI * 1.7);
      legs = [28 * DEG * w, -28 * DEG * w];
      const bob = -90 * DEG + 4 * DEG * w;
      arms = [bob, bob];
    } else {
      const sway = 3 * DEG * Math.sin(t * 2 * Math.PI * 0.35);
      arms = [-90 * DEG + sway, -90 * DEG - sway];
      headYaw = 6 * DEG * Math.sin(t * 2 * Math.PI * 0.18);
    }
  } else {
    const sway = 4 * DEG * Math.sin(t * 2 * Math.PI * 0.3);
    arms = [sway, -sway];
    headYaw = headLookAround(t);
  }
  const rotations = [rotY(headYaw), identity(), rotX(arms[0]), rotX(arms[1]), rotX(legs[0]), rotX(legs[1])];
  const parts = mob.kind === 'zombie' ? ZOMBIE_PARTS : SKELETON_PARTS;
  return {
    kind: mob.kind,
    x, z,
    tint: mob.hurt > 0 || !mob.alive ? 0.45 : 0,
    partMatrices: parts.map((part, i) => compose(base, translation(...part.pivot), rotations[i])),
  };
}

function initWorld(root) {
  const canvas = root.querySelector('.world-canvas');
  const reticle = root.querySelector('.reticle');
  const label = root.querySelector('.reticle-label');
  const jumpButton = root.querySelector('[data-world=jump]');
  const sprintButton = root.querySelector('[data-world=sprint]');
  const still = new URLSearchParams(location.search).has('still');
  const empty = root.hasAttribute('data-empty');

  let output = { state: null, label: null, tone: null, charge: null, charging: null };
  function setOutputs(state, text, tone, charge) {
    if (state !== output.state) reticle.dataset.state = output.state = state;
    if (text !== output.label) label.textContent = output.label = text;
    if (tone !== output.tone) label.dataset.tone = output.tone = tone;
    const rounded = Math.round(charge * 1000) / 1000;
    if (rounded !== output.charge) reticle.style.setProperty('--charge', String(output.charge = rounded));
    const charging = charge < 1;
    if (charging !== output.charging) reticle.toggleAttribute('data-charging', output.charging = charging);
  }

  let stopped = false;
  function goStatic() {
    stopped = true;
    root.classList.remove('is-live');
    root.classList.add('is-static');
    setOutputs('target', 'In reach: 2.4 blocks', 'target', 1);
  }

  let gl;
  let renderer;
  try {
    gl = canvas.getContext('webgl2', { antialias: false, alpha: false, powerPreference: 'low-power' });
    if (!gl) throw new Error('WebGL2 unavailable');
    renderer = createRenderer(gl);
  } catch {
    goStatic();
    return;
  }
  if (still) root.classList.add('is-still');

  const player = { y: 0, prevY: 0, vy: 0, onGround: true, fallDistance: 0 };
  let ticksSinceSwing = 100;
  let ticks = 0;
  let mobs = empty ? [] : [createMob('zombie', ZOMBIE_STOP, 0), createMob('skeleton', 6.4, 24)];
  let respawnIn = 0;
  let puffs = [];
  const look = { yaw: 0, pitch: BASE_PITCH, targetYaw: 0, targetPitch: BASE_PITCH };
  let jumpAim = null;
  let pointerInside = false;
  let visibleRatio = 0;
  let onScreen = false;
  let ctrlHeld = false;
  let touchSprint = false;
  let touchDrag = null;
  let lastTouch = -Infinity;
  const view = { cssWidth: 0, cssHeight: 0, width: 0, height: 0, offset: [0, 0] };
  let lastFrame = { hit: null, scale: 1, state: 'normal', airborne: false };
  let jumpStats = null;
  let afterimage = null;
  let ambientTime = 0;
  let lastInput = performance.now();
  const noteInput = () => {
    lastInput = performance.now();
  };
  const motionQuery = matchMedia('(prefers-reduced-motion: reduce)');
  let reducedMotion = motionQuery.matches;
  motionQuery.addEventListener('change', (event) => {
    reducedMotion = event.matches;
  });
  let accumulator = 0;
  let lastTime = null;
  let raf = 0;
  let drawnOnce = false;

  const sprinting = () => ctrlHeld || touchSprint;
  const clampYaw = (a) => Math.max(-MAX_YAW, Math.min(MAX_YAW, a));
  const clampPitch = (a) => Math.max(BASE_PITCH - PITCH_RANGE, Math.min(BASE_PITCH + PITCH_RANGE, a));

  function spawnPuff(mob) {
    const random = Math.random;
    const count = 10 + Math.floor(random() * 5);
    const side = Math.cos(Math.atan2(-mob.x, -mob.z));
    const lateral = Math.sin(Math.atan2(-mob.x, -mob.z));
    for (let i = 0; i < count; i++) {
      const along = 0.2 + random() * 1.6;
      puffs.push({
        x: mob.x - side * along + (random() - 0.5) * 0.4,
        y: 0.1 + random() * 0.6,
        z: mob.z + lateral * along + (random() - 0.5) * 0.4,
        vx: (random() - 0.5) * 0.3,
        vy: 0.6 + random() * 0.8,
        vz: (random() - 0.5) * 0.3,
        born: ticks * TICK,
        light: random() < 0.5,
      });
    }
  }

  function tick() {
    ticks++;
    ticksSinceSwing++;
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
    for (const mob of mobs) {
      mob.prevX = mob.x;
      mob.prevZ = mob.z;
      if (mob.hurt > 0) mob.hurt--;
      if (!mob.alive) {
        mob.death++;
        continue;
      }
      if (mob.kind !== 'zombie') continue;
      const d = Math.hypot(mob.x, mob.z);
      const ux = mob.x / d;
      const uz = mob.z / d;
      if (mob.knockback > 0) {
        mob.x += ux * 0.25;
        mob.z += uz * 0.25;
        mob.knockback--;
        mob.walking = false;
      } else if (d > ZOMBIE_STOP + 1e-6) {
        const step = Math.min(1.3 * TICK, d - ZOMBIE_STOP);
        mob.x -= ux * step;
        mob.z -= uz * step;
        mob.walking = true;
        mob.walkTime += TICK;
      } else {
        mob.walking = false;
      }
    }
    for (const mob of mobs) if (!mob.alive && mob.death >= 20) spawnPuff(mob);
    if (mobs.some((m) => !m.alive && m.death >= 20)) {
      mobs = mobs.filter((m) => m.alive || m.death < 20);
      respawnIn = 30;
    }
    if (respawnIn > 0 && --respawnIn === 0) mobs.unshift(createMob('zombie', 6, 0));
    puffs = puffs.filter((p) => ticks * TICK - p.born < 0.6);
  }

  function critScale() {
    return Math.max(0, Math.min(1, (ticksSinceSwing + 0.5) / 12.5));
  }

  function pick(eye, dir, posed) {
    let best = null;
    posed.forEach((p, i) => {
      const height = HITBOX[p.kind];
      const t = rayBox(eye, dir, [p.x - 0.3, 0, p.z - 0.3], [p.x + 0.3, height, p.z + 0.3]);
      if (t >= 0 && (!best || t < best.distance)) best = { mob: mobs[i], distance: t, point: [eye[0] + dir[0] * t, eye[1] + dir[1] * t, eye[2] + dir[2] * t] };
    });
    return best;
  }

  function evaluate(hit, scale) {
    if (empty) return { state: 'normal', text: 'Nothing to hit here', reason: null };
    if (!hit) return { state: 'normal', text: '', reason: null };
    const d = hit.distance.toFixed(1);
    if (hit.distance > REACH) return { state: 'normal', text: `Too far: ${(Math.ceil(hit.distance * 10) / 10).toFixed(1)} blocks (reach 3.0)`, reason: null };
    if (!hit.mob.alive) return { state: 'normal', text: 'Not alive: no hit', reason: null };
    const crit = scale > 0.9 && player.fallDistance > 0 && !player.onGround && !sprinting();
    if (crit) return { state: 'crit', text: 'Crit: falling, charged', reason: null };
    if (player.onGround) return { state: 'target', text: `In reach: ${d} blocks`, reason: 'on the ground' };
    const reason = player.fallDistance <= 0 ? 'still rising' : scale <= 0.9 ? `charging ${scale.toFixed(2)}` : 'sprinting';
    return { state: 'target', text: `No crit: ${reason}`, reason };
  }

  function swing() {
    if (still) return;
    const { hit, scale, state, reason } = lastFrame;
    const detail = {
      target: hit ? hit.mob.kind : null,
      distance: hit ? hit.distance : null,
      inReach: !!hit && hit.distance <= REACH,
      alive: !!hit && hit.mob.alive,
      state,
      reason,
      checks: {
        charged: scale > 0.9,
        falling: player.fallDistance > 0,
        airborne: !player.onGround,
        notClimbing: true,
        notInWater: true,
        notBlind: true,
        notRiding: true,
        notSprinting: !sprinting(),
      },
    };
    ticksSinceSwing = 0;
    if (state !== 'normal') {
      const mob = hit.mob;
      mob.health -= state === 'crit' ? 9 : 6;
      mob.hurt = 10;
      if (mob.health <= 0) {
        mob.alive = false;
        mob.death = 0;
      } else {
        mob.knockback = 6;
      }
    }
    afterimage = null;
    noteInput();
    document.dispatchEvent(new CustomEvent('redy:swing', { detail }));
    schedule();
  }

  function jump() {
    if (still || !player.onGround) return;
    player.onGround = false;
    player.vy = 0.42;
    player.fallDistance = 0;
    jumpAim = lastFrame.hit ? lastFrame.hit.point : null;
    jumpStats = { crit: 0, 'not on target': 0, charging: 0, sprinting: 0 };
    afterimage = null;
    noteInput();
  }

  function classifyJumpTick() {
    if (!jumpStats || player.onGround || player.fallDistance <= 0) return;
    const hit = lastFrame.hit;
    const scale = critScale();
    if (!hit || hit.distance > REACH || !hit.mob.alive) jumpStats['not on target'] += TICK;
    else if (scale <= 0.9) jumpStats.charging += TICK;
    else if (sprinting()) jumpStats.sprinting += TICK;
    else jumpStats.crit += TICK;
  }

  function finishJump(now) {
    if (!jumpStats || !player.onGround || empty) return;
    const reason = ['not on target', 'charging', 'sprinting'].reduce((a, b) => (jumpStats[b] > jumpStats[a] ? b : a));
    afterimage = jumpStats.crit > 0
      ? { text: `Last jump: crit for ${jumpStats.crit.toFixed(2)} s`, tone: 'crit', until: now + 1600 }
      : { text: `Last jump: no crit, ${reason}`, tone: 'normal', until: now + 1600 };
    jumpStats = null;
  }

  function frame(now) {
    raf = 0;
    const dt = still || lastTime === null ? 0 : Math.min(0.25, (now - lastTime) / 1000);
    lastTime = now;
    accumulator += dt;
    while (accumulator >= TICK) {
      tick();
      classifyJumpTick();
      accumulator -= TICK;
    }
    const alpha = accumulator / TICK;
    const t = (ticks + alpha) * TICK;
    if (!reducedMotion && now - lastInput < 5000) ambientTime += dt;
    const eye = [0, EYE + player.prevY + (player.y - player.prevY) * alpha, 0];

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
    }

    const basis = cameraBasis(look.yaw, look.pitch);
    const posed = mobs.map((m) => poseMob(m, alpha, ambientTime));
    const hit = pick(eye, basis.forward, posed);
    const scale = critScale();
    const result = evaluate(hit, scale);
    lastFrame = { hit, scale, state: result.state, reason: result.reason };
    finishJump(now);
    if (afterimage && now >= afterimage.until) afterimage = null;
    const charge = Math.max(0, Math.min(1, (ticksSinceSwing + alpha) / 12.5));
    if (afterimage) setOutputs(result.state, afterimage.text, afterimage.tone, charge);
    else setOutputs(result.state, result.text, result.state, charge);

    if (view.width > 0) {
      const clouds = CLOUDS.map(([x0, z, w, d]) => {
        const x = ((((x0 + 0.5 * ambientTime + 48) % 96) + 96) % 96) - 48;
        const center = Math.abs(x + w / 2);
        return {
          matrix: compose(translation(x, 22, z), scaling(w, 1, d)),
          alpha: 0.8 * Math.max(0, Math.min(1, (48 - center) / 8)),
        };
      });
      const age = (p) => t - p.born;
      renderer.draw({
        width: view.width,
        height: view.height,
        camera: { basis, eye, offset: view.offset, aspect: view.cssWidth / view.cssHeight },
        mobs: posed,
        clouds,
        puffs: puffs.filter((p) => age(p) < 0.6).map((p) => ({
          x: p.x + p.vx * age(p),
          y: p.y + p.vy * age(p),
          z: p.z + p.vz * age(p),
          light: p.light,
        })),
      });
      if (!drawnOnce) {
        drawnOnce = true;
        root.classList.add('is-live');
      }
    }
    if (!still) schedule();
  }

  function schedule() {
    if (raf || stopped) return;
    if ((!onScreen && drawnOnce) || document.hidden) {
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
    if (still) lastTime = null;
    schedule();
  }

  function lookFromPointer(event) {
    const rect = root.getBoundingClientRect();
    const nx = ((event.clientX - rect.left) / rect.width) * 2 - 1;
    const ny = ((event.clientY - rect.top) / rect.height) * 2 - 1;
    const tanHalf = Math.tan(FOV / 2);
    look.targetYaw = clampYaw(Math.atan(nx * tanHalf * (rect.width / rect.height)));
    look.targetPitch = clampPitch(BASE_PITCH - Math.atan(ny * tanHalf));
  }

  function setSprintToggle(on) {
    touchSprint = on;
    if (sprintButton) sprintButton.setAttribute('aria-pressed', String(on));
  }

  const onButton = (event) => event.target instanceof Element && event.target.closest('button');
  const fromTouch = (event) => {
    if (event.pointerType === 'touch') {
      lastTouch = performance.now();
      return true;
    }
    return performance.now() - lastTouch < 1000 || !!event.sourceCapabilities?.firesTouchEvents;
  };

  if (!still) {
    root.addEventListener('pointerenter', (event) => {
      if (!fromTouch(event)) pointerInside = true;
    });
    root.addEventListener('pointermove', (event) => {
      noteInput();
      if (fromTouch(event)) {
        if (!touchDrag || event.pointerType !== 'touch') return;
        const dx = event.clientX - touchDrag.x;
        touchDrag.moved = Math.max(touchDrag.moved, Math.hypot(dx, event.clientY - touchDrag.y));
        if (touchDrag.moved > 8) jumpAim = null;
        look.targetYaw = clampYaw(touchDrag.yaw + dx * 0.3 * DEG);
        return;
      }
      if (onButton(event)) return;
      pointerInside = true;
      jumpAim = null;
      lookFromPointer(event);
    });
    root.addEventListener('pointerleave', (event) => {
      if (fromTouch(event)) return;
      pointerInside = false;
      look.targetYaw = 0;
      look.targetPitch = BASE_PITCH;
    });
    root.addEventListener('pointerdown', (event) => {
      noteInput();
      const touch = fromTouch(event);
      if (onButton(event)) return;
      if (event.pointerType === 'touch') {
        touchDrag = { x: event.clientX, y: event.clientY, time: performance.now(), yaw: look.targetYaw, moved: 0 };
        return;
      }
      if (!touch && event.button === 0) swing();
    });
    root.addEventListener('pointerup', (event) => {
      if (!fromTouch(event) || event.pointerType !== 'touch' || !touchDrag) return;
      if (touchDrag.moved < 8 && performance.now() - touchDrag.time < 300 && !onButton(event)) swing();
      touchDrag = null;
    });
    root.addEventListener('pointercancel', () => {
      touchDrag = null;
    });
    root.addEventListener('keydown', (event) => {
      if (event.target !== root) return;
      noteInput();
      const step = { ArrowLeft: [-6, 0], ArrowRight: [6, 0], ArrowUp: [0, 4], ArrowDown: [0, -4] }[event.key];
      if (step) {
        event.preventDefault();
        jumpAim = null;
        look.targetYaw = clampYaw(look.targetYaw + step[0] * DEG);
        look.targetPitch = clampPitch(look.targetPitch + step[1] * DEG);
      } else if (event.key === 'Enter') {
        event.preventDefault();
        swing();
      }
    });
    document.addEventListener('keydown', (event) => {
      if (event.code === 'ControlLeft' || event.code === 'ControlRight') {
        ctrlHeld = true;
        if (event.target === root || pointerInside) noteInput();
      }
      if (event.code !== 'Space') return;
      const target = event.target;
      if (target instanceof Element && target !== root && target.closest('button, a, input, textarea, select, [contenteditable]')) return;
      if (target === root || (pointerInside && visibleRatio >= 0.5)) {
        event.preventDefault();
        jump();
      }
    });
    document.addEventListener('keyup', (event) => {
      if (event.code === 'ControlLeft' || event.code === 'ControlRight') ctrlHeld = false;
    });
    window.addEventListener('blur', () => {
      ctrlHeld = false;
    });
    jumpButton?.addEventListener('click', jump);
    sprintButton?.addEventListener('click', () => {
      noteInput();
      setSprintToggle(!touchSprint);
    });
  }

  canvas.addEventListener('webglcontextlost', (event) => {
    event.preventDefault();
    cancelAnimationFrame(raf);
    raf = 0;
    goStatic();
  });
  new ResizeObserver(resize).observe(root);
  new ResizeObserver(resize).observe(reticle);
  new IntersectionObserver(
    ([entry]) => {
      onScreen = entry.isIntersecting;
      visibleRatio = entry.intersectionRatio;
      schedule();
    },
    { threshold: [0, 0.5, 1] },
  ).observe(root);
  document.addEventListener('visibilitychange', schedule);
  resize();
  schedule();
}

const worldRoot = document.querySelector('.world');
if (worldRoot) initWorld(worldRoot);
