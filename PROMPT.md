# PROMPT PARA ANTIGRAVITY - APP "MEMO"

Actua como un desarrollador Android senior y disenador de producto. Necesito que construyas de punta a punta una aplicacion Android llamada **Memo** (de "memorandum") y que me entregues un **APK instalable** en mi celular. Primero genera un plan de implementacion (Implementation Plan) y esperame a que lo apruebe; despues construi todo.

---

## 1. QUE ES MEMO

Memo es una app personal que me recuerda las **rachas** (habitos y tareas) que tengo que cumplir. Insiste con recordatorios cada cierta cantidad de horas hasta que yo marque que la hice. Tiene widget, calendario de rachas, resumen mensual, notas de recordatorio rapidas y un personaje principal: un **sapo**.

Idioma de la interfaz: **espanol rioplatense (Argentina)**, con voseo ("Marcala como hecha", "Te falta una"). Comentarios del codigo en espanol. Sin emojis en el codigo ni en la UI (usar iconos Material).

---

## 2. STACK (DECISION YA TOMADA, NO CAMBIAR SIN AVISARME)

Se necesita widget de pantalla de inicio, alarmas exactas y un reseteo confiable a las 00:00, asi que usar **Android nativo**:

- Lenguaje: **Kotlin**
- UI: **Jetpack Compose** + Material 3 (tema propio, ver seccion 8)
- Widget: **Jetpack Glance** (AppWidget)
- Base de datos: **Room (SQLite) 100% local** en el celular. Es la fuente de verdad.
- Programacion de recordatorios: **AlarmManager con alarmas exactas** (`setExactAndAllowWhileIdle`) para cada recordatorio y para el cierre de dia a las 00:00. **WorkManager** solo como red de seguridad (reconciliacion periodica).
- Inyeccion de dependencias: Hilt (o Koin si simplifica). Arquitectura MVVM + repositorios, Kotlin Coroutines + Flow.
- minSdk 26, targetSdk la ultima estable. Gradle con Kotlin DSL y version catalog.
- No hay servidor propio ni Firebase: las "notificaciones push" son **notificaciones locales** programadas en el dispositivo, activables y desactivables (ver 3.7).

La nube es **opcional y secundaria** (ver seccion 9). La app tiene que funcionar completa sin internet.

---

## 3. FUNCIONALIDADES

### 3.1 Rachas (habitos/tareas) configurables

Cada racha tiene:
- Nombre (ej. "Duolingo", "Ejercicios de piernas") e icono elegible.
- **Dias en que aplica (configurable por racha)**: en el formulario hay un interruptor **"Todos los dias"** (racha diaria) y, si se desactiva, un selector de **dias de la semana** (L M X J V S D) donde elijo exactamente cuales (ej. "Ejercicios" solo martes y jueves). Atajos rapidos: "Lunes a viernes", "Fines de semana". Tambien la opcion "cada N dias".
  - Cada racha puede tener sus propios dias, distintos de las demas.
  - Los dias se pueden cambiar despues desde la edicion. El cambio rige **desde hoy hacia adelante**: el historial pasado no se reescribe y las rachas ya calculadas no se rompen.
  - Un dia en que la racha no aplica no genera recordatorios, no aparece como pendiente en Hoy ni en el widget, y **no corta** la racha.
- **Intervalo de recordatorio en horas** (configurable por racha; ej. cada 2 h, cada 4 h).
- **Franja horaria activa** (ej. de 09:00 a 22:00): no recordar de madrugada. Valor por defecto 08:00 a 23:00, editable.
- Hora del primer recordatorio del dia.
- Switch de notificaciones propio (activa/desactiva los avisos de esa racha).
- Poder pausar, editar y archivar una racha sin perder su historial.

### 3.2 Estados de una racha en un dia

Para cada racha y cada dia en que aplica, el estado es uno de:
- **Pendiente**: sigue recordando cada X horas dentro de la franja activa.
- **Hecha**: deja de recordar ese dia.
- **No la voy a hacer** (omitida): deja de recordar ese dia y cuenta como no cumplida (corta la racha).
- **No hecha (automatica)**: si llega **00:00** y sigue pendiente, pasa sola a "No hecha".

