package com.tapelog.app.domain

/** Límite de longitud para la descripción editable de un ejercicio. */
const val MAX_EXERCISE_DESCRIPTION_LENGTH = 4000

/**
 * Descripciones de fábrica de los 103 ejercicios.
 *
 * Texto plano y editable por el usuario. Cada descripción incluye tres secciones:
 * materiales, ejecución y regla exacta para registrar el peso.
 */
internal val DEFAULT_EXERCISE_DESCRIPTIONS: Map<String, String> = mapOf(
    // Pecho
    "Press banca plano con barra" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: banco plano, barra olímpica, discos y seguros o press con racks.
        - Opcional: cinturón para cargas altas y calzado de suela estable.
        B. EJECUCIÓN CORRECTA
        - Túmbate con los ojos bajo la barra, pies firmes en el suelo y escápulas retraídas y deprimidas.
        - Agarre algo mayor que la anchura de los hombros; muñecas rectas sobre los antebrazos.
        - Baja la barra controlada hasta rozar la parte media del pecho, inhala al bajar y exhala al empujar.
        - Empuja en arco suave hacia arriba y ligeramente atrás; evita rebotar, abrir los codos a 90° o despegar los glúteos.
        C. REGISTRO DEL PESO
        - Registra el peso total de la barra: peso de la barra + todos los discos. Si la barra olímpica pesa 20 kg, incluye esos 20 kg. Respeta la unidad configurada (kg o lb) sin mezclarlas.
    """.trimIndent(),

    "Press banca plano con mancuernas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: banco plano y dos mancuernas del mismo peso.
        - Opcional: cinturón y muñequeras si trabajas cargas máximas.
        B. EJECUCIÓN CORRECTA
        - Colócate con ambos pies en el suelo y escápulas retraídas; las mancuernas quedan a la altura del pecho.
        - Palmas mirando hacia delante o ligeramente en diagonal, codos a unos 45-60° del torso.
        - Baja hasta notar estiramiento en el pecho, inhala en la bajada y exhala al empujar.
        - Junta las mancuernas arriba sin chocarlas con fuerza; evita bajar los codos por debajo de la línea del banco o perder la tensión al final.
        C. REGISTRO DEL PESO
        - Registra el peso de UNA mancuerna, no la suma de las dos. Si usas 22 kg en cada mano, anota 22. Mantén la unidad configurada (kg o lb).
    """.trimIndent(),

    "Press banca inclinado con barra" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: banco inclinado a 30-45°, barra, discos y racks con seguros.
        - Opcional: cinturón y ayuda para desenganchar la barra.
        B. EJECUCIÓN CORRECTA
        - Ajusta el banco entre 30° y 45°, apoya bien los pies y retrae las escápulas contra el respaldo.
        - Agarre algo mayor que los hombros; baja la barra controlada hacia la parte alta del pecho (clavículas).
        - Inhala al descender, exhala al empujar; manten el antebrazo vertical visto de frente.
        - Evita inclinar demasiado el banco (se convierte en press militar), rebotar en el pecho o adelantar los hombros.
        C. REGISTRO DEL PESO
        - Anota el peso total de la barra cargada: barra + discos. Incluye siempre el peso de la barra que uses. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Press banca inclinado con mancuernas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: banco inclinado a 30-45° y dos mancuernas.
        - Opcional: muñequeras y cinturón para cargas altas.
        B. EJECUCIÓN CORRECTA
        - Siéntate con la espalda apoyada, pies firmes y mancuernas a la altura de los hombros con codos algo cerrados.
        - Empuja hacia arriba y ligeramente hacia dentro sin bloquear los codos de golpe.
        - Baja controlado hasta sentir el estiramiento en la parte alta del pecho, inhalando al bajar y exhalando al subir.
        - Error común: usar un ángulo excesivo de banco o balancear las mancuernas con impulso lumbar.
        C. REGISTRO DEL PESO
        - Registra el peso de una sola mancuerna (el de cada mano), no la suma de ambas. Usa la unidad configurada (kg o lb).
    """.trimIndent(),

    "Press banca declinado con barra" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: banco declinado con soporte para piernas, barra, discos y seguros.
        - Opcional: ayuda de un compañero para sacar y guardar la barra.
        B. EJECUCIÓN CORRECTA
        - Fija las piernas en los rodillos, retrae las escápulas y lleva la barra sobre la parte inferior del pecho.
        - Agarre medio; baja tocando suavemente el pecho sin rebotar.
        - Inhala durante la bajada y exhala al empujar en diagonal hacia arriba.
        - Evita levantar la cabeza, abrir demasiado los codos o descender hacia el cuello.
        C. REGISTRO DEL PESO
        - Anota el peso total de la barra: barra + discos. No omitas el peso de la barra aunque el recorrido sea corto. Respeta kg o lb según tu configuración.
    """.trimIndent(),

    "Press banca declinado con mancuernas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: banco declinado con fijación para los pies y dos mancuernas.
        - Opcional: muñequeras.
        B. EJECUCIÓN CORRECTA
        - Colócate con la espalda apoyada y las mancuernas sobre la parte baja del pecho, palmas al frente.
        - Empuja hacia arriba manteniendo los codos ligeramente flexionados y las muñecas neutras.
        - Baja despacio hasta sentir el estiramiento pectoral; inhala al bajar y exhala al subir.
        - Evita chocar las mancuernas, perder el control en la bajada o sacar los hombros del banco.
        C. REGISTRO DEL PESO
        - Registra el peso de una mancuerna (cada mano), no la suma de las dos. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Aperturas en máquina Peck Deck" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: máquina de aperturas (Peck Deck) con asiento y respaldo ajustables.
        - Opcional: toalla para el respaldo.
        B. EJECUCIÓN CORRECTA
        - Ajusta el asiento para que los codos o antebrazos queden a la altura del pecho y la espalda bien apoyada.
        - Junta las placas hasta que los antebrazos se acerquen sin forzar los hombros; mantén un segundo de contracción.
        - Abre controlado hasta notar estiramiento en el pecho, sin dejar que las placas choquen.
        - Inhala al abrir y exhala al cerrar; evita encoger los hombros o balancear el torso.
        C. REGISTRO DEL PESO
        - Registra la carga de la pila o el selector de la máquina, no tu peso corporal ni el de las placas móviles. Usa la unidad configurada (kg o lb).
    """.trimIndent(),

    "Aperturas con mancuernas en banco plano" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: banco plano y dos mancuernas ligeras o moderadas.
        - Opcional: mancuernas de peso fijo para evitar que rueden.
        B. EJECUCIÓN CORRECTA
        - Túmbate con las mancuernas sobre el pecho, palmas enfrentadas y codos con una ligera flexión fija.
        - Abre los brazos en arco hasta que los codos queden a la altura del pecho o algo por debajo, sin bajar más allá de lo cómodo.
        - Cierra en arco como si abrazaras un tronco, exhalando al subir e inhalando al abrir.
        - Evita convertirlo en press (flexionar y extender los codos) o abrir demasiado hasta forzar el hombro.
        C. REGISTRO DEL PESO
        - Anota el peso de una mancuerna (cada mano), no la suma de las dos. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Cruces en polea alta" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: dos poleas altas con manerales individuales, o una polea con maneral doble si haces el cruce unilateral.
        - Opcional: banco para apoyo o step para una postura más estable.
        B. EJECUCIÓN CORRECTA
        - Colócate en el centro con un pie adelantado, torso ligeramente inclinado y codos semiflexionados.
        - Lleva las manos desde arriba y atrás hacia delante y abajo, cruzándolas ligeramente delante de la cadera.
        - Mantén la tensión en el pecho, exhala al juntar e inhala al volver controlado.
        - Error común: usar los hombros y bajar demasiado los codos, o balancear el tronco para mover la carga.
        C. REGISTRO DEL PESO
        - Registra la carga de la pila de polea que seleccionas (la misma en ambas poleas si son iguales). Si haces un solo brazo, anota la carga de esa polea. Respeta kg o lb.
    """.trimIndent(),

    "Flexiones de pecho clásicas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: suelo firme y, opcionalmente, una esterilla.
        - Opcional: elevadores para manos o rodillas si necesitas regresiones.
        B. EJECUCIÓN CORRECTA
        - Manos algo más separadas que los hombros, cuerpo en línea recta desde la cabeza hasta los talones y abdomen activo.
        - Baja el pecho hasta rozar o quedar a pocos centímetros del suelo, codos a 45° respecto al torso.
        - Empuja hasta extender los codos sin bloquear la cadera; inhala al bajar y exhala al subir.
        - Evita hundir la zona lumbar, adelantar la cabeza o abrir los codos en cruz a 90°.
        C. REGISTRO DEL PESO
        - Es peso corporal: registra 0 de carga añadida. Solo si usas lastre, chaleco o discos sobre la espalda anota el peso añadido; si usas banda elástica de ayuda, mantén 0. Respeta kg o lb.
    """.trimIndent(),

    "Flexiones declinadas (pies elevados)" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: suelo firme y un banco, cajón o step para elevar los pies.
        - Opcional: esterilla para las manos.
        B. EJECUCIÓN CORRECTA
        - Apoya los pies en el elevador y las manos en el suelo algo más separadas que los hombros.
        - Mantén el cuerpo alineado y baja el pecho hacia el suelo con los codos a 45°.
        - Empuja hasta extender los brazos sin dejar caer la cadera; inhala al descender y exhala al subir.
        - Evita subir demasiado los pies si pierdes la línea del cuerpo o adelantas la cabeza para "tocar" antes.
        C. REGISTRO DEL PESO
        - Peso corporal: registra 0 de carga añadida. Si colocas un disco o lastre sobre la espalda, anota únicamente ese peso extra. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Flexiones inclinadas (manos elevadas)" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: una superficie estable para apoyar las manos (banco, pared o barra firme).
        - Opcional: esterilla para las manos.
        B. EJECUCIÓN CORRECTA
        - Manos en el borde elevado algo más separadas que los hombros y pies atrás en línea recta con el tronco.
        - Baja el pecho hacia el borde manteniendo el abdomen activo y los codos a 45°.
        - Empuja controlado hasta estirar los brazos; inhala al bajar y exhala al subir.
        - Error común: dejar caer la cadera o apoyarse en los muslos al final del recorrido.
        C. REGISTRO DEL PESO
        - Es una variante de peso corporal: registra 0 de carga añadida. Solo suma lastre si llevas peso extra encima. Respeta kg o lb.
    """.trimIndent(),

    "Flexiones en diamante" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: suelo firme y esterilla opcional.
        - Opcional: rodillas para apoyar en caso de regresión.
        B. EJECUCIÓN CORRECTA
        - Junta las manos bajo el pecho formando un triángulo con pulgares e índices; codos cerca del torso.
        - Mantén el cuerpo recto y baja hasta que el pecho se acerque a las manos.
        - Empuja extendiendo los codos con control; inhala al bajar y exhala al subir.
        - Evita abrir los codos en cruz, perder la alineación lumbar o encoger los hombros hacia las orejas.
        C. REGISTRO DEL PESO
        - Peso corporal: anota 0 de carga añadida. Si usas lastre o chaleco, registra solo el peso añadido. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Fondos en paralelas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barras paralelas estables.
        - Opcional: banda elástica de asistencia si todavía no completas repeticiones limpias.
        B. EJECUCIÓN CORRECTA
        - Sujeta las barras con los brazos extendidos, hombros deprimidos y piernas ligeramente recogidas o cruzadas atrás.
        - Inclina ligeramente el torso hacia delante para enfatizar el pecho y baja hasta que los codos formen unos 90°.
        - Empuja con pecho y tríceps hasta volver arriba; inhala al bajar y exhala al subir.
        - Evita balancearte, bajar más allá de la movilidad cómoda del hombro o encoger los hombros.
        C. REGISTRO DEL PESO
        - Ejercicio de peso corporal: registra 0 de carga añadida. Solo si usas cinturón con discos o chaleco anota el peso extra; la banda de asistencia no resta peso, mantén 0. Respeta kg o lb.
    """.trimIndent(),

    // Espalda
    "Peso muerto convencional con barra" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra con discos y, recomendable, plataforma o zona despejada.
        - Opcional: cinturón, magnesio o straps para series pesadas.
        B. EJECUCIÓN CORRECTA
        - Barra sobre el medio del pie, pies a la anchura de la cadera, agarre fuera de las piernas y pecho alto.
        - Toma aire, bloquea el abdomen, empuja el suelo con los pies y extiende cadera y rodillas a la vez manteniendo la barra cerca del cuerpo.
        - Baja llevando la cadera atrás y flexionando rodillas cuando la barra pase las rodillas; exhala al completar la subida.
        - Errores comunes: redondear la espalda baja, separar la barra del cuerpo, tirar con los brazos o hiperextender la espalda al final.
        C. REGISTRO DEL PESO
        - Registra el peso total de la barra: barra + todos los discos. Incluye el peso de la barra (por ejemplo, 20 kg) y respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Jalón al pecho agarre ancho" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: polea alta con barra de jalón larga.
        - Opcional: correas de agarre, banco o soporte para muslos si la máquina lo incorpora.
        B. EJECUCIÓN CORRECTA
        - Siéntate fijando los muslos, agarre prono más ancho que los hombros y torso ligeramente inclinado atrás.
        - Inicia deprimiendo los hombros y lleva los codos hacia abajo y atrás hasta acercar la barra a la clavícula.
        - Sube controlado hasta extender los brazos sin soltar la tensión; exhala al tirar e inhala al subir.
        - Evita tirar con bíceps y balancear el cuerpo, llevar la barra detrás del cuello o encoger los hombros.
        C. REGISTRO DEL PESO
        - Anota la carga de la pila de polea seleccionada, no tu peso corporal. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Jalón al pecho agarre neutro" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: polea alta con barra de agarre neutro (paralelo o estrecho).
        - Opcional: correas o banco con soporte para muslos.
        B. EJECUCIÓN CORRECTA
        - Siéntate con muslos sujetos, palmas enfrentadas y brazos extendidos arriba.
        - Deprime los hombros y tira llevando los codos hacia el torso hasta que la barra llegue al pecho alto.
        - Controla la subida permitiendo que los omóplatos se eleven sin encoger el cuello; exhala al tirar e inhala al volver.
        - Error común: balancear el tronco hacia atrás para completar la repetición o dejar caer la carga de golpe.
        C. REGISTRO DEL PESO
        - Registra el peso de la pila de polea que marca la máquina. No sumes el peso de tu cuerpo. Respeta kg o lb.
    """.trimIndent(),

    "Remo inclinado con barra" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra con discos.
        - Opcional: cinturón, magnesio o straps.
        B. EJECUCIÓN CORRECTA
        - Pies a la anchura de la cadera, cadera atrás con torso inclinado unos 45°, espalda neutra y rodillas ligeramente flexionadas.
        - Lleva la barra desde los brazos extendidos hasta la parte baja del pecho o el abdomen, guiando con los codos hacia atrás.
        - Aprieta la espalda arriba, exhala al tirar e inhala al bajar controlado.
        - Evita redondear la espalda, tirar con impulso de cadera o encoger los hombros.
        C. REGISTRO DEL PESO
        - Anota el peso total de la barra: barra + discos. Incluye siempre el peso de la barra. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Remo en punta (barra T)" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: máquina de remo en punta (barra T) con discos o pila de carga.
        - Opcional: cinturón y correas.
        B. EJECUCIÓN CORRECTA
        - Apoya el pecho en el pad si la máquina lo ofrece o inclina el torso con espalda neutra y pies firmes.
        - Sujeta los manerales y tira llevando los codos hacia atrás hasta acercar las placas al torso.
        - Junta los omóplatos arriba, exhala al tirar y baja controlado sin soltar la carga de golpe.
        - Evita balancear el cuerpo, encoger los hombros o usar solo los brazos.
        C. REGISTRO DEL PESO
        - Registra la carga indicada por la máquina: si es de discos, suma los discos cargados (y el peso del brazo si el fabricante lo indica); si es de pila, la pila seleccionada. Respeta kg o lb.
    """.trimIndent(),

    "Remo unilateral con mancuerna" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: banco plano y una mancuerna.
        - Opcional: correa de agarre para series pesadas.
        B. EJECUCIÓN CORRECTA
        - Apoya una rodilla y una mano en el banco con la espalda neutra y el otro pie en el suelo.
        - Deja el brazo extendido y tira de la mancuerna hacia la cadera, llevando el codo pegado al costado.
        - Baja controlado hasta estirar el brazo sin girar el tronco; exhala al tirar e inhala al bajar.
        - Evita rotar la cadera para subir más peso o encoger el hombro hacia la oreja.
        C. REGISTRO DEL PESO
        - Anota el peso de la mancuerna que usas en la mano que trabaja (no multiplicado por dos). Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Remo sentado en polea baja" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: polea baja con maneral en V o barra recta y banco con apoyo para pies.
        - Opcional: correas y cinturón.
        B. EJECUCIÓN CORRECTA
        - Siéntate con rodillas ligeramente flexionadas, pies apoyados y espalda neutra; agarra el maneral con brazos extendidos.
        - Tira llevando los codos hacia atrás y juntando los omóplatos, sin inclinar el tronco hacia atrás.
        - Vuelve despacio permitiendo que la espalda se estire sin redondearse; exhala al tirar e inhala al volver.
        - Errores comunes: balancearse como un remo con impulso o encoger los hombros al inicio.
        C. REGISTRO DEL PESO
        - Registra la carga de la pila de polea que seleccionas en la máquina. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Pull-over en polea alta" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: polea alta con barra recta o cuerda.
        - Opcional: banco o esterilla para apoyar rodillas o sentarte.
        B. EJECUCIÓN CORRECTA
        - Sujeta la barra con agarre prono, brazos casi extendidos y torso ligeramente inclinado con cadera atrás.
        - Lleva los brazos desde arriba hasta la altura de los muslos manteniendo los codos casi fijos y el pecho activo.
        - Controla el retorno dejando que los hombros se eleven sin perder la posición; exhala al bajar la barra e inhala al subir.
        - Evita convertirlo en un jalón flexionando los codos en exceso o redondear la zona lumbar.
        C. REGISTRO DEL PESO
        - Anota la carga de la pila de polea seleccionada. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Dominadas pronas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra de dominadas firme.
        - Opcional: banda elástica de asistencia, magnesio o lastre con cinturón.
        B. EJECUCIÓN CORRECTA
        - Agarre prono algo más ancho que los hombros, cuerpo colgado activo con abdomen y glúteos firmes.
        - Deprime los hombros y tira llevando los codos abajo y atrás hasta que la barbilla supere la barra o el pecho se acerque.
        - Baja controlado hasta extender casi por completo los brazos; exhala al subir e inhala al bajar.
        - Evita balancearte con impulso, encoger los hombros o hacer recorridos parciales.
        C. REGISTRO DEL PESO
        - Peso corporal: registra 0 de carga añadida. Si usas lastre, anota solo el peso añadido; si usas banda de asistencia, mantén 0. Respeta kg o lb.
    """.trimIndent(),

    "Dominadas supinas (chin-ups)" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra de dominadas.
        - Opcional: banda de asistencia, magnesio y cinturón con lastre.
        B. EJECUCIÓN CORRECTA
        - Agarre supino a la anchura de los hombros, brazos extendidos y cuerpo firme sin balanceo.
        - Tira flexionando los codos hacia abajo hasta llevar la barbilla sobre la barra, manteniendo el torso cerca de la barra.
        - Baja despacio hasta estirar los brazos; exhala al subir e inhala al descender.
        - Error común: impulsarse con las piernas o dejar que los hombros se vayan hacia delante al final.
        C. REGISTRO DEL PESO
        - Registra 0 de carga añadida si es con tu peso corporal. Con lastre, anota únicamente el peso extra; la banda de ayuda no se registra como peso. Respeta kg o lb.
    """.trimIndent(),

    "Dominadas neutras" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra con agarre neutro o anillas paralelas.
        - Opcional: banda elástica, magnesio o cinturón con discos.
        B. EJECUCIÓN CORRECTA
        - Palmas enfrentadas, brazos extendidos y hombros activos; elige una anchura cómoda para los hombros.
        - Tira llevando los codos hacia abajo y atrás hasta acercar el pecho a la barra.
        - Desciende controlado hasta recuperar la extensión completa sin dejar caer el cuerpo; exhala al subir e inhala al bajar.
        - Evita balancearte o encoger el cuello; si no llegas arriba, usa banda o lastre en lugar de acortar el recorrido.
        C. REGISTRO DEL PESO
        - Peso corporal: 0 de carga añadida. Con lastre, registra solo el peso extra; con banda de asistencia, mantén 0. Respeta kg o lb.
    """.trimIndent(),

    "Remo invertido en barra baja" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra baja firme o anillas y una superficie despejada.
        - Opcional: elevador para los pies si quieres aumentar la dificultad.
        B. EJECUCIÓN CORRECTA
        - Cuélgate bajo la barra con brazos extendidos, cuerpo recto y talones en el suelo o apoyados en un elevador.
        - Tira del pecho hacia la barra juntando los omóplatos y manteniendo el abdomen activo.
        - Baja controlado hasta extender los brazos sin hundir la cadera; exhala al tirar e inhala al bajar.
        - Evita usar impulso de cadera o encoger los hombros hacia las orejas.
        C. REGISTRO DEL PESO
        - Es peso corporal: registra 0 de carga añadida. Si usas chaleco o disco, anota solo ese peso extra. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    // Hombros
    "Press militar de pie con barra" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra con discos y racks a la altura de los hombros.
        - Opcional: cinturón y calzado estable.
        B. EJECUCIÓN CORRECTA
        - Pies a la anchura de la cadera, abdomen y glúteos apretados, barra apoyada en la parte delantera de los hombros con agarre algo mayor que los hombros.
        - Empuja la barra hacia arriba pasando cerca de la cara; cuando pase la frente, lleva la cabeza ligeramente atrás para dejar espacio.
        - Bloquea arriba con la barra sobre la línea media del pie; inhala antes de empujar y exhala al superar el punto difícil.
        - Evita arquear la espalda baja, empujar la barra hacia delante o usar las piernas para impulso.
        C. REGISTRO DEL PESO
        - Registra el peso total de la barra: barra + discos. Incluye siempre el peso de la barra. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Press militar sentado con mancuernas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: banco con respaldo vertical o casi vertical y dos mancuernas.
        - Opcional: cinturón y muñequeras.
        B. EJECUCIÓN CORRECTA
        - Siéntate con la espalda apoyada y las mancuernas a la altura de los hombros, palmas al frente o ligeramente hacia dentro.
        - Empuja hacia arriba hasta casi extender los codos, manteniendo las muñecas neutras y los codos algo adelantados.
        - Baja controlado hasta la altura de las orejas; exhala al empujar e inhala al bajar.
        - Evita arquear la zona lumbar o chocar las mancuernas arriba.
        C. REGISTRO DEL PESO
        - Anota el peso de una mancuerna (cada mano), no la suma de ambas. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Press de hombros en máquina" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: máquina de press de hombros con asiento ajustable.
        - Opcional: toalla y cinturón si la máquina lo permite.
        B. EJECUCIÓN CORRECTA
        - Ajusta el asiento para que los manerales queden a la altura de los hombros y la espalda quede apoyada.
        - Empuja hacia arriba sin bloquear del todo los codos y manteniendo los hombros lejos de las orejas.
        - Baja controlado hasta sentir el estiramiento cómodo en los hombros; exhala al empujar e inhala al bajar.
        - Error común: despegar la espalda del respaldo o usar un recorrido demasiado corto por poner demasiado peso.
        C. REGISTRO DEL PESO
        - Registra la carga de la pila o el selector de la máquina, no tu peso corporal. Respeta kg o lb.
    """.trimIndent(),

    "Elevaciones laterales con mancuernas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: dos mancuernas.
        - Opcional: banco para hacerlas sentado y evitar balanceo.
        B. EJECUCIÓN CORRECTA
        - De pie o sentado con codos ligeramente flexionados y mancuernas a los costados.
        - Eleva los brazos hacia los lados hasta la altura de los hombros, guiando con los codos y sin encoger los hombros.
        - Baja despacio resistiendo la gravedad; exhala al subir e inhala al bajar.
        - Evita balancear el torso, subir por encima de los hombros o girar las mancuernas innecesariamente.
        C. REGISTRO DEL PESO
        - Registra el peso de una mancuerna (cada mano), no la suma de las dos. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Elevaciones laterales en polea baja" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: polea baja con maneral individual.
        - Opcional: step o apoyo para colocar la polea a la altura adecuada.
        B. EJECUCIÓN CORRECTA
        - Colócate de lado a la polea con el cable delante del cuerpo o detrás de la pierna, según la variante.
        - Eleva el brazo hacia el lateral hasta la altura del hombro con el codo ligeramente flexionado.
        - Controla el retorno sin dejar que el peso tire del brazo; exhala al subir e inhala al bajar. Cambia de lado.
        - Evita balancear el tronco o encoger el trapecio para subir más.
        C. REGISTRO DEL PESO
        - Anota la carga de la pila de polea elegida para cada brazo (es la misma carga, no se suma por hacerlo unilateral). Respeta kg o lb.
    """.trimIndent(),

    "Elevaciones frontales con mancuernas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: dos mancuernas.
        - Opcional: banco inclinado para limitar el impulso.
        B. EJECUCIÓN CORRECTA
        - De pie con mancuernas delante de los muslos y palmas hacia el cuerpo o hacia abajo.
        - Eleva un brazo o ambos hasta la altura de los hombros sin balancear la cadera.
        - Baja controlado; exhala al elevar e inhala al descender. Si alternas, completa las repeticiones de cada lado.
        - Errores comunes: arquear la espalda, usar impulso de piernas o subir por encima de la cabeza.
        C. REGISTRO DEL PESO
        - Registra el peso de una mancuerna (el de cada mano), no la suma. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Elevaciones frontales en polea" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: polea baja con maneral individual o cuerda.
        - Opcional: respaldo o banco para mayor estabilidad.
        B. EJECUCIÓN CORRECTA
        - De espaldas o de frente a la polea según la variante, con el cable tenso y el brazo extendido.
        - Eleva el brazo o la cuerda hasta la altura de los hombros manteniendo el torso firme.
        - Regresa controlado manteniendo tensión; exhala al subir e inhala al bajar.
        - Evita impulsar con la cadera o encoger los hombros hacia las orejas.
        C. REGISTRO DEL PESO
        - Registra la carga de la pila de polea seleccionada. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Pájaros con mancuernas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: dos mancuernas ligeras.
        - Opcional: banco inclinado o banco plano para apoyar el pecho.
        B. EJECUCIÓN CORRECTA
        - Inclina el torso hacia delante con espalda neutra y mancuernas colgando bajo los hombros.
        - Abre los brazos hacia los lados con codos ligeramente flexionados hasta la altura de los hombros.
        - Baja despacio controlando el movimiento; exhala al abrir e inhala al cerrar.
        - Error común: encoger el trapecio, usar impulso lumbar o convertir el movimiento en un remo.
        C. REGISTRO DEL PESO
        - Anota el peso de una mancuerna (cada mano), no la suma de las dos. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Face pull en polea alta" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: polea alta con cuerda o maneral doble.
        - Opcional: banda elástica como alternativa.
        B. EJECUCIÓN CORRECTA
        - Sujeta la cuerda con agarre neutro y brazos extendidos, polea a la altura de la cara o algo por encima.
        - Tira hacia la cara separando las manos y llevando los codos arriba y atrás, como si abrieras una V invertida.
        - Aprieta la parte posterior del hombro un instante y vuelve controlado; exhala al tirar e inhala al volver.
        - Evita inclinarte hacia atrás, encoger los hombros o tirar solo con los bíceps.
        C. REGISTRO DEL PESO
        - Registra la carga de la pila de polea que seleccionas. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Pájaros en máquina Peck Deck inversa" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: máquina Peck Deck con configuración inversa o máquina de deltoides posterior.
        - Opcional: ajuste de asiento y respaldo.
        B. EJECUCIÓN CORRECTA
        - Colócate mirando al respaldo con el pecho apoyado y los manerales al frente.
        - Abre los brazos hacia atrás hasta que queden en línea con el torso, apretando la parte posterior del hombro.
        - Vuelve despacio sin dejar chocar las placas; exhala al abrir e inhala al cerrar.
        - Evita sacar los hombros hacia delante o empujar con la espalda baja.
        C. REGISTRO DEL PESO
        - Anota la carga de la pila o selector de la máquina, no tu peso corporal. Respeta kg o lb.
    """.trimIndent(),

    "Pike push-ups (flexiones en V)" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: suelo firme y esterilla opcional.
        - Opcional: elevador para los pies si necesitas más dificultad.
        B. EJECUCIÓN CORRECTA
        - Adopta una postura en V invertida con la cadera alta, manos a la anchura de los hombros y mirada hacia los pies.
        - Flexiona los codos llevando la coronilla hacia el suelo entre las manos, manteniendo la cadera alta.
        - Empuja hasta extender los brazos; inhala al bajar y exhala al subir.
        - Error común: bajar la cadera y convertirlo en una flexión normal, o abrir los codos en cruz.
        C. REGISTRO DEL PESO
        - Peso corporal: 0 de carga añadida. Si usas lastre o chaleco, registra solo el peso extra. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    // Trapecio
    "Encogimientos de trapecio con barra" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra con discos.
        - Opcional: straps o magnesio si el agarre limita la serie.
        B. EJECUCIÓN CORRECTA
        - De pie con la barra delante de los muslos, agarre a la anchura de los hombros y brazos extendidos.
        - Eleva los hombros hacia las orejas sin flexionar los codos y mantén un segundo arriba.
        - Baja controlado hasta estirar el trapecio; exhala al encoger e inhala al bajar.
        - Evita dar vueltas a los hombros, usar impulso de rodillas o flexionar los codos.
        C. REGISTRO DEL PESO
        - Registra el peso total de la barra: barra + discos. Incluye el peso de la barra. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Encogimientos de trapecio con mancuernas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: dos mancuernas.
        - Opcional: straps o magnesio.
        B. EJECUCIÓN CORRECTA
        - De pie con las mancuernas a los lados, palmas hacia dentro y brazos extendidos.
        - Eleva los hombros recto hacia arriba sin rotar y haz una pausa breve arriba.
        - Baja despacio hasta estirar los trapecios; exhala al subir e inhala al bajar.
        - Error común: encoger con impulso de cadera o rodar los hombros hacia atrás.
        C. REGISTRO DEL PESO
        - Anota el peso de una mancuerna (cada mano), no la suma de las dos. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Remo al mentón con barra" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra con discos.
        - Opcional: agarre estrecho o barra Z si te resulta más cómodo.
        B. EJECUCIÓN CORRECTA
        - De pie con la barra delante de los muslos y agarre prono a la anchura de los hombros o algo más estrecho.
        - Tira hacia arriba llevando los codos por encima de las muñecas hasta que la barra llegue a la parte alta del pecho o la barbilla.
        - Baja controlado; exhala al tirar e inhala al descender.
        - Evita encoger los hombros, usar impulso de cadera o subir los codos demasiado por encima de los hombros.
        C. REGISTRO DEL PESO
        - Registra el peso total de la barra: barra + discos. Incluye siempre el peso de la barra. Respeta kg o lb.
    """.trimIndent(),

    "Remo al mentón en polea" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: polea baja con barra recta o cuerda.
        - Opcional: straps.
        B. EJECUCIÓN CORRECTA
        - De pie frente a la polea baja con agarre prono y brazos extendidos, cable tenso.
        - Tira hacia arriba guiando con los codos altos y manteniendo la barra cerca del cuerpo hasta la altura del pecho alto.
        - Baja despacio sin dejar que el peso tire de los hombros; exhala al tirar e inhala al volver.
        - Evita inclinar el torso atrás o encoger el cuello.
        C. REGISTRO DEL PESO
        - Anota la carga de la pila de polea seleccionada. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Encogimientos escapulares colgado en barra" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra de dominadas firme.
        - Opcional: magnesio, banda de asistencia o cajón para subir y bajar.
        B. EJECUCIÓN CORRECTA
        - Cuélgate con los brazos extendidos y los hombros relajados, cuerpo firme sin balanceo.
        - Sin flexionar los codos, deprime los omóplatos y eleva ligeramente el pecho hacia la barra; mantén un segundo.
        - Vuelve controlado a la posición colgada; exhala al elevar el pecho e inhala al relajar.
        - Evita hacer dominadas completas o balancearte con las piernas.
        C. REGISTRO DEL PESO
        - Peso corporal: 0 de carga añadida. Si añades lastre, registra solo ese peso extra; la banda de asistencia no cuenta como carga. Respeta kg o lb.
    """.trimIndent(),

    // Bíceps
    "Curl de bíceps con barra recta" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra recta con discos.
        - Opcional: banco o pared para apoyar la espalda.
        B. EJECUCIÓN CORRECTA
        - De pie con agarre supino a la anchura de los hombros, codos pegados al costado y barra delante de los muslos.
        - Flexiona los codos llevando la barra hacia el pecho sin mover los hombros hacia delante.
        - Baja controlado hasta casi extender los brazos; exhala al subir e inhala al bajar.
        - Errores comunes: balancear la espalda, abrir los codos o usar las muñecas para lanzar la barra.
        C. REGISTRO DEL PESO
        - Registra el peso total de la barra: barra + discos. Incluye el peso de la barra (por ejemplo, 10 kg en barra recta estándar). Respeta kg o lb.
    """.trimIndent(),

    "Curl de bíceps con barra Z" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra Z con discos.
        - Opcional: banco inclinado o pared para apoyo.
        B. EJECUCIÓN CORRECTA
        - Agarre supino en las curvaturas de la barra Z, codos junto al torso y espalda neutra.
        - Sube flexionando los codos hasta la altura del pecho sin adelantar los hombros.
        - Controla la bajada hasta extender casi por completo los brazos; exhala al subir e inhala al bajar.
        - Evita balancear el tronco o girar las muñecas durante el recorrido.
        C. REGISTRO DEL PESO
        - Anota el peso total de la barra: peso de la barra Z + discos. No cuentes solo los discos. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Curl de bíceps alterno con mancuernas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: dos mancuernas.
        - Opcional: banco con respaldo para evitar balanceo.
        B. EJECUCIÓN CORRECTA
        - De pie o sentado con una mancuerna en cada mano, palmas hacia dentro al inicio.
        - Flexiona un codo llevando la mancuerna hacia el hombro y gira la palma hacia arriba a mitad del recorrido.
        - Baja controlado hasta extender el brazo y alterna; exhala al subir e inhala al bajar.
        - Evita balancear la cadera o subir el hombro para acompañar la mancuerna.
        C. REGISTRO DEL PESO
        - Registra el peso de una sola mancuerna (cada mano), no la suma de las dos. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Curl de bíceps en banco inclinado con mancuernas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: banco inclinado a unos 45° y dos mancuernas.
        - Opcional: muñequeras.
        B. EJECUCIÓN CORRECTA
        - Siéntate con la espalda apoyada y los brazos colgando detrás de la línea del cuerpo, palmas al frente.
        - Flexiona los codos sin adelantar los hombros, aprovechando el estiramiento inicial del bíceps.
        - Baja despacio hasta casi extender los brazos; exhala al subir e inhala al bajar.
        - Error común: despegar los hombros del respaldo o usar un rango parcial por demasiado peso.
        C. REGISTRO DEL PESO
        - Anota el peso de una mancuerna (cada mano), no la suma. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Curl martillo con mancuernas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: dos mancuernas.
        - Opcional: banco o respaldo.
        B. EJECUCIÓN CORRECTA
        - Sujeta las mancuernas con agarre neutro, palmas enfrentadas y codos pegados al torso.
        - Flexiona los codos llevando las mancuernas hacia los hombros sin girar las muñecas.
        - Baja controlado hasta extender los brazos; exhala al subir e inhala al bajar. Puedes hacerlo alterno o simultáneo.
        - Evita balancear el tronco o llevar los codos hacia delante.
        C. REGISTRO DEL PESO
        - Registra el peso de una mancuerna (cada mano), no la suma de las dos. Respeta kg o lb.
    """.trimIndent(),

    "Curl en banco predicador con barra Z" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: banco predicador (Scott) y barra Z con discos.
        - Opcional: almohadilla para los codos.
        B. EJECUCIÓN CORRECTA
        - Apoya los codos en la almohadilla con las axilas pegadas al borde y agarre supino en la barra Z.
        - Flexiona los codos hasta llevar la barra cerca del mentón sin despegar los codos.
        - Baja controlado sin bloquear del todo los codos al final; exhala al subir e inhala al bajar.
        - Evita impulsar con el cuerpo o extender de golpe los codos en la parte baja.
        C. REGISTRO DEL PESO
        - Anota el peso total de la barra: barra Z + discos. Incluye el peso de la barra. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Curl en banco predicador en máquina" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: máquina de curl con banco predicador y asiento ajustable.
        - Opcional: toalla para la almohadilla.
        B. EJECUCIÓN CORRECTA
        - Ajusta el asiento para que los codos queden apoyados y las axilas en el borde de la almohadilla.
        - Flexiona los codos llevando los manerales hacia los hombros sin despegar los brazos del apoyo.
        - Baja controlado hasta casi extender los codos; exhala al subir e inhala al bajar.
        - Error común: despegar los codos o usar un recorrido parcial por exceso de carga.
        C. REGISTRO DEL PESO
        - Registra la carga de la pila o selector de la máquina, no tu peso corporal. Respeta kg o lb.
    """.trimIndent(),

    "Curl de bíceps en polea baja" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: polea baja con barra recta, barra Z o cuerda.
        - Opcional: banco o respaldo.
        B. EJECUCIÓN CORRECTA
        - De pie frente a la polea baja con codos pegados al costado y cable tenso.
        - Flexiona los codos llevando el maneral hacia los hombros sin mover los codos hacia delante.
        - Vuelve despacio manteniendo tensión al final; exhala al subir e inhala al bajar.
        - Evita inclinarte hacia atrás para completar la repetición o soltar el peso de golpe.
        C. REGISTRO DEL PESO
        - Anota la carga de la pila de polea seleccionada. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Curl de bíceps en anillas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: anillas de gimnasia suspendidas a la altura adecuada.
        - Opcional: banda elástica de asistencia.
        B. EJECUCIÓN CORRECTA
        - Sujeta las anillas con agarre supino, brazos extendidos y cuerpo inclinado hacia atrás con pies en el suelo.
        - Mantén el cuerpo recto y flexiona los codos llevando el pecho hacia las manos.
        - Baja controlado hasta extender los brazos; exhala al subir e inhala al bajar.
        - Evita balancear la cadera o encoger los hombros; ajusta la inclinación del cuerpo para regular la dificultad.
        C. REGISTRO DEL PESO
        - Peso corporal: registra 0 de carga añadida. Si usas lastre o chaleco, anota solo el peso extra; la banda de asistencia no suma. Respeta kg o lb.
    """.trimIndent(),

    // Tríceps
    "Extensión de tríceps en polea con cuerda" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: polea alta con cuerda.
        - Opcional: straps o toalla.
        B. EJECUCIÓN CORRECTA
        - De pie frente a la polea con codos pegados al costado y agarre neutro en la cuerda.
        - Extiende los codos llevando las manos hacia abajo y abriendo ligeramente la cuerda al final.
        - Sube controlado sin mover los codos hacia delante; exhala al extender e inhala al volver.
        - Errores comunes: balancear el torso, separar los codos o usar los hombros para empujar hacia abajo.
        C. REGISTRO DEL PESO
        - Registra la carga de la pila de polea seleccionada. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Extensión de tríceps en polea con barra recta" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: polea alta con barra recta o barra Z.
        - Opcional: straps.
        B. EJECUCIÓN CORRECTA
        - Codos pegados al torso, agarre prono a la anchura de los hombros y brazos inicialmente flexionados.
        - Extiende los codos empujando la barra hacia abajo hasta alinear brazos y torso, sin bloquear con fuerza.
        - Sube despacio permitiendo que los antebrazos vuelvan a la posición inicial; exhala al empujar e inhala al subir.
        - Evita abrir los codos, inclinarte sobre la barra o flexionar las muñecas.
        C. REGISTRO DEL PESO
        - Anota la carga de la pila de polea seleccionada. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Press francés con barra Z" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: banco plano o inclinado y barra Z con discos.
        - Opcional: ayuda para colocar la barra y almohadilla.
        B. EJECUCIÓN CORRECTA
        - Túmbate con la barra Z sobre la frente, agarre prono estrecho y brazos extendidos hacia arriba.
        - Flexiona los codos llevando la barra hacia la frente o ligeramente detrás de la cabeza, manteniendo los brazos quietos.
        - Extiende los codos para volver arriba; inhala al bajar y exhala al empujar.
        - Evita abrir los codos, mover los hombros o bajar más allá de una posición cómoda para el codo.
        C. REGISTRO DEL PESO
        - Registra el peso total de la barra: barra Z + discos. Incluye el peso de la barra. Respeta kg o lb.
    """.trimIndent(),

    "Press francés con mancuernas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: banco plano y dos mancuernas.
        - Opcional: un solo brazo a la vez si prefieres controlar mejor el recorrido.
        B. EJECUCIÓN CORRECTA
        - Túmbate con las mancuernas sobre la frente, agarre neutro y brazos apuntando al techo.
        - Flexiona los codos llevando las mancuernas hacia detrás de la cabeza sin mover los hombros.
        - Extiende los codos con control; inhala al bajar y exhala al subir.
        - Error común: abrir los codos hacia los lados o usar los hombros para empujar.
        C. REGISTRO DEL PESO
        - Anota el peso de una mancuerna (cada mano), no la suma de las dos. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Extensión de tríceps tras nuca con mancuerna (copa)" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: una mancuerna.
        - Opcional: banco con respaldo o hacerlo de pie.
        B. EJECUCIÓN CORRECTA
        - Sujeta la mancuerna con ambas manos por el extremo superior (o el disco) con los brazos extendidos sobre la cabeza.
        - Flexiona los codos llevando la mancuerna detrás de la cabeza manteniendo las axilas cerca de las orejas.
        - Extiende los codos hasta volver arriba; inhala al bajar y exhala al subir.
        - Evita arquear la espalda, abrir los codos o mover los hombros.
        C. REGISTRO DEL PESO
        - Registra el peso de la mancuerna que sostienes con ambas manos; no lo dupliques por usar las dos manos. Respeta kg o lb.
    """.trimIndent(),

    "Extensión de tríceps tras nuca en polea" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: polea baja o media con cuerda o barra.
        - Opcional: banco para sentarte de espaldas a la polea.
        B. EJECUCIÓN CORRECTA
        - Colócate de espaldas a la polea con los brazos extendidos sobre la cabeza y los codos cerca de las orejas.
        - Extiende los codos llevando el maneral hacia delante y arriba, sin dejar que los codos se separen.
        - Vuelve controlado flexionando los codos; exhala al extender e inhala al volver.
        - Evita arquear la zona lumbar o mover los hombros para impulsar el cable.
        C. REGISTRO DEL PESO
        - Anota la carga de la pila de polea seleccionada. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Press banca agarre cerrado con barra" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: banco plano, barra con discos y racks con seguros.
        - Opcional: cinturón.
        B. EJECUCIÓN CORRECTA
        - Agarre cerrado a la anchura de los hombros o algo menor, muñecas rectas y escápulas retraídas.
        - Baja la barra hacia la parte baja del pecho con los codos pegados al torso.
        - Empuja en línea recta hasta extender los brazos; inhala al bajar y exhala al subir.
        - Evita abrir los codos en cruz, rebotar en el pecho o usar un agarre tan estrecho que fuerce las muñecas.
        C. REGISTRO DEL PESO
        - Registra el peso total de la barra: barra + discos. Incluye el peso de la barra. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Fondos de tríceps entre bancos" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: dos bancos o superficies estables de la misma altura.
        - Opcional: almohadilla para las manos.
        B. EJECUCIÓN CORRECTA
        - Apoya las manos en el borde del banco detrás de la cadera, dedos hacia delante y pies en el otro banco o en el suelo.
        - Baja flexionando los codos hacia atrás hasta unos 90° manteniendo la espalda cerca del banco.
        - Empuja hasta extender los brazos sin trabar los codos; inhala al bajar y exhala al subir.
        - Evita bajar demasiado, abrir los codos hacia los lados o despegar la cadera.
        C. REGISTRO DEL PESO
        - Peso corporal: registra 0 de carga añadida. Si colocas un disco o lastre sobre los muslos, anota solo ese peso extra. Respeta kg o lb.
    """.trimIndent(),

    "Extensiones de tríceps en barra baja" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra baja firme o barra de paralelas.
        - Opcional: banda de asistencia.
        B. EJECUCIÓN CORRECTA
        - Apoya las manos en la barra algo más estrechas que los hombros, brazos extendidos y cuerpo inclinado hacia atrás con abdomen activo.
        - Baja flexionando los codos hacia atrás hasta que la frente se acerque a la barra.
        - Empuja extendiendo los codos hasta volver arriba; inhala al bajar y exhala al subir.
        - Evita abrir los codos, hundir la cadera o adelantar los hombros.
        C. REGISTRO DEL PESO
        - Es peso corporal: registra 0 de carga añadida. Si usas lastre o chaleco, anota solo el peso extra; la banda de asistencia no suma. Respeta kg o lb.
    """.trimIndent(),

    // Antebrazo
    "Curl de muñeca con barra" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra con discos ligeros o barra Z.
        - Opcional: banco para apoyar los antebrazos.
        B. EJECUCIÓN CORRECTA
        - Siéntate con los antebrazos apoyados en los muslos y las muñecas fuera de las rodillas, agarre supino.
        - Flexiona las muñecas llevando la barra hacia arriba y hacia el cuerpo.
        - Baja despacio hasta estirar los flexores; exhala al subir e inhala al bajar.
        - Evita mover los codos o usar impulso para balancear la barra.
        C. REGISTRO DEL PESO
        - Registra el peso total de la barra: barra + discos. Incluye el peso de la barra. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Curl inverso con barra Z" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra Z con discos.
        - Opcional: straps si el agarre limita.
        B. EJECUCIÓN CORRECTA
        - De pie con agarre prono en la barra Z y codos pegados al torso.
        - Flexiona los codos llevando la barra hacia los hombros sin mover los hombros hacia delante.
        - Baja controlado hasta casi extender los brazos; exhala al subir e inhala al bajar.
        - Error común: balancear el tronco o usar un peso excesivo que fuerce las muñecas.
        C. REGISTRO DEL PESO
        - Anota el peso total de la barra: barra Z + discos. Incluye el peso de la barra. Respeta kg o lb.
    """.trimIndent(),

    "Paseo del granjero con mancuernas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: dos mancuernas pesadas o kettlebells.
        - Opcional: straps para series largas y calzado estable.
        B. EJECUCIÓN CORRECTA
        - Toma las mancuernas a los lados, pecho alto, abdomen apretado y hombros lejos de las orejas.
        - Camina con pasos cortos y firmes manteniendo el torso erguido y sin balancear las cargas.
        - Respira de forma constante durante el recorrido; al terminar, apoya las mancuernas controladamente.
        - Evita encorvar la espalda, inclinarte hacia un lado o correr con cargas que no controlas.
        C. REGISTRO DEL PESO
        - Anota el peso de una mancuerna (el de cada mano), no la suma de las dos. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Dead hang (colgado pasivo en barra)" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra de dominadas firme.
        - Opcional: magnesio, banda de asistencia o cajón para subir y bajar.
        B. EJECUCIÓN CORRECTA
        - Agarra la barra con agarre prono a la anchura de los hombros y deja el cuerpo colgado con los brazos extendidos.
        - Mantén los hombros activos pero sin encogerlos, piernas relajadas y respiración tranquila.
        - Aguanta el tiempo objetivo y baja con ayuda de un cajón si es necesario; no te dejes caer.
        - Evita balancearte, separar las manos o aguantar más allá de lo que permita el agarre con seguridad.
        C. REGISTRO DEL PESO
        - Peso corporal: registra 0 de carga añadida. Si usas lastre, anota solo el peso extra; la banda de asistencia no cuenta como carga. Respeta kg o lb.
    """.trimIndent(),

    // Cuádriceps
    "Sentadilla trasera con barra" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: rack de sentadillas, barra con discos y seguros.
        - Opcional: cinturón, calzado con talón elevado y zapatillas estables.
        B. EJECUCIÓN CORRECTA
        - Coloca la barra sobre los trapecios, pies a la anchura de los hombros o algo más, puntas ligeramente hacia fuera.
        - Toma aire y bloquea el abdomen; inicia descendiendo con cadera y rodillas a la vez, rodillas alineadas con los pies.
        - Baja hasta al menos la paralela o según tu movilidad, manteniendo el pecho alto y la espalda neutra.
        - Empuja con los pies para subir, exhalando al superar el punto difícil; evita que las rodillas colapsen hacia dentro o que los talones se levanten.
        C. REGISTRO DEL PESO
        - Registra el peso total de la barra: barra + discos. Incluye siempre el peso de la barra. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Sentadilla frontal con barra" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: rack, barra con discos y seguros.
        - Opcional: correas o soportes de brazo si usas la variante de brazos cruzados.
        B. EJECUCIÓN CORRECTA
        - Apoya la barra sobre los deltoides anteriores con los codos altos y el torso erguido.
        - Desciende flexionando rodillas y cadera manteniendo el pecho alto y los codos apuntando al frente.
        - Baja hasta la profundidad que puedas sostener sin perder la posición y empuja con los pies; inhala al bajar y exhala al subir.
        - Error común: dejar caer los codos y que la barra ruede hacia delante, o levantar los talones.
        C. REGISTRO DEL PESO
        - Anota el peso total de la barra: barra + discos. Incluye el peso de la barra. Respeta kg o lb.
    """.trimIndent(),

    "Sentadilla goblet con mancuerna" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: una mancuerna o kettlebell.
        - Opcional: calzado estable.
        B. EJECUCIÓN CORRECTA
        - Sostén la mancuerna vertical pegada al pecho con ambas manos, codos hacia abajo y pies algo más anchos que los hombros.
        - Baja sentando la cadera entre las piernas manteniendo el torso erguido y las rodillas alineadas con los pies.
        - Empuja con los talones para subir; inhala al bajar y exhala al subir.
        - Evita inclinarte demasiado hacia delante o dejar que las rodillas se vayan hacia dentro.
        C. REGISTRO DEL PESO
        - Registra el peso de la mancuerna o kettlebell que sostienes con ambas manos (no lo dupliques). Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Sentadilla en máquina Hack" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: máquina de sentadilla Hack con placas para los pies y apoyo de hombros.
        - Opcional: cinturón y toalla.
        B. EJECUCIÓN CORRECTA
        - Apoya la espalda y los hombros en la máquina, pies a la anchura de los hombros en la plataforma.
        - Libera los seguros y desciende controlado flexionando las rodillas hasta donde mantengas la espalda apoyada.
        - Empuja con los pies hasta casi extender las rodillas sin bloquearlas; inhala al bajar y exhala al subir.
        - Evita despegar la cadera del respaldo o dejar que las rodillas colapsen hacia dentro.
        C. REGISTRO DEL PESO
        - Registra la carga de la pila o los discos que añades a la máquina; no incluyas el peso del carro si el fabricante no lo indica como carga seleccionable. Respeta kg o lb.
    """.trimIndent(),

    "Prensa de piernas inclinada 45°" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: prensa de piernas inclinada a 45° con discos o pila.
        - Opcional: cinturón y toalla.
        B. EJECUCIÓN CORRECTA
        - Apoya bien la espalda y la cadera en el respaldo, pies a la anchura de los hombros en la plataforma.
        - Libera los seguros y baja la plataforma flexionando las rodillas hasta que formen unos 90° o según tu movilidad.
        - Empuja con los talones sin bloquear del todo las rodillas arriba; inhala al bajar y exhala al empujar.
        - Error común: despegar la cadera del respaldo al bajar demasiado o empujar con las puntas de los pies.
        C. REGISTRO DEL PESO
        - Registra la carga de la máquina: si es de discos, suma los discos cargados; si es de pila, la carga seleccionada. Respeta kg o lb.
    """.trimIndent(),

    "Extensión de cuádriceps en máquina" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: máquina de extensión de cuádriceps con rodillo y respaldo ajustables.
        - Opcional: toalla.
        B. EJECUCIÓN CORRECTA
        - Ajusta el respaldo para que las rodillas coincidan con el eje de giro y el rodillo descanse sobre los tobillos.
        - Extiende las rodillas hasta casi bloquearlas, con una pausa breve arriba apretando el cuádriceps.
        - Baja controlado hasta unos 90° sin dejar caer el peso; exhala al extender e inhala al bajar.
        - Evita balancear el torso o soltar la carga de golpe, y no fuerces si notes molestia en la rodilla.
        C. REGISTRO DEL PESO
        - Anota la carga de la pila o selector de la máquina, no tu peso corporal. Respeta kg o lb.
    """.trimIndent(),

    "Zancadas caminando con mancuernas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: dos mancuernas y un espacio despejado para caminar.
        - Opcional: esterilla.
        B. EJECUCIÓN CORRECTA
        - De pie con mancuernas a los lados y torso erguido; da un paso al frente y baja flexionando ambas rodillas.
        - La rodilla de atrás desciende cerca del suelo y la delantera queda alineada con el pie.
        - Empuja con la pierna delantera para incorporarte y dar el siguiente paso; inhala al bajar y exhala al subir.
        - Evita inclinarte hacia delante, juntar las rodillas o dar pasos demasiado cortos.
        C. REGISTRO DEL PESO
        - Registra el peso de una mancuerna (el de cada mano), no la suma de las dos. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Sentadilla búlgara con mancuernas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: banco para apoyar el pie trasero y dos mancuernas.
        - Opcional: calzado estable.
        B. EJECUCIÓN CORRECTA
        - Apoya el empeine del pie trasero en el banco y da un paso al frente con la otra pierna; mancuernas a los lados.
        - Baja flexionando la rodilla delantera y la cadera manteniendo el torso ligeramente inclinado y la rodilla alineada con el pie.
        - Empuja con la pierna delantera para subir; inhala al bajar y exhala al subir. Completa las repeticiones y cambia de pierna.
        - Evita empujar con el pie trasero o perder el equilibrio por separar demasiado los pies.
        C. REGISTRO DEL PESO
        - Anota el peso de una mancuerna (cada mano), no la suma de las dos. Respeta kg o lb.
    """.trimIndent(),

    "Sentadilla libre (air squat)" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: suelo firme y espacio libre.
        - Opcional: esterilla o calzado estable.
        B. EJECUCIÓN CORRECTA
        - De pie con pies a la anchura de los hombros, puntas ligeramente hacia fuera y brazos al frente para equilibrar.
        - Siéntate llevando la cadera atrás y abajo manteniendo el pecho alto y las rodillas alineadas con los pies.
        - Baja hasta donde puedas sin perder la espalda neutra y empuja con los talones; inhala al bajar y exhala al subir.
        - Evita levantar los talones, juntar las rodillas o redondear la espalda al final.
        C. REGISTRO DEL PESO
        - Es peso corporal: registra 0 de carga añadida. Si usas lastre o chaleco, anota solo el peso extra. Respeta kg o lb.
    """.trimIndent(),

    "Sentadilla con salto" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: suelo firme y espacio despejado.
        - Opcional: esterilla para amortiguar.
        B. EJECUCIÓN CORRECTA
        - De pie con pies a la anchura de los hombros; baja a una media sentadilla con el pecho alto y los brazos atrás.
        - Salta explosivamente extendiendo cadera y rodillas, ayudándote con los brazos.
        - Aterriza suavemente con la punta de los pies y flexiona las rodillas para amortiguar; exhala al saltar e inhala al aterrizar.
        - Error común: aterrizar con las rodillas bloqueadas o hacia dentro y hacerlo sobre superficie dura.
        C. REGISTRO DEL PESO
        - Peso corporal: registra 0 de carga añadida. Si usas chaleco o lastre, anota solo ese peso extra. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Zancadas libres sin peso" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: espacio despejado.
        - Opcional: esterilla.
        B. EJECUCIÓN CORRECTA
        - De pie con pies juntos o a la anchura de la cadera y manos en la cintura o a los lados.
        - Da un paso al frente y baja flexionando ambas rodillas hasta que la trasera quede cerca del suelo.
        - Empuja con la pierna delantera para volver a la posición inicial; inhala al bajar y exhala al subir. Alterna piernas o camina.
        - Evita inclinarte hacia delante, que la rodilla delantera colapse hacia dentro o dar pasos demasiado largos.
        C. REGISTRO DEL PESO
        - Es peso corporal: registra 0 de carga añadida. Si llevas chaleco o lastre, anota solo el peso extra. Respeta kg o lb.
    """.trimIndent(),

    "Sentadilla búlgara sin peso" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: banco o step para el pie trasero.
        - Opcional: pared para equilibrio.
        B. EJECUCIÓN CORRECTA
        - Apoya el empeine del pie trasero en el banco y coloca el pie delantero lo bastante adelante para que la rodilla no fuerce.
        - Baja flexionando la rodilla delantera y la cadera manteniendo el torso erguido y el pie delantero completo en el suelo.
        - Empuja con la pierna delantera para subir; inhala al bajar y exhala al subir. Completa la serie y cambia de lado.
        - Error común: apoyar demasiado peso en la pierna trasera o perder la alineación de la rodilla.
        C. REGISTRO DEL PESO
        - Peso corporal: 0 de carga añadida. Si usas lastre o chaleco, registra solo el peso extra. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Pistol squat" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: espacio libre.
        - Opcional: soporte, TRX o banda para asistencia y esterilla.
        B. EJECUCIÓN CORRECTA
        - De pie sobre una pierna, extiende la otra al frente con el pie en el aire y los brazos al frente para equilibrar.
        - Baja sentando la cadera atrás y abajo manteniendo el talón de apoyo en el suelo y la rodilla alineada con el pie.
        - Empuja con la pierna de apoyo para subir sin apoyar la otra; inhala al bajar y exhala al subir.
        - Error común: levantar el talón, perder la espalda neutra o dejarse caer al final del recorrido.
        C. REGISTRO DEL PESO
        - Peso corporal: registra 0 de carga añadida. Si usas lastre o kettlebell, anota solo ese peso extra. Respeta kg o lb.
    """.trimIndent(),

    // Isquios
    "Peso muerto rumano con barra" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra con discos.
        - Opcional: straps, cinturón y magnesio.
        B. EJECUCIÓN CORRECTA
        - De pie con la barra delante de los muslos, pies a la anchura de la cadera y rodillas ligeramente flexionadas.
        - Lleva la cadera hacia atrás manteniendo la espalda neutra y la barra pegada a las piernas; baja hasta notar estiramiento en los isquios.
        - Empuja la cadera hacia delante para volver a la posición erguida sin hiperextender; inhala al bajar y exhala al subir.
        - Evita redondear la espalda, flexionar demasiado las rodillas o separar la barra del cuerpo.
        C. REGISTRO DEL PESO
        - Registra el peso total de la barra: barra + discos. Incluye siempre el peso de la barra. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Peso muerto rumano con mancuernas" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: dos mancuernas.
        - Opcional: straps y calzado estable.
        B. EJECUCIÓN CORRECTA
        - De pie con las mancuernas delante de los muslos, palmas hacia el cuerpo y rodillas ligeramente flexionadas.
        - Lleva la cadera atrás deslizando las mancuernas por las piernas y manteniendo la espalda neutra hasta sentir el estiramiento en los isquios.
        - Aprieta los glúteos y empuja la cadera hacia delante para volver; inhala al bajar y exhala al subir.
        - Evita encorvar la espalda o bajar más allá de donde puedas mantenerla neutra.
        C. REGISTRO DEL PESO
        - Anota el peso de una mancuerna (cada mano), no la suma de las dos. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Curl femoral tumbado en máquina" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: máquina de curl femoral tumbado con rodillo ajustable.
        - Opcional: toalla.
        B. EJECUCIÓN CORRECTA
        - Túmbate boca abajo con las rodillas alineadas con el eje de giro y el rodillo justo por encima de los talones.
        - Flexiona las rodillas llevando los talones hacia los glúteos sin despegar la cadera del banco.
        - Baja controlado hasta casi extender las rodillas; exhala al flexionar e inhala al bajar.
        - Error común: levantar la cadera, hacer un recorrido parcial o soltar el peso de golpe.
        C. REGISTRO DEL PESO
        - Registra la carga de la pila o selector de la máquina, no tu peso corporal. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Curl femoral sentado en máquina" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: máquina de curl femoral sentado con respaldo y rodillo ajustables.
        - Opcional: toalla.
        B. EJECUCIÓN CORRECTA
        - Siéntate con la espalda apoyada, el rodillo sobre los muslos justo por encima de las rodillas y los pies debajo del apoyo.
        - Flexiona las rodillas llevando los talones hacia atrás y abajo sin levantar la cadera.
        - Vuelve despacio hasta casi extender las rodillas; exhala al flexionar e inhala al volver.
        - Evita empujar con los brazos o dejar que la espalda se separe del respaldo.
        C. REGISTRO DEL PESO
        - Anota la carga de la pila o selector de la máquina. Respeta kg o lb.
    """.trimIndent(),

    "Nordic hamstring curl" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: un compañero, banco firme o anclaje para sujetar los tobillos.
        - Opcional: esterilla y banda elástica de asistencia.
        B. EJECUCIÓN CORRECTA
        - Colócate de rodillas sobre una esterilla con los tobillos sujetos y las manos listas para amortiguar la caída.
        - Mantén el cuerpo recto desde las rodillas hasta la cabeza y baja el torso lentamente resistiendo con los isquios.
        - Empuja con las manos para volver a la posición inicial; inhala al bajar y exhala al subir.
        - Error común: doblar la cadera y no mantener la línea del cuerpo, o dejarse caer sin control.
        C. REGISTRO DEL PESO
        - Peso corporal: registra 0 de carga añadida. Si usas lastre o chaleco, anota solo el peso extra. Respeta kg o lb.
    """.trimIndent(),

    "Deslizamientos femorales en suelo (heel slides)" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: suelo firme y esterilla o toalla para deslizar el talón.
        - Opcional: banda elástica.
        B. EJECUCIÓN CORRECTA
        - Túmbate boca arriba con una rodilla flexionada y el pie apoyado en el suelo; la otra pierna estirada.
        - Desliza el talón de la pierna estirada acercándolo a los glúteos mientras elevas la cadera en un puente.
        - Vuelve controlado extendiendo la pierna; exhala al deslizar e inhalar al volver. Alterna piernas o hazlo bilateral.
        - Evita arquear la espalda baja al elevar la cadera o perder la tensión al final del recorrido.
        C. REGISTRO DEL PESO
        - Es peso corporal: registra 0 de carga añadida. Si añades lastre o chaleco, anota solo el peso extra. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    // Glúteo
    "Hip thrust con barra" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra con discos, banco y, recomendable, almohadilla para la barra.
        - Opcional: cinturón y banda por encima de las rodillas.
        B. EJECUCIÓN CORRECTA
        - Apoya la parte alta de la espalda en el banco, barra sobre la cadera y pies a la anchura de los hombros.
        - Empuja con los talones y eleva la cadera hasta que el torso y los muslos formen una línea recta; aprieta los glúteos arriba.
        - Baja controlado hasta la posición inicial; exhala al subir e inhala al bajar. Mantén la barbilla ligeramente recogida.
        - Evita hiperextender la espalda baja, empujar con las puntas de los pies o perder la alineación de las rodillas.
        C. REGISTRO DEL PESO
        - Registra el peso total de la barra: barra + discos. Incluye el peso de la barra. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Hip thrust en máquina" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: máquina de hip thrust con plataforma y apoyo para la espalda.
        - Opcional: cinturón y toalla.
        B. EJECUCIÓN CORRECTA
        - Colócate con la espalda apoyada, la plataforma o almohadilla sobre la cadera y los pies bien firmes.
        - Empuja con los talones extendiendo la cadera hasta alinear torso y muslos, con pausa breve arriba.
        - Baja controlado sin soltar la tensión; exhala al empujar e inhala al bajar.
        - Error común: hiperextender la zona lumbar o usar un recorrido parcial por demasiada carga.
        C. REGISTRO DEL PESO
        - Registra la carga de la pila o los discos que añades a la máquina, no tu peso corporal. Respeta kg o lb.
    """.trimIndent(),

    "Patada de glúteo en polea baja" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: polea baja con tobillera y apoyo para el pie o las manos.
        - Opcional: banco o barra de apoyo.
        B. EJECUCIÓN CORRECTA
        - Coloca la tobillera en el tobillo y sujétate al soporte con el torso ligeramente inclinado y el abdomen activo.
        - Lleva la pierna hacia atrás extendiendo la cadera sin arquear la espalda, apretando el glúteo al final.
        - Vuelve controlado sin dejar que el peso tire de la pierna; exhala al patear e inhala al volver. Cambia de lado.
        - Evita balancear el torso, girar la pelvis o extender en exceso la zona lumbar.
        C. REGISTRO DEL PESO
        - Registra la carga de la pila de polea seleccionada (la misma para cada pierna; no la dupliques). Respeta kg o lb.
    """.trimIndent(),

    "Abducción de cadera sentado en máquina" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: máquina de abducción de cadera con asiento y almohadillas ajustables.
        - Opcional: toalla.
        B. EJECUCIÓN CORRECTA
        - Siéntate con la espalda apoyada y las almohadillas en la parte exterior de los muslos o rodillas.
        - Empuja las piernas hacia fuera abriendo la cadera de forma controlada hasta sentir la contracción en los abductores.
        - Vuelve despacio sin dejar chocar las placas; exhala al abrir e inhala al cerrar. Mantén el torso quieto.
        - Evita empujar con las manos, inclinarte atrás o usar impulso para abrir más.
        C. REGISTRO DEL PESO
        - Anota la carga de la pila o selector de la máquina, no tu peso corporal. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Puente de glúteo en suelo" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: esterilla o superficie cómoda.
        - Opcional: banda elástica sobre las rodillas o disco sobre la cadera.
        B. EJECUCIÓN CORRECTA
        - Túmbate boca arriba con rodillas flexionadas, pies a la anchura de la cadera y brazos a los lados.
        - Empuja con los talones y eleva la cadera hasta alinear hombros, cadera y rodillas; aprieta los glúteos arriba.
        - Baja controlado sin apoyar del todo la cadera entre repeticiones; exhala al subir e inhala al bajar.
        - Evita arquear la espalda baja o empujar con las puntas de los pies.
        C. REGISTRO DEL PESO
        - Peso corporal: registra 0 de carga añadida. Si colocas un disco o lastre sobre la cadera, anota solo ese peso extra. Respeta kg o lb.
    """.trimIndent(),

    "Puente de glúteo unilateral en suelo" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: esterilla o superficie cómoda.
        - Opcional: banda elástica o lastre sobre la cadera.
        B. EJECUCIÓN CORRECTA
        - Túmbate boca arriba con una rodilla flexionada y el pie apoyado; la otra pierna extendida o con la rodilla recogida.
        - Empuja con el talón de apoyo y eleva la cadera manteniendo la pelvis nivelada y el abdomen activo.
        - Baja controlado y completa las repeticiones antes de cambiar de pierna; exhala al subir e inhala al bajar.
        - Error común: inclinar la pelvis o empujar con la pierna que no trabaja.
        C. REGISTRO DEL PESO
        - Peso corporal: 0 de carga añadida. Si usas disco o chaleco, registra solo el peso extra. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    // Aductores y gemelos
    "Aducción de cadera sentado en máquina" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: máquina de aducción con asiento y almohadillas ajustables.
        - Opcional: toalla.
        B. EJECUCIÓN CORRECTA
        - Siéntate con la espalda apoyada y las almohadillas en la parte interior de los muslos o rodillas.
        - Junta las piernas de forma controlada apretando los aductores, sin dejar chocar las placas.
        - Abre despacio hasta sentir un estiramiento cómodo; exhala al cerrar e inhala al abrir.
        - Evita usar impulso, inclinarte hacia delante o forzar la apertura más allá de tu movilidad.
        C. REGISTRO DEL PESO
        - Anota la carga de la pila o selector de la máquina, no tu peso corporal. Respeta kg o lb.
    """.trimIndent(),

    "Sentadilla sumo con mancuerna" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: una mancuerna o kettlebell.
        - Opcional: calzado estable.
        B. EJECUCIÓN CORRECTA
        - De pie con los pies mucho más anchos que los hombros y las puntas hacia fuera; sostén la mancuerna entre las piernas.
        - Baja manteniendo el torso erguido y las rodillas alineadas con los pies, llevando la cadera hacia abajo.
        - Empuja con los talones para subir y aprieta los glúteos arriba; inhala al bajar y exhala al subir.
        - Evita inclinarte hacia delante, juntar las rodillas o dejar que los talones se levanten.
        C. REGISTRO DEL PESO
        - Registra el peso de la mancuerna o kettlebell que sostienes (no lo dupliques aunque la sujetes con ambas manos). Respeta kg o lb.
    """.trimIndent(),

    "Elevación de gemelos de pie en máquina" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: máquina de elevación de gemelos de pie o prensa con plataforma para puntas.
        - Opcional: cinturón.
        B. EJECUCIÓN CORRECTA
        - Colócate con la punta de los pies en el borde de la plataforma, talones libres y rodillas extendidas sin bloquear.
        - Baja los talones hasta sentir el estiramiento de los gemelos y empuja con la punta de los pies hasta la máxima elevación.
        - Haz una pausa breve arriba y baja controlado; exhala al subir e inhala al bajar.
        - Evita rebotar en la parte baja o usar un recorrido corto.
        C. REGISTRO DEL PESO
        - Registra la carga de la pila o selector de la máquina, no tu peso corporal. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Elevación de gemelos sentado en máquina" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: máquina de elevación de gemelos sentado con apoyo para las rodillas y plataforma para los pies.
        - Opcional: toalla.
        B. EJECUCIÓN CORRECTA
        - Siéntate con las rodillas bajo el apoyo y la punta de los pies en la plataforma, talones libres.
        - Baja los talones hasta el estiramiento cómodo del sóleo y empuja con la punta de los pies hasta arriba.
        - Mantén un segundo arriba y baja controlado; exhala al subir e inhala al bajar. Las rodillas permanecen flexionadas todo el tiempo.
        - Error común: rebotar o mover las rodillas para ayudarse.
        C. REGISTRO DEL PESO
        - Anota la carga de la pila o selector de la máquina; no incluyas tu peso corporal. Respeta kg o lb.
    """.trimIndent(),

    "Elevación de gemelos en prensa 45°" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: prensa de piernas inclinada a 45° con plataforma para apoyar la punta de los pies.
        - Opcional: calzado estable.
        B. EJECUCIÓN CORRECTA
        - Coloca la punta de los pies en el borde inferior de la plataforma con los talones libres y las piernas extendidas sin bloquear.
        - Libera los seguros y empuja la plataforma con la punta de los pies hasta extender los tobillos.
        - Baja los talones controladamente hasta sentir el estiramiento y repite; exhala al empujar e inhala al bajar.
        - Evita flexionar las rodillas durante el movimiento o dejarse llevar por el peso en la bajada.
        C. REGISTRO DEL PESO
        - Registra la carga de la máquina: discos cargados o carga seleccionada. No sumes el peso de tu cuerpo. Respeta kg o lb.
    """.trimIndent(),

    "Elevación de gemelos unilateral en escalón" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: escalón o step firme y un apoyo para la mano.
        - Opcional: mancuerna o mochila para añadir carga.
        B. EJECUCIÓN CORRECTA
        - Apoya la punta del pie en el borde del escalón con el talón libre y sujétate con una mano para equilibrarte.
        - Baja el talón lentamente hasta sentir el estiramiento y empuja con la punta del pie hasta la máxima elevación.
        - Mantén una pausa breve arriba y baja controlado; exhala al subir e inhala al bajar. Completa la serie y cambia de pie.
        - Error común: rebotar, apoyar el otro pie o acortar el rango de movimiento.
        C. REGISTRO DEL PESO
        - Peso corporal: registra 0 de carga añadida. Si usas mancuerna, mochila o lastre, anota solo el peso añadido. Respeta kg o lb.
    """.trimIndent(),

    // Abdomen
    "Crunch abdominal en polea alta" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: polea alta con cuerda o barra.
        - Opcional: esterilla o toalla para arrodillarse.
        B. EJECUCIÓN CORRECTA
        - Arrodíllate frente a la polea sujetando la cuerda a los lados de la cabeza o el cuello.
        - Flexiona el tronco llevando los codos hacia los muslos, redondeando la espalda y acercando el esternón a la pelvis.
        - Vuelve controlado permitiendo que el abdomen se estire sin tirar con los brazos; exhala al flexionar e inhala al volver.
        - Evita tirar con los brazos, mover la cadera hacia atrás o usar un peso demasiado alto.
        C. REGISTRO DEL PESO
        - Registra la carga de la pila de polea seleccionada. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Crunch abdominal en máquina" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: máquina de crunch abdominal con respaldo y almohadillas ajustables.
        - Opcional: toalla.
        B. EJECUCIÓN CORRECTA
        - Siéntate con el pecho contra la almohadilla, pies fijados y manos en los manerales o sujetas al pecho.
        - Flexiona el tronco acercando el esternón a la pelvis, sin empujar con los brazos ni mover la cadera.
        - Vuelve controlado hasta que el abdomen se estire; exhala al flexionar e inhala al volver.
        - Error común: usar impulso de cadera o balancear el cuerpo para mover la carga.
        C. REGISTRO DEL PESO
        - Anota la carga de la pila o selector de la máquina, no tu peso corporal. Respeta kg o lb.
    """.trimIndent(),

    "Crunch abdominal en suelo" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: esterilla o superficie cómoda.
        - Opcional: disco ligero sobre el pecho.
        B. EJECUCIÓN CORRECTA
        - Túmbate boca arriba con rodillas flexionadas, pies apoyados y manos en las sienes o cruzadas sobre el pecho.
        - Eleva la parte alta de la espalda flexionando el abdomen, mirando hacia el techo sin tirar del cuello.
        - Baja controlado sin apoyar del todo los omóplatos; exhala al subir e inhala al bajar.
        - Evita tirar de la cabeza, incorporarte con impulso o mantener el aire.
        C. REGISTRO DEL PESO
        - Peso corporal: registra 0 de carga añadida. Si colocas un disco o lastre sobre el pecho, anota solo ese peso extra. Respeta kg o lb.
    """.trimIndent(),

    "Elevación de piernas colgado en barra" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra de dominadas firme.
        - Opcional: bandas para los codos, magnesio y lastre.
        B. EJECUCIÓN CORRECTA
        - Cuélgate con agarre prono a la anchura de los hombros y hombros activos; evita balancearte.
        - Eleva las piernas juntas y extendidas hasta que queden al menos paralelas al suelo, manteniendo el abdomen activo.
        - Baja controlado sin dejar caer las piernas; exhala al subir e inhala al bajar.
        - Error común: impulsarse con balanceo, arquear la zona lumbar o hacer un rango muy corto.
        C. REGISTRO DEL PESO
        - Peso corporal: registra 0 de carga añadida. Si usas lastre, anota solo el peso extra. Respeta kg o lb.
    """.trimIndent(),

    "Elevación de rodillas colgado en barra" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: barra de dominadas firme.
        - Opcional: bandas para los codos, magnesio y lastre.
        B. EJECUCIÓN CORRECTA
        - Cuélgate con brazos extendidos y hombros activos, sin balanceo.
        - Flexiona las caderas y rodillas llevando las rodillas hacia el pecho, redondeando ligeramente la zona lumbar al final.
        - Baja controlado hasta extension completa; exhala al subir e inhala al bajar.
        - Evita balancear las piernas para ganar impulso o dejar caer los talones de golpe.
        C. REGISTRO DEL PESO
        - Peso corporal: 0 de carga añadida. Con lastre, anota solo el peso extra. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),

    "Plancha abdominal frontal (plank)" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: esterilla o superficie cómoda.
        - Opcional: disco o lastre sobre la espalda.
        B. EJECUCIÓN CORRECTA
        - Apoya antebrazos y puntas de los pies con los codos bajo los hombros y el cuerpo en línea recta.
        - Aprieta abdomen y glúteos, mantén la mirada hacia el suelo y respira de forma constante sin aguantar el aire.
        - Mantén la posición durante el tiempo objetivo; si la zona lumbar cede, termina la serie.
        - Error común: elevar demasiado la cadera, hundirla o adelantar la cabeza.
        C. REGISTRO DEL PESO
        - Peso corporal: registra 0 de carga añadida. Si colocas un disco o lastre sobre la espalda, anota solo ese peso extra. Registra el tiempo en segundos; respeta kg o lb.
    """.trimIndent(),

    "Plancha lateral" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: esterilla o superficie cómoda.
        - Opcional: elevador para los pies o lastre sobre la cadera.
        B. EJECUCIÓN CORRECTA
        - Apóyate sobre un antebrazo con el codo bajo el hombro y los pies apilados o uno delante de otro.
        - Eleva la cadera hasta alinear cabeza, tronco y piernas, manteniendo el abdomen y los abductores activos.
        - Respira de forma constante y aguanta el tiempo objetivo; completa la serie y cambia de lado.
        - Error común: dejar caer la cadera, adelantar el hombro o inclinar el torso hacia delante o atrás.
        C. REGISTRO DEL PESO
        - Peso corporal: registra 0 de carga añadida. Si usas disco o lastre sobre la cadera, anota solo ese peso extra. Registra el tiempo en segundos; respeta kg o lb.
    """.trimIndent(),

    "Rueda abdominal (ab wheel)" to """
        A. MATERIALES NECESARIOS
        - Imprescindible: rueda abdominal con agarre firme y esterilla.
        - Opcional: rodillas protegidas con toalla.
        B. EJECUCIÓN CORRECTA
        - Arrodíllate con la rueda debajo de los hombros, abdomen apretado y pelvis ligeramente retrovertida.
        - Rueda hacia delante manteniendo la espalda neutra y el control del abdomen hasta donde puedas volver sin arquear la zona lumbar.
        - Tira de la rueda con el abdomen y los dorsales para volver; inhala al rodar hacia fuera y exhala al regresar.
        - Error común: arquear la espalda baja, ir demasiado lejos o usar impulso de cadera.
        C. REGISTRO DEL PESO
        - Peso corporal: registra 0 de carga añadida. Si usas lastre o chaleco, anota solo el peso extra. Respeta la unidad configurada (kg o lb).
    """.trimIndent(),
)

internal fun defaultExerciseDescription(name: String): String =
    DEFAULT_EXERCISE_DESCRIPTIONS[name] ?: error("Falta la descripción del ejercicio «$name».")
