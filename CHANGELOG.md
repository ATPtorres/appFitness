# Changelog

Todas las versiones notables de TapeLog. Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/).

## [1.4.0] - 2026-12-12

### Añadido
- **Series al fallo y dropsets**: cada serie efectiva puede marcarse como "al fallo" y registrar bajadas de peso/repeticiones dentro de la misma serie. Las bajadas se muestran diferenciadas en el registro (D + detalle), suman volumen y no crean series extra.
- **Músculos secundarios por ejercicio**: al crear/editar un ejercicio se pueden seleccionar músculos secundarios. El volumen semanal los cuenta como 0.5 series por defecto y el primario como 1.0 (ponderación configurable).
- **Duración estimada de rutina**: al crear/editar rutinas se muestra la duración total estimada (descansos configurados + 1 minuto base por serie de repeticiones, o duración objetivo en series por tiempo).
- **Desglose de volumen muscular de rutina**: botón "Volumen muscular" en la creación/edición de rutinas y en el detalle de rutina, con contribución primaria y secundaria ponderada.
- **Carpetas ilimitadas de rutinas**: crear, renombrar, eliminar y mover rutinas a carpetas (Torso/Pierna, Full Body, Push/Pull/Legs o personalizadas). Inicio agrupa las rutinas por carpeta; "Sin carpeta" para rutinas sueltas.
- **Categoría por ejercicio** (`ExerciseCategory`): `GYM` (Gimnasio) o `BODYWEIGHT` (Calistenia / peso corporal). Se muestra en la lista de ejercicios y se elige al crear o editar.
- **Grupo muscular `ABDOMEN`**: identificador estable para los ejercicios abdominales, con color propio y alias heredados (`abdomen`, `abdominales`, `abs`).
- **Catálogo de fábrica de 103 ejercicios** (72 de gimnasio y 31 de calistenia) en 15 grupos musculares, con principal y secundarios: se siembra al arrancar solo si `workout_exercises` está vacía y no vuelve a sembrar aunque se archive todo.
- **Diálogo de gestión de rutina**: la lista de ejercicios ahora es scrolleable con altura limitada; con muchas rutinas los botones **Volumen / Mover / Duplicar / Eliminar** se salían de la pantalla y quedaban inaccesibles. Siguen fijos debajo del listado.
- Pruebas nuevas: `ExerciseCategoryTest`, `ExerciseCategoryMigrationTest`, `DefaultCatalogSeedTest` y respaldos v9.

### Cambiado
- **Room 9 -> 10**: workout_exercises.secondaryMuscles, workout_sets.isFailure/dropsCsv, tabla outine_folders y workout_routines.folderId.
- **Backup JSON v8**: incluye músculos secundarios, fallo/drops, carpetas y asignación de carpeta; acepta versiones 1-8.
- **Room 10 -> 11**: `workout_exercises.category TEXT NOT NULL DEFAULT 'GYM'`; los ejercicios existentes quedan como `GYM` sin tocar el resto de sus datos.
- **Backup JSON v9**: incluye la categoría del ejercicio; se aceptan versiones 1-9 (las anteriores reciben `GYM`).
- La analítica muestra series ponderadas (principal 1.0 / secundario 0.5) y el volumen incluye drops.
- **Series semanales por grupo muscular**: se eliminó el tonelaje de la tarjeta; ahora solo muestra series ponderadas (principal 1.0 / secundario 0.5, p. ej. Pecho 3, Tríceps 1.5).
- **"Volumen por grupo muscular" → "Frecuencia de entrenamiento semanal por grupo muscular"**: cuenta las sesiones distintas de la semana (lunes–hoy) por grupo muscular y oculta por completo el tonelaje.
- **Diálogo de gestión de rutina**: la lista de ejercicios ahora es scrolleable con altura limitada; con muchas rutinas los botones **Volumen / Mover / Duplicar / Eliminar** se salían de la pantalla y quedaban inaccesibles. Siguen fijos debajo del listado.
- Pruebas nuevas: migración 9->10, ponderación de músculos secundarios, volumen con drops/fallo, duración estimada y parseo de drops.
## [1.3.0] – 2026-12-12

### Añadido
- **Inicio en cuadrícula de 2 columnas** con bloques cuadrados: cada módulo abre una vista
  independiente y las rutinas guardadas aparecen como bloques ilimitados.
