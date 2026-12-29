// One night, from dusk to dawn: the scroll position moves the camera, the sky and the planets are the mod's own shaders.
import { SKY, MOON, PLANETS as PLANET_SHADERS } from './shaders.js';

const $ = (s, el = document) => el.querySelector(s), $$ = (s, el = document) => [...el.querySelectorAll(s)];
const calm = matchMedia('(prefers-reduced-motion: reduce)').matches;
const clamp = (v, a = 0, b = 1) => Math.min(b, Math.max(a, v));
const mix = (a, b, t) => a + (b - a) * t;
const ease = t => (t = clamp(t), t * t * (3 - 2 * t));
const span = (v, a, b) => clamp((v - a) / (b - a));
const rgb = hex => [1, 3, 5].map(i => parseInt(hex.slice(i, i + 2), 16) / 255);

// ---------------------------------------------------------------- content of the orbits (names as in the game)

const PLANETS = {
  combat: { look: 6, a: '#ff7a5c', b: '#ff9f6b', names: ['Viseur', 'Touches', 'Compteur de combo', 'Affichage de portée', 'Compteur de totems', "Mannequin d'entraînement"], on: [0, 3] },
  visuel: { look: 7, a: '#c98bff', b: '#ffa8c4', names: ['Zoom', 'Vue libre', 'Couteaux CS', 'Cosmétiques', 'Contour de bloc', 'Aurora'], on: [0, 2] },
  crystal: { look: 8, a: '#9a6bff', b: '#e08bff', names: ['Optimiseur de cristaux', 'HUD cristaux', 'Compteur de cristaux', 'Distance des cristaux', "Repérage d'obsidienne"], on: [1] },
  anchor: { look: 9, a: '#8a5cff', b: '#ffb45a', names: ["Optimiseur d'ancres", 'HUD ancres', "Compteur d'ancres", 'Alerte pierre lumineuse', "Visuels d'ancres"], on: [1, 3] },
  utilitaires: { look: 128, a: '#6f8dff', b: '#6fd2ff', names: ['Points de passage', 'Coordonnées', 'TPS', 'Durabilité', 'Chat amélioré', "Captures d'écran"], on: [1, 4] },
  hud: { look: 10, a: '#4f8bff', b: '#4fd8ff', names: ['FPS', 'Ping', 'Direction', 'Effets actifs', 'Horloge', 'Compteur d\'objets'], on: [0, 1] },
};
const NIGHT = { a: rgb('#8587ff'), b: rgb('#65c8f8') };
const DAWN = { a: rgb('#c584d8'), b: rgb('#ffab8f') };
const SCREEN_LIGHTS = [NIGHT, { a: rgb('#7f7bff'), b: rgb('#ff9a7a') }, { a: rgb('#9a7bff'), b: rgb('#8fa0ff') }, NIGHT, { a: rgb('#6f9bff'), b: rgb('#8fe0d0') }];

const orbit = $('.orbit');
const articles = $$('.planets article').map(el => {
  const def = PLANETS[el.dataset.planet];
  const sats = def.names.map((name, i) => {
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'sat';
    button.textContent = name;
    button.setAttribute('aria-pressed', def.on.includes(i));
    button.addEventListener('click', () => button.setAttribute('aria-pressed', button.getAttribute('aria-pressed') !== 'true'));
    orbit.append(button);
    return button;
  });
  return { el, sats, look: def.look, a: rgb(def.a), b: rgb(def.b) };
});

// ---------------------------------------------------------------- world maker

const maker = $('.maker'), seedInput = $('#seed');
const world = { seed: 7, look: 0, born: -9, dive: 0 };
const pop = () => { world.born = now(); };
function readWorld() {
  const text = seedInput.value.trim();
  let h = 7;
  for (const c of text) h = (h * 31 + c.codePointAt(0)) >>> 0;
  const kind = +maker.kind.value, mode = +maker.mode.value;
  world.seed = h % 1999;
  // Same numbers as Render2D.planet in the mod: kind + 16 * mode + 64 * villages + 128 * clouds.
  world.look = kind + 16 * mode + 64 + 128 * 2;
}
function now() { return performance.now() / 1000; }
readWorld();
maker.addEventListener('input', e => { readWorld(); if (e.target !== seedInput) pop(); else world.born = Math.max(world.born, now() - .45); });
$('#dice').addEventListener('click', () => { seedInput.value = String(Math.floor(Math.random() * 1e9)); readWorld(); pop(); });
maker.addEventListener('submit', e => {
  e.preventDefault();
  const next = $('#ecrans');
  if (calm || !gl) { next.scrollIntoView(); return; }
  if (!world.dive) world.dive = now();
  setTimeout(() => scrollTo({ top: next.offsetTop + innerHeight * .2, behavior: 'instant' }), 1150);
});

