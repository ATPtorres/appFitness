# Changelog

Todas las versiones notables de TapeLog. Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/).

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
