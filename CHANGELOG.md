# Changelog

Todas las versiones notables de TapeLog. Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/).

## [Sin publicar]

### Añadido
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
- **Backup JSON v6**: guarda la unidad por ejercicio y acepta versiones 1–6; las versiones
  antiguas asumen kg.
- El RIR es el único indicador de esfuerzo en la interfaz, estadísticas, resúmenes y respaldos.
- La analítica muestra el RIR medio de las series efectivas.
- Pruebas nuevas: borrado de ejercicio y serie, reemplazo, reordenación, unidades por ejercicio,
  descarte de sesión, precarga de series, conversión kg/lb, persistencia de la sesión activa,
  temporizador con presets 30/60/90/120/180 s y migración 7 → 8.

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
