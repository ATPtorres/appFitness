# TapeLog — Bitácora personal de físico y gimnasio

App Android **offline-first, 100% local y sin cuentas** para registrar composición corporal,
medidas, fotos de progreso, entrenamientos y fuerza. Incluye analítica avanzada, comparación
automática de fotos, análisis de recomposición, ranking natural de FFMI y respaldo manual.

## 1. Estado actual

| Elemento | Valor |
|---|---|
| Versión de la app | **1.1.0** (`versionCode 2`) |
| minSdk / targetSdk / compileSdk | **26 / 35 / 35** |
| Room | **2.7.2** → esquema **v6** exportado en `app/schemas/` |
| Respaldo JSON | **v5** (acepta v1–v5) |
| Kotlin / AGP / KSP | 2.0.20 / 8.7.3 / 2.0.20-1.0.25 |
| Compose BOM | 2024.09.03 (Material 3, tema oscuro) |
| Gradle wrapper | 8.9 |
| Pruebas | **49** (dominio puro, Room/Robolectric y migraciones) |

## 2. Stack y decisiones

| Capa | Elección | Motivo |
|---|---|---|
| Lenguaje | Kotlin 2.0 | Tipado seguro y ecosistema Jetpack estable. |
| UI | Jetpack Compose + Material 3 | Formularios, listas y tarjetas declarativas. |
| Persistencia | Room 2.7 | Relaciones registro ↔ fotos, migraciones versionadas y pruebas. |
| Preferencias | DataStore Preferences | Perfil, unidad, barra y discos por defecto. |
| Imágenes | Coil | Miniaturas desde almacenamiento privado. |
| Serialización | kotlinx.serialization | `backup.json` dentro del ZIP. |
| Gráficos | Canvas + Compose | Curvas suavizadas sin dependencias externas. |
| Arquitectura | MVVM ligera + dominio puro | Cálculos testeables sin Android; UI sin lógica de negocio. |

La app no usa red, cuentas, telemetría ni servicios externos. Todo vive en el almacenamiento
privado de la aplicación.

## 3. Funcionalidades

### 3.1 Body Records
- Peso, talla, cuello, cintura, cadera, pecho, bajo pecho, brazo, antebrazo, muslo y pantorrilla.
- PGC por método de la Marina o manual; el manual sobrescribe al calculado.
- Masa grasa, masa libre de grasa (FFM), FFMI bruto y FFMI normalizado a 1.80 m.
- Fotos por registro con clasificación **Frente**, **Perfil**, **Espalda** o **Sin clasificar**.
- La clasificación se puede asignar al crear o editar el registro tocando cada foto.
- Historial cronológico, detalle, comparativa A/B, resumen de texto y tarjeta PNG.

### 3.2 Strength Records (independiente de Body Records)
- Entidad propia `strength_records`: fecha, sentadilla, banca, peso muerto y nota.
- Repositorio y ViewModel propios; pantallas de historial, alta y edición.
- Un registro exige al menos un básico; pesos válidos `0 < kg ≤ 1000`; fecha válida y nota ≤ 500.
- **SBD total** solo cuando el registro contiene los tres levantamientos.
- Los básicos ya no se editan dentro del Body Record.

### 3.3 Récords personales (PR)
- PR actual y fecha de banca, sentadilla, peso muerto y SBD total.
- La fecha mostrada es la **primera vez** que se alcanzó el máximo actual.
- Gráfico histórico por levantamiento o total SBD.
- Trofeo en registros que fijaron un PR, color diferenciado y badge **NUEVO PR** en el último.

### 3.4 Dashboard
- Último peso, % grasa, masa magra, FFMI y nivel natural.
- Tarjeta de ranking FFMI con barra y explicación.
- Accesos rápidos: Nuevo, Análisis, Fotos y Fuerza.
- Tarjeta de recomposición desde el primer registro válido: grasa perdida/ganada y músculo
  ganado/perdido, con verde para mejoras y rojo para pérdidas.
- PRs actuales de banca, sentadilla y peso muerto con fecha.
- Comparativa corporal configurable, fotos recientes y herramientas.

