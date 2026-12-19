package com.tapelog.app.domain

import com.tapelog.app.domain.model.ExerciseCategory
import com.tapelog.app.domain.model.MuscleGroup

/**
 * Plantilla de un ejercicio del catálogo de fábrica.
 *
 * Se mapea a `ExerciseEntity` en la capa de datos; aquí solo se describe qué sembrar.
 */
data class SeedExercise(
    val name: String,
    val primary: MuscleGroup,
    val secondary: List<MuscleGroup> = emptyList(),
    val category: ExerciseCategory = ExerciseCategory.DEFAULT,
    val description: String = "",
)

private fun gym(name: String, primary: MuscleGroup, vararg secondary: MuscleGroup) =
    SeedExercise(name, primary, secondary.toList(), ExerciseCategory.GYM, defaultExerciseDescription(name))

private fun bw(name: String, primary: MuscleGroup, vararg secondary: MuscleGroup) =
    SeedExercise(name, primary, secondary.toList(), ExerciseCategory.BODYWEIGHT, defaultExerciseDescription(name))

/** Clasificación de un ejercicio de fábrica usada para detectar personalizaciones del usuario. */
data class CatalogClassification(
    val primary: MuscleGroup,
    val secondary: List<MuscleGroup>,
    val category: ExerciseCategory,
)

/**
 * Catálogo de fábrica: se siembra si la tabla `workout_exercises` está vacía y se sincroniza
 * sobre instalaciones existentes respetando las personalizaciones del usuario.
 *
 * Orden por grupos musculares para que la pantalla Ejercicios salga ya agrupada de forma
 * coherente (la consulta ordena por nombre, pero el contenido queda cubierto por bloques).
 * Los secundarios alimentan el reparto ponderado de series semanales (0.5 por secundario).
 */
