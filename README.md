# TapeLog — Bitácora personal de físico y gimnasio

App Android **offline-first, 100% local y sin cuentas** para registrar composición corporal,
medidas, fotos de progreso, entrenamientos y fuerza. Incluye analítica avanzada, comparación
automática de fotos, análisis de recomposición, ranking natural de FFMI y respaldo manual.

## 1. Estado actual

| Elemento | Valor |
|---|---|
| Versión de la app | **1.4.0** (`versionCode 5`) |
| minSdk / targetSdk / compileSdk | **26 / 35 / 35** |
| Room | **2.7.2** → esquema **v14** exportado en `app/schemas/` |
| Respaldo JSON | **v9** (acepta v1–v9) |
| Kotlin / AGP / KSP | 2.0.20 / 8.7.3 / 2.0.20-1.0.25 |
| Compose BOM | 2024.09.03 (Material 3, tema oscuro) |
| Gradle wrapper | 8.9 |
| Pruebas | **110** (dominio puro, Room/Robolectric y migraciones) |

## 2. Stack y decisiones

| Capa | Elección | Motivo |
|---|---|---|
| Lenguaje | Kotlin 2.0 | Tipado seguro y ecosistema Jetpack estable. |
| UI | Jetpack Compose + Material 3 | Formularios, listas y tarjetas declarativas. |
| Persistencia | Room 2.7 | Relaciones registro ↔ fotos, migraciones versionadas y pruebas. |
| Preferencias | DataStore Preferences | Perfil, unidad, barra, discos y métricas del Dashboard. |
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

### 3.4 Inicio y Dashboard
- **Pantalla principal en cuadrícula de dos columnas** con bloques cuadrados: cada módulo abre
  su propia vista y las rutinas guardadas aparecen como bloques sin límite de cantidad.
- La tarjeta de entrenamiento activo aparece arriba con acceso directo para continuar.
- Tocar una rutina abre su detalle con ejercicios, objetivos y acción **Iniciar rutina**.
- **Lista de seguimiento personalizable** con 14 métricas disponibles: peso, % grasa, FFMI,
  masa magra, pecho, cintura, brazo, antebrazo, muslo, pantorrilla, banca, sentadilla,
  peso muerto y SBD total.
- Por defecto muestra **Peso, % Grasa, FFMI, Masa magra, Banca, Sentadilla y Peso muerto** en
  ese orden. El orden y la selección se guardan en DataStore.
- Tocar una métrica abre su gráfico histórico en Analítica con esa métrica preseleccionada.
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
- **Series semanales por grupo muscular**: series efectivas de la semana actual
  (lunes–hoy) con ponderación fraccional (principal 1.0, secundarios 0.5), con nombre y
  color por grupo muscular y **sin tonelaje**.
- **Frecuencia de entrenamiento semanal por grupo muscular**: sesiones distintas de la
  semana en las que se entrenó cada grupo muscular, para detectar prioridades y descuidos.
  No muestra tonelaje, solo el conteo de sesiones.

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
- Sesiones activas con pausa/reanudación, unidad independiente por ejercicio (kg/lb), notas y
  descanso configurable por ejercicio.
- Tarjetas de ejercicio plegables: al contraerlas muestran nombre, series completadas, volumen y
  si hay récord personal.
- Cada ejercicio exige un **músculo primario** elegido en un desplegable Material 3 de un
  catálogo fijo de 19 grupos; no se admite texto libre ni guardar sin músculo.
- Series con columnas **S · Anterior · Peso · Reps/s · RIR · ✓**, sin desplazamiento horizontal:
  números grandes, entradas rápidas y guardado automático.
- **Series por repeticiones o por tiempo**: el menú de cada serie alterna entre ambos modos; las
  series por tiempo guardan la duración en segundos (plancha, isométricos) y no suman volumen.
- **Selector visual de discos** con `+` en cada serie y en la calculadora: se escribe el peso
  total y la unidad (kg/lb), y la app muestra cada disco por lado como icono de gimnasio.
- **Formularios ergonómicos para una mano**: etiquetas con `*` para campos obligatorios, leyenda
  de obligatoriedad y barra inferior fija con la acción principal.
- Al completar una serie se marca con tarjeta verde, borde, check relleno, texto atenuado y una
  animación breve; es imposible confundirla con una pendiente.