### 3.5 Analítica avanzada
- Métricas: peso, % grasa, FFMI, FFM, pecho, cintura, brazo, sentadilla, banca y peso muerto.
- Filtros: **30 días, 90 días, 1 año y todo**.
- Curvas suavizadas (Catmull-Rom → Bézier), relleno degradado y puntos.
- Resumen superior con valor actual, inicial, diferencia absoluta y % de cambio.
- Los básicos se leen de Strength Records; las métricas corporales, de Body Records.

### 3.6 Comparación automática de fotos
- Filtro por tipo: todas, frente, perfil o espalda.
- Períodos: 1, 3, 6 o 12 meses y botón **“Comparar hoy vs hace 3 meses”**.
- Selecciona la foto más reciente y la más cercana **dentro de la ventana del período elegido**.
- Si se filtra por tipo, solo compara fotos de ese tipo; sin filtro prefiere el tipo de la foto actual.
- Dos paneles izquierdo/derecho con **zoom y paneo sincronizados**, restablecimiento y apertura
  individual.
- La etiqueta muestra los meses reales transcurridos entre ambas fotos.

### 3.7 Analizador de recomposición
- Masa grasa = peso × PGC; masa magra = peso − grasa.
- Compara primer registro válido vs último: grasa perdida/ganada y músculo ganado/perdido.
- Indica recomposición cuando baja la grasa y sube la masa magra.
- Verde para mejoras, rojo para pérdida de músculo; incluye explicación educativa.

### 3.8 Ranking natural de FFMI
| Nivel | FFMI normalizado |
|---|---|
| Novato | < 18 |
| Intermedio | 18 – 20 |
| Avanzado | 20 – 22 |
| Elite Natural | 22 – 24 |
| Excepcional | 24 – 25 |
| Extremadamente raro | ≥ 25 |

Incluye categoría actual, barra visual sobre escala 14–30, siguiente nivel y explicación.
Está integrado en el Dashboard, la calculadora de composición/FFMI y el detalle del registro.
Es una referencia educativa, no un diagnóstico.

### 3.9 Entrenamientos
- Sesiones activas con pausa/reanudación, cambio de unidad kg/lb y notas.
- Ejercicios, series con peso, reps, RPE/RIR, tipo de serie y supersets/circuitos.
- Rutinas reutilizables con series, reps, peso sugerido y descanso.
- Temporizador de descanso con aviso incluso con pantalla bloqueada.
- Resumen al finalizar: duración, volumen, series efectivas y récords.
- Estadísticas de entrenamiento y comparación con la sesión anterior.

### 3.10 Herramientas
FFMI, calorías (TMB/TDEE), 1RM + tabla de reps, discos + descanso, análisis de progreso,
comparación automática de fotos, recomposición, comparador manual de fotos y ritmo/índices.

## 4. Cálculos y reglas

- **Marina hombre:** `495 / (1.0324 − 0.19077·log10(cintura−cuello) + 0.15456·log10(altura)) − 450`
- **Marina mujer:** `495 / (1.29579 − 0.35004·log10(cintura+cadera−cuello) + 0.22100·log10(altura)) − 450`
- **Grasa (kg)** = peso × PGC/100 · **FFM** = peso − grasa
- **FFMI bruto** = FFM / altura(m)² · **FFMI normalizado** = bruto + 6.1·(1.80 − altura m)
- **Recomposición:** deltas `actual − inicio`; grasa y masa magra calculadas con peso y PGC.
- **SBD total** = sentadilla + banca + peso muerto, solo con los tres valores.
- **PR** = mejor valor; fecha = primera vez que se alcanzó ese máximo.
- **TMB Mifflin-St Jeor** y **TDEE** por actividad; metas calóricas y proteína g/kg.
- **1RM Epley** `w·(1+r/30)`, **Brzycki** `w·36/(37−r)` para `r ≤ 12`; promedio y tabla 1–15 reps.
- **Discos:** plan voraz por lado según barra y discos configurados.
- **Deltas:** diferencia absoluta y porcentual; **índices:** WHR y WHtR.
- Validaciones: peso 20–500 kg, estatura 100–250 cm, PGC 0–100 %, medidas 1–300 cm,
  pesos de fuerza 0–1000 kg.