- **Detalle de rutina** accesible al tocar su bloque, con ejercicios, objetivos y acción
  **Iniciar rutina**; la tarjeta de entrenamiento activo permite continuar desde Inicio.
- **Series por repeticiones o por tiempo** con selector en cada serie: las series por tiempo
  guardan la duración en segundos y no suman volumen; los resúmenes muestran el tiempo total.
- **Objetivos de rutina por reps o duración** al añadir ejercicios a una plantilla.
- **Selector visual de discos** con botón `+` en la calculadora y en cada serie: peso total y
  unidad kg/lb, con cada disco por lado representado como icono de gimnasio.
- **Formularios ergonómicos para una mano**: campos obligatorios con `*`, leyenda de
  obligatoriedad y barra inferior fija con la acción principal en fuerza, body record y rutinas.
- **Rediseño completo de Entrenos** orientado a móvil y uso con una mano: tarjetas plegables,
  filas de serie compactas `S · Anterior · Peso · Reps · RIR · ✓`, entradas numéricas grandes,
  guardado automático y acciones principales a 1–2 toques.
- **Unidad independiente por ejercicio** (kg/lb), con selector compacto, persistencia en el
  catálogo y en cada sesión sin alterar el resto de ejercicios.
- **Reordenación drag & drop** de ejercicios con pulsación larga, vista previa en tiempo real y
  orden persistido.
- **Reemplazo de ejercicio** conservando series, peso, repeticiones, RIR y estado de completado.
- **Borrado seguro**: ejercicios de rutina/sesión y series con datos piden confirmación; las
  series restantes se renumeran automáticamente.
- **Descartar entrenamiento activo** con confirmación, sin historial, estadísticas ni PR.
- **Estado de serie completada inequívoco**: tarjeta y borde verdes, check relleno, opacidad y
  animación breve.
- **Aviso de descanso reforzado**: presets de 30/60/90/120/180 s, tres avisos cada 15 s, sonido
  de alarma, vibración intermitente, notificación visible y acción para detener el aviso.

### Cambiado
- **Room 7 → 8**: se elimina `workout_sets.rpe`; se añaden `workout_exercises.preferredUnit` y
  `session_exercises.unit`. La unidad de cada ejercicio se hereda de su sesión más reciente y se
  preservan series, repeticiones, RIR, pesos e historial.
- **Room 8 → 9**: `workout_sets.trackingType` (`REPS`/`TIME`) y `durationSeconds`;
  `workout_routine_exercises.targetType` y `targetDurationSeconds`. Las series existentes
  conservan sus datos y quedan en modo repeticiones.
- **Backup JSON v7**: guarda la unidad por ejercicio y el modo/duración de series y rutinas;
  acepta versiones 1–7. Las versiones antiguas asumen kg y modo repeticiones.
- El RIR es el único indicador de esfuerzo en la interfaz, estadísticas, resúmenes y respaldos.
- La analítica muestra el RIR medio de las series efectivas.
- Pruebas nuevas: borrado de ejercicio y serie, reemplazo, reordenación, unidades por ejercicio,
  descarte de sesión, precarga de series, conversión kg/lb, persistencia de la sesión activa,
  temporizador con presets 30/60/90/120/180 s, series por tiempo, rutinas con objetivo temporal
  y migraciones 7 → 8 y 8 → 9.

## [1.2.0] – 2026-12-02

### Añadido
- **Catálogo estandarizado de grupos musculares** (`MuscleGroup`): 19 identificadores estables
  (`CHEST`, `LATS`, `UPPER_BACK`, `TRAPS`, `LATERAL_DELTS`, `REAR_DELTS`, `FRONT_DELTS`,
  `TRICEPS`, `BICEPS`, `NECK`, `LOWER_BACK`, `QUADS`, `HAMSTRINGS`, `GLUTES`, `CALVES`,
  `SOLEUS`, `ADDUCTORS`, `ABDUCTORS`, `FOREARMS`) con nombre visible y color.
- **Selector obligatorio de músculo primario** al crear ejercicios, con desplegable Material 3;
  no se permite guardar sin nombre o sin músculo.
- **Series semanales por grupo muscular** en analítica: series efectivas de la semana actual
  (lunes–hoy) agrupadas por músculo primario, con barras de color.
- **Lista de seguimiento del Dashboard personalizable**: 14 métricas disponibles, selección y
  reordenación en **Ajustes → Dashboard → Personalizar Dashboard**, persistida en DataStore.
