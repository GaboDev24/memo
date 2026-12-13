# Memo

[![Último Release](https://img.shields.io/github/v/release/GaboDev24/memo?label=Descargar%20APK&color=E11D2E)](https://github.com/GaboDev24/memo/releases/latest)

**Memo** es una app personal para Android (Kotlin + Jetpack Compose) que te recuerda las **rachas** (hábitos y tareas) que tenés que cumplir, insiste cada cierta cantidad de horas hasta que las marques como hechas, incluye widgets de pantalla de inicio, calendario mensual, resumen mensual, notas rápidas y un personaje principal: un **sapo**.

---

## Descarga e instalación en el celular

Descargá la última versión desde [Releases](https://github.com/GaboDev24/memo/releases/latest).

> **Importante**: para que el enlace de descarga directa y la auto-actualización dentro de la app funcionen sin iniciar sesión ni usar tokens, el repositorio de GitHub debe ser **público**. Si lo dejás privado, solo vas a poder descargar el APK logueado en GitHub.

1. Abrí [Releases](https://github.com/GaboDev24/memo/releases/latest) desde el navegador del celular y bajá `Memo-vX.Y.Z.apk`.
2. Si Android te avisa, habilitá **"Instalar apps de esta fuente"** para tu navegador.
3. Instalá el APK y, al abrir Memo, aceptá los permisos de **Notificaciones** y **Alarmas exactas** (podés verificar todo en **Ajustes → Diagnóstico de alarmas**).

---

## Permisos que pide Memo y por qué

- `POST_NOTIFICATIONS`: para mostrar los recordatorios de rachas, notas y resumen mensual (Android 13+).
- `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM`: para disparar avisos en la hora exacta configurada y cerrar el día a las `00:00`.
- `RECEIVE_BOOT_COMPLETED`: para reprogramar todas las alarmas y reconciliar días vencidos si reiniciás o apagás el teléfono.
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (opcional): guía en Ajustes para evitar que fabricantes agresivos maten las alarmas en segundo plano.
- `INTERNET`: usado **únicamente** si activás el backup opcional en la nube o buscás actualizaciones en GitHub Releases. La app funciona 100% sin internet.
- `REQUEST_INSTALL_PACKAGES`: para abrir el instalador del sistema cuando descargás una nueva versión de Memo desde Ajustes.

---

## Arquitectura y estructura

- **Lenguaje / UI**: Kotlin, Jetpack Compose, Material 3 (paleta estricta rojo `#E11D2E`, negro `#000000` y blanco `#FFFFFF`), Jetpack Glance para widgets.
- **Base de datos**: Room (SQLite 100% local) + DataStore Preferences + `EncryptedSharedPreferences` para la API key opcional.
- **Paquetes principales**:
  - `data/`: entidades Room (`habit`, `habit_day`, `note`), DAOs, `MemoRepository`, `BackupManager`.
  - `domain/`: lógica pura testeable sin Android (`HabitScheduleCalculator`, `DayCloseCalculator`, `StreakCalculator`, `MonthlySummaryCalculator`, `ReminderPlanner`, `SemverComparator`, `ChecksumVerifier`).
  - `scheduling/` y `notifications/`: `AlarmScheduler`, `BroadcastReceiver`s con acciones directas y `WorkManager` como red de seguridad.
  - `widget/`: widgets Glance compacto y grande.
  - `mascot/`: el sapo (6 expresiones) y la llama en vector (`ToadView`, `FlameView`).
  - `updater/`: auto-actualización desde GitHub Releases con verificación SHA-256 y certificado de firma.
- **Documentación visual**: ver [docs/mockup.html](docs/mockup.html) y [docs/mascot-style-guide.md](docs/mascot-style-guide.md).

---

## Cómo compilar y correr los tests

Requisitos: JDK 17 y Android SDK (API 35).

```bash
# Correr tests unitarios de dominio, planificación, semver y checksum
./gradlew testDebugUnitTest

# Compilar APK de debug
./gradlew assembleDebug
# Salida: app/build/outputs/apk/debug/app-debug.apk
```

Para instalar por USB con ADB:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Cómo probar recordatorios rápido (Modo Debug)
1. Entrá a **Ajustes → Preferencias y pruebas**.
2. Activá **"Modo debug: intervalos cortos (1-5 min)"**.
3. Creá o editá una racha y elegí intervalo de **1 min** o **2 min** para probar las notificaciones y acciones sin esperar horas.

---

## Publicar en GitHub y configurar firma de Release

### 1. Generar tu keystore de firma (una sola vez)
```bash
keytool -genkey -v -keystore memo-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias memo
```
> **Guardá una copia segura de `memo-release.jks` y sus contraseñas**: Android no permite actualizar una app instalada si cambia la firma. Nunca lo subas al repositorio.

### 2. Cargar Secrets en GitHub
Convertí el keystore a base64:
```bash
base64 -w 0 memo-release.jks
```
En tu repo de GitHub (**Settings → Secrets and variables → Actions**), cargá:
- `KEYSTORE_BASE64`: salida del comando anterior.
- `KEYSTORE_PASSWORD`: contraseña del keystore.
- `KEY_ALIAS`: `memo` (o el alias que hayas usado).
- `KEY_PASSWORD`: contraseña de la clave.

*(Si no cargás los secrets, el workflow de Release compila igualmente un APK firmado con clave de debug y deja un aviso en el log).*

### 3. Subir el proyecto y publicar la primera versión `v1.0.0`
```bash
git init
git add .
git commit -m "feat: versión inicial de Memo v1.0.0"
git branch -M main
git remote add origin https://github.com/<usuario>/<repo>.git
git push -u origin main
git tag v1.0.0
git push --tags
```
Alternativa con GitHub CLI (`gh`):
```bash
gh repo create memo --public --source=. --remote=origin --push
git tag v1.0.0
git push --tags
```

### Flujo de actualización continua
1. Hacé tus cambios, actualizá `CHANGELOG.md` y subí `memoVersionCode` y `memoVersionName` en `app/build.gradle.kts`.
2. Hacé commit, creá el tag `vX.Y.Z` y hacé `git push --tags`.
3. GitHub Actions compila `Memo-vX.Y.Z.apk` + `.sha256` y lo publica en Releases.
4. Memo en tu celular detecta la nueva versión, descarga el APK, verifica SHA-256 y firma, y abre el instalador del sistema para que confirmes con un toque.
