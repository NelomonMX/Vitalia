package com.example.data

object CuratedCatalog {

    val recipes: List<CuratedRecipe> = listOf(
        // DIABETES (Bajo Índice Glucémico)
        CuratedRecipe(
            id = "db_1",
            title = "Bowl de Salmón, Quinoa y Aguacate",
            subtitle = "Control glucémico estable con omega-3 y fibra soluble",
            goal = NutritionGoal.DIABETES,
            mealSlot = MealSlot.ALMUERZO,
            prepMinutes = 20,
            calories = 490,
            proteinG = 36,
            carbsG = 28,
            fatG = 25,
            fiberG = 9,
            glycemicIndexLabel = "IG Muy Bajo (32)",
            benefits = "La fibra del aguacate y la quinoa frenan picos de glucosa postprandial.",
            ingredients = listOf(
                RecipeIngredient("Filete de salmón", "150 g", "PROTEINAS"),
                RecipeIngredient("Quinoa cocida", "80 g", "GRANOS"),
                RecipeIngredient("Aguacate", "1/2 pieza", "VERDURAS"),
                RecipeIngredient("Espinacas frescas", "2 tazas", "VERDURAS"),
                RecipeIngredient("Tomates cherry", "6 piezas", "VERDURAS"),
                RecipeIngredient("Semillas de calabaza", "15 g", "OTROS")
            ),
            steps = listOf(
                "Salpimienta el salmón y séllalo en sartén antiadherente 4 minutos por lado.",
                "Coloca las espinacas frescas como base del bowl junto con la quinoa tibia.",
                "Añade el aguacate en láminas, tomates cherry partidos y semillas de calabaza.",
                "Aliña con jugo de limón y 1 cucharadita de aceite de oliva extra virgen."
            )
        ),
        CuratedRecipe(
            id = "db_2",
            title = "Omelette Verde de Chía y Espinacas",
            subtitle = "Desayuno sin picos de insulina y alta saciedad",
            goal = NutritionGoal.DIABETES,
            mealSlot = MealSlot.DESAYUNO,
            prepMinutes = 12,
            calories = 310,
            proteinG = 24,
            carbsG = 8,
            fatG = 20,
            fiberG = 6,
            glycemicIndexLabel = "IG Muy Bajo (15)",
            benefits = "Mantiene la glucemia basal plana toda la mañana gracias a proteínas y chía.",
            ingredients = listOf(
                RecipeIngredient("Huevos enteros", "2 piezas", "PROTEINAS"),
                RecipeIngredient("Claras de huevo", "2 piezas", "PROTEINAS"),
                RecipeIngredient("Espinacas baby", "1.5 tazas", "VERDURAS"),
                RecipeIngredient("Semillas de chía", "1 cdta", "OTROS"),
                RecipeIngredient("Queso panela bajo en grasa", "40 g", "LACTEOS")
            ),
            steps = listOf(
                "Bate los huevos y las claras con las semillas de chía y una pizca de cúrcuma.",
                "Saltea brevemente las espinacas en sartén con unas gotas de aceite de oliva.",
                "Vierte la mezcla de huevo, agrega el queso panela en cubos y dobla al cuajar."
            )
        ),
        CuratedRecipe(
            id = "db_3",
            title = "Crema de Calabacín con Pollo Deshebrado",
            subtitle = "Cena ligera de rápida digestión y carga glucémica mínima",
            goal = NutritionGoal.DIABETES,
            mealSlot = MealSlot.CENA,
            prepMinutes = 25,
            calories = 340,
            proteinG = 32,
            carbsG = 14,
            fatG = 15,
            fiberG = 5,
            glycemicIndexLabel = "IG Bajo (25)",
            benefits = "Cena templada que evita hiperglucemias nocturnas.",
            ingredients = listOf(
                RecipeIngredient("Pechuga de pollo cocida", "130 g", "PROTEINAS"),
                RecipeIngredient("Calabacín verde", "2 piezas", "VERDURAS"),
                RecipeIngredient("Puerro o cebolla", "1/4 pieza", "VERDURAS"),
                RecipeIngredient("Yogur griego natural", "2 cdas", "LACTEOS")
            ),
            steps = listOf(
                "Cuece el calabacín y el puerro troceados durante 12 minutos en caldo vegetal.",
                "Licúa junto con el yogur griego hasta lograr una crema sedosa.",
                "Sirve caliente coronando con el pollo deshebrado y pimienta negra."
            )
        ),
        CuratedRecipe(
            id = "db_4",
            title = "Pudding de Chía, Canela y Frutos Rojos",
            subtitle = "Snack dulce apto para diabetes con canela reguladora",
            goal = NutritionGoal.DIABETES,
            mealSlot = MealSlot.SNACK,
            prepMinutes = 10,
            calories = 210,
            proteinG = 12,
            carbsG = 15,
            fatG = 11,
            fiberG = 8,
            glycemicIndexLabel = "IG Bajo (22)",
            benefits = "Los polifenoles de frutos rojos y la canela mejoran la sensibilidad a la insulina.",
            ingredients = listOf(
                RecipeIngredient("Bebida de almendras sin azúcar", "200 ml", "LACTEOS"),
                RecipeIngredient("Semillas de chía", "2 cdas", "OTROS"),
                RecipeIngredient("Arándanos o frambuesas", "60 g", "VERDURAS"),
                RecipeIngredient("Canela en polvo", "1/2 cdta", "OTROS")
            ),
            steps = listOf(
                "Mezcla la bebida de almendras con chía y canela en un frasco.",
                "Refrigera al menos 2 horas (o toda la noche) hasta espesar.",
                "Decora con los frutos rojos frescos antes de disfrutar."
            )
        ),

        // WEIGHT_LOSS (Sobrepeso / Déficit Calórico Saciante)
        CuratedRecipe(
            id = "wl_1",
            title = "Tacos de Lechuga con Pavo y Pico de Gallo",
            subtitle = "Alto volumen, crujientes y menos de 360 kcal",
            goal = NutritionGoal.WEIGHT_LOSS,
            mealSlot = MealSlot.ALMUERZO,
            prepMinutes = 15,
            calories = 345,
            proteinG = 35,
            carbsG = 18,
            fatG = 14,
            fiberG = 7,
            glycemicIndexLabel = "Saciante · Bajo en kcal",
            benefits = "Reemplaza tortillas refinadas por hojas crocantes reduciendo 220 kcal sin perder sabor.",
            ingredients = listOf(
                RecipeIngredient("Carne molida de pavo magra", "160 g", "PROTEINAS"),
                RecipeIngredient("Hojas de lechuga romana", "6 piezas", "VERDURAS"),
                RecipeIngredient("Jitomate picado", "1 pieza", "VERDURAS"),
                RecipeIngredient("Aguacate", "1/4 pieza", "VERDURAS"),
                RecipeIngredient("Frijoles negros cocidos", "60 g", "GRANOS")
            ),
            steps = listOf(
                "Saltea el pavo molido con comino, ajo en polvo y pimentón.",
                "Prepara un pico de gallo fresco con jitomate, cilantro y limón.",
                "Rellena las hojas de lechuga con el pavo, frijoles negros y cubitos de aguacate."
            )
        ),
        CuratedRecipe(
            id = "wl_2",
            title = "Parfait Proteico de Yogur Griego y Manzana",
            subtitle = "Desayuno ligero en calorías pero rico en proteína",
            goal = NutritionGoal.WEIGHT_LOSS,
            mealSlot = MealSlot.DESAYUNO,
            prepMinutes = 8,
            calories = 285,
            proteinG = 22,
            carbsG = 32,
            fatG = 7,
            fiberG = 6,
            glycemicIndexLabel = "Alta Saciedad",
            benefits = "La pectina de la manzana y caseína del yogur reducen antojos de media mañana.",
            ingredients = listOf(
                RecipeIngredient("Yogur griego natural 0%", "170 g", "LACTEOS"),
                RecipeIngredient("Manzana verde en cubos", "1 pieza", "VERDURAS"),
                RecipeIngredient("Avena integral en hojuelas", "25 g", "GRANOS"),
                RecipeIngredient("Nueces picadas", "10 g", "OTROS")
            ),
            steps = listOf(
                "Corta la manzana verde en cubos pequeños con cáscara para aprovechar su fibra.",
                "Arma capas alternando yogur griego, manzana, avena cruda y nueces.",
                "Espolvorea canela al gusto."
            )
        ),
        CuratedRecipe(
            id = "wl_3",
            title = "Merluza al Papillote con Brócoli y Limón",
            subtitle = "Cena ultraligera sin grasas añadidas innecesarias",
            goal = NutritionGoal.WEIGHT_LOSS,
            mealSlot = MealSlot.CENA,
            prepMinutes = 20,
            calories = 295,
            proteinG = 34,
            carbsG = 14,
            fatG = 10,
            fiberG = 5,
            glycemicIndexLabel = "Ligero Nocturno",
            benefits = "Cocción al vapor en su propio jugo que preserva micronutrientes con mínimas calorías.",
            ingredients = listOf(
                RecipeIngredient("Lomo de merluza o pescado blanco", "170 g", "PROTEINAS"),
                RecipeIngredient("Floretes de brócoli", "150 g", "VERDURAS"),
                RecipeIngredient("Zanahoria en tiras", "60 g", "VERDURAS"),
                RecipeIngredient("Limón amarillo en rodajas", "3 rodajas", "VERDURAS")
            ),
            steps = listOf(
                "Coloca el pescado sobre papel horno junto al brócoli y la zanahoria.",
                "Añade rodajas de limón, eneldo y cierra el paquete sellando los bordes.",
                "Hornea a 190°C durante 15 minutos y sirve inmediatamente."
            )
        ),
        CuratedRecipe(
            id = "wl_4",
            title = "Bastones de Pepino y Jícama con Hummus",
            subtitle = "Snack crocante anti-ansiedad de 165 kcal",
            goal = NutritionGoal.WEIGHT_LOSS,
            mealSlot = MealSlot.SNACK,
            prepMinutes = 7,
            calories = 165,
            proteinG = 7,
            carbsG = 18,
            fatG = 7,
            fiberG = 6,
            glycemicIndexLabel = "Snack Ligero",
            benefits = "Hidrata y satisface la necesidad de masticar sin exceder el presupuesto calórico.",
            ingredients = listOf(
                RecipeIngredient("Hummus de garbanzo", "60 g", "OTROS"),
                RecipeIngredient("Pepino en bastones", "1 pieza", "VERDURAS"),
                RecipeIngredient("Zanahoria o jícama", "100 g", "VERDURAS")
            ),
            steps = listOf(
                "Lava y corta los vegetales en bastones uniformes.",
                "Sirve el hummus en un recipiente pequeño con pimentón dulce por encima."
            )
        ),

        // FITNESS (Alto Rendimiento & Recuperación Muscular)
        CuratedRecipe(
            id = "ft_1",
            title = "Pollo Teriyaki Fit con Arroz Jazmín y Edamame",
            subtitle = "Recuperación post-entreno con 46g de proteína limpia",
            goal = NutritionGoal.FITNESS,
            mealSlot = MealSlot.ALMUERZO,
            prepMinutes = 22,
            calories = 590,
            proteinG = 46,
            carbsG = 62,
            fatG = 15,
            fiberG = 7,
            glycemicIndexLabel = "Carga Energética",
            benefits = "Combina leucina del pollo con glucógeno de rápida reposición para construir músculo.",
            ingredients = listOf(
                RecipeIngredient("Pechuga de pollo en cubos", "180 g", "PROTEINAS"),
                RecipeIngredient("Arroz jazmín cocido", "150 g", "GRANOS"),
                RecipeIngredient("Edamame pelado", "70 g", "VERDURAS"),
                RecipeIngredient("Salsa de soya baja en sodio", "2 cdas", "OTROS"),
                RecipeIngredient("Jengibre rallado y ajo", "1 cdta", "OTROS")
            ),
            steps = listOf(
                "Dora los cubos de pollo a fuego alto con jengibre y ajo.",
                "Glasea con salsa de soya baja en sodio y un toque de miel o stevia.",
                "Sirve sobre arroz jazmín caliente junto a los edamames cocidos al vapor."
            )
        ),
        CuratedRecipe(
            id = "ft_2",
            title = "Hotcakes de Avena, Plátano y Proteína",
            subtitle = "Pre-entreno energético con 34g de proteína completa",
            goal = NutritionGoal.FITNESS,
            mealSlot = MealSlot.DESAYUNO,
            prepMinutes = 14,
            calories = 450,
            proteinG = 34,
            carbsG = 52,
            fatG = 11,
            fiberG = 8,
            glycemicIndexLabel = "Pre-Entreno Ideal",
            benefits = "Potasio del plátano y carbohidratos lentos de la avena para entrenar sin fatiga.",
            ingredients = listOf(
                RecipeIngredient("Avena en hojuelas", "60 g", "GRANOS"),
                RecipeIngredient("Plátano maduro", "1 pieza", "VERDURAS"),
                RecipeIngredient("Claras de huevo", "4 piezas", "PROTEINAS"),
                RecipeIngredient("Proteína whey o yogur griego", "30 g", "LACTEOS")
            ),
            steps = listOf(
                "Licúa la avena, el plátano, las claras y la proteína hasta obtener masa homogénea.",
                "Cocina porciones en sartén antiadherente a fuego medio-bajo 2 minutos por lado.",
                "Sirve con fresas frescas o mantequilla de maní natural."
            )
        ),
        CuratedRecipe(
            id = "ft_3",
            title = "Bowl de Atún Sellado, Camote y Espárragos",
            subtitle = "Cena anabólica rica en aminoácidos y antioxidantes",
            goal = NutritionGoal.FITNESS,
            mealSlot = MealSlot.CENA,
            prepMinutes = 20,
            calories = 510,
            proteinG = 44,
            carbsG = 45,
            fatG = 15,
            fiberG = 8,
            glycemicIndexLabel = "Recuperación Nocturna",
            benefits = "Camote aporta betacarotenos y energía sostenida sin pesadez digestiva.",
            ingredients = listOf(
                RecipeIngredient("Medallón de atún fresco", "170 g", "PROTEINAS"),
                RecipeIngredient("Camote (batata) horneado", "150 g", "GRANOS"),
                RecipeIngredient("Espárragos verdes", "8 piezas", "VERDURAS"),
                RecipeIngredient("Aceite de ajonjolí", "1 cdta", "OTROS")
            ),
            steps = listOf(
                "Asa el camote en cubos y los espárragos en sartén o airfryer 12 minutos.",
                "Sella el atún 90 segundos por lado dejando el centro jugoso.",
                "Finaliza con gotas de aceite de ajonjolí y semillas de sésamo."
            )
        ),
        CuratedRecipe(
            id = "ft_4",
            title = "Batido Verde Proteico de Espinaca y Mango",
            subtitle = "Snack hidratante con electrolitos y 28g de proteína",
            goal = NutritionGoal.FITNESS,
            mealSlot = MealSlot.SNACK,
            prepMinutes = 5,
            calories = 290,
            proteinG = 28,
            carbsG = 34,
            fatG = 4,
            fiberG = 5,
            glycemicIndexLabel = "Hidratación + Proteína",
            benefits = "Ideal tras sesiones de cardio o fisioterapia activa.",
            ingredients = listOf(
                RecipeIngredient("Yogur griego o proteína", "180 g", "LACTEOS"),
                RecipeIngredient("Mango congelado", "100 g", "VERDURAS"),
                RecipeIngredient("Espinacas frescas", "1 taza", "VERDURAS"),
                RecipeIngredient("Agua fría o de coco", "220 ml", "OTROS")
            ),
            steps = listOf(
                "Coloca todos los ingredientes en la licuadora.",
                "Procesa durante 45 segundos hasta lograr textura cremosa y sirve frío."
            )
        )
    )