Reglas del cierre de dia:
- A las 00:00 (hora local, respetando zona horaria y cambio de horario) una alarma exacta cierra el dia: todo lo pendiente pasa a "No hecha", se cancelan los recordatorios del dia que termino y se programan los del dia nuevo.
- Hay que ser **robusto**: si el celular estaba apagado o la alarma no disparo, al abrir la app, al reiniciar (BOOT_COMPLETED) o en la reconciliacion de WorkManager se debe **recuperar** y cerrar todos los dias vencidos, sin duplicar ni perder estados. La logica de "que dia es hoy y que quedo pendiente" tiene que ser deterministica y estar en una clase pura testeable.
- Se puede corregir manualmente un dia pasado desde el calendario (marcar como hecho/no hecho).

### 3.3 Notificaciones de recordatorio

- Cada notificacion de racha tiene acciones: **Hecho**, **No la voy a hacer** y **Posponer 30 min**. Las acciones funcionan sin abrir la app (BroadcastReceiver) y actualizan el widget.
- El recordatorio se repite segun el intervalo hasta que la racha este hecha u omitida o se llegue a la franja de fin / 00:00.
- Texto con personalidad del sapo, variado (no siempre el mismo mensaje) y que escale levemente en insistencia a medida que pasan las horas sin hacerlo.
- Canales de notificacion separados: Rachas, Notas, Resumen mensual.

### 3.4 Widget de pantalla de inicio (Glance)

- Muestra de un vistazo: **cuantas rachas faltan hoy** y cuales, o un estado "Todo listo por hoy" con el sapo contento si ya hice todo.
- Tocar una racha desde el widget la marca como hecha (con confirmacion minima o deshacer).
- Muestra la **llama** (apagada o encendida) y los dias seguidos.
- Dos tamanos: compacto (contador + llama + sapo) y grande (lista de pendientes).
- Se actualiza al instante cuando cambia algo y tambien a las 00:00.
- Respeta el diseno rojo/negro/blanco.

### 3.5 Calendario y conteo de dias seguidos

- Vista mensual con cada dia coloreado segun el resultado: todo cumplido, parcial, no cumplido, sin rachas ese dia (neutro).
- Racha actual de **dias seguidos** y mejor racha historica: globales (todos los dias en que todo lo programado fue cumplido) y por cada racha individual.
- Un dia sin nada programado **no corta** la racha. Un dia con algo "No hecha" u omitida **si la corta**.
- Tocar un dia muestra el detalle de lo que paso y permite corregir.

#### La llama de la racha

Junto al contador de dias seguidos hay una **llama** que indica si hoy cumpli todo:
- **Llama apagada** (gris/carbon, con un contorno tenue): todavia falta alguna tarea programada para hoy. Si ya habia una racha viva de dias anteriores, se muestra apagada pero con el numero de la racha para que se note que esta "en juego".
- **Llama encendida** (rojo vivo con nucleo blanco): **se prende en el momento en que marco como hecha la ultima tarea pendiente del dia**, es decir, cuando todas las tareas programadas para hoy estan en estado Hecha. Se enciende con una animacion corta (chispa, crecimiento y leve parpadeo continuo).
- Si marco una tarea como "No la voy a hacer", o el dia cierra a las 00:00 con algo sin hacer, la llama no se prende ese dia, la racha se corta y el contador vuelve a 0.
- Si hoy no tengo ninguna tarea programada, la llama conserva el estado de la racha (no la prende ni la apaga) y el dia no corta nada.
- Si deshago una tarea ya hecha (la vuelvo a Pendiente), la llama se apaga de nuevo; si la corrijo y vuelvo a completar todo, se prende otra vez.
- Un dia perfecto en el calendario muestra una llama chica en lugar del color plano.
- La llama aparece en la pantalla Hoy (grande, al lado del sapo), en el widget, en el calendario y en el resumen mensual.
- Cuando se prende, el sapo reacciona (celebracion corta) y, si las notificaciones estan activas, se puede mostrar una unica notificacion silenciosa tipo "Llama encendida: X dias seguidos" (activable/desactivable en Ajustes).
- Respetar "reducir animaciones": en ese caso cambiar de estado sin movimiento.
- El estado de la llama se **calcula desde la base de datos** (no se guarda como dato aparte) con una funcion pura en `domain/`.

### 3.6 Resumen mensual

- Pantalla de resumen por mes (navegable a meses anteriores): % de cumplimiento, dias perfectos, mejor racha del mes, ranking de rachas mas y menos cumplidas, grafico simple por dia/semana.
- Mensaje del sapo segun el desempeno del mes.
- Notificacion automatica el dia 1 de cada mes con el resumen del mes anterior (activable/desactivable).

