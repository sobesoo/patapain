package com.example.domain

enum class BreadCategory(val label: String) {
    SIMPLE("Pains simples"),
    COMPOUND("Pains composés")
}

enum class BreadPreset(
    val id: String,
    val label: String,
    val category: BreadCategory,
    val subtitle: String,
    val defaultShape: BreadShape,
    val defaultFlourBlend: List<Pair<String, Int>>,
    val defaultAgent: FermentationAgent,
    val defaultAddIns: List<AddInIngredient> = emptyList(),
    val extraFatPct: Double = 0.0,
    val extraSugarPct: Double = 0.0,
    val saltPct: Double = 2.0,
    val baseTemp: Double = 60.0
) {
    TRADITION(
        id = "tradition",
        label = "Tradition",
        category = BreadCategory.SIMPLE,
        subtitle = "Croûte fine & mie crème alvéolée",
        defaultShape = BreadShape.BAGUETTES,
        defaultFlourBlend = listOf("t65" to 100),
        defaultAgent = FermentationAgent.POOLISH,
        saltPct = 2.0,
        baseTemp = 60.0
    ),
    CAMPAGNE(
        id = "campagne",
        label = "Campagne",
        category = BreadCategory.SIMPLE,
        subtitle = "Rustique au blé bis & seigle",
        defaultShape = BreadShape.BOULE,
        defaultFlourBlend = listOf("t80" to 80, "seigle_t130" to 20),
        defaultAgent = FermentationAgent.LEVAIN_LIQUIDE,
        saltPct = 2.1,
        baseTemp = 62.0
    ),
    PAIN_BLANC(
        id = "pain_blanc",
        label = "Pain blanc",
        category = BreadCategory.SIMPLE,
        subtitle = "Mie souple et régulière du quotidien",
        defaultShape = BreadShape.BATARD,
        defaultFlourBlend = listOf("t55" to 100),
        defaultAgent = FermentationAgent.LEVURE_FRAICHE,
        saltPct = 1.9,
        baseTemp = 58.0
    ),
    PAIN_COMPLET(
        id = "pain_complet",
        label = "Pain complet",
        category = BreadCategory.SIMPLE,
        subtitle = "Riche en fibres, goût de céréales",
        defaultShape = BreadShape.PAVE,
        defaultFlourBlend = listOf("t110" to 60, "t150" to 40),
        defaultAgent = FermentationAgent.LEVURE_INSTANTANEE,
        saltPct = 2.0,
        baseTemp = 64.0
    ),
    PAIN_DE_MIE(
        id = "pain_de_mie",
        label = "Pain de mie",
        category = BreadCategory.SIMPLE,
        subtitle = "Tendre, beurré, idéal pour trancher",
        defaultShape = BreadShape.PAIN_MOULE,
        defaultFlourBlend = listOf("t45" to 70, "t55" to 30),
        defaultAgent = FermentationAgent.LEVURE_FRAICHE,
        extraFatPct = 8.0,
        extraSugarPct = 4.0,
        saltPct = 1.8,
        baseTemp = 56.0
    ),
    PAIN_GRAINES(
        id = "pain_graines",
        label = "Multi-graines",
        category = BreadCategory.COMPOUND,
        subtitle = "Lin brun, tournesol & sésame hydratés",
        defaultShape = BreadShape.PAVE,
        defaultFlourBlend = listOf("t65" to 70, "t110" to 20, "seigle_t130" to 10),
        defaultAgent = FermentationAgent.LEVAIN_LIQUIDE,
        defaultAddIns = listOf(AddInIngredient.GRAINES),
        saltPct = 2.0,
        baseTemp = 62.0
    ),
    PAIN_NOIX_FRUITS(
        id = "pain_noix_fruits",
        label = "Noix & Fruits secs",
        category = BreadCategory.COMPOUND,
        subtitle = "Gourmand, idéal avec fromages",
        defaultShape = BreadShape.BATARD,
        defaultFlourBlend = listOf("t80" to 75, "epeautre" to 25),
        defaultAgent = FermentationAgent.LEVAIN_DUR,
        defaultAddIns = listOf(AddInIngredient.NOIX, AddInIngredient.FRUITS_SECS),
        saltPct = 2.0,
        baseTemp = 61.0
    ),
    PAIN_OLIVES_FROMAGE(
        id = "pain_olives_fromage",
        label = "Olives & Fromage",
        category = BreadCategory.COMPOUND,
        subtitle = "Méditerranéen, parfumé aux herbes",
        defaultShape = BreadShape.PETITS_PAINS,
        defaultFlourBlend = listOf("t65" to 85, "mais" to 15),
        defaultAgent = FermentationAgent.LEVURE_INSTANTANEE,
        defaultAddIns = listOf(AddInIngredient.OLIVES, AddInIngredient.FROMAGE, AddInIngredient.EPICES),
        saltPct = 1.6,
        baseTemp = 59.0
    )
}

