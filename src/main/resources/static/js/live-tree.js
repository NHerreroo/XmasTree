import { StompLite } from './stomp-lite.js';

/**
 * Mantiene una página sincronizada con el árbol del servidor.
 *
 * - Al conectar (y al reconectar) descarga el estado completo: GET /api/ornaments.
 * - Después aplica los eventos del tópico /topic/ornaments.
 * - Cada cambio del árbol tiene un número de revisión. Si llega un evento con un salto
 *   (nos hemos perdido alguno durante una desconexión), se vuelve a descargar el estado.
 * - Si el WebSocket no está disponible, consulta el estado cada 15 s como plan B.
 */
export function startLiveTree({ onSnapshot, onAdded, onReset, onStats, onStatus }) {
  let revision = -1;
  let fetching = null;
  let again = false;

  async function resync() {
    if (fetching) {
      again = true;
      return fetching;
    }
    fetching = (async () => {
      try {
        const res = await fetch('/api/ornaments', { cache: 'no-store', headers: { Accept: 'application/json' } });
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const state = await res.json();
        if (state.revision >= revision) {
          const first = revision < 0;
          revision = state.revision;
          onSnapshot(state, { first });
          onStats(state);
        }
      } catch (e) {
        console.warn('No se pudo sincronizar el árbol:', e.message);
      } finally {
        fetching = null;
        if (again) {
          again = false;
          resync();
        }
      }
    })();
    return fetching;
  }

  function handleEvent(evt) {
    if (!evt || typeof evt !== 'object') return;
    if (evt.evento === 'CONEXIONES') {
      onStats(evt);
      return;
    }
    if (revision < 0 || evt.revision > revision + 1) {
      resync(); // no tenemos base o nos hemos saltado eventos
      return;
    }
    if (evt.revision <= revision) return; // ya aplicado
    revision = evt.revision;
    if (evt.evento === 'ADORNO_ANADIDO' && evt.adorno) onAdded(evt.adorno, evt);
    if (evt.evento === 'ARBOL_REINICIADO') onReset(evt);
    onStats(evt);
  }

  const protocol = location.protocol === 'https:' ? 'wss' : 'ws';
  const client = new StompLite(`${protocol}://${location.host}/ws`, {
    onConnect: () => {
      onStatus('online');
      resync();
    },
    onDisconnect: () => onStatus('offline'),
  });
  client.subscribe('/topic/ornaments', handleEvent);

  onStatus('connecting');
  resync();
  client.connect();
  setInterval(() => {
    if (!client.connected) resync();
  }, 15000);

  return {
    resync,
    get connected() {
      return client.connected;
    },
  };
}