    val physioProtocols: List<PhysioProtocol> = listOf(
        PhysioProtocol(
            id = "ankle_sprain",
            title = "Recuperación de Esguince de Tobillo",
            conditionCategory = "Esguinces",
            targetArea = "Tobillo y ligamentos laterales",
            durationMinutes = 12,
            phaseLabel = "Movilidad + Propiocepción",
            safetyNotice = "Detente si el dolor supera 4/10 o aparece inflamación aguda. Ideal tras las primeras 48-72h.",
            exercises = listOf(
                PhysioExercise(
                    name = "Alfabeto con el pie (sin carga)",
                    setsAndReps = "2 series · A a la Z",
                    holdSeconds = 45,
                    instruction = "Sentado con la pierna elevada, dibuja las letras del abecedario moviendo solo el tobillo sin mover la rodilla.",
                    breathingTip = "Respira fluido sin apretar los dedos del pie."
                ),
                PhysioExercise(
                    name = "Dorsiflexión suave con toalla",
                    setsAndReps = "3 series · 10 reps",
                    holdSeconds = 15,
                    instruction = "Sentado con la pierna extendida, pasa una toalla por la planta del pie y tira suavemente hacia ti sin dolor agudo.",
                    breathingTip = "Exhala al acercar la punta del pie hacia tu cuerpo."
                ),
                PhysioExercise(
                    name = "Equilibrio unipodal asistido",
                    setsAndReps = "3 series · 30 seg",
                    holdSeconds = 30,
                    instruction = "Apóyate con los dedos sobre una silla o pared y mantén el equilibrio sobre el tobillo lesionado con rodilla ligeramente flexionada.",
                    breathingTip = "Mantén la mirada fija en un punto frontal."
                )
            )
        ),
        PhysioProtocol(
            id = "sciatica_relief",
            title = "Alivio de Ciática y Zona Lumbar",
            conditionCategory = "Ciática",
            targetArea = "Nervio ciático, piriforme y L4-S1",
            durationMinutes = 14,
            phaseLabel = "Descompresión Neural",
            safetyNotice = "Realiza movimientos lentos y sin rebotes. Si notas hormigueo que baja más por la pierna, reduce el rango.",
            exercises = listOf(
                PhysioExercise(
                    name = "Deslizamiento suave del nervio ciático",
                    setsAndReps = "2 series · 10 reps",
                    holdSeconds = 20,
                    instruction = "Sentado erguido, extiende la rodilla del lado molesto mientras miras al frente; al doblar la rodilla, baja ligeramente la barbilla.",
                    breathingTip = "Movimiento coordinado y fluido, nunca fuerces la tensión."
                ),
                PhysioExercise(
                    name = "Estiramiento del piriforme (Figura 4)",
                    setsAndReps = "3 series · 25 seg c/lado",
                    holdSeconds = 25,
                    instruction = "Boca arriba con rodillas dobladas, cruza el tobillo afectado sobre la rodilla contraria y acerca suavemente el muslo al pecho.",
                    breathingTip = "Inhala profundo y relaja el glúteo al exhalar."
                ),
                PhysioExercise(
                    name = "Gato-Camello lumbar",
                    setsAndReps = "2 series · 10 ciclos",
                    holdSeconds = 25,
                    instruction = "En cuatro apoyos, arquea suavemente la espalda hacia el techo y luego deja caer el abdomen lentamente sin colapsar.",
                    breathingTip = "Inhala al extender, exhala al redondear."
                )
            )
        ),
        PhysioProtocol(
            id = "cervical_pain",
            title = "Descarga Cervical y Trapecio",
            conditionCategory = "Cervical",
            targetArea = "Cuello, trapecio superior y escápulas",
            durationMinutes = 10,
            phaseLabel = "Corrección Postural",
            safetyNotice = "Evita rotaciones bruscas o llevar la cabeza hacia atrás con fuerza si sientes mareo.",
            exercises = listOf(
                PhysioExercise(
                    name = "Chin Tucks (Retracción cervical)",
                    setsAndReps = "3 series · 10 reps",
                    holdSeconds = 15,
                    instruction = "Mirando al frente, desliza la barbilla hacia atrás como formando una doble papada, alargando la nuca hacia arriba.",
                    breathingTip = "Hombros completamente relajados hacia abajo."
                ),
                PhysioExercise(
                    name = "Estiramiento de trapecio superior",
                    setsAndReps = "2 series · 25 seg c/lado",
                    holdSeconds = 25,
                    instruction = "Inclina suavemente la oreja hacia el hombro contrario mientras el brazo opuesto busca el suelo sin encoger el hombro.",
                    breathingTip = "Exhala largo para soltar tensión del cuello."
                ),
                PhysioExercise(
                    name = "Retracción escapular en W",
                    setsAndReps = "3 series · 12 reps",
                    holdSeconds = 20,
                    instruction = "Con codos doblados a los lados, junta los omóplatos atrás suavemente durante 3 segundos y suelta.",
                    breathingTip = "Inhala al abrir el pecho."
                )
            )
        ),
        PhysioProtocol(
            id = "knee_recovery",
            title = "Estabilidad de Rodilla Sin Impacto",
            conditionCategory = "Rodilla",
            targetArea = "Cuádriceps, rótula y glúteo medio",
            durationMinutes = 12,
            phaseLabel = "Fortalecimiento Isométrico",
            safetyNotice = "Sin saltos ni flexiones profundas dolorosas. El trabajo isométrico calma el dolor rotuliano.",
            exercises = listOf(
                PhysioExercise(
                    name = "Isométrico de cuádriceps con toalla",
                    setsAndReps = "3 series · 10 reps",
                    holdSeconds = 20,
                    instruction = "Sentado con pierna estirada y una toalla enrollada bajo la rodilla, presiona la toalla hacia el suelo tensando el muslo 5 segundos.",
                    breathingTip = "No contengas la respiración durante la contracción."
                ),
                PhysioExercise(
                    name = "Elevación de pierna recta",
                    setsAndReps = "3 series · 12 reps",
                    holdSeconds = 20,
                    instruction = "Boca arriba con una rodilla doblada de apoyo, eleva la otra pierna totalmente extendida a la altura de la rodilla contraria.",
                    breathingTip = "Controla la bajada en 3 segundos."
                ),
                PhysioExercise(
                    name = "Almeja lateral (Glúteo medio)",
                    setsAndReps = "3 series · 12 reps c/lado",
                    holdSeconds = 20,
                    instruction = "Recostado de lado con rodillas dobladas y pies juntos, abre la rodilla superior sin rotar la cadera hacia atrás.",
                    breathingTip = "Activa suavemente el abdomen para estabilizar."
                )
            )
        ),
        PhysioProtocol(
            id = "shoulder_tendinitis",
            title = "Movilidad Segura de Hombro",
            conditionCategory = "Hombro",
            targetArea = "Manguito rotador y cápsula glenohumeral",
            durationMinutes = 11,
            phaseLabel = "Descompresión Subacromial",
            safetyNotice = "No eleves el brazo por encima de 90° si aparece pinzamiento agudo.",
            exercises = listOf(
                PhysioExercise(
                    name = "Péndulo de Codman",
                    setsAndReps = "2 series · 40 seg",
                    holdSeconds = 40,
                    instruction = "Inclinado apoyando la mano sana en una mesa, deja colgar el brazo afectado totalmente relajado y dibuja círculos suaves usando el impulso del tronco.",
                    breathingTip = "Deja el hombro suelto por gravedad."
                ),
                PhysioExercise(
                    name = "Deslizamiento por pared",
                    setsAndReps = "3 series · 10 reps",
                    holdSeconds = 20,
                    instruction = "Frente a una pared, desliza los antebrazos hacia arriba suavemente hasta donde el hombro se sienta libre de pinzamiento.",
                    breathingTip = "Mantén las costillas abajo sin arquear la espalda."
                )
            )
        ),
        PhysioProtocol(
            id = "plantar_fasciitis",
            title = "Descarga de Fascitis Plantar y Gemelos",
            conditionCategory = "Pie y Talón",
            targetArea = "Fascia plantar y tendón de Aquiles",
            durationMinutes = 9,
            phaseLabel = "Descarga Tisular",
            safetyNotice = "Evita caminar descalzo en pisos duros después de la sesión; usa calzado con soporte de arco.",
            exercises = listOf(
                PhysioExercise(
                    name = "Rodamiento plantar con botella fría",
                    setsAndReps = "2 series · 60 seg",
                    holdSeconds = 45,
                    instruction = "Sentado, rueda el arco del pie sobre una botella de agua fría aplicando presión moderada y constante.",
                    breathingTip = "Relaja los dedos de los pies al pasar por el centro del arco."
                ),
                PhysioExercise(
                    name = "Estiramiento de gemelo en pared",
                    setsAndReps = "3 series · 25 seg c/lado",
                    holdSeconds = 25,
                    instruction = "Apoya las manos en la pared con una pierna atrás estirada y talón pegado al piso; flexiona suavemente la rodilla delantera.",
                    breathingTip = "Mantén el talón posterior apoyado todo el tiempo."
                )
            )
        )
    )
}