enum class AddInIngredient(
    val label: String,
    val pctOfFlour: Double,
    val waterDeltaPct: Double,
    val note: String
) {
    GRAINES("Graines (lin, tournesol)", 15.0, 6.0, "+6% eau (graines très absorbantes)"),
    NOIX("Noix & noisettes", 18.0, 1.0, "+1% eau pour compenser la mâche"),
    OLIVES("Olives dénoyautées", 20.0, -2.0, "-2% eau (apport d'humidité)"),
    LARDONS("Lardons fumés", 18.0, -1.5, "-1,5% eau (gras & humidité)"),
    FRUITS_SECS("Fruits secs (figues, raisins)", 20.0, 2.5, "+2,5% eau (réhydratation)"),
    FROMAGE("Fromage en dés", 20.0, -1.5, "-1,5% eau (fonte à la cuisson)"),
    EPICES("Épices & herbes", 2.0, 0.5, "+0,5% eau (épices sèches)")
}

enum class BreadShape(
    val label: String,
    val defaultCount: Int,
    val defaultUnitWeightG: Int,
    val minWeightG: Int,
    val maxWeightG: Int,
    val surfaceToVolumeFactor: Double, // >1 = thin/small (shorter bake, hotter), <1 = large loaf (longer bake)
    val baseBakeTempC: Int,
    val baseBakeMinutes: Int,
    val suitableForAirFryer: Boolean
) {
    BAGUETTES("Baguettes", 3, 250, 200, 350, 1.35, 245, 22, false),
    BOULE("Boule", 1, 850, 450, 1400, 0.85, 235, 42, false),
    BATARD("Bâtard", 2, 500, 350, 900, 1.0, 240, 32, false),
    PAVE("Pavé", 1, 750, 400, 1200, 0.92, 235, 38, false),
    FICELLES("Ficelles", 4, 150, 100, 220, 1.55, 250, 16, false),
    PETITS_PAINS("Petits pains individuels", 6, 110, 70, 180, 1.45, 230, 18, true),
    PAIN_MOULE("Pain moulé", 1, 700, 400, 1100, 0.82, 210, 40, true)
}

enum class FermentationCategory(val label: String) {
    YEAST("Levure boulangère"),
    SOURDOUGH("Levain naturel"),
    PREFERMENT("Pré-fermentation")
}

enum class FermentationAgent(
    val label: String,
    val category: FermentationCategory,
    val defaultPctOfFlour: Double,
    val hydrationPct: Double, // for sourdough/preferments
    val hasPrerequisiteStep: Boolean,
    val prerequisiteTitle: String = "",
    val prerequisiteLeadHours: Int = 0
) {
    LEVURE_FRAICHE("Levure fraîche (cube)", FermentationCategory.YEAST, 1.4, 0.0, false),
    LEVURE_SECHE_ACTIVE("Levure sèche active (à réhydrater)", FermentationCategory.YEAST, 0.65, 0.0, false),
    LEVURE_INSTANTANEE("Levure sèche instantanée", FermentationCategory.YEAST, 0.48, 0.0, false),
    LEVAIN_LIQUIDE("Levain liquide (100% hydr.)", FermentationCategory.SOURDOUGH, 20.0, 100.0, false),
    LEVAIN_DUR("Levain dur (50% hydr.)", FermentationCategory.SOURDOUGH, 16.0, 50.0, false),
    LEVAIN_DESHYDRATE("Levain déshydraté", FermentationCategory.SOURDOUGH, 4.5, 0.0, false),
    POOLISH("Poolish (100% hydr.)", FermentationCategory.PREFERMENT, 30.0, 100.0, true, "Préparer la poolish (12h avant)", 12),
    BIGA("Biga italienne (50% hydr.)", FermentationCategory.PREFERMENT, 30.0, 50.0, true, "Préparer la biga (14h avant)", 14),
    PATE_FERMENTEE("Pâte fermentée (65% hydr.)", FermentationCategory.PREFERMENT, 25.0, 65.0, true, "Préparer la pâte fermentée (10h avant)", 10)
}