// ---------------------------------------------------------------- moon dial

const DISC = 8;
/** Outline of the lit part of a moon; lit goes from 0 (new) to 1 (full). */
function phase(lit, right) {
  const k = DISC * Math.abs(1 - 2 * lit), s = right ? 1 : 0;
  return `M10 2A${DISC} ${DISC} 0 0 ${s} 10 18A${k} ${DISC} 0 0 ${lit > .5 ? s : 1 - s} 10 2Z`;
}
const stops = $$('[data-moon]');
const dial = stops.map(section => {
  const a = document.createElement('a');
  a.href = '#' + section.id;
  a.innerHTML = `<svg viewBox="0 0 20 20" aria-hidden="true"><circle cx="10" cy="10" r="8" fill="rgba(12,14,32,.8)" stroke="rgba(220,226,255,.45)"/><path fill="#eef0ff"/></svg><span>${section.dataset.moon}</span>`;
  $('.dial').append(a);
  return { a, path: $('path', a), section, lit: -1 };
});

// ---------------------------------------------------------------- WebGL

const canvas = $('#scene');
const gl = canvas.getContext('webgl2', { alpha: false, antialias: false, powerPreference: 'high-performance' });
if (!gl) document.documentElement.classList.add('no-gl');

const FULL = `#version 300 es
out vec2 screen; void main() { vec2 v = vec2(gl_VertexID & 1, gl_VertexID >> 1); screen = vec2(v.x, 1.0 - v.y); gl_Position = vec4(v * 2.0 - 1.0, 0, 1); }`;
const QUAD = `#version 300 es
uniform vec4 box; uniform vec2 cell; uniform vec2 view; out vec2 texCoord0;
void main() { vec2 v = vec2(gl_VertexID & 1, gl_VertexID >> 1); vec2 p = (box.xy + (v * 2.0 - 1.0) * box.z) / view;
  gl_Position = vec4(p.x * 2.0 - 1.0, 1.0 - p.y * 2.0, 0, 1); texCoord0 = cell + v * 0.99999; }`;
// Stars that rush past while the camera travels: each one is a line, long when the camera is fast.
const RUSH = `#version 300 es
in vec4 star; uniform vec4 trip; uniform vec2 view; out float glow;
void main() { float z = fract(star.z - trip.x) + 0.02; float far = z + star.w * trip.y * (0.4 + z);
  vec2 p = star.xy / far; gl_Position = vec4(p.x * view.y / view.x, p.y, 0, 1);
  glow = (1.0 - star.w) * smoothstep(1.0, 0.75, z) * smoothstep(0.02, 0.12, z) * trip.z; gl_PointSize = trip.w * (1.0 + 1.6 * (1.0 - z)); }`;
const RUSH_F = `#version 300 es
precision highp float; in float glow; out vec4 c; void main() { c = vec4(0.86, 0.92, 1.0, glow); }`;
const FLY = `#version 300 es
in vec4 star; uniform vec4 trip; uniform vec2 view; out float glow;
void main() { float t = trip.x * (0.25 + star.z * 0.4) + star.w * 40.0; vec2 p = star.xy + vec2(sin(t) * 0.05 + sin(t * 0.37) * 0.07, cos(t * 0.8) * 0.035);
  p.y -= trip.y * 2.0; gl_Position = vec4(p, 0, 1); glow = trip.z * pow(0.5 + 0.5 * sin(t * 2.6), 3.0); gl_PointSize = trip.w * (5.0 + 9.0 * star.z); }`;
const FLY_F = `#version 300 es
precision highp float; in float glow; out vec4 c; void main() { float d = length(gl_PointCoord - 0.5) * 2.0; c = vec4(mix(vec3(1.0, 0.85, 0.45), vec3(1.0), smoothstep(0.35, 0.0, d)), glow * (exp(-d * d * 7.0) - 0.001)); }`;