## 5. Modelo de datos

### Room v6
- `records`: medidas, peso, PGC manual/calculado y columnas heredadas de 1RM.
- `photos`: `recordId` (FK con borrado en cascada), ruta relativa, fecha y `photoType`.
- `strength_records`: fecha, básicos y nota.
- Tablas de entrenamiento: `workout_exercises`, `workout_sessions`, `session_exercises`,
  `workout_sets`, `workout_routines`, `workout_routine_exercises`.
- DataStore: perfil (edad, sexo, estatura, actividad, unidad, barra, discos, referencia).

`photoType` se guarda como texto (`FRONT`, `SIDE`, `BACK`, `UNKNOWN`) con valor por defecto
`UNKNOWN` para fotos antiguas. Las columnas de 1RM en `records` se conservan solo por
compatibilidad de respaldos; la fuente de verdad de fuerza es `strength_records`.

### Migraciones
| Versión | Cambio |
|---|---|
| 1 → 2 | Tablas de entrenamiento (ejercicios, sesiones, series). |
| 2 → 3 | Supersets, tipo de serie y rutinas. |
| 3 → 4 | Pausas, descanso y segundos de descanso por ejercicio. |
| 4 → 5 | `strength_records` y copia automática de los 1RM existentes desde `records`. |
| 5 → 6 | `photos.photoType TEXT NOT NULL DEFAULT 'UNKNOWN'`. |

El esquema se exporta a `app/schemas/` mediante KSP (`room.schemaLocation`). La migración
5 → 6 se prueba sobre SQLite real con Robolectric, incluyendo el valor por defecto.

## 6. Respaldos y exportaciones

### ZIP
- Contiene `backup.json` + todas las fotos de `filesDir/photos/`.
- **Backup JSON v5:** incluye registros, fotos con tipo, entrenamientos y Strength Records.
- Importa versiones **1 a 5**. Los respaldos antiguos sin `strengthRecords` derivan los
  Strength Records desde los 1RM heredados de los Body Records.
- Validaciones: tamaño máximo de 2000 registros y 2000 fotos, IDs únicos, nombres de archivo
  seguros, imágenes declaradas presentes y tipos de foto válidos.
- Importar **reemplaza** el contenido actual; conviene exportar antes.

### CSV corporal
Cabeceras:
`id, timestamp, fecha, weightKg, neckCm, waistCm, hipsCm, chestCm, underbustCm, armCm,
forearmCm, thighCm, calfCm, pgcManual, pgcComputed, ffmiNormalizado, squat1rmKg, bench1rmKg,
deadlift1rmKg, note`

### CSV de fuerza
Cabeceras:
`id, timestamp, fecha, squat1rmKg, bench1rmKg, deadlift1rmKg, sbdTotalKg, note`

### Fotos
- Guardadas en `filesDir/photos/<registroId>/`.
- JPEG calidad 80, máximo 1280 px, privadas de la app.
- El ZIP conserva los archivos y sus tipos.

## 7. Estructura del proyecto