enum class WaterTempPreference(val label: String, val deltaC: Double, val hint: String) {
    AUTO("Calcul exact (TB)", 0.0, "Suit strictement la Température de Base"),
    FROIDE("Eau froide", -4.0, "Ralentit le démarrage / pétrissage mécanique long"),
    TIEDE("Eau tiède", 0.0, "Équilibre standard pour pétrissage manuel"),
    CHAUDE("Eau chaude", 4.0, "Relance une pousse en cuisine fraîche")
}

enum class LeaveningCount(val label: String, val subtitle: String) {
    SINGLE_RISE("1 seule levée", "Pousse directe après façonnage (rapide)"),
    DOUBLE_RISE("2 levées classiques", "Pointage en masse + apprêt après façonnage")
}

enum class FermentationEnvironment(val label: String, val effectiveTempC: Double, val subtitle: String) {
    AMBIENT("Température ambiante", 22.0, "Ajustée à la température de votre cuisine"),
    PROOFER("Étuve / Four lumière", 27.0, "Chaleur douce constante (26-28°C)"),
    COLD_RETARD("Pousse lente au frigo (4°C)", 4.0, "Blocage au froid 12h–18h pour cuisson le lendemain")
}

enum class BakingEquipment(val label: String, val subtitle: String) {
    TRADITIONAL_OVEN("Four traditionnel", "Chaleur statique/tournante avec buée"),
    DUTCH_OVEN("Cocotte fonte / Pyrex", "Vapeur naturelle emprisonnée sous couvercle"),
    AIR_FRYER("Air Fryer", "Panier ventilé compact (-15 à -20°C)")
}

enum class OvenHeatMode(val label: String, val tempAdjustC: Int) {
    STATIC("Chaleur statique", 0),
    FAN_FORCED("Chaleur tournante", -15)
}

enum class BakingSurface(val label: String, val bakeMinutesDelta: Int, val note: String) {
    BAKING_SHEET("Plaque perforée / tôle", 0, "Préchauffage standard 25 min"),
    PIZZA_STONE("Pierre à pizza", -2, "Préchauffage 40 min pour belle grigne"),
    BAKING_STEEL("Acier de cuisson", -4, "Préchauffage 35 min, transfert thermique maximal")
}

enum class DutchOvenStart(val label: String, val bakeMinutesDelta: Int, val preheatDelta: Int) {
    PREHEATED("Cocotte préchauffée (250°C)", 0, 35),
    COLD_START("Démarrage à froid (sans préchauffage)", 12, 0)
}

enum class GestureType(val label: String, val shortTip: String) {
    PREFERMENT("Pré-fermentation", "Mélangez farine, eau et pointe de levure sans sel."),
    AUTOLYSE("Autolyse", "Mélangez uniquement farine et eau pour hydrater le gluten."),
    FRASAGE("Frasage & Pétrissage", "Amalgamez sel et ferment, puis étirez et rabattez sur le plan."),
    STRETCH_AND_FOLD("Rabats (Stretch & Fold)", "Soulevez un bord de pâte et repliez-le au centre sur 4 quarts."),
    BOULAGE("Boulage & Détente", "Ramenez la pâte sous elle-même pour créer une tension de surface."),
    FACONNAGE("Façonnage", "Dégazez légèrement, pliez en portefeuille et soudez la clé."),
    SCARIFICATION("Scarification (Grignage)", "Incisez à 45° d'un geste vif avec une lame fine."),
    BAKING("Cuisson & Buée", "Enfournez avec vapeur puis ouvrez ou retirez le couvercle à mi-cuisson."),
    COOLING("Ressuyage sur grille", "Laissez refroidir sur grille : la mie termine sa prise.")
}

data class FlourSpec(
    val id: String,
    val name: String,
    val code: String,
    val recommendedHydrationPct: Int,
    val proteinPct: Double,
    val ashPct: Double,
    val wIndex: String,
    val baseTempOffset: Double,
    val flavorProfile: String,
    val usageTips: String,
    val isGlutenFree: Boolean = false
)

