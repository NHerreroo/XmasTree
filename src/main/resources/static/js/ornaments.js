/**
 * Dibujo de adornos en SVG.
 *
 * Cada adorno se dibuja en un espacio de 100 × 100 unidades centrado en (0,0) y se escala a su "tamano".
 *
 * Seguridad (XSS): nunca se usa innerHTML. Los textos de los alumnos se insertan con textContent,
 * los colores solo se aplican si son hexadecimales válidos y las fotos solo si son enlaces https.
 */
export const SVG_NS = 'http://www.w3.org/2000/svg';
export const HEX_COLOR = /^#([0-9a-fA-F]{6}|[0-9a-fA-F]{3})$/;
export const HTTPS_URL = /^https:\/\/[^\s"'<>\\`]+$/;

const TYPES = ['bola', 'estrella', 'regalo', 'campana', 'baston', 'copo', 'corazon', 'calcetin', 'gorro', 'muneco', 'marco'];
const PATTERNS = ['liso', 'rayas', 'puntos', 'cuadros', 'zigzag'];
const SHAPES = ['redonda', 'cuadrada', 'corazon', 'estrella', 'hexagono'];
const ANIMATIONS = ['ninguna', 'balancear', 'girar', 'parpadear', 'latir', 'saltar'];

let uid = 0;

/** Crea un elemento SVG con atributos y, opcionalmente, lo añade a un padre. */
export function svgEl(tag, attrs = {}, parent = null) {
  const el = document.createElementNS(SVG_NS, tag);
  for (const [key, value] of Object.entries(attrs)) {
    if (value !== undefined && value !== null) el.setAttribute(key, String(value));
  }
  if (parent) parent.appendChild(el);
  return el;
}

/** Normaliza #abc → #aabbcc. Devuelve null si no es un color válido. */
export function normalizeHex(color) {
  if (typeof color !== 'string' || !HEX_COLOR.test(color.trim())) return null;
  let hex = color.trim().slice(1).toLowerCase();
  if (hex.length === 3) hex = hex.split('').map((c) => c + c).join('');
  return `#${hex}`;
}

/** Luminancia relativa (0 oscuro – 1 claro) de un color #rrggbb. */
export function luminance(hex) {
  const n = parseInt(hex.slice(1), 16);
  const [r, g, b] = [(n >> 16) & 255, (n >> 8) & 255, n & 255].map((v) => {
    const c = v / 255;
    return c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4;
  });
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

const onDark = (hex) => (luminance(hex) > 0.45 ? '#1f2a24' : '#ffffff');
const pick = (value, allowed, fallback) => (typeof value === 'string' && allowed.includes(value.trim().toLowerCase()) ? value.trim().toLowerCase() : fallback);
const shortText = (value, max) => (typeof value === 'string' && value.trim() ? [...value.trim()].slice(0, max).join('') : null);

/**
 * Convierte los datos de un adorno (del servidor o del editor del alumno) en valores seguros
 * y completos, aplicando los valores por defecto. En la vista previa los valores no válidos se ignoran.
 */
export function normalizeOrnament(d) {
  const color = normalizeHex(d.color) ?? '#9e9e9e';
  const tipo = pick(d.tipo, TYPES, 'bola');
  return {
    tipo,
    color,
    tamano: Number.isFinite(d.tamano) ? Math.min(70, Math.max(20, d.tamano)) : 40,
    colorSecundario: normalizeHex(d.colorSecundario),
    colorBorde: normalizeHex(d.colorBorde),
    patron: pick(d.patron, PATTERNS, 'liso'),
    forma: pick(d.forma, SHAPES, 'redonda'),
    foto: typeof d.foto === 'string' && HTTPS_URL.test(d.foto.trim()) ? d.foto.trim() : null,
    emoji: shortText(d.emoji, 8),
    letras: shortText(d.letras, 3),
    pegatinas: Array.isArray(d.pegatinas) ? d.pegatinas.map((p) => shortText(p, 8)).filter(Boolean).slice(0, 3) : [],
    brillo: d.brillo === true,
    animacion: pick(d.animacion, ANIMATIONS, 'ninguna'),
    rotacion: Number.isFinite(d.rotacion) ? Math.max(-45, Math.min(45, d.rotacion)) : 0,
    opacidad: Number.isFinite(d.opacidad) ? Math.max(0.3, Math.min(1, d.opacidad)) : 1,
  };
}

// --------------------------------------------------------------------------- piezas comunes

function starPoints(outer, inner, points = 5) {
  const pts = [];
  for (let i = 0; i < points * 2; i++) {
    const r = i % 2 === 0 ? outer : inner;
    const a = (Math.PI / points) * i - Math.PI / 2;
    pts.push(`${(Math.cos(a) * r).toFixed(1)},${(Math.sin(a) * r).toFixed(1)}`);
  }
  return pts.join(' ');
}

const HEXAGON = Array.from({ length: 6 }, (_, i) => {
  const a = (Math.PI / 3) * i - Math.PI / 2;
  return `${(Math.cos(a) * 48).toFixed(1)},${(Math.sin(a) * 48).toFixed(1)}`;
}).join(' ');

const HEART = 'M0,44 C-62,6 -46,-50 0,-20 C46,-50 62,6 0,44 Z';
const BELL = 'M0,-44 C-7,-44 -9,-40 -9,-36 C-28,-31 -33,-12 -33,8 C-33,22 -38,29 -45,35 L45,35 C38,29 33,22 33,8 C33,-12 28,-31 9,-36 C9,-40 7,-44 0,-44 Z';
const STOCKING = 'M-24,-38 H16 V10 C16,10 22,16 38,20 C54,24 52,48 30,48 H-6 C-24,48 -28,32 -24,18 Z';
const HAT = 'M-42,30 Q-30,-26 8,-40 Q34,-48 38,-28 Q18,-28 14,-6 Q10,14 42,30 Z';
const CANE = 'M14,46 L14,-16 A22,22 0 0,0 -30,-16';

/** Relleno principal: color liso o un patrón con el color secundario. */
function mainFill(body, ctx) {
  const { o } = ctx;
  if (o.patron === 'liso') return o.color;
  const sec = o.colorSecundario ?? (luminance(o.color) > 0.6 ? '#c62828' : '#ffffff');
  const id = `${ctx.id}-p`;
  const p = svgEl('pattern', { id, width: 16, height: 16, patternUnits: 'userSpaceOnUse' }, ctx.defs);
  svgEl('rect', { width: 16, height: 16, fill: o.color }, p);
  if (o.patron === 'rayas') {
    p.setAttribute('patternTransform', 'rotate(45)');
    svgEl('rect', { width: 7, height: 16, fill: sec }, p);
  } else if (o.patron === 'puntos') {
    svgEl('circle', { cx: 8, cy: 8, r: 3.4, fill: sec }, p);
  } else if (o.patron === 'cuadros') {
    svgEl('rect', { width: 8, height: 8, fill: sec }, p);
    svgEl('rect', { x: 8, y: 8, width: 8, height: 8, fill: sec }, p);
  } else if (o.patron === 'zigzag') {
    svgEl('polyline', { points: '0,11 4,5 8,11 12,5 16,11', fill: 'none', stroke: sec, 'stroke-width': 2.6 }, p);
  }
  return `url(#${id})`;
}

/** Pone la foto recortada con la silueta dada. Si la imagen no carga, se queda el color de fondo. */
function addPhoto(body, ctx, silhouette, [x, y, w, h]) {
  if (!ctx.o.foto) return;
  const id = `${ctx.id}-c`;
  const clip = svgEl('clipPath', { id }, ctx.defs);
  silhouette(clip, {});
  const img = svgEl('image', { x, y, width: w, height: h, preserveAspectRatio: 'xMidYMid slice', 'clip-path': `url(#${id})` }, body);
  img.addEventListener('error', () => img.remove());
  img.setAttribute('href', ctx.o.foto);
}

function addBorder(body, ctx, silhouette) {
  if (ctx.o.colorBorde) silhouette(body, { fill: 'none', stroke: ctx.o.colorBorde, 'stroke-width': 5, 'stroke-linejoin': 'round' });
}

/** Dibuja la silueta con relleno, foto y borde. */
function filledShape(body, ctx, silhouette, bounds) {
  silhouette(body, { fill: mainFill(body, ctx) });
  addPhoto(body, ctx, silhouette, bounds);
}

// --------------------------------------------------------------------------- tipos

const DRAW = {
  bola(body, ctx) {
    const sil = (p, a) => [svgEl('circle', { cx: 0, cy: 4, r: 46, ...a }, p)];
    svgEl('circle', { cx: 0, cy: -50, r: 5, fill: 'none', stroke: '#c9a23a', 'stroke-width': 3 }, body);
    svgEl('rect', { x: -11, y: -46, width: 22, height: 10, rx: 2, fill: '#d4af37' }, body);
    filledShape(body, ctx, sil, [-46, -42, 92, 92]);
    if (!ctx.o.foto) svgEl('ellipse', { cx: -16, cy: -12, rx: 11, ry: 8, fill: '#fff', opacity: 0.35 }, body);
    addBorder(body, ctx, sil);
  },

  estrella(body, ctx) {
    const pts = starPoints(52, 24);
    const sil = (p, a) => [svgEl('polygon', { points: pts, 'stroke-linejoin': 'round', ...a }, p)];
    filledShape(body, ctx, sil, [-52, -52, 104, 96]);
    addBorder(body, ctx, sil);
  },

  regalo(body, ctx) {
    const { o } = ctx;
    const sil = (p, a) => [svgEl('rect', { x: -42, y: -28, width: 84, height: 72, rx: 5, ...a }, p)];
    const ribbon = o.colorSecundario ?? (luminance(o.color) > 0.5 ? '#c62828' : '#f2c14e');
    filledShape(body, ctx, sil, [-42, -28, 84, 72]);
    svgEl('rect', { x: -7, y: -28, width: 14, height: 72, fill: ribbon }, body);
    svgEl('rect', { x: -42, y: 2, width: 84, height: 12, fill: ribbon }, body);
    svgEl('ellipse', { cx: -13, cy: -36, rx: 14, ry: 8, fill: ribbon, transform: 'rotate(-25 -13 -36)' }, body);
    svgEl('ellipse', { cx: 13, cy: -36, rx: 14, ry: 8, fill: ribbon, transform: 'rotate(25 13 -36)' }, body);
    svgEl('circle', { cx: 0, cy: -31, r: 6, fill: ribbon }, body);
    addBorder(body, ctx, sil);
  },

  campana(body, ctx) {
    const { o } = ctx;
    const sil = (p, a) => [svgEl('path', { d: BELL, ...a }, p)];
    svgEl('circle', { cx: 0, cy: 41, r: 9, fill: '#d4af37' }, body);
    filledShape(body, ctx, sil, [-45, -44, 90, 80]);
    const bow = o.colorSecundario ?? '#c62828';
    svgEl('path', { d: 'M0,-42 C-14,-58 -30,-50 -22,-40 C-16,-34 -6,-38 0,-42 Z', fill: bow }, body);
    svgEl('path', { d: 'M0,-42 C14,-58 30,-50 22,-40 C16,-34 6,-38 0,-42 Z', fill: bow }, body);
    svgEl('circle', { cx: 0, cy: -42, r: 5, fill: bow }, body);
    addBorder(body, ctx, sil);
  },

  baston(body, ctx) {
    const { o } = ctx;
    const base = o.colorSecundario ?? '#ffffff';
    const line = { d: CANE, fill: 'none', 'stroke-linecap': 'round', 'stroke-linejoin': 'round' };
    if (o.colorBorde) svgEl('path', { ...line, stroke: o.colorBorde, 'stroke-width': 21 }, body);
    svgEl('path', { ...line, stroke: base, 'stroke-width': 15 }, body);
    svgEl('path', { ...line, stroke: o.color, 'stroke-width': 15, 'stroke-dasharray': '9 10' }, body);
    medallion(body, ctx, 14, 22, 18);
  },

  copo(body, ctx) {
    const { o } = ctx;
    const arms = (stroke, width) => {
      const g = svgEl('g', { stroke, 'stroke-width': width, 'stroke-linecap': 'round', fill: 'none' }, body);
      for (let i = 0; i < 6; i++) {
        const arm = svgEl('g', { transform: `rotate(${i * 60})` }, g);
        svgEl('line', { x1: 0, y1: 0, x2: 0, y2: -48 }, arm);
        svgEl('polyline', { points: '-12,-38 0,-27 12,-38' }, arm);
        svgEl('polyline', { points: '-8,-20 0,-14 8,-20' }, arm);
      }
    };
    if (o.colorBorde) arms(o.colorBorde, 12);
    arms(o.color, 7);
    medallion(body, ctx, 0, 0, 20);
  },

  corazon(body, ctx) {
    const sil = (p, a) => [svgEl('path', { d: HEART, ...a }, p)];
    filledShape(body, ctx, sil, [-48, -40, 96, 84]);
    if (!ctx.o.foto) svgEl('ellipse', { cx: -20, cy: -14, rx: 9, ry: 6, fill: '#fff', opacity: 0.35, transform: 'rotate(-30 -20 -14)' }, body);
    addBorder(body, ctx, sil);
  },

  calcetin(body, ctx) {
    const sil = (p, a) => [svgEl('path', { d: STOCKING, ...a }, p)];
    filledShape(body, ctx, sil, [-28, -38, 80, 86]);
    svgEl('rect', { x: -28, y: -50, width: 48, height: 16, rx: 5, fill: ctx.o.colorSecundario ?? '#ffffff' }, body);
    addBorder(body, ctx, sil);
  },

  gorro(body, ctx) {
    const trim = ctx.o.colorSecundario ?? '#ffffff';
    const sil = (p, a) => [svgEl('path', { d: HAT, ...a }, p)];
    filledShape(body, ctx, sil, [-42, -46, 84, 76]);
    addBorder(body, ctx, sil);
    svgEl('rect', { x: -48, y: 24, width: 96, height: 18, rx: 9, fill: trim }, body);
    svgEl('circle', { cx: 38, cy: -30, r: 10, fill: trim }, body);
  },

  muneco(body, ctx) {
    const { o } = ctx;
    const sil = (p, a) => [
      svgEl('circle', { cx: 0, cy: 18, r: 30, ...a }, p),
      svgEl('circle', { cx: 0, cy: -26, r: 21, ...a }, p),
    ];
    filledShape(body, ctx, sil, [-30, -47, 60, 95]);
    if (!o.colorBorde && luminance(o.color) > 0.8) sil(body, { fill: 'none', stroke: '#cfd8dc', 'stroke-width': 2 });
    addBorder(body, ctx, sil);
    const ink = '#263238';
    svgEl('circle', { cx: -7, cy: -30, r: 3, fill: ink }, body);
    svgEl('circle', { cx: 7, cy: -30, r: 3, fill: ink }, body);
    svgEl('polygon', { points: '0,-24 16,-21 0,-18', fill: '#f57c00' }, body);
    svgEl('rect', { x: -22, y: -10, width: 44, height: 9, rx: 4, fill: o.colorSecundario ?? '#c62828' }, body);
    svgEl('rect', { x: 8, y: -4, width: 9, height: 20, rx: 3, fill: o.colorSecundario ?? '#c62828' }, body);
    [10, 22, 34].forEach((y) => svgEl('circle', { cx: 0, cy: y, r: 3, fill: ink }, body));
  },

  marco(body, ctx) {
    const { o } = ctx;
    const shape = (p, a) => {
      switch (o.forma) {
        case 'cuadrada': return [svgEl('rect', { x: -46, y: -46, width: 92, height: 92, rx: 8, ...a }, p)];
        case 'corazon': return [svgEl('path', { d: HEART, ...a }, p)];
        case 'estrella': return [svgEl('polygon', { points: starPoints(54, 28), 'stroke-linejoin': 'round', ...a }, p)];
        case 'hexagono': return [svgEl('polygon', { points: HEXAGON, ...a }, p)];
        default: return [svgEl('circle', { r: 48, ...a }, p)];
      }
    };
    const inner = (p, a) => shape(p, { transform: 'scale(0.78)', ...a });
    svgEl('line', { x1: 0, y1: -62, x2: 0, y2: -44, stroke: '#9e9e9e', 'stroke-width': 2 }, body);
    shape(body, { fill: mainFill(body, ctx) });
    inner(body, { fill: o.colorSecundario ?? '#fdf8ec' });
    addPhoto(body, ctx, inner, [-48, -48, 96, 96]);
    addBorder(body, ctx, shape);
  },
};

/** Para tipos sin superficie (copo, bastón) la foto va en un medallón redondo. */
function medallion(body, ctx, cx, cy, r) {
  if (!ctx.o.foto) return;
  const sil = (p, a) => [svgEl('circle', { cx, cy, r, ...a }, p)];
  sil(body, { fill: '#fff', stroke: ctx.o.colorBorde ?? ctx.o.color, 'stroke-width': 4 });
  addPhoto(body, ctx, sil, [cx - r, cy - r, r * 2, r * 2]);
}

function emojiText(parent, text, x, y, size) {
  const t = svgEl('text', { x, y, 'font-size': size, 'text-anchor': 'middle', 'dominant-baseline': 'central', class: 'orn-emoji' }, parent);
  t.textContent = text;
  return t;
}

// --------------------------------------------------------------------------- API

/** Posición, escala global del árbol y rotación propia del adorno. */
export function ornamentTransform(x, y, scale, rotacion) {
  return `translate(${x} ${y}) scale(${scale}) rotate(${rotacion})`;
}

/**
 * Crea el grupo SVG de un adorno.
 * Estructura: g.ornament (posición, rotación, opacidad) > g.ornament-anim (animación, brillo) > g.ornament-body (forma)
 */
export function createOrnament(data, { x = 0, y = 0, scale = 1 } = {}) {
  const o = normalizeOrnament(data);
  const ctx = { id: `orn${++uid}`, o };

  const root = svgEl('g', { class: 'ornament', transform: ornamentTransform(x, y, scale, o.rotacion) });
  if (o.opacidad < 1) root.setAttribute('opacity', o.opacidad);
  if (data.id) root.dataset.id = data.id;

  const anim = svgEl('g', { class: `ornament-anim anim-${o.animacion}` }, root);
  if (o.brillo) anim.style.filter = `drop-shadow(0 0 3px ${o.color}) drop-shadow(0 0 8px ${o.color})`;

  const body = svgEl('g', { class: 'ornament-body', transform: `scale(${(o.tamano / 100).toFixed(3)})` }, anim);
  ctx.defs = svgEl('defs', {}, body);
  DRAW[o.tipo](body, ctx);

  // Emoji, letras y pegatinas encima del adorno
  if (o.emoji) {
    if (o.tipo === 'muneco') {
      emojiText(body, o.emoji, 0, -52, 30); // como un sombrero sobre la cabeza
    } else {
      const corner = o.foto && o.tipo !== 'copo' && o.tipo !== 'baston';
      emojiText(body, o.emoji, corner ? 30 : 0, corner ? 30 : 6, corner ? 30 : 44);
    }
  }
  if (o.letras) {
    const centered = !o.emoji && !o.foto && !['copo', 'baston'].includes(o.tipo);
    const t = svgEl('text', {
      x: 0, y: centered ? 6 : 64, 'font-size': centered ? 32 : 22, 'font-weight': 700,
      'text-anchor': 'middle', 'dominant-baseline': 'central', class: 'orn-letters',
      fill: centered ? onDark(o.color) : '#1f2a24',
    }, body);
    t.textContent = o.letras;
  }
  const spots = [[-46, -40], [46, -40], [-46, 40]];
  o.pegatinas.forEach((p, i) => emojiText(body, p, spots[i][0], spots[i][1], 24));

  if (data.nombre) {
    const title = svgEl('title', {}, root);
    title.textContent = [data.nombre, data.mensaje, data.alumno ? `— ${data.alumno}` : null].filter(Boolean).join('\n');
  }
  return root;
}