const programs = {};
let target, targetTexture, W = 0, H = 0, dpr = 1, quality = .8;
const parallel = gl && gl.getExtension('KHR_parallel_shader_compile');
function build(name, vertex, fragment) {
  const p = gl.createProgram();
  for (const [type, text] of [[gl.VERTEX_SHADER, vertex], [gl.FRAGMENT_SHADER, fragment]]) {
    const s = gl.createShader(type);
    gl.shaderSource(s, text);
    gl.compileShader(s);
    gl.attachShader(p, s);
  }
  gl.bindAttribLocation(p, 0, 'star');
  gl.linkProgram(p);
  programs[name] = { p, ready: false, at: {} };
}
/** Makes a program current once the driver has finished compiling it, without ever waiting for it. */
function use(name) {
  const it = programs[name];
  if (!it.ready) {
    if (it.failed || parallel && !gl.getProgramParameter(it.p, parallel.COMPLETION_STATUS_KHR)) return false;
    if (!gl.getProgramParameter(it.p, gl.LINK_STATUS)) {
      it.failed = true;
      console.warn('Shader', name, gl.getProgramInfoLog(it.p), ...gl.getAttachedShaders(it.p).map(s => gl.getShaderInfoLog(s)));
      if (name === 'sky') document.documentElement.classList.add('no-gl');
      return false;
    }
    it.ready = true;
    it.since = now();
  }
  gl.useProgram(it.p);
  current = it;
  return true;
}
let current;
function set(name, ...v) {
  const at = current.at[name] ??= gl.getUniformLocation(current.p, name);
  gl['uniform' + v.length + 'f'](at, ...v);
}
let starArray, flyArray;
const STARS = 520, FLIES = 44;
function points(count, make) {
  const array = gl.createVertexArray(), buffer = gl.createBuffer();
  gl.bindVertexArray(array);
  gl.bindBuffer(gl.ARRAY_BUFFER, buffer);
  gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(Array.from({ length: count }, make).flat()), gl.STATIC_DRAW);
  gl.enableVertexAttribArray(0);
  gl.vertexAttribPointer(0, 4, gl.FLOAT, false, 0, 0);
  gl.bindVertexArray(null);
  return array;
}
function resize() {
  W = innerWidth;
  H = canvas.clientHeight || innerHeight;
  layout();
  if (!gl) return;
  dpr = Math.min(devicePixelRatio || 1, 1.5) * (quality < .5 ? .75 : 1);
  canvas.width = Math.round(W * dpr);
  canvas.height = Math.round(H * dpr);
  target ??= gl.createFramebuffer();
  targetTexture ??= gl.createTexture();
  gl.bindTexture(gl.TEXTURE_2D, targetTexture);
  gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, skyW(), skyH(), 0, gl.RGBA, gl.UNSIGNED_BYTE, null);
  gl.bindFramebuffer(gl.FRAMEBUFFER, target);
  gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, targetTexture, 0);
}
const skyW = () => Math.max(1, Math.round(canvas.width * quality)), skyH = () => Math.max(1, Math.round(canvas.height * quality));

if (gl) {
  build('sky', FULL, SKY);
  build('moon', QUAD, MOON);
  build('rush', RUSH, RUSH_F);
  build('fly', FLY, FLY_F);
  // In the order of the visit, so that each planet is compiled before the visitor reaches it.
  for (const kind of [6, 7, 8, 9, 0, 10, 1]) build('planet' + kind, QUAD, PLANET_SHADERS[kind]);
  starArray = points(STARS, () => {
    const a = Math.random() * 6.283, r = .12 + Math.random() * 1.1, z = Math.random();
    return [Math.cos(a) * r, Math.sin(a) * r, z, 0, Math.cos(a) * r, Math.sin(a) * r, z, 1];
  });
  flyArray = points(FLIES, () => [Math.random() * 2 - 1, -1 + Math.random() * .75, Math.random(), Math.random()]);
  canvas.addEventListener('webglcontextlost', () => document.documentElement.classList.add('no-gl'));
}