data class FlourBlendItem(
    val flourId: String,
    val percentage: Int
)

data class BreadConfig(
    val preset: BreadPreset = BreadPreset.TRADITION,
    val selectedAddIns: Set<AddInIngredient> = emptySet(),
    val shape: BreadShape = BreadShape.BAGUETTES,
    val count: Int = 3,
    val unitWeightG: Int = 250,
    val flourBlend: List<FlourBlendItem> = listOf(FlourBlendItem("t65", 100)),
    val customHydrationOverride: Boolean = false,
    val manualHydrationPct: Int = 70,
    val agent: FermentationAgent = FermentationAgent.POOLISH,
    val ambientTempC: Double = 21.0,
    val flourTempC: Double = 20.0,
    val waterPreference: WaterTempPreference = WaterTempPreference.AUTO,
    val leaveningCount: LeaveningCount = LeaveningCount.DOUBLE_RISE,
    val environment: FermentationEnvironment = FermentationEnvironment.AMBIENT,
    val fridgeHours: Int = 14,
    val nextDayBakeHour: Int = 8,
    val nextDayBakeMinute: Int = 0,
    val equipment: BakingEquipment = BakingEquipment.TRADITIONAL_OVEN,
    val ovenHeatMode: OvenHeatMode = OvenHeatMode.STATIC,
    val bakingSurface: BakingSurface = BakingSurface.PIZZA_STONE,
    val useSteamTray: Boolean = true,
    val dutchOvenStart: DutchOvenStart = DutchOvenStart.PREHEATED,
    val useReverseTimeline: Boolean = false,
    val targetTastingMillis: Long = System.currentTimeMillis() + 18 * 3600_000L
)

data class IngredientLine(
    val name: String,
    val grams: Double,
    val bakerPct: Double,
    val note: String = ""
)

data class BakingStep(
    val id: Int,
    val title: String,
    val description: String,
    val durationMinutes: Int,
    val targetTempC: Int? = null,
    val gestureType: GestureType,
    val isAlertCritical: Boolean = false,
    val scheduledStartMillis: Long,
    val scheduledEndMillis: Long,
    val tip: String
)

data class CalculatedRecipe(
    val recipeName: String,
    val totalDoughWeightG: Int,
    val totalFlourG: Int,
    val waterG: Int,
    val saltG: Double,
    val fermentG: Double,
    val prefermentFlourG: Int,
    val prefermentWaterG: Int,
    val finalMixFlourG: Int,
    val finalMixWaterG: Int,
    val recommendedHydrationPct: Int,
    val appliedHydrationPct: Int,
    val idealWaterTempC: Int,
    val waterTempAdvice: String,
    val bakeTempC: Int,
    val bakeDurationMinutes: Int,
    val totalDurationMinutes: Int,
    val ingredients: List<IngredientLine>,
    val steps: List<BakingStep>,
    val startTimeBanner: String,
    val tastingTimeBanner: String,
    val equipmentNotes: String
)

