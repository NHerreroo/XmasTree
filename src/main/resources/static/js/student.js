import { readConfig, $, el, setConnectionStatus, setNumber, randomId } from './common.js';
import { createOrnament, normalizeHex, HTTPS_URL } from './ornaments.js';
import { TreeRenderer } from './tree-renderer.js';
import { startLiveTree } from './live-tree.js';

const config = readConfig();
const TYPES = config.tipos.map((t) => t.codigo);
const FIELDS = ['nombre', 'tipo', 'color', 'tamano', 'mensaje', 'colorSecundario', 'colorBorde', 'patron', 'forma',
  'foto', 'emoji', 'letras', 'pegatinas', 'brillo', 'animacion', 'rotacion', 'opacidad', 'posicion'];
const STORAGE = { name: 'xmas.studentName', draft: 'xmas.draft' };

/** Ejemplos que se van cargando al pulsar «Cargar ejemplo»: de sencillos a completos. */
const EXAMPLES = [
  { nombre: 'Mi bola navideña', tipo: 'bola', color: '#e53935', tamano: 40, mensaje: 'Bon Nadal!' },
  { nombre: 'Bola de rayas', tipo: 'bola', color: '#1e88e5', tamano: 45, colorSecundario: '#ffffff', patron: 'rayas', animacion: 'balancear' },
  { nombre: 'Estrella brillante', tipo: 'estrella', color: '#ffca28', tamano: 50, brillo: true, animacion: 'latir', posicion: 'arriba' },
  { nombre: 'Foto de la clase', tipo: 'marco', color: '#c62828', tamano: 60, forma: 'corazon', foto: 'https://picsum.photos/seed/navidad/300', mensaje: '¡Nuestra clase!' },
  { nombre: 'Señor Nieves', tipo: 'muneco', color: '#ffffff', tamano: 55, colorSecundario: '#2e7d32', emoji: '🎩', pegatinas: ['❄️', '⭐'] },
  { nombre: 'Gorro de Papá Noel', tipo: 'gorro', color: '#d32f2f', tamano: 45, rotacion: -15, animacion: 'balancear' },
  { nombre: 'Calcetín de regalos', tipo: 'calcetin', color: '#2e7d32', tamano: 50, patron: 'cuadros', colorSecundario: '#c62828', letras: 'ANA' },
  { nombre: 'Corazón de lunares', tipo: 'corazon', color: '#ec407a', tamano: 42, patron: 'puntos', colorBorde: '#ffffff', opacidad: 0.9 },
  { nombre: 'Regalo sorpresa', tipo: 'regalo', color: '#7b1fa2', tamano: 48, colorSecundario: '#ffd54f', emoji: '🎉', animacion: 'saltar', posicion: 'abajo' },
  { nombre: 'Copo que gira', tipo: 'copo', color: '#4fc3f7', tamano: 44, animacion: 'girar', brillo: true },
  {
    nombre: 'El adorno total', tipo: 'bola', color: '#00897b', tamano: 65, mensaje: 'Feliz Navidad, 2º B',
    colorSecundario: '#ffffff', colorBorde: '#004d40', patron: 'zigzag', foto: 'https://picsum.photos/seed/invierno/300',
    emoji: '🎄', letras: '2ºB', pegatinas: ['⭐', '🎁', '🔔'], brillo: true, animacion: 'balancear',
    rotacion: 10, opacidad: 1, posicion: 'centro',
  },
];

// --------------------------------------------------------------------------- elementos

const nameInput = $('#student-name');
const editor = $('#json-input');
const gutter = $('#gutter');
const editorStatus = $('#editor-status');
const feedback = $('#feedback');
const submitBtn = $('#btn-submit');
const previewSvg = $('#preview');
const checksList = $('#checks');

let exampleIndex = 0;
let submissionId = randomId();
let sending = false;
let syntaxErrorLine = null;

// --------------------------------------------------------------------------- análisis del JSON

/**
 * Intenta interpretar el texto del editor.
 * @returns {{ok: true, value: any} | {ok: false, empty?: boolean, message: string, line?: number, column?: number, hint?: string}}
 */
function parseJson(text) {
  const source = text.replace(/^\uFEFF/, '');
  if (!source.trim()) return { ok: false, empty: true, message: 'El editor está vacío. Escribe tu adorno o pulsa «Cargar ejemplo».' };
  try {
    return { ok: true, value: JSON.parse(source) };
  } catch (e) {
    const { line, column } = locateError(e.message, source);
    const where = line ? ` (línea ${line}${column ? `, columna ${column}` : ''})` : '';
    return { ok: false, message: `El JSON tiene un error de sintaxis${where}.`, line, column, hint: syntaxHint(source) };
  }
}