val DEFAULT_EXERCISES: List<SeedExercise> = listOf(
    // Pecho
    gym("Press banca plano con barra", MuscleGroup.CHEST, MuscleGroup.TRICEPS, MuscleGroup.FRONT_DELTS),
    gym("Press banca plano con mancuernas", MuscleGroup.CHEST, MuscleGroup.TRICEPS, MuscleGroup.FRONT_DELTS),
    gym("Press banca inclinado con barra", MuscleGroup.CHEST, MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS),
    gym("Press banca inclinado con mancuernas", MuscleGroup.CHEST, MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS),
    gym("Press banca declinado con barra", MuscleGroup.CHEST, MuscleGroup.TRICEPS, MuscleGroup.FRONT_DELTS),
    gym("Press banca declinado con mancuernas", MuscleGroup.CHEST, MuscleGroup.TRICEPS, MuscleGroup.FRONT_DELTS),
    gym("Aperturas en máquina Peck Deck", MuscleGroup.CHEST, MuscleGroup.FRONT_DELTS),
    gym("Aperturas con mancuernas en banco plano", MuscleGroup.CHEST, MuscleGroup.FRONT_DELTS),
    gym("Cruces en polea alta", MuscleGroup.CHEST, MuscleGroup.FRONT_DELTS),
    bw("Flexiones de pecho clásicas", MuscleGroup.CHEST, MuscleGroup.TRICEPS, MuscleGroup.FRONT_DELTS, MuscleGroup.ABDOMEN),
    bw("Flexiones declinadas (pies elevados)", MuscleGroup.CHEST, MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS, MuscleGroup.ABDOMEN),
    bw("Flexiones inclinadas (manos elevadas)", MuscleGroup.CHEST, MuscleGroup.TRICEPS, MuscleGroup.FRONT_DELTS),
    bw("Flexiones en diamante", MuscleGroup.CHEST, MuscleGroup.TRICEPS, MuscleGroup.FRONT_DELTS),
    bw("Fondos en paralelas", MuscleGroup.CHEST, MuscleGroup.TRICEPS, MuscleGroup.FRONT_DELTS),

    // Espalda — vertical pull (jalones y dominadas) va a dorsal; el tirón horizontal (remos) a espalda alta.
    gym("Peso muerto convencional con barra", MuscleGroup.LOWER_BACK, MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS, MuscleGroup.UPPER_BACK, MuscleGroup.FOREARMS),
    gym("Jalón al pecho agarre ancho", MuscleGroup.LATS, MuscleGroup.BICEPS, MuscleGroup.REAR_DELTS),
    gym("Jalón al pecho agarre neutro", MuscleGroup.LATS, MuscleGroup.BICEPS, MuscleGroup.REAR_DELTS),
    gym("Remo inclinado con barra", MuscleGroup.UPPER_BACK, MuscleGroup.BICEPS, MuscleGroup.REAR_DELTS, MuscleGroup.FOREARMS, MuscleGroup.LOWER_BACK),
    gym("Remo en punta (barra T)", MuscleGroup.UPPER_BACK, MuscleGroup.BICEPS, MuscleGroup.REAR_DELTS),
    gym("Remo unilateral con mancuerna", MuscleGroup.UPPER_BACK, MuscleGroup.BICEPS, MuscleGroup.REAR_DELTS),
    gym("Remo sentado en polea baja", MuscleGroup.UPPER_BACK, MuscleGroup.BICEPS, MuscleGroup.REAR_DELTS),
    gym("Pull-over en polea alta", MuscleGroup.LATS, MuscleGroup.TRICEPS, MuscleGroup.CHEST),
    bw("Dominadas pronas", MuscleGroup.LATS, MuscleGroup.BICEPS, MuscleGroup.FOREARMS),
    bw("Dominadas supinas (chin-ups)", MuscleGroup.LATS, MuscleGroup.BICEPS, MuscleGroup.FOREARMS),
    bw("Dominadas neutras", MuscleGroup.LATS, MuscleGroup.BICEPS, MuscleGroup.FOREARMS),
    bw("Remo invertido en barra baja", MuscleGroup.UPPER_BACK, MuscleGroup.BICEPS, MuscleGroup.REAR_DELTS, MuscleGroup.ABDOMEN),

    // Hombros (deltoides)
    gym("Press militar de pie con barra", MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS, MuscleGroup.LATERAL_DELTS, MuscleGroup.ABDOMEN),
    gym("Press militar sentado con mancuernas", MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS, MuscleGroup.LATERAL_DELTS),
    gym("Press de hombros en máquina", MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS, MuscleGroup.LATERAL_DELTS),
    gym("Elevaciones laterales con mancuernas", MuscleGroup.LATERAL_DELTS, MuscleGroup.TRAPS),
    gym("Elevaciones laterales en polea baja", MuscleGroup.LATERAL_DELTS, MuscleGroup.TRAPS),
    gym("Elevaciones frontales con mancuernas", MuscleGroup.FRONT_DELTS, MuscleGroup.CHEST),
    gym("Elevaciones frontales en polea", MuscleGroup.FRONT_DELTS, MuscleGroup.CHEST),
    gym("Pájaros con mancuernas", MuscleGroup.REAR_DELTS, MuscleGroup.TRAPS, MuscleGroup.UPPER_BACK),
    gym("Face pull en polea alta", MuscleGroup.REAR_DELTS, MuscleGroup.TRAPS, MuscleGroup.UPPER_BACK),
    gym("Pájaros en máquina Peck Deck inversa", MuscleGroup.REAR_DELTS, MuscleGroup.TRAPS, MuscleGroup.UPPER_BACK),
    bw("Pike push-ups (flexiones en V)", MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS, MuscleGroup.LATERAL_DELTS, MuscleGroup.ABDOMEN),

    // Trapecio
    gym("Encogimientos de trapecio con barra", MuscleGroup.TRAPS, MuscleGroup.FOREARMS),
    gym("Encogimientos de trapecio con mancuernas", MuscleGroup.TRAPS, MuscleGroup.FOREARMS),
    gym("Remo al mentón con barra", MuscleGroup.TRAPS, MuscleGroup.LATERAL_DELTS, MuscleGroup.BICEPS),
    gym("Remo al mentón en polea", MuscleGroup.TRAPS, MuscleGroup.LATERAL_DELTS, MuscleGroup.BICEPS),
    bw("Encogimientos escapulares colgado en barra", MuscleGroup.TRAPS, MuscleGroup.UPPER_BACK, MuscleGroup.FOREARMS),

    // Bíceps
    gym("Curl de bíceps con barra recta", MuscleGroup.BICEPS, MuscleGroup.FOREARMS),
    gym("Curl de bíceps con barra Z", MuscleGroup.BICEPS, MuscleGroup.FOREARMS),
    gym("Curl de bíceps alterno con mancuernas", MuscleGroup.BICEPS, MuscleGroup.FOREARMS),
    gym("Curl de bíceps en banco inclinado con mancuernas", MuscleGroup.BICEPS, MuscleGroup.FOREARMS),
    gym("Curl martillo con mancuernas", MuscleGroup.BICEPS, MuscleGroup.FOREARMS),
    gym("Curl en banco predicador con barra Z", MuscleGroup.BICEPS, MuscleGroup.FOREARMS),
    gym("Curl en banco predicador en máquina", MuscleGroup.BICEPS, MuscleGroup.FOREARMS),
    gym("Curl de bíceps en polea baja", MuscleGroup.BICEPS, MuscleGroup.FOREARMS),
    bw("Curl de bíceps en anillas", MuscleGroup.BICEPS, MuscleGroup.FOREARMS),

    // Tríceps
    gym("Extensión de tríceps en polea con cuerda", MuscleGroup.TRICEPS),
    gym("Extensión de tríceps en polea con barra recta", MuscleGroup.TRICEPS),
    gym("Press francés con barra Z", MuscleGroup.TRICEPS),
    gym("Press francés con mancuernas", MuscleGroup.TRICEPS),
    gym("Extensión de tríceps tras nuca con mancuerna (copa)", MuscleGroup.TRICEPS),
    gym("Extensión de tríceps tras nuca en polea", MuscleGroup.TRICEPS),
    gym("Press banca agarre cerrado con barra", MuscleGroup.TRICEPS, MuscleGroup.CHEST, MuscleGroup.FRONT_DELTS),
    bw("Fondos de tríceps entre bancos", MuscleGroup.TRICEPS, MuscleGroup.CHEST, MuscleGroup.FRONT_DELTS),
    bw("Extensiones de tríceps en barra baja", MuscleGroup.TRICEPS),

    // Antebrazo
    gym("Curl de muñeca con barra", MuscleGroup.FOREARMS),
    gym("Curl inverso con barra Z", MuscleGroup.FOREARMS, MuscleGroup.BICEPS),
    gym("Paseo del granjero con mancuernas", MuscleGroup.FOREARMS, MuscleGroup.TRAPS, MuscleGroup.ABDOMEN, MuscleGroup.LOWER_BACK),
    bw("Dead hang (colgado pasivo en barra)", MuscleGroup.FOREARMS, MuscleGroup.UPPER_BACK),

    // Cuádriceps
    gym("Sentadilla trasera con barra", MuscleGroup.QUADS, MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS, MuscleGroup.ABDOMEN),
    gym("Sentadilla frontal con barra", MuscleGroup.QUADS, MuscleGroup.GLUTES, MuscleGroup.ABDOMEN),
    gym("Sentadilla goblet con mancuerna", MuscleGroup.QUADS, MuscleGroup.GLUTES, MuscleGroup.ABDOMEN),
    gym("Sentadilla en máquina Hack", MuscleGroup.QUADS, MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
    gym("Prensa de piernas inclinada 45°", MuscleGroup.QUADS, MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
    gym("Extensión de cuádriceps en máquina", MuscleGroup.QUADS),
    gym("Zancadas caminando con mancuernas", MuscleGroup.QUADS, MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
    gym("Sentadilla búlgara con mancuernas", MuscleGroup.QUADS, MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
    bw("Sentadilla libre (air squat)", MuscleGroup.QUADS, MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
    bw("Sentadilla con salto", MuscleGroup.QUADS, MuscleGroup.GLUTES, MuscleGroup.CALVES),
    bw("Zancadas libres sin peso", MuscleGroup.QUADS, MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
    bw("Sentadilla búlgara sin peso", MuscleGroup.QUADS, MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
    bw("Pistol squat", MuscleGroup.QUADS, MuscleGroup.GLUTES, MuscleGroup.ABDOMEN),

    // Isquios
    gym("Peso muerto rumano con barra", MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES, MuscleGroup.LOWER_BACK),
    gym("Peso muerto rumano con mancuernas", MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES, MuscleGroup.LOWER_BACK),
    gym("Curl femoral tumbado en máquina", MuscleGroup.HAMSTRINGS, MuscleGroup.CALVES),
    gym("Curl femoral sentado en máquina", MuscleGroup.HAMSTRINGS, MuscleGroup.CALVES),
    bw("Nordic hamstring curl", MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES),
    bw("Deslizamientos femorales en suelo (heel slides)", MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES),

    // Glúteo
    gym("Hip thrust con barra", MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS, MuscleGroup.QUADS, MuscleGroup.ABDUCTORS),
    gym("Hip thrust en máquina", MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS, MuscleGroup.QUADS, MuscleGroup.ABDUCTORS),
    gym("Patada de glúteo en polea baja", MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS, MuscleGroup.ABDUCTORS),
    gym("Abducción de cadera sentado en máquina", MuscleGroup.ABDUCTORS, MuscleGroup.GLUTES),
    bw("Puente de glúteo en suelo", MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS, MuscleGroup.ABDOMEN, MuscleGroup.ABDUCTORS),
    bw("Puente de glúteo unilateral en suelo", MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS, MuscleGroup.ABDOMEN, MuscleGroup.ABDUCTORS),

    // Aductores y gemelos
    gym("Aducción de cadera sentado en máquina", MuscleGroup.ADDUCTORS),
    gym("Sentadilla sumo con mancuerna", MuscleGroup.ADDUCTORS, MuscleGroup.GLUTES, MuscleGroup.QUADS),
    gym("Elevación de gemelos de pie en máquina", MuscleGroup.CALVES, MuscleGroup.SOLEUS),
    gym("Elevación de gemelos sentado en máquina", MuscleGroup.SOLEUS, MuscleGroup.CALVES),
    gym("Elevación de gemelos en prensa 45°", MuscleGroup.CALVES, MuscleGroup.SOLEUS),
    bw("Elevación de gemelos unilateral en escalón", MuscleGroup.CALVES, MuscleGroup.SOLEUS),

    // Abdomen
    gym("Crunch abdominal en polea alta", MuscleGroup.ABDOMEN),
    gym("Crunch abdominal en máquina", MuscleGroup.ABDOMEN),
    bw("Crunch abdominal en suelo", MuscleGroup.ABDOMEN),
    bw("Elevación de piernas colgado en barra", MuscleGroup.ABDOMEN, MuscleGroup.QUADS, MuscleGroup.FOREARMS),
    bw("Elevación de rodillas colgado en barra", MuscleGroup.ABDOMEN, MuscleGroup.QUADS, MuscleGroup.FOREARMS),
    bw("Plancha abdominal frontal (plank)", MuscleGroup.ABDOMEN, MuscleGroup.FRONT_DELTS, MuscleGroup.GLUTES),
    bw("Plancha lateral", MuscleGroup.ABDOMEN, MuscleGroup.LATERAL_DELTS, MuscleGroup.GLUTES, MuscleGroup.ABDUCTORS),
    bw("Rueda abdominal (ab wheel)", MuscleGroup.ABDOMEN, MuscleGroup.UPPER_BACK, MuscleGroup.FRONT_DELTS, MuscleGroup.LOWER_BACK),
)

/**
 * Clasificación del catálogo v13 para los ejercicios cuya clasificación cambia en v14.
 * La sincronización solo sobrescribe un campo si la fila conserva exactamente el valor
 * anterior de fábrica; así se respetan las reclasificaciones hechas por el usuario.
 */
internal val V13_CATALOG_CLASSIFICATIONS: Map<String, CatalogClassification> = mapOf(
    "Peso muerto convencional con barra" to CatalogClassification(
        MuscleGroup.UPPER_BACK, listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES, MuscleGroup.FOREARMS), ExerciseCategory.GYM,
    ),
    "Remo inclinado con barra" to CatalogClassification(
        MuscleGroup.UPPER_BACK, listOf(MuscleGroup.BICEPS, MuscleGroup.REAR_DELTS, MuscleGroup.FOREARMS), ExerciseCategory.GYM,
    ),
    "Extensión de tríceps en polea con cuerda" to CatalogClassification(
        MuscleGroup.TRICEPS, listOf(MuscleGroup.FRONT_DELTS), ExerciseCategory.GYM,
    ),
    "Extensión de tríceps en polea con barra recta" to CatalogClassification(
        MuscleGroup.TRICEPS, listOf(MuscleGroup.FRONT_DELTS), ExerciseCategory.GYM,
    ),
    "Press francés con barra Z" to CatalogClassification(
        MuscleGroup.TRICEPS, listOf(MuscleGroup.FRONT_DELTS), ExerciseCategory.GYM,
    ),
    "Press francés con mancuernas" to CatalogClassification(
        MuscleGroup.TRICEPS, listOf(MuscleGroup.FRONT_DELTS), ExerciseCategory.GYM,
    ),
    "Extensión de tríceps tras nuca con mancuerna (copa)" to CatalogClassification(
        MuscleGroup.TRICEPS, listOf(MuscleGroup.FRONT_DELTS), ExerciseCategory.GYM,
    ),
    "Extensión de tríceps tras nuca en polea" to CatalogClassification(
        MuscleGroup.TRICEPS, listOf(MuscleGroup.FRONT_DELTS), ExerciseCategory.GYM,
    ),
    "Extensiones de tríceps en barra baja" to CatalogClassification(
        MuscleGroup.TRICEPS, listOf(MuscleGroup.ABDOMEN), ExerciseCategory.BODYWEIGHT,
    ),
    "Curl de muñeca con barra" to CatalogClassification(
        MuscleGroup.FOREARMS, listOf(MuscleGroup.BICEPS), ExerciseCategory.GYM,
    ),
    "Paseo del granjero con mancuernas" to CatalogClassification(
        MuscleGroup.FOREARMS, listOf(MuscleGroup.TRAPS, MuscleGroup.ABDOMEN), ExerciseCategory.GYM,
    ),
    "Peso muerto rumano con barra" to CatalogClassification(
        MuscleGroup.HAMSTRINGS, listOf(MuscleGroup.GLUTES, MuscleGroup.UPPER_BACK), ExerciseCategory.GYM,
    ),
    "Peso muerto rumano con mancuernas" to CatalogClassification(
        MuscleGroup.HAMSTRINGS, listOf(MuscleGroup.GLUTES, MuscleGroup.UPPER_BACK), ExerciseCategory.GYM,
    ),
    "Hip thrust con barra" to CatalogClassification(
        MuscleGroup.GLUTES, listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.QUADS), ExerciseCategory.GYM,
    ),
    "Hip thrust en máquina" to CatalogClassification(
        MuscleGroup.GLUTES, listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.QUADS), ExerciseCategory.GYM,
    ),
    "Patada de glúteo en polea baja" to CatalogClassification(
        MuscleGroup.GLUTES, listOf(MuscleGroup.HAMSTRINGS), ExerciseCategory.GYM,
    ),
    "Abducción de cadera sentado en máquina" to CatalogClassification(
        MuscleGroup.GLUTES, emptyList(), ExerciseCategory.GYM,
    ),
    "Puente de glúteo en suelo" to CatalogClassification(
        MuscleGroup.GLUTES, listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.ABDOMEN), ExerciseCategory.BODYWEIGHT,
    ),
    "Puente de glúteo unilateral en suelo" to CatalogClassification(
        MuscleGroup.GLUTES, listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.ABDOMEN), ExerciseCategory.BODYWEIGHT,
    ),
    "Elevación de gemelos de pie en máquina" to CatalogClassification(
        MuscleGroup.CALVES, emptyList(), ExerciseCategory.GYM,
    ),
    "Elevación de gemelos sentado en máquina" to CatalogClassification(
        MuscleGroup.CALVES, emptyList(), ExerciseCategory.GYM,
    ),
    "Elevación de gemelos en prensa 45°" to CatalogClassification(
        MuscleGroup.CALVES, emptyList(), ExerciseCategory.GYM,
    ),
    "Elevación de gemelos unilateral en escalón" to CatalogClassification(
        MuscleGroup.CALVES, emptyList(), ExerciseCategory.BODYWEIGHT,
    ),
    "Plancha lateral" to CatalogClassification(
        MuscleGroup.ABDOMEN, listOf(MuscleGroup.LATERAL_DELTS, MuscleGroup.GLUTES), ExerciseCategory.BODYWEIGHT,
    ),
    "Rueda abdominal (ab wheel)" to CatalogClassification(
        MuscleGroup.ABDOMEN, listOf(MuscleGroup.UPPER_BACK, MuscleGroup.FRONT_DELTS), ExerciseCategory.BODYWEIGHT,
    ),
)