function drawSky(time, s) {
  gl.bindFramebuffer(gl.FRAMEBUFFER, target);
  gl.viewport(0, 0, skyW(), skyH());
  if (use('sky')) {
    set('time', time);
    set('lightA', ...s.a);
    set('lightB', ...s.b);
    set('strength', s.strength);
    set('radius', 1);
    set('moon', (s.moon.x - W / 2) / H, s.moon.y / H - s.lift);
    set('pan', s.pan);
    set('zoom', 0);
    set('lift', s.lift);
    gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
  }
  gl.bindFramebuffer(gl.READ_FRAMEBUFFER, target);
  gl.bindFramebuffer(gl.DRAW_FRAMEBUFFER, null);
  gl.blitFramebuffer(0, 0, skyW(), skyH(), 0, 0, canvas.width, canvas.height, gl.COLOR_BUFFER_BIT, gl.LINEAR);
  gl.bindFramebuffer(gl.FRAMEBUFFER, null);
  gl.viewport(0, 0, canvas.width, canvas.height);
}
function drawMoon(m, tint) {
  if (m.alpha < .01 || !use('moon')) return;
  set('view', W, H);
  set('box', m.x, m.y, m.r, 0);
  set('cell', 0, Math.round(m.lit * 1000));
  set('vertexColor', ...tint, m.alpha);
  gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
}
function drawPlanet(p) {
  const kind = p.look & 15;
  if (p.alpha < .01 || p.r < 1 || !use('planet' + (kind === 2 || kind === 3 ? 0 : kind))) return;
  const half = p.r * (kind === 7 || kind === 10 ? 2 : 1.25); // rings need room, as in planet.fsh
  const turn = Math.floor(((p.turn % 1) + 1) % 1 * 65536);
  set('view', W, H);
  set('box', p.x, p.y, half, 0);
  set('cell', p.seed, p.look);
  set('vertexColor', (turn >> 8) / 255, (turn & 255) / 255, 0, p.alpha * Math.min(1, (now() - current.since) / .6));
  gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
}

// ---------------------------------------------------------------- where everything is, for a scroll position

let box = {};
function layout() {
  for (const key of ['accueil', 'planetes', 'monde', 'ecrans', 'telecharger']) {
    const el = document.getElementById(key);
    box[key] = { top: el.getBoundingClientRect().top + scrollY, height: el.offsetHeight };
  }
  box.end = document.documentElement.scrollHeight - innerHeight;
}
const through = (key, y) => span(y, box[key].top, box[key].top + box[key].height - innerHeight);
const lerp3 = (p, q, t) => p.map((v, i) => mix(v, q[i], t));
const setLights = (s, to, t) => { s.a = lerp3(s.a, to.a, t); s.b = lerp3(s.b, to.b, t); };

let mouseX = 0, mouseY = 0, lookX = 0, lookY = 0;
if (!calm) addEventListener('pointermove', e => { if (e.pointerType === 'mouse') { mouseX = e.clientX / innerWidth - .5; mouseY = e.clientY / innerHeight - .5; } }, { passive: true });

const climbText = $('.climb-text'), hint = $('.hint'), frame = $('.frame'), shots = $$('.frame img'), captions = $$('figcaption p');
const ringlet = document.createElement('div');
ringlet.className = 'ringlet';
frame.append(ringlet);
const heroCopy = $('.hero-copy'), veil = $('#veil');
let orbitAngle = 0, orbitHeld = 0;
orbit.addEventListener('pointerover', () => { orbitHeld = 1; });
orbit.addEventListener('pointerout', () => { orbitHeld = 0; });