object FlourCatalogDefaults {
    val allFlours: List<FlourSpec> = listOf(
        FlourSpec(
            id = "t45",
            name = "Blé T45 (Gruau)",
            code = "T45",
            recommendedHydrationPct = 62,
            proteinPct = 12.0,
            ashPct = 0.45,
            wIndex = "260-320",
            baseTempOffset = -2.0,
            flavorProfile = "Douce, très blanche et extensible",
            usageTips = "Idéale pour pain de mie, brioches et pâtes enrichies."
        ),
        FlourSpec(
            id = "t55",
            name = "Blé T55 (Courante)",
            code = "T55",
            recommendedHydrationPct = 65,
            proteinPct = 11.0,
            ashPct = 0.55,
            wIndex = "200-240",
            baseTempOffset = -1.0,
            flavorProfile = "Neutre, mie légère et régulière",
            usageTips = "Classique pour pain blanc courant et baguettes rapides."
        ),
        FlourSpec(
            id = "t65",
            name = "Blé T65 (Tradition)",
            code = "T65",
            recommendedHydrationPct = 70,
            proteinPct = 11.8,
            ashPct = 0.65,
            wIndex = "220-260",
            baseTempOffset = 0.0,
            flavorProfile = "Crème, arômes de froment prononcés",
            usageTips = "Référence pour baguette de Tradition et pointage long."
        ),
        FlourSpec(
            id = "t80",
            name = "Blé T80 (Bise / Meule)",
            code = "T80",
            recommendedHydrationPct = 75,
            proteinPct = 12.2,
            ashPct = 0.80,
            wIndex = "210-250",
            baseTempOffset = 1.5,
            flavorProfile = "Noisette, mie dorée et généreuse",
            usageTips = "Tolère 75–78% d'hydratation, parfaite au levain."
        ),
        FlourSpec(
            id = "t110",
            name = "Blé T110 (Semi-complète)",
            code = "T110",
            recommendedHydrationPct = 78,
            proteinPct = 12.5,
            ashPct = 1.10,
            wIndex = "190-230",
            baseTempOffset = 2.5,
            flavorProfile = "Rustique, notes céréalières marquées",
            usageTips = "Privilégiez l'autolyse 45 min pour assouplir le son."
        ),
        FlourSpec(
            id = "t150",
            name = "Blé T150 (Intégrale)",
            code = "T150",
            recommendedHydrationPct = 82,
            proteinPct = 13.0,
            ashPct = 1.50,
            wIndex = "170-210",
            baseTempOffset = 3.5,
            flavorProfile = "Intense, complexe, très nutritive",
            usageTips = "Reste humide longtemps; pétrissage doux recommandé."
        ),
        FlourSpec(
            id = "epeautre",
            name = "Grand Épeautre",
            code = "Épeautre",
            recommendedHydrationPct = 67,
            proteinPct = 13.5,
            ashPct = 0.75,
            wIndex = "150-190",
            baseTempOffset = 0.5,
            flavorProfile = "Beurre frais et noisette",
            usageTips = "Gluten fragile : pétrissez peu, préférez les rabats."
        ),
        FlourSpec(
            id = "petit_epeautre",
            name = "Petit Épeautre (Engrain)",
            code = "Engrain",
            recommendedHydrationPct = 64,
            proteinPct = 12.8,
            ashPct = 0.90,
            wIndex = "90-130",
            baseTempOffset = 0.0,
            flavorProfile = "Miel, blé ancien doré",
            usageTips = "Très faible élasticité : associez à 60%+ de blé ou moule."
        ),
        FlourSpec(
            id = "seigle_t130",
            name = "Seigle T130",
            code = "Seigle",
            recommendedHydrationPct = 80,
            proteinPct = 8.5,
            ashPct = 1.30,
            wIndex = "N/A (pentosanes)",
            baseTempOffset = 2.0,
            flavorProfile = "Épicée, acidulée, terreuse",
            usageTips = "Absorbe beaucoup d'eau via les pentosanes; colle au pétrissage."
        ),
        FlourSpec(
            id = "mais",
            name = "Farine de Maïs",
            code = "Maïs",
            recommendedHydrationPct = 70,
            proteinPct = 7.5,
            ashPct = 0.70,
            wIndex = "0 (sans gluten)",
            baseTempOffset = 0.0,
            flavorProfile = "Douce, dorée, légèrement sucrée",
            usageTips = "À utiliser à 10–25% en blend pour couleur et croustillant."
        ),
        FlourSpec(
            id = "chataigne",
            name = "Farine de Châtaigne",
            code = "Châtaigne",
            recommendedHydrationPct = 72,
            proteinPct = 6.0,
            ashPct = 1.80,
            wIndex = "0 (sans gluten)",
            baseTempOffset = 1.0,
            flavorProfile = "Boisée, sucrée, parfaite avec noix",
            usageTips = "Limitez à 15–20% du blend; colore très vite au four."
        ),
        FlourSpec(
            id = "sans_gluten",
            name = "Mix Sans Gluten (Riz/Sarrasin)",
            code = "Sans Gluten",
            recommendedHydrationPct = 86,
            proteinPct = 7.0,
            ashPct = 1.10,
            wIndex = "0 (psyllium)",
            baseTempOffset = 1.0,
            flavorProfile = "Sarrasin subtil, mie moelleuse",
            usageTips = "Hydratation élevée (85%+) et cuisson en moule recommandée.",
            isGlutenFree = true
        )
    )

    fun byId(id: String): FlourSpec = allFlours.firstOrNull { it.id == id } ?: allFlours[2]
}