- **Accesos directos desde el Dashboard**: cada métrica abre Analítica con su gráfico
  preseleccionado (`analytics?metric=...`).
- Pruebas nuevas: `MuscleGroupTest`, `DashboardWatchlistTest`, `ProfileStoreWatchlistTest`,
  `ExerciseMuscleMigrationTest` y `TabNavigationTest`.

### Cambiado
- **Room 6 → 7**: `workout_exercises.primaryMuscle TEXT NOT NULL`. Los valores antiguos se
  mapean a IDs estables; los desconocidos o nulos pasan a `UPPER_BACK`. Se preservan sesiones,
  series y rutinas asociadas.
- Los respaldos exportan e importan el músculo como ID; los respaldos antiguos siguen siendo
  compatibles y se traducen al catálogo actual.
- La lista de seguimiento por defecto es **Peso, % Grasa, FFMI, Masa magra, Banca, Sentadilla
  y Peso muerto**, en ese orden.

### Corregido
- **Botón Inicio**: siempre regresa al Dashboard desde Body, Entrenos, Herramientas o Ajustes,
  sin duplicar entradas en la pila y sin perder el estado al cambiar de pestaña.

## [1.1.0] — 2026-12-02

### Añadido
- **Analítica avanzada de progreso** (`ui/analytics`): gráficos suavizados de peso, % grasa,
  FFMI, FFM, pecho, cintura, brazo, sentadilla, banca y peso muerto, con filtros de 30 días,
  90 días, 1 año y todo. Resumen con valor actual, inicial, diferencia absoluta y %.
- **Comparación automática de fotos** (`ui/photos`): selección de tipo (frente, perfil, espalda)
  y período (1/3/6/12 meses), botón “Comparar hoy vs hace 3 meses”, selección automática de la
  foto más reciente y la más cercana, y zoom/paneo sincronizados.
- **Analizador de recomposición** (`ui/recomp`): grasa y masa magra inicio vs actual, grasa
  perdida/ganada y músculo ganado/perdido, con indicadores verde/rojo.
- **Ranking natural de FFMI** (`FfmiRank`, `FfmiRankCard`): Novato, Intermedio, Avanzado,
  Elite Natural, Excepcional y Extremadamente raro, con barra visual y explicación. Integrado en
  Dashboard, calculadora FFMI y detalle del registro.
- **Sistema de fuerza independiente** (`Strength Records`): repositorio y ViewModel propios,
  pantalla de historial, alta y edición, PRs por básico y SBD total.
- **Historial de PRs**: PR actual y fecha, gráfico por levantamiento o total, trofeo en registros
  que fijaron un PR y distintivo **NUEVO PR**.
- **Dashboard renovado**: peso, grasa, FFM, FFMI y nivel, tarjeta de ranking, recomposición,
  PRs recientes, accesos rápidos y comparativa corporal.
- **Clasificación de fotos** al crear/editar un registro: Frente, Perfil, Espalda o Sin clasificar.
- **Exportación CSV de fuerza** con fecha y SBD total; el CSV corporal incluye FFMI normalizado.
- Pruebas nuevas: `FfmiRankTest`, `RecompositionTest`, `StrengthStatsTest`,
  `ProgressAnalyticsTest`, `StrengthRecordRepositoryTest`, `PhotoTypeMigrationTest` y casos de
  respaldo v5.

### Cambiado
- **Room 5 → 6**: `photos.photoType TEXT NOT NULL DEFAULT 'UNKNOWN'`. Las fotos existentes
  quedan como “Sin clasificar”.
- **Backup JSON v5**: guarda tipo de foto y registros de fuerza. Los respaldos v1–v4 siguen
  siendo importables; si no traen fuerza, los 1RM antiguos de los body records se convierten en
  Strength Records durante la importación.
- Los básicos dejan de editarse dentro del body record: viven exclusivamente en Strength Records.
- Herramientas y Dashboard enlazan análisis, comparación de fotos y recomposición.

### Corregido
- Validación de pesos, fechas y notas en Strength Records (0 < kg ≤ 1000, fecha válida, nota ≤ 500).
- Restauración de tipos de foto y compatibilidad con manifiestos antiguos.

## [1.0.0] — Versión inicial
- Body Records, cálculo de PGC (Marina/manual), FFMI, medidas, fotos, calculadoras,
  historial, comparativa, respaldo ZIP/CSV y almacenamiento 100% local.