### 3.7 Notificaciones activables y desactivables

- Interruptor general en Ajustes + interruptor por racha + interruptor para notas + interruptor para el resumen mensual.
- Manejar correctamente: permiso `POST_NOTIFICATIONS` (Android 13+), permiso de alarmas exactas (`SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` segun corresponda), reprogramacion tras reinicio, y una guia dentro de la app para excluirla de la optimizacion de bateria si el fabricante mata las alarmas.
- Pantalla de diagnostico simple en Ajustes: estado de permisos y proxima alarma programada.

### 3.8 Notas de recordatorio

- Notas cortas con texto y un recordatorio **"avisame dentro de X horas/minutos"** (o a una hora puntual). Es un aviso unico, no una racha.
- Notificacion con acciones **Listo** y **Posponer**. Listado de notas activas, vencidas y completadas. Se pueden editar y borrar.

### 3.9 Ajustes

- Notificaciones (ver 3.7), franja horaria por defecto, tema (por defecto oscuro), exportar/importar backup local en JSON, acerca de, y la seccion opcional de nube (seccion 9).

---

## 4. MODELO DE DATOS (Room / SQLite local)

Proponer y refinar este esquema (usar migraciones desde la version 1):

- `habit` (id, name, icon, schedule_type, weekdays_mask, every_n_days, reminder_interval_minutes, window_start, window_end, first_reminder, notifications_enabled, paused, archived, created_at)
- `habit_day` (id, habit_id, date, status [PENDING | DONE | SKIPPED | MISSED], updated_at, closed_by [USER | AUTO]) con indice unico (habit_id, date)
- `note` (id, text, remind_at, status [ACTIVE | DONE | DISMISSED], created_at)
- `settings` (clave/valor o DataStore para preferencias)

Las fechas de calendario se guardan como fecha local (yyyy-MM-dd) separadas de los instantes (epoch) de las alarmas. Cuidar zona horaria y DST.

---

## 5. DISENO

- Paleta **rojo, negro y blanco**. Fondo negro/casi negro, texto blanco, rojo como color de acento y de accion (botones principales, estados pendientes, racha activa). Definir los tokens de color una sola vez (rojo principal, rojo oscuro, negro, gris carbon, blanco, blanco roto) y usarlos en la app, el widget y las notificaciones.
- Contraste accesible (WCAG AA como minimo), foco visible, areas tactiles de 48 dp o mas, respeto por "reducir animaciones".
- Tipografia propia con caracter (no dejar la tipografia por defecto sin pensar), jerarquia clara, nada de pantallas llenas de tarjetas identicas.
- Pantallas: Hoy (lista de rachas del dia con el sapo), Calendario, Resumen, Notas, Ajustes, y el formulario de crear/editar racha.

### Uso de la skill Hallmark (https://github.com/Nutlope/hallmark)

Hallmark es una skill de diseno "anti AI-slop" pensada para paginas web (HTML/CSS). Instalarla (`npx skills add nutlope/hallmark`) y usarla asi:
1. Modo **custom** (sin temas del catalogo) con esta direccion: rojo, negro y blanco; app personal de disciplina diaria; personalidad ironica y cercana del sapo.
2. Con ella, definir el **sistema visual** (paleta, tipografia, espaciado, tono de los textos, componentes) y generar una **maqueta HTML de referencia** de las pantallas clave (Hoy, Calendario, Resumen). Esa maqueta es la guia visual y despues se traduce a Compose.
3. Aplicar sus reglas de "piso" tambien a la app nativa: contraste, foco, movimiento reducido, no inventar datos, y evitar las marcas tipicas de diseno generico (etiquetas en mayusculas con tracking en todos lados, encabezados identicos, tarjetas vacias).
4. Si alguna herramienta de la skill no aplica a Android nativo, usarla solo como criterio de diseno y decirmelo.

---

## 6. EL PERSONAJE: EL SAPO

Mascota principal de Memo. Se usa en la pantalla Hoy, el widget, las notificaciones, el resumen mensual, estados vacios y el icono de la app.

### Uso de la skill awesome-gamedev-agent-skills (https://github.com/gamedev-skills/awesome-gamedev-agent-skills)