function place(y, t, dt) {
  const narrow = W < 861;
  const s = { a: NIGHT.a, b: NIGHT.b, planets: [], strength: 1.1 };
  const arrive = calm ? 1 : ease(t / 2.2);

  // Up from the lake to open sky, and back down for the end of the night.
  const start = box.accueil.height * .25, space = box.planetes.top;
  const up = ease(span(y, start, space));
  const down = ease(span(y, box.telecharger.top - H * 1.5, box.telecharger.top + H * .1));
  s.lift = 1.36 * up * (1 - down) - .02 * (1 - arrive);
  s.pan = .06 + y / H * .004 + lookX * .012;
  s.strength = 1.1 * arrive;
  s.travel = y / H * .16;

  const night = clamp(y / Math.max(1, box.telecharger.top));
  // The moon fills up during the night: a crescent like the logo at dusk, full at the end.
  const m = s.moon = {
    x: mix(W * (narrow ? .74 : .78), W * .5, down), y: H * (narrow ? .23 : .33), r: narrow ? H * .085 : Math.min(H * .19, W * .12),
    lit: mix(.16, 1, ease(night)), alpha: arrive,
  };
  const small = up * (1 - down);
  m.y = mix(mix(m.y, H * .11, small), H * .22, down) + (1 - arrive) * H * .16;
  m.r = mix(mix(m.r, H * .035, small), Math.min(H * .15, W * .24), down);
  m.x = mix(m.x, W * (narrow ? .86 : .5), small) - lookX * 26 * (1 - small);
  m.y -= lookY * 16 * (1 - small) + Math.max(0, y - box.telecharger.top); // stays behind with the last title
  m.alpha *= 1 - .999 * span(small, .86, 1);

  heroCopy.style.opacity = 1 - span(y, H * .25, H * .75);
  heroCopy.style.transform = `translateY(${y * -.12}px)`;
  const climb = span(y, H * .75, space - H * .05);
  climbText.style.opacity = ease(span(climb, .18, .42)) * (1 - ease(span(climb, .72, .95)));
  climbText.style.transform = `scale(${mix(.86, 1.12, climb)})`;

  // ---- the six planets
  const n = articles.length, u = (y - space) / (box.planetes.height - H) * (n - .12);
  if (!orbitHeld && !calm) orbitAngle += dt * .13;
  articles.forEach((it, i) => {
    const v = u - i, left = i % 2 === 0;
    const come = ease(span(v, -.42, .16)), go = v > .8 && i < n - 1 ? ((v - .8) / .5) ** 2 : i === n - 1 ? span(v, .86, 1.3) ** 2 : 0;
    const on = ease(span(v, -.02, .22)) * (1 - ease(span(v, .74, .9)));
    it.el.style.setProperty('--on', on.toFixed(3));
    it.el.style.visibility = on > .01 ? 'visible' : 'hidden';
    const alive = v > -.42 && v < 1.4;
    const R = narrow ? Math.min(H * .17, W * .27) : Math.min(H * .29, W * .152);
    const homeX = narrow ? W * .5 : W * (left ? .268 : .675), homeY = narrow ? H * .30 : H * .5;
    const p = {
      x: mix(W * .5 + (left ? W * .05 : -W * .05), homeX, come) + (left ? -1 : 1) * go * W * 1.1 - lookX * 22 * come,
      y: mix(H * .44, homeY, come) + go * H * .30 - lookY * 14 * come,
      r: R * (.012 + .988 * come ** 2.2) * (1 + go * 2.6), look: it.look, seed: 11 + it.look, turn: t / 130 + v * .22, alpha: alive ? span(v, -.42, -.3) * (1 - span(go, .5, 1.5)) : 0,
    };
    if (alive) s.planets.push(p);
    setLights(s, it, ease(span(v, -.35, .1)));

    // Its modules circle around it.
    const wide = narrow ? 1.36 : 1.42, count = it.sats.length;
    it.sats.forEach((sat, k) => {
      if (on < .02) { sat.style.visibility = 'hidden'; return; }
      const a = orbitAngle + k / count * 6.2832 + (1 - on) * 1.6, depth = Math.sin(a);
      const sx = p.x + Math.cos(a) * p.r * wide * (2 - on), sy = p.y + depth * p.r * 1.24 + Math.cos(a) * p.r * .2;
      sat.style.visibility = 'visible';
      sat.style.opacity = on * (.84 + .16 * depth);
      sat.style.pointerEvents = on < .5 ? 'none' : '';
      sat.style.transform = `translate(${sx.toFixed(1)}px, ${sy.toFixed(1)}px) scale(${(.9 + .14 * depth).toFixed(3)})`;
    });
  });
  hint.style.opacity = ease(span(u, .05, .25)) * (1 - ease(span(u, 1.6, 1.8)));

  // ---- the world being made
  const w = through('monde', y), wy = (y - box.monde.top) / H;
  if (wy > -1 && y < box.ecrans.top + H * .6) {
    const come = ease(span(wy, -.75, .12)), leave = ease(span(y, box.ecrans.top - H * .9, box.ecrans.top + H * .2));
    const born = t0 => { const k = clamp((now() - t0) / .75); return 1 - Math.exp(-7 * k) * Math.cos(11 * k) * (1 - k); };
    const dive = world.dive ? clamp((now() - world.dive) / 1.15) : 0, d3 = dive ** 3;
    const R = narrow ? Math.min(H * .145, W * .31) : Math.min(H * .36, W * .235);
    s.planets.push({
      x: mix(mix(W * 1.25, W * (narrow ? .5 : .72), come), W * .5, ease(dive)) - lookX * 26, y: mix(H * (narrow ? .19 : .5), H * .5, ease(dive)) - leave * H * .9 - lookY * 16,
      r: R * come * born(world.born) * (1 + d3 * 8), look: world.look, seed: world.seed, turn: t / 90 + wy * .12, alpha: come,
    });
    const mode = (world.look >> 4) & 3;
    setLights(s, mode === 1 ? { a: rgb('#ff6a55'), b: rgb('#ff9a6b') } : mode === 2 ? { a: rgb('#a58bff'), b: rgb('#ffd27a') } : NIGHT, come);
  }
  if (world.dive) {
    const k = (now() - world.dive) / 1.15;
    maker.style.opacity = 1 - ease(span(k, 0, .4));
    veil.style.opacity = k < 1 ? ease(span(k, .72, 1)) : 1 - ease(span(k, 1.12, 1.9));
    if (k > 1.95) { world.dive = 0; veil.style.opacity = 0; maker.style.opacity = ''; }
  }

  // ---- the screens, one eclipse after the other
  const count = shots.length, e = through('ecrans', y) * (count - .25), enter = ease(span(y, box.ecrans.top - H * .8, box.ecrans.top + H * .1));
  let ringSize = 0;
  shots.forEach((img, i) => {
    const k = i === 0 ? 1 : ease(span(e, i - .42, i));
    img.style.clipPath = i === 0 ? '' : `circle(${(k * 59).toFixed(2)}% at 50% 50%)`;
    img.style.visibility = k > 0 && (i === count - 1 || e < i + 1.01) ? 'visible' : 'hidden';
    img.style.scale = 1.12 - .12 * k;
    if (k > 0 && k < 1) ringSize = k;
    captions[i].style.opacity = ease(span(e, i - .2, i)) * (i === count - 1 ? 1 : 1 - ease(span(e, i + .62, i + .8)));
    if (y > box.ecrans.top - H && y < box.telecharger.top) setLights(s, SCREEN_LIGHTS[i], i === 0 ? enter : k);
  });
  // clip-path percentages refer to the diagonal divided by the square root of two.
  const reach = Math.hypot(frame.clientWidth, frame.clientHeight) / Math.SQRT2 * .59 * 2 * ringSize;
  ringlet.style.width = reach + 'px';
  ringlet.style.opacity = ringSize ? 1 : 0;
  if (!calm) frame.style.transform = `rotateX(${mix(34, 0, enter) - lookY * 3}deg) rotateY(${lookX * 4}deg) scale(${mix(.62, 1, enter)})`;

  setLights(s, DAWN, down * .85);
  return s;
}

