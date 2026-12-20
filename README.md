# 🎄 Christmas Tree Classroom

Árbol de Navidad colaborativo para el aula. El profesor proyecta el árbol en la pizarra y cada alumno, desde su ordenador, escribe un **adorno en JSON** y lo envía. El adorno aparece **al instante** en el árbol proyectado y en las pantallas de todos.

- **`/`**: pantalla de los alumnos (editor JSON, vista previa, validación, mini árbol en directo y tabla de campos).
- **`/tree`**: pantalla de proyección (árbol, contador, último alumno, últimos adornos, pantalla completa y vaciado del árbol por el profesor).

El diseño es claro y minimalista: sin efectos ni animaciones, salvo las que elija cada alumno para su adorno.

---

## 1. Requisitos

- **Java 21** o superior (`java -version`).
- Nada más: el proyecto incluye **Maven Wrapper** (`mvnw` / `mvnw.cmd`), que descarga Maven automáticamente la primera vez. Si ya tienes Maven instalado, puedes usar `mvn` directamente.

## 2. Ejecutar

```bash
# Con Maven instalado
mvn spring-boot:run

# Sin Maven instalado (Linux / macOS / Git Bash)
./mvnw spring-boot:run

# Sin Maven instalado (Windows, CMD o PowerShell)
mvnw.cmd spring-boot:run
```

Abre <http://localhost:8080> (alumnos) y <http://localhost:8080/tree> (proyección).

### En el aula

1. El profesor arranca la aplicación en su ordenador y abre `/tree` en el proyector.
2. La pantalla del árbol muestra la dirección que deben usar los alumnos, por ejemplo `http://192.168.1.20:8080`. La aplicación detecta la IP de la red local aunque el profesor la haya abierto como `localhost`.
3. Los alumnos abren esa dirección, escriben su nombre y su JSON y pulsan **«Añadir al árbol»**.

> Si los alumnos no pueden conectarse, revisa que el cortafuegos de Windows permita a Java recibir conexiones en el puerto 8080 de la red privada.

### Contraseña del profesor

El reinicio del árbol está protegido con una contraseña que **nunca está escrita en el código**:

```bash
# Linux / macOS / Git Bash
TEACHER_PASSWORD=mi-clave mvn spring-boot:run

# PowerShell
$env:TEACHER_PASSWORD="mi-clave"; mvn spring-boot:run

# CMD
set TEACHER_PASSWORD=mi-clave && mvn spring-boot:run
```

Si no defines `TEACHER_PASSWORD`, se genera una aleatoria al arrancar y se muestra en la consola:

```
==================================================================
  No se ha definido TEACHER_PASSWORD.
  Contraseña del profesor para esta sesión:   trineo-5834
==================================================================
```

Tras 5 intentos fallidos desde el mismo equipo, el acceso se bloquea 60 segundos.

### Tests

```bash
mvn test
```

34 pruebas: API REST (validaciones, errores, duplicados, límites, administración), **WebSocket de extremo a extremo** (un cliente STOMP real recibe el adorno enviado por REST, y un cliente no puede publicar adornos falsos en el tópico), colocación sin solapes (también con 600 adornos, que obligan a encoger el árbol) y bloqueo de contraseña.

---

## 3. El JSON del adorno

Mínimo (los cuatro campos obligatorios):

```json
{
  "nombre": "Mi bola navideña",
  "tipo": "bola",
  "color": "#ff0000",
  "tamano": 40
}
```

Completo (todos los campos):

```json
{
  "nombre": "El adorno total",
  "tipo": "bola",
  "color": "#00897b",
  "tamano": 65,
  "mensaje": "Feliz Navidad, 2º B",
  "colorSecundario": "#ffffff",
  "colorBorde": "#004d40",
  "patron": "zigzag",
  "foto": "https://picsum.photos/seed/invierno/300",
  "emoji": "🎄",
  "letras": "2ºB",
  "pegatinas": ["⭐", "🎁", "🔔"],
  "brillo": true,
  "animacion": "balancear",
  "rotacion": 10,
  "opacidad": 1,
  "posicion": "centro"
}
```