- El RIR es el único indicador de esfuerzo (se eliminó el RPE de la interfaz, la base de datos y
  los respaldos).
- Eliminar un ejercicio de la sesión o de una rutina pide confirmación. Eliminar una serie con
  datos también; la última serie y cualquier serie concreta se pueden borrar y se renumeran.
- Reemplazar un ejercicio conserva series, peso, repeticiones, RIR y estado de completado.
- Reordenar ejercicios con pulsación larga y arrastre, con vista previa en tiempo real y orden
  persistido.
- Descartar un entrenamiento activo pide confirmación y no genera historial, estadísticas ni PR.
- Rutinas reutilizables con series, reps, peso sugerido, descanso y modo reps/tiempo.
- **Gestor de rutinas en cuadrícula**: rutinas sueltas y carpetas ilimitadas. Cada tarjeta de
  rutina incorpora un menú de tres puntos con **Exportar rutina (texto plano)**, **Volumen**,
  **Mover** y **Duplicar**; el diálogo de edición queda centrado en iniciar, añadir ejercicios,
  reordenar, editar y eliminar, sin duplicar esas acciones.
- **Menú de carpeta sin duplicados** con abrir, volumen ponderado, resumen, exportación completa,
  nueva rutina, renombrar y eliminar.
- **Volumen muscular ponderado** por rutina y por carpeta, con interruptor de **volumen
  indirecto**. Desactivado cuenta solo las series directas (las indirectas aportan `0`);
  activado suma también los músculos secundarios con la ponderación configurada.
- La preferencia de volumen indirecto se guarda en DataStore y se comparte entre el gestor de
  rutinas, el detalle de rutina y las exportaciones en texto plano.
- **Exportación en texto plano**: una rutina individual o todas las rutinas de una carpeta con
  divisor claro, resumen consolidado y modo `[indirecto: ON/OFF]` indicado en el texto. El
  resultado se puede copiar al portapapeles.
- Temporizador de descanso con presets de 30/60/90/120/180 s, aviso repetido (3 veces), sonido
  de alarma, vibración intermitente y notificación visible incluso con la pantalla bloqueada.
- Resumen al finalizar: duración, volumen, series efectivas, RIR medio y récords.
- Estadísticas de entrenamiento y comparación con la sesión anterior.

### 3.10 Herramientas
FFMI, calorías (TMB/TDEE), 1RM + tabla de reps, discos + descanso (con selector rápido de discos
por peso total y unidad, e iconos por lado), análisis de progreso,
comparación automática de fotos, recomposición, comparador manual de fotos y ritmo/índices.

### 3.11 Catálogo de grupos musculares
Identificadores estables (se guardan tal cual en la base de datos) y nombres visibles:

| ID | Nombre | ID | Nombre |
|---|---|---|---|
| `CHEST` | Pecho | `LOWER_BACK` | Espalda baja |
| `LATS` | Dorsal | `ABDOMEN` | Abdomen |
| `UPPER_BACK` | Espalda alta | `QUADS` | Cuádriceps |
| `TRAPS` | Trapecio | `HAMSTRINGS` | Isquiotibiales |
| `LATERAL_DELTS` | Hombro lateral | `GLUTES` | Glúteos |
| `REAR_DELTS` | Hombro posterior | `CALVES` | Gemelos |
| `FRONT_DELTS` | Hombro anterior | `SOLEUS` | Sóleo |
| `TRICEPS` | Tríceps | `ADDUCTORS` | Aductores |
| `BICEPS` | Bíceps | `ABDUCTORS` | Abductores |
| `NECK` | Cuello | `FOREARMS` | Antebrazo |

Cada grupo tiene además un color estable para gráficos. Los ejercicios creados antes de la
versión 7 reciben `UPPER_BACK` por defecto al migrar, sin pérdida de datos. `ABDOMEN` se añadió
en la versión 11 junto a la categoría de ejercicio.

### 3.12 Categorías y catálogo de ejercicios

- Cada ejercicio tiene una **categoría**: `GYM` (Gimnasio) o `BODYWEIGHT` (Calistenia / peso
  corporal). Se muestra en la lista de ejercicios y se elige al crear o editar, con chips.