Instalar con `npx skills add gamedev-skills/awesome-gamedev-agent-skills` (es compatible con Antigravity; los skills quedan en `.agents/skills/`). **Este proyecto no usa motor de juegos**, asi que el router no va a detectar motor: cargar a mano solo lo que aplica:
- `create-game-assets`: para crear una **guia de estilo del personaje** (silueta, proporciones, grosor de linea, paleta limitada a rojo/negro/blanco), una **hoja de poses/expresiones consistente** y los chequeos de calidad y registro de licencia.
- `game-feel`: para el "jugo" de las animaciones del sapo (squash and stretch, rebote al completar, celebracion en hitos de racha), siempre respetando "reducir animaciones".
- `game-ui-ux`: solo como referencia de areas tactiles, zonas seguras y accesibilidad en la UI.

Requisitos del personaje:
- Un sapo con identidad propia, expresivo, simple de dibujar y legible a tamano chico (widget e icono). Debe quedar bien dentro de la paleta rojo/negro/blanco (por ejemplo, contornos negros, blanco y detalles en rojo; o la variante que mejor funcione tras definir la guia de estilo).
- Estados/expresiones minimos: **contento** (todo hecho), **neutro** (dia en curso), **preocupado/insistente** (hay pendientes), **enojado/decepcionado** (dia cerrado con faltas), **dormido** (notificaciones desactivadas o fuera de franja horaria), **celebracion** (hitos de racha: 3, 7, 30, 100 dias).
- Formato: **vector** (SVG convertido a VectorDrawable o dibujado en Compose), para que escale y se pueda usar en el widget. Animaciones simples en Compose; Lottie solo si aporta de verdad.
- Disenar tambien la **llama** como parte del mismo sistema visual: version apagada y encendida, animacion de encendido y parpadeo suave, en vector y legible a tamano de widget. Debe convivir con el sapo (por ejemplo, el sapo sosteniendo o junto a la llama).
- Entregar el icono adaptativo de la app (foreground/background/monochrome) basado en el sapo.
- Mantener un registro de origen y licencia de cualquier asset (idealmente todo creado desde cero).

---

## 7. ESTRUCTURA SUGERIDA DEL PROYECTO

```
app/src/main/java/.../memo/
  data/        (Room: entidades, DAOs, base de datos, repositorios)
  domain/      (logica pura: calculo de dia, cierre de dia, rachas, resumen; sin Android)
  scheduling/  (AlarmScheduler, receivers de recordatorio, cierre 00:00, boot, reconciliacion)
  notifications/ (canales, constructor de notificaciones, acciones)
  widget/      (Glance: widget compacto y grande, receiver, actualizacion)
  ui/          (tema, componentes, pantallas Hoy, Calendario, Resumen, Notas, Ajustes, Formulario)
  mascot/      (sapo: recursos vectoriales, expresiones, animaciones)
  cloud/       (opcional, ver seccion 9)
docs/          (guia de estilo del sapo, maqueta de referencia, README)
```

---

## 8. CALIDAD Y PRUEBAS

- **Tests unitarios obligatorios** de la logica pura en `domain/`: calculo de racha actual y mejor racha, dias sin programacion, cierre automatico a las 00:00, recuperacion de dias vencidos tras apagado, cambio de zona horaria/DST, rachas "cada N dias" y por dias de semana, y el **estado de la llama** (se prende al completar la ultima tarea, se apaga al deshacer, no se prende con tareas omitidas, conserva estado en dias sin tareas, se corta al cierre de las 00:00).
- Tests de Room (DAOs y migraciones) y de la logica de programacion de alarmas (con un reloj inyectable, nunca `System.currentTimeMillis()` directo).
- Nada de datos inventados en la UI: los numeros salen siempre de la base.
- No filtrar datos personales en logs.

---

## 9. NUBE (OPCIONAL, DESACTIVADA POR DEFECTO)

La app es **local primero**. Solo como funcion opcional de backup/sincronizacion manual en Ajustes ("Respaldar en la nube" / "Restaurar"), usar mi API:

- Base URL: `https://spiderwebargapi.com.ar/api/v1`  (atencion: en mi documentacion aparece un `http://https://` duplicado en un lado; el valor correcto es el de `https`).
- Header en todas las peticiones: `X-API-KEY`.
- SQL: `GET /databases`, `GET /databases/:db/tables`, `POST /query` con body `{ "database": "mi_db", "query": "SELECT ..." }`.
- Storage (alternativa para subir el backup JSON como archivo): `GET/POST /storage/projects`, `GET/POST /storage/projects/:id/files` (multipart, campo `files`), `GET /storage/files/:id`, `PUT/DELETE /storage/files/:id`.