// ---------------------------------------------------------------- page furniture

const clock = $('.clock time'), header = $('.top');
let lastY = scrollY;
function furniture(y) {
  const minutes = Math.round(mix(21 * 60, 29 * 60 + 58, clamp(y / Math.max(1, box.end))));
  const text = `${String(Math.floor(minutes / 60) % 24).padStart(2, '0')}:${String(minutes % 60).padStart(2, '0')}`;
  if (clock.textContent !== text) clock.textContent = text;
  let here = 0;
  dial.forEach((d, i) => { if (d.section.offsetTop <= y + H * .5) here = i; });
  dial.forEach((d, i) => {
    const lit = i === here ? 1 : Math.max(.08, .62 - .17 * Math.abs(i - here));
    d.shown = d.shown === undefined ? lit : d.shown + (lit - d.shown) * .12;
    if (Math.abs(d.shown - d.lit) > .003) { d.lit = d.shown; d.path.setAttribute('d', phase(d.lit, i > here)); }
    if (i === here) d.a.setAttribute('aria-current', 'true'); else d.a.removeAttribute('aria-current');
  });
}
addEventListener('scroll', () => {
  if (Math.abs(scrollY - lastY) < 6) return;
  header.classList.toggle('away', scrollY > lastY && scrollY > innerHeight * .5);
  lastY = scrollY;
}, { passive: true });

