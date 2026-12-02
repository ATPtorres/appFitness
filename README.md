# TapeLog — Bitácora personal de físico y gimnasio

App Android **offline-first, 100% local y sin cuentas**. Registra medidas corporales,
% grasa por el método de la Marina, FFMI, récords de fuerza, fotos de progreso,
analítica avanzada, calculadoras rápidas y respaldo manual (ZIP con datos + fotos, CSV).

## 1. Stack y por qué

| Capa | Elección | Motivo |
|---|---|---|
| Lenguaje | **Kotlin 2.0** | Tipado seguro, compilación rápida, ecosistema Jetpack estable. |
| UI | **Jetpack Compose + Material 3** | UI declarativa, sencilla para pantallas de formularios y listas. |
| Persistencia | **Room (SQLite) 2.7** | Consultas relacionales registro ↔ fotos, migraciones versionadas y pruebas. |
| Preferencias | **DataStore (Preferences)** | Perfil, unidad preferida, barra y discos por defecto. |
| Imágenes | **Coil** | Carga eficiente de miniaturas desde `filesDir`. |
| Serialización | **kotlinx.serialization** | Backup JSON dentro de ZIP. |
| Gráficos | **Canvas + Compose** | Curvas suavizadas (Catmull-Rom → Bézier) sin dependencias externas. |
| Arquitectura | MVVM ligera + capa de dominio pura | Cálculos en objetos sin Android (testables); UI sin lógica de negocio. |

Flutter se descarta para esta app personal: no necesita multiplataforma y Kotlin/Compose
aprovecha mejor cámara/galería nativas, FileProvider, Room y almacenamiento privado con
APK liviano.

## 2. Funcionalidades

### Body Records (composición y medidas)
- Peso, talla, cuello, cintura, cadera, pecho, bajo pecho, brazo, antebrazo, muslo y pantorrilla.
- PGC por método de la Marina o manual (el manual sobrescribe al calculado).
- Masa grasa, FFM, FFMI bruto y FFMI normalizado a 1.80 m.
- Fotos por registro clasificadas como **Frente**, **Perfil**, **Espalda** o **Sin clasificar**
  (también al crear/editar el registro).

### Strength Records (sistema independiente)
- Entidad propia (`strength_records`) con fecha, sentadilla, banca, peso muerto y nota.
- Historial, alta y edición independientes de los Body Records.
- **PR actual y fecha** de cada básico y del **SBD total** (solo cuando están los tres).
- Gráfico histórico por levantamiento o total SBD.
- Trofeo en registros que fijaron un PR y distintivo **NUEVO PR** en el último.

### Dashboard
- Último peso, % grasa, FFM, FFMI y nivel natural.
- Tarjeta de ranking FFMI.
- Accesos rápidos a nuevo registro, análisis, fotos y fuerza.
- Tarjeta de **recomposición** desde el primer registro válido: grasa perdida y masa magra ganada.
- PRs actuales de banca, sentadilla, peso muerto y SBD total con fecha.
- Comparativa corporal configurable y fotos recientes.

### Analítica avanzada
- Métricas: peso, % grasa, FFMI, FFM, pecho, cintura, brazo, sentadilla, banca y peso muerto.
- Filtros temporales: **30 días, 90 días, 1 año, todo**.
- Curvas suavizadas y resumen con valor actual, inicial, diferencia absoluta y % de cambio.
- Los básicos se leen desde Strength Records; el resto desde Body Records.

### Comparación automática de fotos
- Selección de tipo (todas / frente / perfil / espalda) y período (1, 3, 6, 12 meses).
- Botón **“Comparar hoy vs hace 3 meses”**.
- Elige automáticamente la foto más reciente y la más cercana a la fecha objetivo.
- Dos paneles con zoom y paneo **sincronizados**, restablecimiento y apertura individual.

### Analizador de recomposición
- Masa grasa y masa magra al inicio y al momento actual.
- Grasa perdida/ganada y masa magra ganada/perdida.
- Verde para mejoras, rojo para pérdida de músculo, con explicación educativa.

### Ranking natural de FFMI
| Nivel | FFMI normalizado |
|---|---|
| Novato | < 18 |
| Intermedio | 18 – 20 |
| Avanzado | 20 – 22 |
| Elite Natural | 22 – 24 |
| Excepcional | 24 – 25 |
| Extremadamente raro | ≥ 25 |

Barra visual sobre escala 14–30, categoría actual, siguiente nivel y explicación. Integrado en
Dashboard, calculadora FFMI y detalle del registro.

### Herramientas
FFMI, calorías (TMB/TDEE), 1RM + tabla de reps, discos + descanso, análisis de progreso,
comparación de fotos, recomposición y ritmo/índices.

## 3. Estructura del proyecto

