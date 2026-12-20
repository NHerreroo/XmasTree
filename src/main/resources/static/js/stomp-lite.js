/**
 * Cliente STOMP 1.2 mínimo sobre WebSocket nativo (sin librerías externas).
 *
 * - Se reconecta solo, con espera creciente (1 s, 2 s, 4 s... hasta 15 s).
 * - Usa heartbeats para detectar conexiones "muertas" (wifi caída, portátil suspendido).
 * - Al reconectar vuelve a suscribirse y avisa con onConnect para que la página se resincronice.
 *
 * Solo implementa lo que necesita la aplicación: CONNECT, SUBSCRIBE, MESSAGE, ERROR y heartbeats.
 */
const NULL = '\u0000';

export class StompLite {
  /**
   * @param {string} url  URL ws:// o wss:// del endpoint
   * @param {{heartbeatMs?: number, onConnect?: Function, onDisconnect?: Function, debug?: boolean}} options
   */
  constructor(url, options = {}) {
    this.url = url;
    this.heartbeatMs = options.heartbeatMs ?? 10000;
    this.onConnect = options.onConnect ?? (() => {});
    this.onDisconnect = options.onDisconnect ?? (() => {});
    this.debug = options.debug ?? false;

    this.subscriptions = new Map(); // id -> {destination, callback}
    this.nextId = 0;
    this.connected = false;
    this.stopped = true;
    this.attempt = 0;
    this.buffer = '';
    this.timers = {};
  }

  /** Abre la conexión (y la mantiene abierta hasta llamar a disconnect). */
  connect() {
    this.stopped = false;
    this.#open();
    window.addEventListener('online', () => this.#reconnectNow());
    document.addEventListener('visibilitychange', () => {
      if (document.visibilityState === 'visible' && !this.connected) this.#reconnectNow();
    });
  }

  disconnect() {
    this.stopped = true;
    this.#clearTimers();
    if (this.ws) this.ws.close(1000, 'bye');
  }

  /** Se suscribe a un destino. Si aún no hay conexión, se suscribirá al conectar. */
  subscribe(destination, callback) {
    const id = `sub-${this.nextId++}`;
    this.subscriptions.set(id, { destination, callback });
    if (this.connected) this.#sendSubscribe(id, destination);
    return id;
  }

  // ------------------------------------------------------------------ interno

  #open() {
    this.#clearTimers();
    this.buffer = '';
    if (this.ws && this.ws.readyState <= WebSocket.OPEN) {
      const old = this.ws;
      this.ws = null; // su onclose ya no hará nada
      old.close();
    }
    let ws;
    try {
      ws = new WebSocket(this.url);
    } catch (e) {
      this.#log('No se pudo abrir el WebSocket', e);
      this.#scheduleReconnect();
      return;
    }
    this.ws = ws;

    ws.onopen = () => {
      this.#transmit('CONNECT', {
        'accept-version': '1.2',
        host: location.hostname,
        'heart-beat': `${this.heartbeatMs},${this.heartbeatMs}`,
      });
    };
    ws.onmessage = (event) => this.#onData(event.data);
    ws.onerror = () => { /* onclose se encarga */ };
    ws.onclose = () => {
      if (this.ws !== ws) return;
      const wasConnected = this.connected;
      this.connected = false;
      this.#clearTimers();
      this.onDisconnect({ wasConnected });
      this.#scheduleReconnect();
    };
  }

  #onData(data) {
    this.lastServerActivity = Date.now();
    if (typeof data !== 'string') return;
    this.buffer += data;
    let end;
    while ((end = this.buffer.indexOf(NULL)) >= 0) {
      const raw = this.buffer.slice(0, end);
      this.buffer = this.buffer.slice(end + 1);
      this.#onFrame(raw);
    }
    // Lo que queda sin \0 solo pueden ser heartbeats (saltos de línea)
    if (this.buffer.trim() === '') this.buffer = '';
  }

  #onFrame(raw) {
    const text = raw.replace(/^[\r\n]+/, ''); // heartbeats previos
    if (!text) return;
    const separator = /\r?\n\r?\n/.exec(text);
    const head = separator ? text.slice(0, separator.index) : text;
    const body = separator ? text.slice(separator.index + separator[0].length) : '';
    const [command, ...headerLines] = head.split(/\r?\n/);
    const headers = {};
    for (const line of headerLines) {
      const i = line.indexOf(':');
      if (i > 0 && !(line.slice(0, i) in headers)) headers[line.slice(0, i)] = line.slice(i + 1);
    }

    switch (command) {
      case 'CONNECTED':
        this.connected = true;
        this.attempt = 0;
        this.#startHeartbeats(headers['heart-beat']);
        for (const [id, sub] of this.subscriptions) this.#sendSubscribe(id, sub.destination);
        this.onConnect();
        break;
      case 'MESSAGE': {
        const sub = this.subscriptions.get(headers.subscription);
        if (!sub) return;
        let payload = body;
        if ((headers['content-type'] || '').includes('json')) {
          try { payload = JSON.parse(body); } catch { return; }
        }
        try { sub.callback(payload, headers); } catch (e) { console.error(e); }
        break;
      }
      case 'ERROR':
        console.warn('STOMP ERROR:', headers.message || body);
        break;
      default:
        this.#log('Trama ignorada', command);
    }
  }

  #startHeartbeats(serverHeartbeat = '0,0') {
    const [sx, sy] = serverHeartbeat.split(',').map(Number);
    // Enviamos latidos si el servidor los quiere (sy) y nosotros podemos (heartbeatMs).
    if (sy > 0 && this.heartbeatMs > 0) {
      const every = Math.max(this.heartbeatMs, sy);
      this.timers.out = setInterval(() => {
        if (this.ws?.readyState === WebSocket.OPEN) this.ws.send('\n');
      }, every);
    }
    // Si el servidor promete latidos (sx) y deja de mandarlos, la conexión está muerta.
    if (sx > 0 && this.heartbeatMs > 0) {
      const ttl = Math.max(this.heartbeatMs, sx) * 2.5;
      this.lastServerActivity = Date.now();
      this.timers.in = setInterval(() => {
        if (Date.now() - this.lastServerActivity > ttl) {
          this.#log('Sin latidos del servidor: reconectando');
          this.ws?.close();
        }
      }, Math.max(this.heartbeatMs, sx));
    }
  }

  #sendSubscribe(id, destination) {
    this.#transmit('SUBSCRIBE', { id, destination, ack: 'auto' });
  }

  #transmit(command, headers = {}, body = '') {
    if (this.ws?.readyState !== WebSocket.OPEN) return;
    const lines = Object.entries(headers).map(([k, v]) => `${k}:${v}`);
    this.ws.send(`${command}\n${lines.join('\n')}\n\n${body}${NULL}`);
  }

  #scheduleReconnect() {
    if (this.stopped || this.timers.reconnect) return;
    const delay = Math.min(15000, 1000 * 2 ** this.attempt) + Math.random() * 500;
    this.attempt++;
    this.timers.reconnect = setTimeout(() => {
      this.timers.reconnect = null;
      this.#open();
    }, delay);
  }

  #reconnectNow() {
    if (this.stopped || this.connected) return;
    if (this.ws && this.ws.readyState === WebSocket.CONNECTING) return;
    clearTimeout(this.timers.reconnect);
    this.timers.reconnect = null;
    this.attempt = 0;
    this.#open();
  }

  #clearTimers() {
    clearInterval(this.timers.out);
    clearInterval(this.timers.in);
    this.timers.out = this.timers.in = null;
  }

  #log(...args) {
    if (this.debug) console.debug('[stomp]', ...args);
  }
}