/** Saca línea y columna del mensaje de error del navegador (cada navegador lo dice distinto). */
function locateError(message, source) {
  const lc = /line (\d+) column (\d+)/i.exec(message);
  if (lc) return { line: Number(lc[1]), column: Number(lc[2]) };
  const pos = /position (\d+)/i.exec(message);
  if (pos) {
    const lines = source.slice(0, Number(pos[1])).split('\n');
    return { line: lines.length, column: lines[lines.length - 1].length + 1 };
  }
  return {};
}

/** Pistas para los errores más habituales. */
function syntaxHint(src) {
  if (/'[^'\n]*'/.test(src) && !/"[^"\n]*'[^"\n]*"/.test(src)) return 'En JSON los textos van entre comillas dobles ("), no simples (\').';
  if (/,\s*[}\]]/.test(src)) return 'Sobra una coma antes de cerrar } o ].';
  if (/[{,]\s*[A-Za-z_ñÑ][\wñÑ]*\s*:/.test(src)) return 'Los nombres de las propiedades deben ir entre comillas dobles, por ejemplo "color".';
  if (/("|\d|true|false|null|\])\s*\n\s*"/.test(src)) return 'Parece que falta una coma al final de alguna línea.';
  if (/[“”]/.test(src)) return 'Hay comillas “tipográficas”: usa comillas rectas (").';
  const count = (re) => (src.match(re) || []).length;
  if (count(/\[/g) !== count(/]/g)) return 'Los corchetes [ ] de la lista no están equilibrados.';
  if (count(/{/g) !== count(/}/g)) return count(/{/g) > count(/}/g) ? 'Falta cerrar una llave }.' : 'Sobra una llave }.';
  if (!src.trim().startsWith('{')) return 'El adorno debe empezar con { y terminar con }.';
  return 'Revisa comillas, comas y llaves.';
}

const EMOJI = /^(?:\p{Extended_Pictographic}|\p{Emoji_Modifier}|[\u{1F1E6}-\u{1F1FF}]|\u200D|\uFE0F|\u20E3)+$/u;
const isEmoji = (v) => typeof v === 'string' && v.trim() !== '' && v.trim().length <= 16 && EMOJI.test(v.trim());
const unsafe = (v) => /[<>\u0000-\u001f\u007f]/.test(v) || /javascript\s*:/i.test(v);
const str = (v) => typeof v === 'string';
const has = (v) => v !== undefined && v !== null && !(str(v) && v.trim() === '');
const oneOf = (v, list) => str(v) && list.includes(v.trim().toLowerCase());

/** Comprobaciones campo a campo (las mismas reglas que valida el servidor). */
function checkFields(obj) {
  const checks = [];
  const add = (field, ok, msg, extra = {}) => checks.push({ field, ok, msg, ...extra });

  // Obligatorios
  const n = obj.nombre;
  add('nombre', str(n) && n.trim() !== '' && n.trim().length <= config.nombreMax && !unsafe(n),
    !str(n) || !n.trim() ? 'obligatorio (texto)' : n.trim().length > config.nombreMax ? `máx. ${config.nombreMax} caracteres` : unsafe(n) ? 'sin < > ni HTML' : n.trim());
  add('tipo', oneOf(obj.tipo, TYPES), oneOf(obj.tipo, TYPES) ? obj.tipo.trim().toLowerCase() : `obligatorio: ${TYPES.join(', ')}`);
  add('color', str(obj.color) && normalizeHex(obj.color) !== null, normalizeHex(obj.color) ?? 'obligatorio, hexadecimal como "#ff0000"', { color: normalizeHex(obj.color) });
  const t = obj.tamano;
  add('tamano', Number.isInteger(t) && t >= config.tamanoMin && t <= config.tamanoMax,
    Number.isInteger(t) && t >= config.tamanoMin && t <= config.tamanoMax ? String(t) : str(t) ? 'número sin comillas' : `obligatorio, entero entre ${config.tamanoMin} y ${config.tamanoMax}`);

  // Opcionales: solo se muestran si aparecen en el JSON
  const opt = (field, ok, okMsg, badMsg, extra) => {
    if (has(obj[field])) add(field, ok, ok ? okMsg : badMsg, extra);
  };
  const m = obj.mensaje;
  opt('mensaje', str(m) && m.trim().length <= config.mensajeMax && !unsafe(m), `${str(m) ? m.trim().length : 0}/${config.mensajeMax} caracteres`,
    !str(m) ? 'debe ser texto' : unsafe(m) ? 'sin < > ni HTML' : `máx. ${config.mensajeMax} caracteres`);
  opt('colorSecundario', normalizeHex(obj.colorSecundario) !== null, normalizeHex(obj.colorSecundario), 'hexadecimal como "#ffffff"', { color: normalizeHex(obj.colorSecundario) });
  opt('colorBorde', normalizeHex(obj.colorBorde) !== null, normalizeHex(obj.colorBorde), 'hexadecimal como "#000000"', { color: normalizeHex(obj.colorBorde) });
  opt('patron', oneOf(obj.patron, config.patrones), String(obj.patron).toLowerCase(), `uno de: ${config.patrones.join(', ')}`);
  if (has(obj.forma)) {
    const marco = str(obj.tipo) && obj.tipo.trim().toLowerCase() === 'marco';
    add('forma', marco && oneOf(obj.forma, config.formas), marco ? (oneOf(obj.forma, config.formas) ? obj.forma.toLowerCase() : `uno de: ${config.formas.join(', ')}`) : 'solo con "tipo": "marco"');
  }
  opt('foto', str(obj.foto) && HTTPS_URL.test(obj.foto.trim()) && obj.foto.length <= config.fotoMax, 'enlace https correcto', 'enlace que empiece por https://');
  opt('emoji', isEmoji(obj.emoji), str(obj.emoji) ? obj.emoji.trim() : '', 'un solo emoji, como "🎅"');
  opt('letras', str(obj.letras) && /^[\p{L}\p{N}ºª!?¡¿.#+-]{1,3}$/u.test(obj.letras.trim()), str(obj.letras) ? obj.letras.trim() : '', '1 a 3 letras o números, sin espacios');
  if (has(obj.pegatinas)) {
    const p = obj.pegatinas;
    const ok = Array.isArray(p) && p.length <= config.pegatinasMax && p.every(isEmoji);
    add('pegatinas', ok, ok ? p.join(' ') : !Array.isArray(p) ? 'lista entre corchetes: ["⭐", "🎄"]' : p.length > config.pegatinasMax ? `máx. ${config.pegatinasMax} emojis` : 'cada pegatina debe ser un emoji');
  }
  opt('brillo', typeof obj.brillo === 'boolean', String(obj.brillo), 'true o false (sin comillas)');
  opt('animacion', oneOf(obj.animacion, config.animaciones), String(obj.animacion).toLowerCase(), `una de: ${config.animaciones.join(', ')}`);
  const r = obj.rotacion;
  opt('rotacion', Number.isInteger(r) && r >= config.rotacionMin && r <= config.rotacionMax, `${r}°`, `entero entre ${config.rotacionMin} y ${config.rotacionMax}`);
  const o = obj.opacidad;
  opt('opacidad', typeof o === 'number' && o >= 0.3 && o <= 1, String(o), 'número entre 0.3 y 1.0');
  opt('posicion', oneOf(obj.posicion, config.posiciones), String(obj.posicion).toLowerCase(), `una de: ${config.posiciones.join(', ')}`);

  Object.keys(obj).filter((k) => !FIELDS.includes(k)).forEach((k) => add(k, false, 'propiedad no permitida'));
  return checks;
}

// --------------------------------------------------------------------------- editor

function updateGutter() {
  const lines = editor.value.split('\n').length;
  gutter.replaceChildren(...Array.from({ length: lines }, (_, i) =>
    el('span', { text: String(i + 1), className: syntaxErrorLine === i + 1 ? 'gutter-error' : undefined })));
  gutter.scrollTop = editor.scrollTop;
}

function setEditorStatus(state, text) {
  editorStatus.dataset.state = state;
  editorStatus.textContent = text;
}

let analyzeTimer;
function onEditorChange() {
  localStorage.setItem(STORAGE.draft, editor.value);
  clearTimeout(analyzeTimer);
  analyzeTimer = setTimeout(analyze, 200);
  updateGutter();
}

function analyze() {
  const result = parseJson(editor.value);
  syntaxErrorLine = null;
  if (result.empty) {
    setEditorStatus('empty', 'Escribe tu JSON o pulsa «Cargar ejemplo». Ctrl + Enter lo envía.');
    renderPreview(null, []);
  } else if (!result.ok) {
    syntaxErrorLine = result.line ?? null;
    setEditorStatus('error', `${result.message} ${result.hint ?? ''}`);
    renderPreview(null, []);
  } else if (typeof result.value !== 'object' || result.value === null || Array.isArray(result.value)) {
    setEditorStatus('error', 'El adorno debe ser un objeto JSON entre llaves { }.');
    renderPreview(null, []);
  } else {
    const checks = checkFields(result.value);
    const bad = checks.filter((c) => !c.ok).length;
    setEditorStatus(bad ? 'warn' : 'ok', bad ? `Sintaxis correcta, pero ${bad === 1 ? 'hay 1 campo' : `hay ${bad} campos`} por revisar.` : 'JSON correcto. Listo para añadir.');
    renderPreview(result.value, checks);
  }
  updateGutter();
}

editor.addEventListener('input', onEditorChange);
editor.addEventListener('scroll', () => { gutter.scrollTop = editor.scrollTop; });
editor.addEventListener('keydown', (e) => {
  if (e.key === 'Tab' && !e.shiftKey) {
    e.preventDefault();
    editor.setRangeText('  ', editor.selectionStart, editor.selectionEnd, 'end');
    onEditorChange();
  } else if (e.key === 'Enter' && (e.ctrlKey || e.metaKey)) {
    e.preventDefault();
    submit();
  }
});

// --------------------------------------------------------------------------- vista previa

function renderPreview(obj, checks) {
  previewSvg.replaceChildren();
  checksList.replaceChildren();
  const name = $('#preview-name');
  const message = $('#preview-message');

  if (!obj) {
    name.textContent = 'Tu adorno aparecerá aquí';
    message.textContent = '';
    const ghost = createOrnament({ tipo: 'bola', color: '#dfe5e0', tamano: 70 });
    previewSvg.appendChild(ghost);
    return;
  }
  // En la vista previa se amplía para que se vean los detalles; el tamaño real se ve en el árbol
  const g = createOrnament(obj);
  const size = Number.isInteger(obj.tamano) ? Math.min(70, Math.max(20, obj.tamano)) : 40;
  g.setAttribute('transform', `${g.getAttribute('transform')} scale(${(70 / size).toFixed(3)})`);
  previewSvg.appendChild(g);

  name.textContent = str(obj.nombre) && obj.nombre.trim() ? obj.nombre.trim() : 'Sin nombre';
  message.textContent = str(obj.mensaje) ? obj.mensaje.trim() : '';

  checks.forEach((c) => {
    const li = el('li', { className: `check ${c.ok ? 'is-ok' : 'is-bad'}` }, [
      el('span', { className: 'check-icon', text: c.ok ? '✓' : '✗', attrs: { 'aria-hidden': 'true' } }),
      el('code', { className: 'check-field', text: c.field }),
      el('span', { className: 'check-msg', text: c.msg ?? '' }),
    ]);
    if (c.color) {
      const swatch = el('span', { className: 'swatch', attrs: { 'aria-hidden': 'true' } });
      swatch.style.backgroundColor = c.color;
      li.appendChild(swatch);
    }
    checksList.appendChild(li);
  });
}

// --------------------------------------------------------------------------- mensajes

function showFeedback(type, title, details = []) {
  feedback.hidden = false;
  feedback.className = `feedback feedback--${type}`;
  const children = [el('p', { className: 'feedback-title', text: title })];
  if (details.length) {
    children.push(el('ul', { className: 'feedback-list' }, details.map((d) => el('li', {}, [
      d.campo ? el('code', { text: d.campo }) : null,
      el('span', { text: d.mensaje }),
    ]))));
  }
  feedback.replaceChildren(...children);
}

function showParseError(result) {
  showFeedback('error', result.message, result.hint ? [{ mensaje: `Pista: ${result.hint}` }] : []);
  if (result.line) {
    const lines = editor.value.split('\n');
    const start = lines.slice(0, result.line - 1).reduce((acc, l) => acc + l.length + 1, 0);
    editor.focus();
    editor.setSelectionRange(start, start + (lines[result.line - 1]?.length ?? 0));
  }
}

async function readError(res) {
  try {
    const body = await res.json();
    return { message: body.mensaje ?? `Error ${res.status}`, details: body.errores ?? [] };
  } catch {
    return { message: `El servidor ha respondido con un error (${res.status}).`, details: [] };
  }
}

/** Comprueba la sintaxis localmente; devuelve el objeto o null (y muestra el error). */
function parsedObjectOrShowError() {
  const result = parseJson(editor.value);
  if (!result.ok) {
    if (result.empty) showFeedback('info', result.message);
    else showParseError(result);
    return null;
  }
  if (typeof result.value !== 'object' || result.value === null || Array.isArray(result.value)) {
    showFeedback('error', 'El adorno debe ser un objeto JSON entre llaves { }.');
    return null;
  }
  return result.value;
}

// --------------------------------------------------------------------------- acciones

$('#btn-example').addEventListener('click', () => {
  editor.value = JSON.stringify(EXAMPLES[exampleIndex % EXAMPLES.length], null, 2);
  exampleIndex++;
  onEditorChange();
  analyze();
  feedback.hidden = true;
});

$('#btn-format').addEventListener('click', () => {
  const obj = parsedObjectOrShowError();
  if (!obj) return;
  editor.value = JSON.stringify(obj, null, 2);
  onEditorChange();
  feedback.hidden = true;
});

$('#btn-validate').addEventListener('click', async () => {
  if (!parsedObjectOrShowError()) return;
  const btn = $('#btn-validate');
  btn.disabled = true;
  try {
    // Se envía el texto tal cual: el servidor es quien decide si el JSON es válido.
    const res = await fetch('/api/ornaments/validate', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
      body: editor.value,
    });
    if (res.ok) {
      showFeedback('success', (await res.json()).mensaje);
    } else {
      const err = await readError(res);
      showFeedback('error', err.message, err.details);
    }
  } catch {
    showFeedback('error', 'No se ha podido contactar con el servidor. Comprueba la conexión.');
  } finally {
    btn.disabled = false;
  }
});

submitBtn.addEventListener('click', submit);

async function submit() {
  if (sending) return;
  const alumno = nameInput.value.trim();
  if (!alumno) {
    showFeedback('error', 'Escribe tu nombre antes de añadir el adorno.');
    nameInput.focus();
    return;
  }
  if (!parsedObjectOrShowError()) return;

  sending = true;
  submitBtn.disabled = true;
  $('.btn-text', submitBtn).textContent = 'Enviando…';
  try {
    // El JSON del alumno se envía tal cual lo ha escrito (no re-serializado),
    // para que el servidor aplique exactamente sus reglas (tipos, propiedades repetidas...).
    const body = `{"alumno":${JSON.stringify(alumno)},"envioId":"${submissionId}","adorno":${editor.value.replace(/^\uFEFF/, '')}}`;
    const res = await fetch('/api/ornaments', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
      body,
    });
    if (res.ok) {
      const data = await res.json();
      submissionId = randomId();
      showFeedback(data.repetido ? 'info' : 'success', data.mensaje,
        data.repetido ? [] : [{ mensaje: 'Escribe un JSON nuevo para crear otro adorno.' }]);
      // El adorno ya está colgado: se vacía el editor para empezar uno nuevo
      editor.value = '';
      onEditorChange();
      analyze();
      if (!live.connected) live.resync();
    } else {
      const err = await readError(res);
      submissionId = randomId();
      showFeedback('error', err.message, err.details);
    }
  } catch {
    // Error de red: se mantiene el mismo envioId para que reintentar no duplique el adorno.
    showFeedback('error', 'No se ha podido contactar con el servidor. Comprueba la conexión y vuelve a intentarlo.');
  } finally {
    setTimeout(() => {
      sending = false;
      submitBtn.disabled = false;
      $('.btn-text', submitBtn).textContent = 'Añadir al árbol';
    }, 800);
  }
}

// --------------------------------------------------------------------------- mini árbol en directo

const miniTree = new TreeRenderer($('#mini-tree'), config.geometria);

const live = startLiveTree({
  onSnapshot: (state, { first }) => {
    miniTree.setScale(state.escala);
    miniTree.sync(state.adornos, { animateNew: !first });
  },
  onAdded: (o, evt) => {
    miniTree.setScale(evt.escala);
    miniTree.add(o, { animate: true });
  },
  onReset: () => miniTree.clear(),
  onStats: (s) => {
    miniTree.setScale(s.escala);
    setNumber($('#stat-total'), s.total);
    setNumber($('#stat-participants'), s.participantes);
    $('#stat-last').textContent = s.ultimoAlumno ?? '—';
  },
  onStatus: (status) => setConnectionStatus($('#status'), status),
});

// --------------------------------------------------------------------------- arranque

nameInput.value = localStorage.getItem(STORAGE.name) ?? '';
nameInput.addEventListener('input', () => localStorage.setItem(STORAGE.name, nameInput.value.trim()));
editor.value = localStorage.getItem(STORAGE.draft) ?? '';
analyze();
if (!nameInput.value) nameInput.focus();