- **Catálogo de fábrica**: al arrancar, si la tabla `workout_exercises` está vacía se siembran
  **103 ejercicios** (72 de gimnasio y 31 de calistenia) cubriendo 15 grupos musculares con su
  músculo principal y sus secundarios. No se vuelve a sembrar aunque se archiven todos.
- La migración **10 → 11** añade `workout_exercises.category TEXT NOT NULL DEFAULT 'GYM'`;
  los ejercicios existentes quedan como `GYM` sin tocar sus datos.
- **Respaldo v9**: incluye la categoría. Se siguen aceptando respaldos v1 a v8, que reciben
  `GYM` por defecto.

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
- **Duración estimada de rutina:** 60 s de ejecución por serie de repeticiones (o la duración
  objetivo en series por tiempo) + descanso configurado entre series; el último descanso de cada
  ejercicio no se suma.
- **Volumen muscular ponderado:** cada serie directa suma el peso del músculo principal y cada
  serie indirecta el peso del músculo secundario. Con volumen indirecto desactivado, las series
  secundarias aportan `0`.
- **Volumen estimado de rutina (kg):** `peso sugerido × series objetivo × repeticiones objetivo`.
  Los rangos como `8-12` usan el punto medio; las series por tiempo no suman volumen.
- **Discos:** plan voraz por lado según barra y discos configurados.
- **Deltas:** diferencia absoluta y porcentual; **índices:** WHR y WHtR.
- Validaciones: peso 20–500 kg, estatura 100–250 cm, PGC 0–100 %, medidas 1–300 cm,
  pesos de fuerza 0–1000 kg.

## 5. Modelo de datos

### Room v14
- `records`: medidas, peso, PGC manual/calculado y columnas heredadas de 1RM.
- `photos`: `recordId` (FK con borrado en cascada), ruta relativa, fecha y `photoType`.
- `strength_records`: fecha, básicos y nota.
- `workout_exercises`: músculo principal, músculos secundarios, categoría, unidad preferida y
  descripción editable.
- Tablas de entrenamiento: `workout_sessions`, `session_exercises`, `workout_sets` (RIR,
  `trackingType` REPS/TIME, `durationSeconds`, fallo y dropsets), `workout_routines`,
  `workout_routine_exercises` (objetivos de reps/tiempo, descanso y superseries) y
  `routine_folders` para organizar rutinas.
- DataStore: perfil (edad, sexo, estatura, actividad, unidad, barra, discos, referencia,
  ponderación muscular primaria/secundaria y volumen indirecto), recordatorios y
  `dashboard_metrics` (orden de la lista de seguimiento).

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
| 6 → 7 | Reconstrucción de `workout_exercises` con `primaryMuscle TEXT NOT NULL`; los nombres antiguos se mapean a IDs y lo desconocido pasa a `UPPER_BACK`, preservando sesiones, series y rutinas. |
| 7 → 8 | `workout_exercises.preferredUnit`, `session_exercises.unit` y reconstrucción de `workout_sets` sin `rpe`. La unidad de cada ejercicio se hereda de su sesión más reciente. |
| 8 → 9 | `workout_sets.trackingType` (`REPS`/`TIME`) y `durationSeconds`; `workout_routine_exercises.targetType` y `targetDurationSeconds`. Las filas existentes quedan en modo repeticiones. |
| 9 → 10 | Músculos secundarios por ejercicio, series al fallo, dropsets, carpetas de rutinas y `workout_routines.folderId`. |
| 10 → 11 | `workout_exercises.category TEXT NOT NULL DEFAULT 'GYM'`. |
| 11 → 12 | Las dominadas de fábrica pasan de `UPPER_BACK` a `LATS` sin tocar ejercicios renombrados. |
| 12 → 13 | Jalones al pecho y pull-over en polea alta pasan de `UPPER_BACK` a `LATS`. |
| 13 → 14 | `workout_exercises.description TEXT NOT NULL DEFAULT ''`. |

El esquema se exporta a `app/schemas/` mediante KSP (`room.schemaLocation`). Las migraciones
se prueban sobre SQLite real con Robolectric; la 6 → 7 verifica el mapeo, la 7 → 8 comprueba
la retirada de RPE, la conservación de RIR y el relleno de unidades, la 8 → 9 valida los
nuevos campos de series y rutinas, y las migraciones 9 → 14 cubren volumen muscular, carpetas,
categorías y descripciones sin pérdida de datos.

