# TapeLog — Bitácora personal de físico y gimnasio

App Android **offline-first, 100% local y sin cuentas**. Registra medidas corporales,
% grasa por el método de la Marina, FFMI, 1RM de los tres básicos, fotos de progreso,
calculadoras rápidas y respaldo manual (ZIP con datos + fotos, CSV).

## 1. Stack y por qué

| Capa | Elección | Motivo |
|---|---|---|
| Lenguaje | **Kotlin 2.0** | Tipado seguro, compilación rápida, ecosistema Jetpack estable. |
| UI | **Jetpack Compose + Material 3** | UI declarativa, sencilla para pantallas de formularios y listas. |
| Persistencia | **Room (SQLite)** | Consultas relacionales registro ↔ fotos, offline y sin servicios externos. |
| Preferencias | **DataStore (Preferences)** | Perfil, unidad preferida, barra y discos por defecto. |
| Imágenes | **Coil** | Carga eficiente de miniaturas desde `filesDir`. |
| Serialización | **kotlinx.serialization** | Backup JSON dentro de ZIP. |
| Arquitectura | MVVM ligera + capa de dominio pura | Cálculos en objetos sin Android (testables); UI sin lógica de negocio. |

Flutter se descarta para esta app personal: no necesita multiplataforma y Kotlin/Compose
aprovecha mejor cámara/galería nativas, FileProvider, Room y almacenamiento privado con
APK liviano.

## 2. Estructura del proyecto

```
TapeLog/
├── settings.gradle.kts / build.gradle.kts / gradle/libs.versions.toml
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── res/                         # tema oscuro, FileProvider, icono adaptativo
│       └── java/com/tapelog/app/
│           ├── TapelogApp.kt            # Application + AppContainer (DI mínima)
│           ├── MainActivity.kt
│           ├── core/                    # Theme (paleta + tnum), Format, Units (kg/lb)
│           ├── domain/
│           │   ├── model/Models.kt      # Sex, ActivityLevel, WeightUnit, Lift, Profile
│           │   └── calc/                 # Lógica pura, sin Android:
│           │       ├── NavyBodyFat.kt   # Marina hombre/mujer
│           │       ├── BodyComposition.kt# grasa, FFM, FFMI bruto/normalizado
│           │       ├── Calories.kt       # Mifflin-St Jeor + TDEE + metas/proteína
│           │       ├── OneRm.kt          # Epley, Brzycki, tabla 1–15 reps
│           │       ├── PlateCalculator.kt# discos por lado (voraz)
│           │       ├── Deltas.kt         # comparativas absolutas y %
│           │       └── Indices.kt       # WHR, WHtR, ritmo semanal
│           ├── data/
│           │   ├── local/               # Entidades Room, DAO, Database
│           │   ├── PhotoManager.kt      # compresión JPEG 80, máx 1280 px, filesDir
│           │   ├── ProfileStore.kt      # DataStore
│           │   ├── RecordRepository.kt
│           │   ├── BackupManager.kt     # ZIP (json+fotos), import, CSV
│           │   └── ReportCard.kt        # resumen texto portapapeles + tarjeta PNG
│           └── ui/
│               ├── nav/                 # NavHost, rutas, menú de herramientas
│               ├── common/              # componentes compartidos (cards, campos, chips)
│               ├── dashboard/           # Inicio: último registro, deltas, fotos recientes
│               ├── history/              # Cronología + gráfico de peso
│               ├── edit/                # Nuevo/editar registro + fotos cámara/galería
│               ├── detail/               # Detalle, comparativa A vs B, exportar
│               ├── calc/                # FFMI, Calorías, 1RM, Discos+Descanso, Fotos, Ritmo
│               ├── settings/            # Perfil, almacenamiento, respaldo, borrado
│               └── gallery/             # Visor con zoom/pan
```

## 3. Reglas de cálculo implementadas

- **Marina hombre:** `495 / (1.0324 − 0.19077·log10(cintura−cuello) + 0.15456·log10(altura)) − 450`
- **Marina mujer:** `495 / (1.29579 − 0.35004·log10(cintura+cadera−cuello) + 0.22100·log10(altura)) − 450`
- **Grasa (kg)** = peso × PGC/100 · **FFM** = peso − grasa
- **FFMI bruto** = FFM / altura(m)² · **FFMI normalizado** = bruto + 6.1·(1.80 − altura m)
- **TMB Mifflin-St Jeor** y **TDEE** por factor de actividad; metas −15/−20% y +10/+15% y proteína g/kg.
- **1RM Epley** `w·(1+r/30)`, **Brzycki** `w·36/(37−r)` (r ≤ 12), promedio; tabla 1–15 reps con %1RM, peso redondeado (0.5 kg / 1 lb) y zona (fuerza 1–5, hipertrofia media 6–10, resistencia 11–15).
- **Discos:** plan voraz por lado con barra configurable y discos disponibles.
- **Deltas:** diferencia absoluta y porcentual en medidas y básicos; SBD total; ritmo semanal.
- **Índices:** WHR y WHtR.

## 4. Compilar el APK

### Requisitos
- **JDK 17** (AGP 8.5 requiere 17; no usar JDK 11 para compilar).
- **Android Studio** Hedgehog (2023.1) o superior, o SDK Android 35 + Build Tools.
- SDK Platform 35 y platform-tools instalados en el SDK Manager.

### Pasos
1. Copiar `local.properties.template` a `local.properties` y fijar `sdk.dir`.
2. Abrir la carpeta `TapeLog/` en Android Studio (sincroniza Gradle solo) **o** por CLI:
   ```bash
   # Si falta el wrapper jar, generarlo una vez con Gradle 8.9 instalado:
   gradle wrapper --gradle-version 8.9

   # APK de depuración (instalable directo):
   ./gradlew assembleDebug
   # Salida: app/build/outputs/apk/debug/app-debug.apk
   ```
3. Instalar en el teléfono con depuración USB:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

### APK release firmado
1. Generar keystore:
   ```bash
   keytool -genkey -v -keystore tapelog.jks -keyalg RSA -keysize 2048 -validity 10000 -alias tapelog
   ```
2. En `app/build.gradle.kts`, dentro de `android { signingConfigs { create("release") { ... } } }`
   apuntar al keystore y activar `signingConfig = signingConfigs.getByName("release")` en el bloque `release`.
3. ```bash
   ./gradlew assembleRelease
   # Salida: app/build/outputs/apk/release/app-release.apk
   ```

## 5. Respaldo

- **Exportar ZIP** (Ajustes → Respaldo): `backup.json` + todas las fotos; restaurable en cualquier instalación.
- **Importar ZIP**: reemplaza el contenido actual (hacer exportación previa).
- **CSV**: volcado plano de registros (sin fotos) para hojas de cálculo.
- Las fotos viven en `filesDir/photos/<registroId>/` (privadas de la app, JPEG 80, máx 1280 px).

## 6. Notas de uso

- La unidad de carga (kg/lb) se define en Ajustes; los 1RM se guardan internamente en kg y se convierten en pantalla.
- El PGC manual sobrescribe al calculado por la Marina cuando se ingresa.
- El visor de fotos hace zoom y pan; la comparativa lado a lado está en Herramientas → Comparador de fotos.