const seen = new IntersectionObserver(list => { for (const e of list) if (e.isIntersecting) { e.target.classList.add('in'); seen.unobserve(e.target); } }, { rootMargin: '0px 0px -12% 0px' });
$$('.reveal').forEach(el => seen.observe(el));

// ---------------------------------------------------------------- the loop

let smooth = scrollY, speed = 0, before = performance.now(), begun = 0, slow = 0;
function tick(ms) {
  requestAnimationFrame(tick);
  const raw = ms - before, dt = Math.min(.1, raw / 1000);
  before = ms;
  // The night begins when its sky is ready; the text does not wait for it.
  if (!begun && gl && use('sky')) { begun = ms; canvas.classList.add('lit'); }
  const previous = smooth;
  smooth = calm ? scrollY : smooth + (scrollY - smooth) * (1 - Math.exp(-dt * 9));
  if (Math.abs(scrollY - smooth) < .3 || world.dive) smooth = scrollY;
  speed += (Math.abs(smooth - previous) / H / Math.max(dt, .008) - speed) * .15;
  lookX += (mouseX - lookX) * .05;
  lookY += (mouseY - lookY) * .05;

  const t = calm ? 3 : begun ? (ms - begun) / 1000 : 0;
  const s = place(smooth, calm ? 9 : t, dt);
  furniture(smooth);
  if (!begun || document.documentElement.classList.contains('no-gl')) return;

  gl.disable(gl.BLEND);
  drawSky(t, s);
  gl.enable(gl.BLEND);
  gl.blendFuncSeparate(gl.SRC_ALPHA, gl.ONE, gl.ONE, gl.ONE);
  const outer = span(s.lift, .5, 1.2);
  if (outer > 0 && use('rush')) {
    set('trip', s.travel, calm || world.dive && now() - world.dive < 1 ? 0 : Math.min(.35, speed * .06), outer * .8, 1.3 * dpr);
    set('view', W, H);
    gl.bindVertexArray(starArray);
    gl.drawArrays(gl.LINES, 0, STARS * 2);
    gl.drawArrays(gl.POINTS, 0, STARS * 2);
    gl.bindVertexArray(null);
  }
  const low = 1 - span(s.lift, 0, .5);
  if (low > 0 && use('fly')) {
    set('trip', t, -s.lift, low * Math.min(1, t / 3) * .9, dpr);
    gl.bindVertexArray(flyArray);
    gl.drawArrays(gl.POINTS, 0, FLIES);
    gl.bindVertexArray(null);
  }
  gl.blendFuncSeparate(gl.SRC_ALPHA, gl.ONE_MINUS_SRC_ALPHA, gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
  drawMoon(s.moon, s.a);
  s.planets.sort((p, q) => p.r - q.r).forEach(drawPlanet);

  // Weak graphics cards draw the sky with fewer pixels instead of stuttering.
  if (t > 2 && raw < 250) {
    slow = raw > 24 ? slow + 1 : Math.max(0, slow - .5);
    if (slow > 24 && quality > .32) { quality *= .72; slow = 0; resize(); }
  }
}
resize();
addEventListener('resize', resize);
addEventListener('load', layout);
document.fonts?.ready.then(layout);
requestAnimationFrame(tick);
requestAnimationFrame(() => document.documentElement.classList.add('ready'));

// ---------------------------------------------------------------- latest release of the mod

fetch('https://api.github.com/repos/HeatzyV2/nocturne-client/releases?per_page=10', { headers: { Accept: 'application/vnd.github+json' } })
  .then(r => r.ok ? r.json() : Promise.reject(r.status))
  .then(list => {
    for (const release of list) {
      const jar = !release.draft && !release.prerelease && release.assets.find(a => /^nocturne-client-[\d.]+\+[\d.]+\.jar$/.test(a.name));
      if (!jar) continue;
      $$('[data-version]').forEach(el => { el.textContent = release.tag_name.replace(/^v/, ''); });
      $$('[data-size]').forEach(el => { el.textContent = `· ${Math.round(jar.size / 1048576)} Mo`; });
      $$('[data-jar]').forEach(el => { el.href = jar.browser_download_url; });
      return;
    }
  })
  .catch(() => {}); // the links already lead to the latest release page