## 6. Respaldos y exportaciones

### ZIP
- Contiene `backup.json` + todas las fotos de `filesDir/photos/`.
- **Backup JSON v9:** incluye registros, fotos con tipo, entrenamientos (músculo como ID),
  Strength Records, unidad preferida por ejercicio, series por reps o por tiempo, fallo,
  dropsets, músculos secundarios, categorías, carpetas y rutinas.
- Importa versiones **1 a 9**. Los respaldos antiguos sin `strengthRecords` derivan los
  Strength Records desde los 1RM heredados de los Body Records; los que no traen unidad
  asumen kg y los que no traen categoría reciben `GYM`.
- Validaciones: tamaño máximo de 2000 registros y 2000 fotos, IDs únicos, nombres de archivo
  seguros, imágenes declaradas presentes y tipos de foto válidos.
- Importar **reemplaza** el contenido actual; conviene exportar antes.

### Exportación de rutinas en texto plano
- **Rutina individual:** solo la rutina seleccionada, con sus ejercicios, series ponderadas por
  grupo muscular, duración estimada, totales y volumen en kg.
- **Carpeta completa:** todas las rutinas separadas por un divisor y un resumen consolidado al
  final con rutinas, duración, series, ejercicios, volumen y series ponderadas por músculo.
- El encabezado de volumen muscular indica el modo usado: `[indirecto: ON]` o `[indirecto: OFF]`.
  Ese estado es el mismo que se configura en el modal de volumen y se persiste en DataStore.
- Plantilla base por rutina:

```text
Nombre de la rutina
--------------------------
Ejercicios de la rutina:
- [N] series [Nombre del ejercicio] x[reps] reps - [T]seg rest.

Series por grupo muscular (ponderado) [indirecto: ON/OFF]:
- [Grupo muscular]: [series]

---------------------------
Duración estimada de la rutina: [valor]
Series totales: [valor]
Ejercicios totales: [valor]
Volumen en kg: [valor]
```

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
│   ├── schemas/com.tapelog.app.data.local.TapelogDatabase/14.json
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
│       │       │   ├── RoutineInsights.kt  # duración y volumen muscular ponderado
│       │       │   ├── RoutineExport.kt    # exportación de rutinas/carpetas a texto plano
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
│       │           ├── home/             # cuadrícula de Inicio y detalle de rutina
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

La pestaña **Inicio** siempre vuelve a la cuadrícula (`home`): limpia las pantallas anidadas y
no duplica entradas en la pila. Al cambiar a otra pestaña se guarda su estado y se restaura al
regresar. Volver a tocar la pestaña activa no hace nada. El Dashboard sigue disponible como
módulo independiente dentro de la cuadrícula.

Rutas principales:
`home`, `routine/{routineId}`, `dashboard`, `history`, `workouts`, `strength_records`,
`strength/edit/{strengthId}`,
`edit/{recordId}`, `detail/{recordId}`, `compare`, `viewer/{photoId}`,
`analytics?metric={metric}`, `dashboard_customize`, `photo_progress`, `calc_recomp`,
`calc_ffmi`, `calc_calories`, `calc_onerm`, `calc_plates`, `calc_photos`, `calc_misc`,
`calc_menu`, `settings`.

`analytics?metric=` acepta cualquiera de las 14 métricas y preselecciona su gráfico.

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
Cubren FFMI, recomposición, PRs/fuerza, analítica de progreso, series semanales por músculo,
catálogo de grupos musculares, lista de seguimiento y su persistencia en DataStore,
repositorios Room, respaldos, navegación de la pestaña Inicio, ponderación muscular, duración
estimada de rutinas, exportación en texto plano y migraciones hasta 13 → 14.
El módulo de entrenamientos añade pruebas de borrado de ejercicios y series, reemplazo,
reordenación, unidades por ejercicio, descarte de sesión, precarga de series, temporizador de
descanso, conversión kg/lb, series por tiempo y rutinas con objetivo temporal, y persistencia de
la sesión activa al reabrir la base.
Las pruebas de Room/Robolectric usan una base en memoria o SQLite real.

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

