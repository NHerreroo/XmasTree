/** Utilidades compartidas por las dos páginas. */

/** Configuración enviada por el servidor (reglas y geometría), en data-config del <body>. */
export function readConfig() {
  return JSON.parse(document.body.dataset.config);
}

export const $ = (selector, root = document) => root.querySelector(selector);

/** Crea un elemento HTML con texto plano (nunca HTML). */
export function el(tag, { className, text, attrs } = {}, children = []) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined && text !== null) node.textContent = text;
  if (attrs) Object.entries(attrs).forEach(([k, v]) => node.setAttribute(k, v));
  children.forEach((c) => c && node.appendChild(c));
  return node;
}

/** Actualiza el indicador de conexión. */
export function setConnectionStatus(node, status) {
  const labels = { online: 'En directo', connecting: 'Conectando…', offline: 'Reconectando…' };
  node.dataset.status = status;
  node.querySelector('.status-label').textContent = labels[status] ?? status;
}

/** Cambia un número con una pequeña animación. */
export function setNumber(node, value) {
  const text = String(value);
  if (node.textContent === text) return;
  node.textContent = text;
  node.classList.remove('bump');
  void node.offsetWidth; // reinicia la animación
  node.classList.add('bump');
}

/** Identificador aleatorio (también funciona en http:// sin "contexto seguro", a diferencia de randomUUID). */
export function randomId() {
  const bytes = new Uint8Array(16);
  crypto.getRandomValues(bytes);
  return Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('');
}

export function prefersReducedMotion() {
  return window.matchMedia('(prefers-reduced-motion: reduce)').matches;
}
