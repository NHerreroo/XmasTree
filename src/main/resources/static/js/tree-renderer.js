import { svgEl, createOrnament, ornamentTransform, normalizeOrnament } from './ornaments.js';

const TIER_COLORS = ['#3d8b5a', '#327a4d', '#2a6a42'];

/**
 * Dibuja un árbol plano y sencillo dentro de un <svg> y gestiona sus adornos.
 * La geometría llega del servidor (la misma que usa para colocar los adornos).
 */
export class TreeRenderer {
  /**
   * @param {SVGSVGElement} svg
   * @param {{width:number,height:number,centerX:number,minY:number,tiers:{apexY:number,baseY:number,halfWidth:number}[]}} geometry
   */
  constructor(svg, geometry) {
    this.svg = svg;
    this.geo = geometry;
    this.items = new Map(); // id -> {data, el}
    this.scale = 1; // escala global: el servidor la reduce cuando el árbol se llena
    svg.setAttribute('viewBox', `0 0 ${geometry.width} ${geometry.height}`);
    svg.setAttribute('preserveAspectRatio', 'xMidYMid meet');
    svg.classList.add('tree-svg');
    svg.replaceChildren();
    this.#drawTree();
  }

  get count() {
    return this.items.size;
  }

  has(id) {
    return this.items.has(id);
  }

  /** Cuelga un adorno (si no estaba ya). */
  add(data, { animate = true } = {}) {
    if (this.items.has(data.id)) return this.items.get(data.id).el;
    const el = createOrnament(data, { x: data.x, y: data.y, scale: this.scale });
    if (animate) el.classList.add('is-new');
    this.ornamentLayer.appendChild(el);
    this.items.set(data.id, { data, el });
    return el;
  }

  /** Quita todos los adornos. */
  clear() {
    for (const { el } of this.items.values()) el.remove();
    this.items.clear();
  }

  /** Deja el árbol exactamente con la lista dada (añade los que faltan y quita los que sobran). */
  sync(list, { animateNew = false } = {}) {
    const wanted = new Set(list.map((o) => o.id));
    for (const [id, { el }] of this.items) {
      if (!wanted.has(id)) {
        el.remove();
        this.items.delete(id);
      }
    }
    list.forEach((o) => this.add(o, { animate: animateNew }));
  }

  element(id) {
    return this.items.get(id)?.el ?? null;
  }

  data(id) {
    return this.items.get(id)?.data ?? null;
  }

  /** Cambia la escala de todos los adornos (cuando el árbol se llena, se encogen para que quepan más). */
  setScale(scale) {
    if (!Number.isFinite(scale) || scale <= 0 || scale === this.scale) return;
    this.scale = scale;
    for (const { data, el } of this.items.values()) {
      el.setAttribute('transform', ornamentTransform(data.x, data.y, scale, normalizeOrnament(data).rotacion));
    }
  }

  #drawTree() {
    const { centerX: cx, tiers } = this.geo;
    const bottom = tiers[tiers.length - 1].baseY;
    const root = svgEl('g', { class: 'tree' }, this.svg);

    svgEl('ellipse', { cx, cy: bottom + 58, rx: 230, ry: 12, class: 'tree-ground' }, root);
    svgEl('rect', { x: cx - 30, y: bottom - 6, width: 60, height: 64, rx: 4, class: 'tree-trunk' }, root);

    [...tiers].reverse().forEach((t, i) => {
      const color = TIER_COLORS[(tiers.length - 1 - i) % TIER_COLORS.length];
      svgEl('polygon', {
        points: `${cx},${t.apexY} ${cx + t.halfWidth},${t.baseY} ${cx - t.halfWidth},${t.baseY}`,
        fill: color, 'stroke-linejoin': 'round', stroke: color, 'stroke-width': 10,
      }, root);
    });

    // Estrella
    const pts = [];
    for (let i = 0; i < 10; i++) {
      const r = i % 2 === 0 ? 34 : 14;
      const a = (Math.PI / 5) * i - Math.PI / 2;
      pts.push(`${(cx + Math.cos(a) * r).toFixed(1)},${(tiers[0].apexY - 8 + Math.sin(a) * r).toFixed(1)}`);
    }
    svgEl('polygon', { points: pts.join(' '), class: 'tree-star', 'stroke-linejoin': 'round' }, root);

    this.ornamentLayer = svgEl('g', { class: 'ornament-layer' }, root);
  }
}