Reglas:
- La API key **no va hardcodeada en el APK ni en el repo**. Se ingresa en Ajustes y se guarda cifrada (EncryptedSharedPreferences / Keystore). Dejar un `.env.example` / `local.properties.example` solo para desarrollo.
- Cliente HTTP centralizado (OkHttp/Retrofit), timeout, manejo de errores 4xx/5xx, sin loguear la key.
- Backup = serializar rachas, historial y notas a JSON y subirlo; restaurar = descargarlo y fusionar sin duplicar. Si no hay internet o no hay key, la app sigue funcionando igual.
- Implementarlo al final, despues de que todo lo local funcione y este probado.

---

## 10. REPOSITORIO EN GITHUB Y DESCARGA DEL APK

Dejar el proyecto **listo para subir a GitHub** y que el APK se pueda **descargar desde ahi** (seccion Releases) e instalar en el celular.

Repositorio:
- Inicializar git con una estructura limpia y un `.gitignore` de Android/Gradle/Kotlin que excluya `local.properties`, `*.jks`, `*.keystore`, `build/`, `.gradle/`, `.idea/` y cualquier `.env`. **Nunca** subir keystores, contrasenas ni la API key.
- Incluir `README.md` (que es Memo, capturas o maqueta, como instalar el APK, como compilar, arquitectura, permisos que pide y por que), `LICENSE` (preguntarme cual; por defecto MIT), `CHANGELOG.md` y `.gitattributes`.
- Versionado semantico: `versionName` (ej. 1.0.0) y `versionCode` incremental, definidos en un solo lugar y alineados con los tags de git (`v1.0.0`).
- Incluir el Gradle Wrapper (`gradlew`, `gradle/wrapper/`) para que compile en cualquier maquina sin instalar Gradle.

Compilacion y publicacion automatica con **GitHub Actions**:
- Workflow de **CI** (`.github/workflows/ci.yml`) en cada push y pull request: compila, corre los tests unitarios y el lint, y sube el APK de debug como artifact.
- Workflow de **Release** (`.github/workflows/release.yml`) que se dispara al subir un tag `v*`: compila el APK de **release firmado** y lo adjunta a un **GitHub Release** con el nombre `Memo-vX.Y.Z.apk`, junto con su checksum SHA-256 y las notas del cambio sacadas del `CHANGELOG.md`.
- Firma del APK: el keystore se guarda como **GitHub Secret** en base64 (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) y el workflow lo reconstruye en el momento de compilar. Explicarme paso a paso como generar el keystore, como cargar los secrets y que **tengo que guardar una copia del keystore**, porque sin la misma firma Android no deja actualizar la app instalada.
- Si los secrets no estan configurados, el workflow de Release debe caer a un APK firmado con la clave de debug (avisando claramente en el log) en vez de fallar sin explicacion.
- Usar versiones fijas y actuales de las actions (checkout, setup-java, setup-gradle, gh release) y cachear Gradle.

Descarga e instalacion:
- En el `README.md`, un boton/badge y un enlace directo a `https://github.com/<usuario>/<repo>/releases/latest` y una guia corta: descargar el `.apk` desde el celular, permitir "instalar apps de esta fuente" para el navegador, instalar, y aceptar los permisos de notificaciones y alarmas.
- Aclararme que para que el enlace de descarga funcione **sin iniciar sesion** el repositorio tiene que ser **publico**; si lo hago privado, solo puedo descargar el APK estando logueado en GitHub.
- Dejar los comandos exactos para crear el repo y publicar la primera version (`git init`, `git remote add`, `git push`, `git tag v1.0.0`, `git push --tags`), con `gh` (GitHub CLI) como alternativa.

### Actualizacion de la app desde GitHub

La app debe **actualizarse cuando yo publique una version nueva en el repo** (un nuevo Release). Limitacion tecnica que hay que respetar y explicarme con honestidad: Android **no permite** que una app fuera de Google Play se reemplace sola en silencio; la instalacion siempre requiere que yo toque "Actualizar" en el instalador del sistema. Todo lo demas debe ser automatico:

- **Deteccion automatica**: una tarea periodica de WorkManager (por defecto cada 12 h, y tambien al abrir la app) consulta la API publica de GitHub `GET /repos/<usuario>/<repo>/releases/latest` (sin token), compara el `tag_name` con el `versionName` instalado y detecta si hay una version mas nueva.
- **Aviso**: notificacion "Hay una version nueva de Memo (vX.Y.Z)" con las notas del Release, y un banner en Ajustes. Boton "Actualizar ahora" y "Mas tarde".
- **Descarga dentro de la app**: baja el `.apk` del asset del Release con `DownloadManager` o OkHttp (con progreso), **verifica el SHA-256** contra el checksum publicado en el Release y rechaza el archivo si no coincide.
- **Instalacion**: abre el instalador del sistema con `PackageInstaller` (o el intent de instalacion con `FileProvider`) para que confirme la actualizacion con un toque. Declarar el permiso `REQUEST_INSTALL_PACKAGES` y guiarme para habilitar "instalar apps desconocidas" para Memo la primera vez. En Android 12+ usar `setRequireUserAction(USER_ACTION_NOT_REQUIRED)` donde el sistema lo permita, sabiendo que no esta garantizado.
- **Seguridad**: solo aceptar el APK si esta firmado con la **misma clave** que la app instalada (Android lo exige igual; si no coincide, avisarme con un mensaje claro en lugar de fallar en silencio). Descargar solo por HTTPS y solo desde el repo configurado.
- **Mis datos no se tocan**: actualizar no borra la base Room; las migraciones de base de datos se prueban al subir de version.
- **Ajustes**: interruptor "Buscar actualizaciones automaticamente", boton "Buscar ahora", version instalada, ultima vez que se reviso y, si hay una nueva, "Instalar vX.Y.Z".
- **Requisito**: el repositorio tiene que ser **publico** para que esto funcione sin token. Si lo hago privado, avisarme y proponerme la alternativa (token de solo lectura guardado cifrado en el dispositivo), explicando el riesgo de llevar un token dentro del celular.
- **Flujo completo para mi**: hago un cambio, subo un tag `vX.Y.Z`, el workflow de Release compila y publica el APK, y Memo en mi celular detecta la version nueva, me avisa, la descarga y me pide confirmar la instalacion. Documentar este flujo en el README, con la regla de subir siempre `versionCode` y `versionName` en cada release.
- Tests: la comparacion de versiones (semver, `v` inicial, pre-releases) y la verificacion de checksum deben tener tests unitarios.

---

## 11. ENTREGABLES

1. Plan de implementacion para mi aprobacion (fases, riesgos, decisiones).
2. Proyecto Android completo y compilable (Gradle Kotlin DSL), codigo comentado en espanol.
3. **APK de debug** generado (`./gradlew assembleDebug`) y las instrucciones exactas para instalarlo en el celular (habilitar fuentes desconocidas / `adb install`). Ademas, la configuracion y los pasos para generar un **APK/AAB de release firmado** (keystore de ejemplo, sin subir secretos al repo).
4. Guia de estilo del sapo + hoja de expresiones + maqueta de referencia en `docs/`.
5. README con arquitectura, como compilar, como probar los recordatorios rapido (modo debug con intervalos cortos de minutos para no esperar horas) y como correr los tests.
6. Repositorio preparado para GitHub con los workflows de CI y Release y la guia para publicar el APK en Releases (seccion 10).
7. Lista de lo que quedo fuera o pendiente, dicha con honestidad.

---

## 12. FASES SUGERIDAS

1. Esqueleto del proyecto, tema rojo/negro/blanco, base de datos Room y logica de dominio con tests.
2. Rachas (crear/editar), pantalla Hoy, estados Hecha / No la voy a hacer.
3. Alarmas, notificaciones con acciones, cierre automatico a las 00:00, recuperacion tras reinicio.
4. Widget Glance.
5. Calendario y conteo de dias seguidos.
6. Notas de recordatorio.
7. Resumen mensual y su notificacion.
8. Sapo: guia de estilo, expresiones, animaciones, icono.
9. Ajustes, diagnostico de permisos, backup local JSON.
10. Nube opcional (seccion 9), pulido, build del APK.
11. Actualizacion automatica desde los Releases de GitHub (seccion 10, subseccion "Actualizacion de la app desde GitHub"), con verificacion de checksum y de firma.
12. Repositorio listo para GitHub: `.gitignore`, README, LICENSE, CHANGELOG, workflows de CI y Release, guia de firma con secrets y primera release `v1.0.0` con el APK descargable (seccion 10).

Cuando algo sea ambiguo, elegi la opcion mas simple y avisame en una linea en vez de frenar el trabajo. No agregues funciones que no pedi sin consultarme.