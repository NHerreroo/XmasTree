import { readConfig, $, el, setConnectionStatus, setNumber } from './common.js';
import { TreeRenderer } from './tree-renderer.js';
import { startLiveTree } from './live-tree.js';

const config = readConfig();
const TYPE_INFO = Object.fromEntries(config.tipos.map((t) => [t.codigo, t]));
const FEED_SIZE = 8;

const stage = $('#tree-stage');
const tree = new TreeRenderer($('#tree'), config.geometria);
let teacherPassword = null;
let totalOrnaments = 0;
let totalStudents = 0;

// --------------------------------------------------------------------------- panel

function renderStats(s) {
  totalOrnaments = s.total;
  totalStudents = s.participantes;
  setNumber($('#stat-total'), s.total);
  setNumber($('#stat-participants'), s.participantes);
  $('#stat-last').textContent = s.ultimoAlumno ?? '—';
  $('#empty-hint').hidden = s.total > 0;
  if (s.conexiones !== undefined) {
    $('#connections').textContent = `${s.conexiones} ${s.conexiones === 1 ? 'pantalla' : 'pantallas'}`;
  }
}

function feedItem(o) {
  const swatch = el('span', { className: 'feed-swatch', attrs: { 'aria-hidden': 'true' } });
  swatch.style.backgroundColor = o.color;
  return el('li', { className: 'feed-item' }, [
    swatch,
    el('span', { className: 'feed-text' }, [
      el('strong', { text: o.alumno }),
      el('span', { text: ` · ${TYPE_INFO[o.tipo]?.emoji ?? ''} ${o.nombre}` }),
      o.mensaje ? el('span', { className: 'feed-msg', text: `“${o.mensaje}”` }) : null,
    ]),
  ]);
}

function rebuildFeed(list) {
  $('#feed').replaceChildren(...list.slice(-FEED_SIZE).reverse().map(feedItem));
}

function pushFeed(o) {
  const feed = $('#feed');
  feed.prepend(feedItem(o));
  while (feed.children.length > FEED_SIZE) feed.lastElementChild.remove();
}

// --------------------------------------------------------------------------- burbuja con el mensaje

let bubbleTimer = null;

function showBubble(id, ms = 4000) {
  const o = tree.data(id);
  const target = tree.element(id);
  if (!o || !target) return;
  $('#bubble-name').textContent = o.nombre;
  $('#bubble-message').textContent = o.mensaje ? `“${o.mensaje}”` : '';
  $('#bubble-message').hidden = !o.mensaje;
  $('#bubble-author').textContent = o.alumno;

  const bubble = $('#bubble');
  const stageRect = stage.getBoundingClientRect();
  const r = target.getBoundingClientRect();
  const x = r.left + r.width / 2 - stageRect.left;
  const above = r.top - stageRect.top;
  const below = above < 120;
  bubble.hidden = false;
  bubble.classList.toggle('is-below', below);
  bubble.style.left = `${Math.max(110, Math.min(stageRect.width - 110, x))}px`;
  bubble.style.top = `${below ? r.bottom - stageRect.top + 8 : above - 8}px`;

  clearTimeout(bubbleTimer);
  bubbleTimer = setTimeout(() => { bubble.hidden = true; }, ms);
}

$('#tree').addEventListener('click', (e) => {
  const g = e.target.closest('.ornament');
  if (g?.dataset.id) showBubble(g.dataset.id);
});

// --------------------------------------------------------------------------- tiempo real

const live = startLiveTree({
  onSnapshot: (state, { first }) => {
    tree.setScale(state.escala);
    tree.sync(state.adornos, { animateNew: !first });
    rebuildFeed(state.adornos);
  },
  onAdded: (o, evt) => {
    tree.setScale(evt.escala);
    tree.add(o, { animate: true });
    pushFeed(o);
    setTimeout(() => showBubble(o.id), 300);
  },
  onReset: () => {
    tree.clear();
    $('#feed').replaceChildren();
    $('#bubble').hidden = true;
  },
  onStats: (s) => {
    tree.setScale(s.escala);
    renderStats(s);
  },
  onStatus: (status) => setConnectionStatus($('#status'), status),
});

// --------------------------------------------------------------------------- pantalla completa

async function toggleFullscreen() {
  try {
    if (document.fullscreenElement) await document.exitFullscreen();
    else await document.documentElement.requestFullscreen();
  } catch {
    /* el navegador no lo permite: F11 */
  }
}
$('#btn-fullscreen').addEventListener('click', toggleFullscreen);
document.addEventListener('fullscreenchange', () => {
  const on = Boolean(document.fullscreenElement);
  document.body.classList.toggle('is-presenting', on);
  $('#btn-fullscreen').textContent = on ? 'Salir de pantalla completa' : 'Pantalla completa';
});

// --------------------------------------------------------------------------- vaciar el árbol (profesor)

const dialog = $('#teacher-dialog');
const passwordInput = $('#teacher-password');
const resetFeedback = $('#reset-feedback');

function showResetStep(step) {
  $('#reset-step-password').hidden = step !== 'password';
  $('#reset-step-confirm').hidden = step !== 'confirm';
}

function setResetFeedback(text, type = '') {
  resetFeedback.textContent = text;
  resetFeedback.dataset.type = type;
}

async function adminCall(path, password) {
  const res = await fetch(`/api/admin/${path}`, {
    method: 'POST',
    headers: { 'X-Teacher-Password': password, Accept: 'application/json' },
  });
  let body = {};
  try { body = await res.json(); } catch { /* sin cuerpo */ }
  return { ok: res.ok, status: res.status, message: body.mensaje ?? `Error ${res.status}` };
}

$('#btn-teacher').addEventListener('click', () => {
  showResetStep('password');
  setResetFeedback('');
  dialog.showModal();
});

$('#btn-reset-start').addEventListener('click', async () => {
  const password = passwordInput.value || teacherPassword;
  if (!password) {
    setResetFeedback('Escribe la contraseña del profesor.', 'error');
    passwordInput.focus();
    return;
  }
  try {
    const res = await adminCall('login', password);
    if (!res.ok) {
      setResetFeedback(res.message, 'error');
      return;
    }
    teacherPassword = password;
    passwordInput.value = '';
    $('#confirm-text').textContent = totalOrnaments
      ? `Se retirarán los ${totalOrnaments} adornos de ${totalStudents} alumnos. No se puede deshacer.`
      : 'El árbol ya está vacío. ¿Reiniciarlo igualmente?';
    setResetFeedback('');
    showResetStep('confirm');
  } catch {
    setResetFeedback('No se ha podido contactar con el servidor.', 'error');
  }
});

$('#btn-reset-cancel').addEventListener('click', () => {
  showResetStep('password');
  setResetFeedback('Cancelado. No se ha retirado ningún adorno.');
});

$('#btn-reset-confirm').addEventListener('click', async () => {
  const btn = $('#btn-reset-confirm');
  btn.disabled = true;
  try {
    const res = await adminCall('reset', teacherPassword);
    if (!res.ok && res.status === 401) teacherPassword = null;
    setResetFeedback(res.message, res.ok ? 'ok' : 'error');
    showResetStep('password');
    if (res.ok) live.resync();
  } catch {
    setResetFeedback('No se ha podido contactar con el servidor.', 'error');
  } finally {
    btn.disabled = false;
  }
});

document.addEventListener('keydown', (e) => {
  if (dialog.open || e.target.matches('input, textarea')) return;
  if (e.key === 'f' || e.key === 'F') toggleFullscreen();
});