| Campo | Obligatorio | Tipo JSON | Reglas |
|-------|:-----------:|-----------|--------|
| `nombre` | Sí | texto | 1 a 30 caracteres. |
| `tipo` | Sí | texto | `bola`, `estrella`, `regalo`, `campana`, `baston`, `copo`, `corazon`, `calcetin`, `gorro`, `muneco` o `marco`. |
| `color` | Sí | texto | Hexadecimal `#rrggbb` o `#rgb`. |
| `tamano` | Sí | número entero | Entre 20 y 70. |
| `mensaje` | No | texto | Hasta 40 caracteres. Se ve al pulsar el adorno y al colgarlo. |
| `colorSecundario` | No | texto | Hexadecimal. Color del patrón, lazo, cinta, puños, bufanda o interior del marco. |
| `colorBorde` | No | texto | Hexadecimal. Contorno del adorno. |
| `patron` | No | texto | `liso`, `rayas`, `puntos`, `cuadros` o `zigzag`. |
| `foto` | No | texto | Enlace `https://` a una imagen. Se recorta con la forma del adorno. |
| `forma` | No | texto | Solo con `"tipo": "marco"`: `redonda`, `cuadrada`, `corazon`, `estrella` o `hexagono`. |
| `emoji` | No | texto | Un solo emoji, por ejemplo `"🎅"`. |
| `letras` | No | texto | 1 a 3 letras o números, sin espacios, por ejemplo `"2ºB"`. |
| `pegatinas` | No | lista | Hasta 3 emojis: `["⭐", "🎄"]`. |
| `brillo` | No | `true` / `false` | Halo de luz del color del adorno. |
| `animacion` | No | texto | `ninguna`, `balancear`, `girar`, `parpadear`, `latir` o `saltar`. |
| `rotacion` | No | número entero | Grados, entre -45 y 45. |
| `opacidad` | No | número decimal | Entre 0.3 y 1.0. |
| `posicion` | No | texto | Zona del árbol: `auto`, `arriba`, `centro` o `abajo`. |

Además:

- Se rechaza el **JSON mal formado** y se indica la línea y la columna del error, con una pista: comillas simples, coma sobrante, clave sin comillas…
- Se rechazan las **propiedades no permitidas** (`"purpurina": true`), las **repetidas** y los **tipos incorrectos** (`"tamano": "40"`, `"brillo": "si"`, `"pegatinas": "⭐"`).
- No se admite **HTML ni JavaScript**: los textos no pueden contener `<`, `>`, caracteres de control ni `javascript:`. Las fotos solo se aceptan con enlaces `https://`.
- Cada alumno puede colgar como máximo 5 adornos, y no se admiten dos adornos idénticos del mismo alumno.

> **Fotos:** se muestran directamente en el proyector, sin aprobación previa. Algunas webs no permiten usar sus imágenes desde otras páginas; si la foto no carga, el adorno se ve con su color. Para probar, sirven enlaces como `https://picsum.photos/seed/cualquier-palabra/300`.

En la carpeta [`examples/`](examples/) hay JSON **válidos** (de sencillos a completos) y en [`examples/invalidos/`](examples/invalidos/) JSON **incorrectos** para practicar la lectura de errores.

---

## 4. API

| Método | Ruta | Descripción |
|--------|------|-------------|
| `GET`  | `/api/ornaments` | Estado completo del árbol: adornos, total, participantes, último alumno y revisión. |
| `POST` | `/api/ornaments` | Cuelga un adorno. Cuerpo: `{"alumno": "Laura", "adorno": { ... }, "envioId": "opcional"}`. Responde `201`. |
| `POST` | `/api/ornaments/validate` | Valida solo el JSON del adorno (sin envoltorio) sin colgarlo. |
| `POST` | `/api/admin/login` | Comprueba la contraseña (cabecera `X-Teacher-Password`). |
| `POST` | `/api/admin/reset` | Vacía el árbol (cabecera `X-Teacher-Password`). |
| WS     | `/ws` (STOMP) | Suscripción a `/topic/ornaments`. |

Los alumnos más avanzados pueden enviar su adorno sin la web, con `curl` o Postman:

```bash
curl -X POST http://localhost:8080/api/ornaments \
     -H "Content-Type: application/json" \
     -d '{"alumno":"Laura","adorno":{"nombre":"Bola","tipo":"bola","color":"#ff0000","tamano":40}}'
```

Todos los errores tienen el mismo formato:

```json
{
  "estado": 400,
  "codigo": "VALIDACION",
  "mensaje": "El adorno tiene 2 errores. Corrígelos y vuelve a intentarlo.",
  "errores": [
    { "campo": "tipo",  "mensaje": "El tipo 'reno' no existe. Tipos permitidos: bola, estrella, regalo, campana, baston, copo." },
    { "campo": "color", "mensaje": "El campo 'color' debe ser un color hexadecimal válido, por ejemplo \"#ff0000\"." }
  ],
  "fecha": "2026-12-20T10:00:00Z"
}
```

### Eventos WebSocket (`/topic/ornaments`)

```json
{ "evento": "ADORNO_ANADIDO", "revision": 12, "adorno": { "...": "..." }, "total": 12, "participantes": 9, "ultimoAlumno": "Laura", "conexiones": 25 }
```

`evento` puede ser `ADORNO_ANADIDO`, `ARBOL_REINICIADO` o `CONEXIONES`.

---

## 5. Arquitectura