```
TapeLog/
├── settings.gradle.kts / build.gradle.kts / gradle/libs.versions.toml
├── app/
│   ├── build.gradle.kts
│   ├── schemas/                         # Esquema Room exportado (v6)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── res/                     # tema oscuro, FileProvider, icono adaptativo
│       │   └── java/com/tapelog/app/
│       │       ├── TapelogApp.kt        # Application + AppContainer (DI mínima)
│       │       ├── MainActivity.kt
│       │       ├── core/                # Theme, Format, Units (kg/lb)
│       │       ├── domain/
│       │       │   ├── model/           # Sex, ActivityLevel, WeightUnit, Lift, Profile, PhotoType
│       │       │   ├── ProgressAnalytics.kt
│       │       │   ├── StrengthStats.kt
│       │       │   ├── SeriesPoint.kt
│       │       │   └── calc/            # Marina, BodyComposition, FfmiRank, Recomposition,
│       │       │                        # Calories, OneRm, PlateCalculator, Deltas, Indices
│       │       ├── data/
│       │       │   ├── local/           # Entidades Room, DAO, Database + migraciones
│       │       │   ├── PhotoManager.kt
│       │       │   ├── ProfileStore.kt
│       │       │   ├── RecordRepository.kt
│       │       │   ├── StrengthRecordRepository.kt
│       │       │   ├── BackupManager.kt # ZIP (json+fotos), import, CSV body y CSV fuerza
│       │       │   └── ReportCard.kt
│       │       └── ui/
│       │           ├── nav/             # NavHost, rutas, menú de herramientas
│       │           ├── common/          # cards, campos, chips, LineChart, FfmiRankCard
│       │           ├── dashboard/       # Inicio con recomposición y PRs
│       │           ├── analytics/       # Gráficos y resumen por métrica/período
│       │           ├── photos/          # Comparación automática sincronizada
│       │           ├── recomp/          # Analizador de recomposición
│       │           ├── strength/        # Historial, PRs, alta y edición de fuerza
│       │           ├── history/         # Cronología + gráfico de peso
│       │           ├── edit/            # Nuevo/editar body record + clasificación de fotos
│       │           ├── detail/          # Detalle, ranking FFMI, comparativa, exportar
│       │           ├── calc/            # FFMI, calorías, 1RM, discos, fotos, ritmo
│       │           ├── settings/        # Perfil, almacenamiento, respaldo, borrado
│       │           └── gallery/         # Visor con zoom/pan
│       └── test/                        # Dominio puro + Room/Robolectric + migración
```

## 4. Reglas de cálculo implementadas

- **Marina hombre:** `495 / (1.0324 − 0.19077·log10(cintura−cuello) + 0.15456·log10(altura)) − 450`
- **Marina mujer:** `495 / (1.29579 − 0.35004·log10(cintura+cadera−cuello) + 0.22100·log10(altura)) − 450`
- **Grasa (kg)** = peso × PGC/100 · **FFM** = peso − grasa
- **FFMI bruto** = FFM / altura(m)² · **FFMI normalizado** = bruto + 6.1·(1.80 − altura m)
- **Ranking FFMI:** Novato < 18, Intermedio 18–20, Avanzado 20–22, Elite Natural 22–24,
  Excepcional 24–25, Extremadamente raro ≥ 25 (referencia educativa, no diagnóstico).
- **Recomposición:** grasa = peso × PGC; magra = peso − grasa; deltas actual − inicio.
- **TMB Mifflin-St Jeor** y **TDEE** por factor de actividad; metas −15/−20% y +10/+15% y proteína g/kg.
- **1RM Epley** `w·(1+r/30)`, **Brzycki** `w·36/(37−r)` (r ≤ 12), promedio; tabla 1–15 reps con %1RM.
- **SBD total** = sentadilla + banca + peso muerto, solo con los tres valores.
- **PR** = mejor valor; la fecha mostrada es la primera vez que se alcanzó ese máximo.
- **Deltas:** diferencia absoluta y porcentual; **índices:** WHR y WHtR.

## 5. Base de datos y respaldos

- **Room v6**. La migración `5 → 6` añade `photos.photoType TEXT NOT NULL DEFAULT 'UNKNOWN'`;
  las fotos antiguas quedan como “Sin clasificar”.
- El esquema se exporta en `app/schemas/` y se valida con pruebas de migración.
- **Backup JSON v5**: incluye tipos de foto y registros de fuerza. Se aceptan respaldos desde la
  versión 1; si un respaldo antiguo no trae `strengthRecords`, los 1RM guardados en los body
  records se migran a Strength Records al importar.
- **CSV body** incluye FFMI normalizado; **CSV de fuerza** incluye fecha y SBD total.
- Las fotos viven en `filesDir/photos/<registroId>/` (privadas, JPEG 80, máx 1280 px).

## 6. Compilar el APK

### Requisitos
- **JDK 17 o superior** (probado con JDK 21).
- **Android Studio** Hedgehog (2023.1) o superior, o SDK Android 35 + Build Tools 35.
- SDK Platform 35 y platform-tools instalados.

### Pasos
1. Copiar `local.properties.template` a `local.properties` y fijar `sdk.dir`.
2. Abrir la carpeta `TapeLog/` en Android Studio **o** por CLI:
   ```bash
   # Si falta el wrapper jar, generarlo una vez con Gradle 8.9 instalado:
   gradle wrapper --gradle-version 8.9

   ./gradlew assembleDebug
   # Salida: app/build/outputs/apk/debug/app-debug.apk
   ```
3. Instalar en el teléfono con depuración USB:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

### Pruebas
```bash
./gradlew testDebugUnitTest
```
Cubren FFMI ranking, recomposición, estadísticas y PRs de fuerza, analítica de progreso,
repositorios Room, respaldos y migración 5 → 6.

### APK release firmado
1. Generar keystore:
   ```bash
   keytool -genkey -v -keystore tapelog.jks -keyalg RSA -keysize 2048 -validity 10000 -alias tapelog
   ```
2. Configurar `signingConfigs` en `app/build.gradle.kts` y activar `signingConfig` en `release`.
3. ```bash
   ./gradlew assembleRelease
   ```

## 7. Notas de uso

- La unidad de carga (kg/lb) se define en Ajustes; todos los pesos se guardan internamente en kg.
- El PGC manual sobrescribe al calculado por la Marina.
- Los básicos se registran en **Strength Records**, no en el body record.
- La comparación automática de fotos usa el tipo elegido; si no encuentra el mismo tipo en la
  fecha objetivo, usa la foto más cercana disponible de ese período.
- Todo funciona sin red; no hay cuentas, telemetría ni servicios externos.