```
TapeLog/
├── settings.gradle.kts / build.gradle.kts / gradle/libs.versions.toml
├── app/
│   ├── build.gradle.kts
│   ├── schemas/com.tapelog.app.data.local.TapelogDatabase/6.json
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── res/                      # tema oscuro, FileProvider, icono
│       │   └── java/com/tapelog/app/
│       │       ├── TapelogApp.kt         # Application + AppContainer (DI mínima)
│       │       ├── MainActivity.kt
│       │       ├── core/                 # Theme, Format, Units (kg/lb)
│       │       ├── domain/
│       │       │   ├── model/            # Profile, Sex, WeightUnit, Lift, PhotoType…
│       │       │   ├── ProgressAnalytics.kt
│       │       │   ├── StrengthStats.kt
│       │       │   ├── SeriesPoint.kt
│       │       │   ├── WorkoutAnalytics.kt / WorkoutSummary.kt / WorkoutTimerMath.kt
│       │       │   └── calc/             # Marina, BodyComposition, FfmiRank, Recomposition,
│       │       │                         # Calories, OneRm, PlateCalculator, Deltas, Indices
│       │       ├── data/
│       │       │   ├── local/            # Entidades, DAO, Database y migraciones
│       │       │   ├── PhotoManager.kt
│       │       │   ├── ProfileStore.kt
│       │       │   ├── RecordRepository.kt
│       │       │   ├── StrengthRecordRepository.kt
│       │       │   ├── WorkoutRepository.kt / WorkoutRoutineRepository.kt
│       │       │   ├── BackupManager.kt  # ZIP, import, CSV corporal y CSV fuerza
│       │       │   └── ReportCard.kt
│       │       └── ui/
│       │           ├── nav/              # NavHost, rutas y menú de herramientas
│       │           ├── common/           # cards, campos, chips, LineChart, FfmiRankCard
│       │           ├── dashboard/
│       │           ├── analytics/
│       │           ├── photos/
│       │           ├── recomp/
│       │           ├── strength/
│       │           ├── history/
│       │           ├── edit/
│       │           ├── detail/
│       │           ├── calc/
│       │           ├── workout/
│       │           ├── settings/
│       │           └── gallery/
│       └── test/                         # Dominio + Room/Robolectric + migración
```

## 8. Navegación

Pestañas inferiores: **Inicio**, **Body**, **Entrenos**, **Herramientas**, **Ajustes**.

Rutas principales:
`dashboard`, `history`, `workouts`, `strength_records`, `strength/edit/{strengthId}`,
`edit/{recordId}`, `detail/{recordId}`, `compare`, `viewer/{photoId}`,
`analytics`, `photo_progress`, `calc_recomp`, `calc_ffmi`, `calc_calories`, `calc_onerm`,
`calc_plates`, `calc_photos`, `calc_misc`, `calc_menu`, `settings`.

## 9. Compilar y probar

### Requisitos
- JDK **17 o superior** (probado con JDK 21).
- Android SDK 35 y Build Tools 35.
- Android Studio Hedgehog o superior, o Gradle 8.9+.

### Debug
1. Copiar `local.properties.template` a `local.properties` y fijar `sdk.dir`.
2. Ejecutar:
   ```bash
   # Si falta el wrapper jar:
   gradle wrapper --gradle-version 8.9

   ./gradlew assembleDebug
   # APK: app/build/outputs/apk/debug/app-debug.apk
   ```
3. Instalar:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

### Pruebas
```bash
./gradlew testDebugUnitTest
```
Cubren FFMI, recomposición, PRs/fuerza, analítica de progreso, repositorios Room, respaldos y
migración 5 → 6. Las pruebas de Room/Robolectric usan una base en memoria.

### Release firmado
1. Generar keystore:
   ```bash
   keytool -genkey -v -keystore tapelog.jks -keyalg RSA -keysize 2048 -validity 10000 -alias tapelog
   ```
2. Configurar `signingConfigs` en `app/build.gradle.kts` y activar `signingConfig` en `release`.
3. ```bash
   ./gradlew assembleRelease
   ```

## 10. Privacidad y almacenamiento

- Sin cuentas, red, analytics ni publicidad.
- Datos en Room y DataStore; fotos en `filesDir/photos/`.
- Respaldo manual bajo demanda (ZIP/CSV) mediante el selector de documentos del sistema.
- El borrado total desde Ajustes elimina Body Records, Strength Records y fotos (no afecta a los entrenamientos).

## 11. Notas y límites conocidos

- El ranking FFMI es orientativo y educativo; no sustituye una evaluación clínica.
- El SBD total y su PR solo se calculan cuando los tres básicos están en el mismo registro.
- La comparación automática exige al menos otra foto dentro del período seleccionado; si no
  existe, se muestra un aviso para ampliar el rango.
- El comparador manual de fotos de Herramientas sigue disponible para elegir dos fechas
  cualesquiera.
- No hay pantalla separada de “perfil corporal”: el ranking FFMI se muestra en el Dashboard,
  en la calculadora de composición/FFMI y en el detalle del registro.