```
src/main/java/com/classroom/christmastree/
├── ChristmasTreeApplication.java
├── config/
│   ├── WebSocketConfig.java          STOMP en /ws, tópico /topic/ornaments, heartbeats, clientes solo lectura
│   ├── ClassroomProperties.java      configuración "classroom.*" (contraseña, límites)
│   ├── SecurityHeadersFilter.java    Content-Security-Policy (fotos solo https) y cabeceras de seguridad
│   ├── RequestSizeLimitFilter.java   límite de tamaño de las peticiones a /api/**
│   └── JoinUrlResolver.java          calcula la URL de la red local para los alumnos
├── controller/
│   ├── WebController.java            vistas Thymeleaf: / y /tree
│   ├── OrnamentController.java       API REST de adornos
│   └── AdminController.java          operaciones del profesor
├── service/
│   ├── OrnamentService.java          árbol en memoria (thread-safe), reglas y publicación de eventos
│   ├── PlacementService.java         dónde colgar cada adorno sin solaparlo
│   ├── TreeEventPublisher.java       envío de eventos STOMP
│   ├── ConnectionTracker.java        pantallas conectadas y desconexiones
│   └── TeacherAuthService.java       contraseña del profesor y bloqueo por intentos
├── model/                            Ornament, OrnamentStyle, OrnamentType, OrnamentOptions, Point, TreeGeometry
├── dto/                              OrnamentRequest, SubmissionRequest, OrnamentResponse, TreeStateResponse,
│                                     TreeEvent, ErrorResponse, ClientConfig...
├── validation/                       @SafeText (anti-HTML), @ValidOrnamentType, @OneOf, @EmojiText, @ImageUrl
└── exception/                        ApiException y GlobalExceptionHandler (errores centralizados)

src/main/resources/
├── application.properties
├── templates/   index.html (alumnos) · tree.html (proyección)
└── static/
    ├── css/     base.css · student.css · tree.css
    └── js/      stomp-lite.js   cliente STOMP mínimo con reconexión (sin librerías externas)
                 live-tree.js    sincronización: estado inicial + eventos + resincronización por revisión
                 ornaments.js    dibujo SVG de los 11 tipos de adorno y de todas sus opciones
                 tree-renderer.js árbol SVG plano
                 student.js · tree.js · common.js
```

### Decisiones técnicas

- **Una sola fuente de verdad.** Las reglas de validación (tipos, límites) y la geometría del árbol se definen en Java y llegan al navegador en la configuración de la página. El servidor calcula la posición de cada adorno, así que todas las pantallas ven exactamente el mismo árbol.
- **Árbol adaptativo.** Cada adorno se cuelga en el hueco más amplio libre. Cuando ya no queda sitio sin tapar a otro, el servidor reduce un 8 % la escala de **todos** los adornos (las posiciones no cambian, así que los huecos crecen) y lo intenta otra vez. La escala viaja en el estado (`escala`) y en cada evento, de modo que todas las pantallas encogen a la vez. Al vaciar el árbol vuelve a 1.
- **Editor limpio tras enviar.** Cuando un adorno se cuelga con éxito, el editor del alumno se vacía para empezar el siguiente.
- **Sincronización robusta.** Cada cambio del árbol incrementa un número de revisión. Al conectar o reconectar, el cliente descarga el estado completo. Si recibe un evento con un salto de revisión, porque se perdió alguno durante una desconexión, vuelve a sincronizarse. Si el WebSocket no está disponible, consulta el estado cada 15 s.
- **Sin dependencias externas en el navegador.** El cliente STOMP está escrito en JavaScript vanilla y se usan las tipografías del sistema, así que la aplicación funciona en una red de aula sin internet (salvo las fotos de los adornos, que vienen de otras webs).
- **Seguridad:**
  - Validación siempre en el backend con Bean Validation y Jackson en modo estricto.
  - Los textos se pintan con `textContent`, nunca con `innerHTML`.
  - CSP `script-src 'self'`.
  - Límite de 8 KB por petición.
  - Los clientes WebSocket no pueden publicar en el tópico.
  - Idempotencia de envíos con `envioId`, para evitar duplicados por doble clic o reintento.
- **Memoria, sin base de datos.** Los adornos viven mientras la aplicación está en marcha. Al reiniciar el servidor, el árbol empieza vacío.

## 6. Configuración (`application.properties`)

| Propiedad | Por defecto | Descripción |
|-----------|-------------|-------------|
| `classroom.teacher-password` | `${TEACHER_PASSWORD:}` | Contraseña del profesor (variable de entorno). |
| `classroom.max-ornaments` | `5000` | Tope de seguridad de adornos en memoria. En la práctica no hay límite: los adornos se encogen para que quepan. |
| `classroom.max-ornaments-per-student` | `5` | Adornos por alumno. |
| `classroom.max-request-bytes` | `8192` | Tamaño máximo de una petición a la API. |
| `classroom.max-login-attempts` / `lockout-seconds` | `5` / `60` | Protección contra fuerza bruta. |
| `server.port` | `${PORT:8080}` | Puerto. |

## 7. Atajos en la pantalla de proyección

- **F**: activa o desactiva la pantalla completa.
- Clic en un adorno: muestra su nombre, su mensaje y su autor.
- **Profesor**: vacía el árbol (pide contraseña y confirmación).

## 8. Ejecutar desde IntelliJ IDEA

El proyecto incluye dos configuraciones de ejecución. Elige **«Arbol de Navidad (Maven)»** o **«Arbol de Navidad (terminal)»** en el desplegable de arriba a la derecha y pulsa ▶. También puedes hacer doble clic en `arrancar.bat` desde el Explorador de Windows.
