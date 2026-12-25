package com.mtgmanager.core.model

import kotlin.math.roundToInt

/**
 * Distinct categories of Commander table frustration ("Salt Families"), inspired by Commander Salt.
 */
enum class SaltFamily(
    val labelIt: String,
    val shortLabelIt: String,
    val descriptionIt: String,
    val labelEn: String,
    val shortLabelEn: String,
    val descriptionEn: String,
) {
    LAND_DENIAL(
        labelIt = "Distruzione / Blocco Terre",
        shortLabelIt = "Land Denial",
        descriptionIt = "Distruzione di massa delle terre, blocco dello stap o limitazione del mana altrui.",
        labelEn = "Mass Land Denial",
        shortLabelEn = "Land Denial",
        descriptionEn = "Mass land destruction, untap locks, or severe opponent mana denial.",
    ),
    STAX_TAX(
        labelIt = "Stax & Tasse",
        shortLabelIt = "Stax / Tasse",
        descriptionIt = "Tasse continue sulle azioni, restrizioni al lancio e rallentamento forzato del tavolo.",
        labelEn = "Stax & Taxes",
        shortLabelEn = "Stax / Tax",
        descriptionEn = "Recurring taxes on actions, casting restrictions, and forced table slowdown.",
    ),
    EXTRA_TURNS(
        labelIt = "Turni Extra",
        shortLabelIt = "Turni Extra",
        descriptionIt = "Turni aggiuntivi che allungano i tempi di attesa degli altri giocatori.",
        labelEn = "Extra Turns",
        shortLabelEn = "Extra Turns",
        descriptionEn = "Additional turns that extend wait times for the rest of the table.",
    ),
    THEFT_CONTROL(
        labelIt = "Furto & Controllo",
        shortLabelIt = "Furto",
        descriptionIt = "Prendere il controllo di permanenti, magie o turni degli avversari.",
        labelEn = "Theft & Control",
        shortLabelEn = "Theft",
        descriptionEn = "Stealing opponents' permanents, spells, or entire turns.",
    ),
    HAND_HATE(
        labelIt = "Scarto & Hand Hate",
        shortLabelIt = "Hand Hate",
        descriptionIt = "Svuotamento delle mani avversarie o blocco della pescata (wheel + lock).",
        labelEn = "Discard & Hand Hate",
        shortLabelEn = "Hand Hate",
        descriptionEn = "Shredding opponents' hands or locking down card draw (wheel + lock).",
    ),
    COUNTER_PERMISSION(
        labelIt = "Counter & Permessi",
        shortLabelIt = "Counter",
        descriptionIt = "Alta densità di contromagie, specialmente gratuite o con effetto ruba-mana.",
        labelEn = "Counters & Permission",
        shortLabelEn = "Counters",
        descriptionEn = "High density of counterspells, especially free interaction or mana-stealing counters.",
    ),
    FAST_COMBO_LOCK(
        labelIt = "Combo Veloci & Lock",
        shortLabelIt = "Combo / Lock",
        descriptionIt = "Chiusure istantanee da 2 carte, combo infinite o hard-lock del tavolo.",
        labelEn = "Fast Combos & Locks",
        shortLabelEn = "Combo / Lock",
        descriptionEn = "Instant 2-card finishes, infinite loops, or hard table locks.",
    ),
    BOARD_WIPE_SPAM(
        labelIt = "Board Wipe & Reset",
        shortLabelIt = "Board Wipe",
        descriptionIt = "Reset frequenti o asimmetrici del campo di battaglia (esilio globale, rimbalzo unilaterale).",
        labelEn = "Board Wipes & Resets",
        shortLabelEn = "Board Wipes",
        descriptionEn = "Frequent or one-sided battlefield resets (mass exile, asymmetric bounce).",
    ),
    INFECT_POISON(
        labelIt = "Infettare & Veleno",
        shortLabelIt = "Veleno",
        descriptionIt = "Eliminazioni improvvise tramite segnalini veleno / Infect / Toxic.",
        labelEn = "Infect & Poison",
        shortLabelEn = "Poison",
        descriptionEn = "Sudden eliminations via poison counters / Infect / Toxic.",
    ),
    CHAOS_GROUP_SLUG(
        labelIt = "Caos & Pressione Tavolo",
        shortLabelIt = "Caos / Slug",
        descriptionIt = "Effetti caotici che stravolgono lo stato di gioco o puniscono ogni azione base.",
        labelEn = "Chaos & Group Slug",
        shortLabelEn = "Chaos / Slug",
        descriptionEn = "Chaotic board-scrambling effects or triggers punishing basic game actions.",
    ),
    WALLET_PRESSURE(
        labelIt = "Fast Mana & Pressione Budget",
        shortLabelIt = "Fast Mana",
        descriptionIt = "Accelerazione esplosiva nei primi turni e staple di fascia altissima.",
        labelEn = "Fast Mana & Budget Pressure",
        shortLabelEn = "Fast Mana",
        descriptionEn = "Explosive early-turn acceleration and high-end format staples.",
    );

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    fun localizedShortLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) shortLabelEn else shortLabelIt

    fun localizedDescription(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) descriptionEn else descriptionIt
}

enum class SaltTier(
    val labelIt: String,
    val summaryIt: String,
    val labelEn: String,
    val summaryEn: String,
) {
    LOW(
        labelIt = "Basso",
        summaryIt = "Tavolo rilassato: poche o nessuna meccanica frustrante.",
        labelEn = "Low",
        summaryEn = "Chill table: few or no salt-inducing mechanics.",
    ),
    MODERATE(
        labelIt = "Moderato",
        summaryIt = "Qualche carta incisiva, ben gestibile in una partita standard.",
        labelEn = "Moderate",
        summaryEn = "A few spicy cards, well within a typical Commander pod.",
    ),
    HIGH(
        labelIt = "Alto",
        summaryIt = "Contiene diversi motori fastidiosi o oppressivi: parlatene in Rule 0.",
        labelEn = "High",
        summaryEn = "Contains several oppressive or frustrating engines: mention in Rule 0.",
    ),
    EXTREME(
        labelIt = "Estremo",
        summaryIt = "Alta concentrazione di stax, lock, MLD o combo letali: ideale per tavoli preparati.",
        labelEn = "Extreme",
        summaryEn = "Heavy concentration of stax, locks, MLD, or lethal combos: suited for prepared pods.",
    );

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    fun localizedSummary(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) summaryEn else summaryIt
}

data class SaltPersonality(
    val id: String,
    val titleIt: String,
    val subtitleIt: String,
    val titleEn: String = titleIt,
    val subtitleEn: String = subtitleIt,
) {
    fun localizedTitle(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) titleEn else titleIt

    fun localizedSubtitle(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) subtitleEn else subtitleIt
}

data class SaltyCardContribution(
    val deckCardId: String,
    val scryfallId: String,
    val cardName: String,
    val saltScore: Double,
    val families: List<SaltFamily>,
    val reasonIt: String,
    val imageUriSmall: String?,
    val reasonEn: String = reasonIt,
) {
    fun localizedReason(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) reasonEn else reasonIt
}

data class SaltFamilyBreakdown(
    val family: SaltFamily,
    val totalScore: Double,
    val cardCount: Int,
    val cards: List<SaltyCardContribution>,
)

data class SaltSwapImpact(
    val topCards: List<SaltyCardContribution> = emptyList(),
    val totalSaltReduction: Double = 0.0,
    val percentReduction: Int = 0,
    val resultingSaltScore: Double = 0.0,
    val resultingTier: SaltTier = SaltTier.LOW,
)

data class DeckSaltReport(
    val totalSaltScore: Double = 0.0,
    val averageSaltScore: Double = 0.0,
    val tier: SaltTier = SaltTier.LOW,
    val personality: SaltPersonality = CommanderSaltAnalyzer.DEFAULT_PERSONALITY,
    val loudestCard: SaltyCardContribution? = null,
    val topSaltyCards: List<SaltyCardContribution> = emptyList(),
    val familyBreakdowns: List<SaltFamilyBreakdown> = emptyList(),
    val saltyCardCount: Int = 0,
    val rageMeterPercent: Int = 0,
    val rageVerdictIt: String = "Tavolo tranquillo",
    val rageVerdictEn: String = "Chill pod",
    val secondaryBadges: List<Pair<String, String>> = emptyList(),
    val compoundingFamilyCount: Int = 0,
    val compoundingWarningIt: String? = null,
    val compoundingWarningEn: String? = null,
    val swapImpactDropTop3: SaltSwapImpact = SaltSwapImpact(),
    val mellowOutSuggestions: List<Pair<String, String>> = emptyList(),
    val ruleZeroDisclosures: List<Pair<String, String>> = emptyList(),
) {
    fun localizedRageVerdict(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) rageVerdictEn else rageVerdictIt

    fun localizedCompoundingWarning(lang: ResolvedAppLanguage = AppLocalization.current): String? =
        if (lang == ResolvedAppLanguage.EN) compoundingWarningEn else compoundingWarningIt
}

/**
 * Pure Kotlin Commander Salt engine (100% offline-capable, zero UI dependencies).
 *
 * Combines a curated offline salt table (calibrated to EDHREC 0.0–4.0 community salt scores)
 * with deterministic Oracle-text heuristics and Spellbook combo metadata to produce:
 * - Total & average deck salt score
 * - Breakdown across 11 Salt Families
 * - Loudest salt card & Top 5 drivers
 * - Deterministic Salt Personality (22 distinct Italian archetypes)
 */
object CommanderSaltAnalyzer {
    val DEFAULT_PERSONALITY = SaltPersonality(
        id = "soft_and_cuddly",
        titleIt = "Morbido & Coccoloso",
        subtitleIt = "Zero drammi al tavolo: il tuo mazzo è qui per far divertire tutti.",
        titleEn = "Soft & Cuddly",
        subtitleEn = "Zero table drama: your deck is here to let everyone have fun.",
    )

    private data class CuratedSaltEntry(
        val score: Double,
        val families: List<SaltFamily>,
        val reasonIt: String,
        val reasonEn: String,
    )

    /**
     * Curated high-signal EDHREC-inspired salt dictionary (0.0 – 4.0 scale).
     * Covers iconic Commander salt drivers so scoring is immediately accurate offline.
     */
    private val CURATED_SALT_CARDS: Map<String, CuratedSaltEntry> = mapOf(
        // Land Denial / MLD
        "armageddon" to CuratedSaltEntry(3.15, listOf(SaltFamily.LAND_DENIAL), "Distruzione di massa di tutte le terre", "Mass destruction of all lands"),
        "ravages of war" to CuratedSaltEntry(3.05, listOf(SaltFamily.LAND_DENIAL, SaltFamily.WALLET_PRESSURE), "Distruzione di massa di tutte le terre", "Mass destruction of all lands"),
        "jokulhaups" to CuratedSaltEntry(3.10, listOf(SaltFamily.LAND_DENIAL, SaltFamily.BOARD_WIPE_SPAM), "Reset totale di terre, creature e artefatti", "Total reset of lands, creatures, and artifacts"),
        "obliterate" to CuratedSaltEntry(3.05, listOf(SaltFamily.LAND_DENIAL, SaltFamily.BOARD_WIPE_SPAM), "Reset incontrerabile di terre e campo", "Uncounterable reset of lands and board"),
        "winter orb" to CuratedSaltEntry(3.18, listOf(SaltFamily.LAND_DENIAL, SaltFamily.STAX_TAX), "Blocca lo stap delle terre a tutto il tavolo", "Locks land untapping for the whole table"),
        "static orb" to CuratedSaltEntry(3.05, listOf(SaltFamily.STAX_TAX, SaltFamily.LAND_DENIAL), "Congela quasi tutti i permanenti del tavolo", "Freezes nearly every permanent on the board"),
        "stasis" to CuratedSaltEntry(3.35, listOf(SaltFamily.STAX_TAX, SaltFamily.LAND_DENIAL), "Salta la sottofase di stap di tutti i giocatori", "Skips every player's untap step"),
        "winter moon" to CuratedSaltEntry(2.55, listOf(SaltFamily.LAND_DENIAL, SaltFamily.STAX_TAX), "Blocca lo stap delle terre non-base", "Restricts nonbasic land untapping"),
        "blood moon" to CuratedSaltEntry(2.60, listOf(SaltFamily.LAND_DENIAL, SaltFamily.STAX_TAX), "Trasforma tutte le terre non-base in Montagne", "Turns all nonbasic lands into Mountains"),
        "back to basics" to CuratedSaltEntry(2.65, listOf(SaltFamily.LAND_DENIAL, SaltFamily.STAX_TAX), "Le terre non-base non stappano", "Nonbasic lands don't untap"),
        "vorinclex, voice of hunger" to CuratedSaltEntry(2.90, listOf(SaltFamily.LAND_DENIAL, SaltFamily.STAX_TAX), "Raddoppia il tuo mana e blocca le terre altrui", "Doubles your mana while freezing opponents' lands"),
        "ruination" to CuratedSaltEntry(2.65, listOf(SaltFamily.LAND_DENIAL), "Distrugge tutte le terre non-base", "Destroys all nonbasic lands"),
        "strip mine" to CuratedSaltEntry(1.75, listOf(SaltFamily.LAND_DENIAL), "Distruzione terra ripetibile con ricorsione", "Repeatable land destruction with recursion"),
        "cataclysm" to CuratedSaltEntry(2.70, listOf(SaltFamily.LAND_DENIAL, SaltFamily.BOARD_WIPE_SPAM), "Sacrificio globale di terre e permanenti", "Table-wide sacrifice of lands and permanents"),
        "sunder" to CuratedSaltEntry(2.85, listOf(SaltFamily.LAND_DENIAL), "Rimbalza tutte le terre in mano", "Bounces all lands back to hands"),
        "fall of the thran" to CuratedSaltEntry(2.40, listOf(SaltFamily.LAND_DENIAL), "Distrugge tutte le terre in campo", "Destroys all lands on the battlefield"),
        "harbinger of the seas" to CuratedSaltEntry(2.30, listOf(SaltFamily.LAND_DENIAL, SaltFamily.STAX_TAX), "Trasforma le terre non-base in Isole", "Turns nonbasic lands into Islands"),
        "contamination" to CuratedSaltEntry(2.75, listOf(SaltFamily.LAND_DENIAL, SaltFamily.STAX_TAX), "Lock del mana nero sul tavolo", "Locks all lands to produce black mana"),
        "hokori, dust drinker" to CuratedSaltEntry(2.80, listOf(SaltFamily.LAND_DENIAL, SaltFamily.STAX_TAX), "Winter Orb su creatura", "Winter Orb on a creature"),

        // Stax & Taxes
        "rhystic study" to CuratedSaltEntry(2.75, listOf(SaltFamily.STAX_TAX), "\"Paghi 1?\" — tassa costante e pesca enorme", "\"Do you pay the 1?\" — constant tax and huge card draw"),
        "smothering tithe" to CuratedSaltEntry(2.40, listOf(SaltFamily.STAX_TAX), "\"Paghi 2?\" — genera valanghe di Tesori", "\"Do you pay the 2?\" — generates floods of Treasures"),
        "drannith magistrate" to CuratedSaltEntry(2.90, listOf(SaltFamily.STAX_TAX), "Impedisce agli avversari di lanciare il Comandante", "Stops opponents from casting their Commander"),
        "grand arbiter augustin iv" to CuratedSaltEntry(2.75, listOf(SaltFamily.STAX_TAX), "Tassa +1 su tutte le magie avversarie", "Taxes all opponent spells by {1}"),
        "mystic remora" to CuratedSaltEntry(1.65, listOf(SaltFamily.STAX_TAX), "Tassa pesante nei primi turni", "Steep early-game noncreature tax"),
        "esper sentinel" to CuratedSaltEntry(1.55, listOf(SaltFamily.STAX_TAX), "Tassa precoce sulle magie non-creatura", "Early tax on noncreature spells"),
        "orcish bowmasters" to CuratedSaltEntry(2.15, listOf(SaltFamily.STAX_TAX, SaltFamily.CHAOS_GROUP_SLUG), "Punisce ogni pescata extra a velocità istantanea", "Punishes every extra draw at instant speed"),
        "trinisphere" to CuratedSaltEntry(2.50, listOf(SaltFamily.STAX_TAX), "Alza il costo minimo di ogni magia a 3", "Sets minimum spell cost to 3 mana"),
        "aura shards" to CuratedSaltEntry(2.35, listOf(SaltFamily.STAX_TAX), "Distruzione ripetibile di artefatti e incantesimi", "Repeatable artifact and enchantment destruction"),
        "grave pact" to CuratedSaltEntry(2.45, listOf(SaltFamily.STAX_TAX, SaltFamily.BOARD_WIPE_SPAM), "Sacrificio forzato continuo delle creature altrui", "Continuous forced creature sacrifice"),
        "dictate of erebos" to CuratedSaltEntry(2.35, listOf(SaltFamily.STAX_TAX, SaltFamily.BOARD_WIPE_SPAM), "Grave Pact con Lampo", "Grave Pact with Flash"),
        "humility" to CuratedSaltEntry(2.95, listOf(SaltFamily.STAX_TAX), "Spegne tutte le abilità di tutte le creature", "Strips all abilities from all creatures"),
        "smokestack" to CuratedSaltEntry(2.70, listOf(SaltFamily.STAX_TAX), "Stax puro a sacrificio cumulativo", "Pure cumulative sacrifice stax"),
        "tangle wire" to CuratedSaltEntry(2.15, listOf(SaltFamily.STAX_TAX), "Tappa permanenti a inizio turno", "Taps down permanents on upkeep"),
        "nether void" to CuratedSaltEntry(2.95, listOf(SaltFamily.STAX_TAX, SaltFamily.WALLET_PRESSURE), "Tassa +3 su ogni magia lanciata", "Taxes every cast spell by {3}"),
        "the tabernacle at pendrell vale" to CuratedSaltEntry(3.05, listOf(SaltFamily.STAX_TAX, SaltFamily.WALLET_PRESSURE), "Tassa di mantenimento su ogni creatura", "Upkeep tax on every creature"),
        "elesh norn, grand cenobite" to CuratedSaltEntry(2.10, listOf(SaltFamily.STAX_TAX, SaltFamily.BOARD_WIPE_SPAM), "Blocca e spazza via le creature piccole avversarie", "Shuts down and wipes small opposing creatures"),
        "elesh norn, mother of machines" to CuratedSaltEntry(2.05, listOf(SaltFamily.STAX_TAX), "Spegne tutti gli ETB avversari", "Turns off all opposing ETB triggers"),
        "grand abolisher" to CuratedSaltEntry(1.75, listOf(SaltFamily.STAX_TAX, SaltFamily.FAST_COMBO_LOCK), "Impedisce interazione durante il tuo turno", "Prevents all interaction on your turn"),
        "collector ouphe" to CuratedSaltEntry(1.90, listOf(SaltFamily.STAX_TAX), "Spegne tutti gli artefatti al tavolo", "Shuts off all artifacts at the table"),
        "null rod" to CuratedSaltEntry(1.95, listOf(SaltFamily.STAX_TAX), "Spegne tutte le abilità attivate degli artefatti", "Shuts off all artifact activated abilities"),
        "rule of law" to CuratedSaltEntry(1.95, listOf(SaltFamily.STAX_TAX), "Limita a 1 magia per turno", "Restricts players to 1 spell per turn"),
        "deafening silence" to CuratedSaltEntry(1.80, listOf(SaltFamily.STAX_TAX), "Limita a 1 magia non-creatura per turno", "Restricts players to 1 noncreature spell per turn"),
        "archon of emeria" to CuratedSaltEntry(1.90, listOf(SaltFamily.STAX_TAX, SaltFamily.LAND_DENIAL), "1 magia per turno + terre non-base tappate", "1 spell per turn + tapped nonbasic lands"),
        "teferi, time raveler" to CuratedSaltEntry(2.30, listOf(SaltFamily.STAX_TAX, SaltFamily.COUNTER_PERMISSION), "Impedisce agli avversari di giocare a velocità istantanea", "Locks opponents to sorcery-speed timing"),
        "lavinia, azorius renegade" to CuratedSaltEntry(1.95, listOf(SaltFamily.STAX_TAX, SaltFamily.FAST_COMBO_LOCK), "Neutralizza magie gratis e accelerazioni", "Counters free spells and mana-cheating casts"),
        "void winnower" to CuratedSaltEntry(2.35, listOf(SaltFamily.STAX_TAX), "Gli avversari non possono lanciare magie di costo pari", "Opponents can't cast even-CMC spells"),

        // Extra Turns
        "expropriate" to CuratedSaltEntry(3.15, listOf(SaltFamily.EXTRA_TURNS, SaltFamily.THEFT_CONTROL), "Turni extra multipli o furto di permanenti", "Multiple extra turns or permanent theft"),
        "time stretch" to CuratedSaltEntry(2.45, listOf(SaltFamily.EXTRA_TURNS), "Due turni extra di fila", "Two extra turns in a row"),
        "nexus of fate" to CuratedSaltEntry(2.40, listOf(SaltFamily.EXTRA_TURNS, SaltFamily.FAST_COMBO_LOCK), "Turno extra istantaneo riciclabile all'infinito", "Infinitely recyclable instant-speed extra turn"),
        "time warp" to CuratedSaltEntry(2.05, listOf(SaltFamily.EXTRA_TURNS), "Turno extra facilmente riciclabile", "Easily looped extra turn"),
        "temporal manipulation" to CuratedSaltEntry(2.05, listOf(SaltFamily.EXTRA_TURNS), "Turno extra a costo 5", "5-mana extra turn spell"),
        "capture of jingzhou" to CuratedSaltEntry(2.05, listOf(SaltFamily.EXTRA_TURNS), "Turno extra a costo 5", "5-mana extra turn spell"),
        "extra turns" to CuratedSaltEntry(1.95, listOf(SaltFamily.EXTRA_TURNS), "Turno aggiuntivo", "Extra turn effect"),
        "alrund's epiphany" to CuratedSaltEntry(1.80, listOf(SaltFamily.EXTRA_TURNS), "Turno extra con pedine", "Extra turn with Bird tokens"),
        "beacon of tomorrows" to CuratedSaltEntry(2.00, listOf(SaltFamily.EXTRA_TURNS), "Turno extra che si rimescola nel grimorio", "Extra turn that shuffles back into library"),
        "time sieve" to CuratedSaltEntry(2.45, listOf(SaltFamily.EXTRA_TURNS, SaltFamily.FAST_COMBO_LOCK), "Facile motore di turni infiniti", "Easy infinite-turns engine"),

        // Theft & Control
        "tergrid, god of fright" to CuratedSaltEntry(3.30, listOf(SaltFamily.THEFT_CONTROL, SaltFamily.HAND_HATE), "Ruba tutto ciò che gli avversari scartano o sacrificano", "Steals everything opponents discard or sacrifice"),
        "opposition agent" to CuratedSaltEntry(2.75, listOf(SaltFamily.THEFT_CONTROL, SaltFamily.STAX_TAX), "Ruba i tutori avversari con Lampo", "Flash-steals opponents' tutor searches"),
        "agent of treachery" to CuratedSaltEntry(2.35, listOf(SaltFamily.THEFT_CONTROL), "Ruba qualsiasi permanente in modo definitivo", "Permanently steals any permanent"),
        "gilded drake" to CuratedSaltEntry(2.35, listOf(SaltFamily.THEFT_CONTROL, SaltFamily.WALLET_PRESSURE), "Ruba il Comandante avversario a costo 2", "Steals an opponent's Commander for 2 mana"),
        "mindslaver" to CuratedSaltEntry(2.75, listOf(SaltFamily.THEFT_CONTROL, SaltFamily.FAST_COMBO_LOCK), "Controlla il turno di un altro giocatore", "Controls another player's entire turn"),
        "emrakul, the promised end" to CuratedSaltEntry(2.55, listOf(SaltFamily.THEFT_CONTROL), "Prende il controllo del prossimo turno avversario", "Takes control of target opponent's next turn"),
        "sen triplets" to CuratedSaltEntry(2.85, listOf(SaltFamily.THEFT_CONTROL, SaltFamily.HAND_HATE), "Gioca direttamente dalla mano avversaria", "Casts cards directly from an opponent's hand"),
        "bribery" to CuratedSaltEntry(2.20, listOf(SaltFamily.THEFT_CONTROL), "Cerca e ruba la migliore creatura del mazzo avversario", "Searches and steals the best creature from an opponent's deck"),
        "dauthi voidwalker" to CuratedSaltEntry(1.95, listOf(SaltFamily.THEFT_CONTROL, SaltFamily.STAX_TAX), "Esilia i cimiteri altrui e lancia gratis le loro carte", "Exiles graveyards and casts opponents' cards for free"),
        "etali, primal conqueror" to CuratedSaltEntry(2.05, listOf(SaltFamily.THEFT_CONTROL, SaltFamily.INFECT_POISON), "Lancia gratis magie da tutti i mazzi e chiude di veleno", "Casts free spells off every library and wins with poison"),
        "ragavan, nimble pilferer" to CuratedSaltEntry(1.85, listOf(SaltFamily.THEFT_CONTROL, SaltFamily.WALLET_PRESSURE), "Accelerazione e furto dal turno 1", "Turn-1 treasure ramp and library theft"),
        "toxrill, the corrosive" to CuratedSaltEntry(2.80, listOf(SaltFamily.BOARD_WIPE_SPAM, SaltFamily.STAX_TAX), "Svuota continuamente le creature di tutto il tavolo", "Continuously dissolves all opposing creatures"),

        // Hand Hate
        "jin-gitaxias, core augur" to CuratedSaltEntry(2.90, listOf(SaltFamily.HAND_HATE, SaltFamily.STAX_TAX), "Riduce a zero la mano degli avversari", "Reduces opponents' max hand size to zero"),
        "jin-gitaxias, progress tyrant" to CuratedSaltEntry(2.40, listOf(SaltFamily.COUNTER_PERMISSION, SaltFamily.STAX_TAX), "Neutralizza la prima magia avversaria ogni turno", "Counters the first opponent spell each turn"),
        "narset, parter of veils" to CuratedSaltEntry(2.45, listOf(SaltFamily.HAND_HATE, SaltFamily.STAX_TAX), "Impedisce di pescare più di una carta a turno", "Stops opponents from drawing more than 1 card per turn"),
        "notion thief" to CuratedSaltEntry(2.45, listOf(SaltFamily.HAND_HATE, SaltFamily.THEFT_CONTROL), "Ruba tutte le pescate extra degli avversari", "Steals all extra card draws from opponents"),
        "sire of insanity" to CuratedSaltEntry(2.55, listOf(SaltFamily.HAND_HATE), "Svuota le mani di tutti a ogni fine turno", "Makes everyone discard their hand every end step"),
        "mindslicer" to CuratedSaltEntry(2.35, listOf(SaltFamily.HAND_HATE), "Fa scartare l'intera mano a tutto il tavolo", "Forces the entire table to discard their hands"),
        "oppression" to CuratedSaltEntry(2.25, listOf(SaltFamily.HAND_HATE, SaltFamily.STAX_TAX), "Costringe a scartare a ogni magia giocata", "Forces a discard whenever any spell is cast"),
        "tinybones, trinket thief" to CuratedSaltEntry(2.05, listOf(SaltFamily.HAND_HATE), "Strategia focalizzata sullo scarto continuo", "Focused relentless discard strategy"),
        "sheoldred, the apocalypse" to CuratedSaltEntry(2.20, listOf(SaltFamily.CHAOS_GROUP_SLUG, SaltFamily.WALLET_PRESSURE), "Punisce pesantemente ogni carta pescata", "Heavily punishes every card drawn"),

        // Counter & Permission
        "fierce guardianship" to CuratedSaltEntry(2.30, listOf(SaltFamily.COUNTER_PERMISSION, SaltFamily.WALLET_PRESSURE), "Contromagia gratuita con il Comandante in campo", "Free counterspell while your Commander is out"),
        "force of will" to CuratedSaltEntry(2.20, listOf(SaltFamily.COUNTER_PERMISSION, SaltFamily.WALLET_PRESSURE), "Contromagia gratuita a velocità istantanea", "Free instant-speed counterspell"),
        "force of negation" to CuratedSaltEntry(1.95, listOf(SaltFamily.COUNTER_PERMISSION, SaltFamily.WALLET_PRESSURE), "Contromagia gratuita difensiva", "Free defensive counterspell"),
        "mana drain" to CuratedSaltEntry(2.35, listOf(SaltFamily.COUNTER_PERMISSION, SaltFamily.WALLET_PRESSURE), "Counter che trasforma la magia altrui in mana", "Counterspell that turns opponent spells into mana"),
        "deflecting swat" to CuratedSaltEntry(2.05, listOf(SaltFamily.COUNTER_PERMISSION, SaltFamily.WALLET_PRESSURE), "Deviazione gratuita di magie e abilità", "Free redirection of spells and abilities"),
        "pact of negation" to CuratedSaltEntry(1.85, listOf(SaltFamily.COUNTER_PERMISSION, SaltFamily.FAST_COMBO_LOCK), "Protezione gratuita per chiudere di combo", "Free protection for combo wins"),

        // Fast Combo & Locks
        "thassa's oracle" to CuratedSaltEntry(3.10, listOf(SaltFamily.FAST_COMBO_LOCK), "Wincon immediata più efficiente del formato", "Most efficient instant win condition in Commander"),
        "demonic consultation" to CuratedSaltEntry(2.75, listOf(SaltFamily.FAST_COMBO_LOCK), "Combo letale a 2 carte con Thassa's Oracle", "Lethal 2-card combo with Thassa's Oracle"),
        "tainted pact" to CuratedSaltEntry(2.40, listOf(SaltFamily.FAST_COMBO_LOCK), "Tutore istantaneo e pezzo combo con Thassa's Oracle", "Instant tutor and combo piece with Thassa's Oracle"),
        "underworld breach" to CuratedSaltEntry(2.65, listOf(SaltFamily.FAST_COMBO_LOCK), "Motore di chiusura Storm/Combo esplosivo", "Explosive Storm/Combo finisher engine"),
        "ad nauseam" to CuratedSaltEntry(2.55, listOf(SaltFamily.FAST_COMBO_LOCK), "Pesca decine di carte per vincere istantaneamente", "Draws dozens of cards to win on the spot"),
        "food chain" to CuratedSaltEntry(2.40, listOf(SaltFamily.FAST_COMBO_LOCK), "Motore di mana infinito da combo", "Infinite creature-mana combo engine"),
        "isochron scepter" to CuratedSaltEntry(2.15, listOf(SaltFamily.FAST_COMBO_LOCK), "Combo facile con Dramatic Reversal", "Easy infinite combo with Dramatic Reversal"),
        "bolas's citadel" to CuratedSaltEntry(2.25, listOf(SaltFamily.FAST_COMBO_LOCK), "Lancia enormi catene di magie dalla cima del grimorio", "Casts massive spell chains off the top of your library"),
        "craterhoof behemoth" to CuratedSaltEntry(1.75, listOf(SaltFamily.FAST_COMBO_LOCK), "Chiusura improvvisa per tutto il tavolo", "Sudden overrun win for the whole table"),
        "exquisite blood" to CuratedSaltEntry(2.25, listOf(SaltFamily.FAST_COMBO_LOCK), "Combo infinita a 2 carte con effetti di drain", "2-card infinite combo with drain effects"),
        "sanguine bond" to CuratedSaltEntry(1.85, listOf(SaltFamily.FAST_COMBO_LOCK), "Pezzo classico di combo infinita drain", "Classic infinite drain combo piece"),
        "kiki-jiki, mirror breaker" to CuratedSaltEntry(2.00, listOf(SaltFamily.FAST_COMBO_LOCK), "Chiusura combo immediata a 2 carte", "Immediate 2-card combo finisher"),
        "heliod, sun-crowned" to CuratedSaltEntry(2.00, listOf(SaltFamily.FAST_COMBO_LOCK), "Combo infinita a 2 carte con Walking Ballista", "2-card infinite combo with Walking Ballista"),
        "walking ballista" to CuratedSaltEntry(1.90, listOf(SaltFamily.FAST_COMBO_LOCK), "Outlet universale per mana infinito", "Universal infinite-mana outlet"),
        "knowledge pool" to CuratedSaltEntry(2.45, listOf(SaltFamily.FAST_COMBO_LOCK, SaltFamily.CHAOS_GROUP_SLUG), "Hard-lock immediato con Drannith/Teferi/Lavinia", "Instant hard-lock with Drannith/Teferi/Lavinia"),
        "possibility storm" to CuratedSaltEntry(2.50, listOf(SaltFamily.CHAOS_GROUP_SLUG, SaltFamily.FAST_COMBO_LOCK), "Caos estremo e hard-lock con effetti Rule of Law", "Extreme chaos and hard-lock with Rule of Law effects"),

        // Board Wipes
        "cyclonic rift" to CuratedSaltEntry(2.75, listOf(SaltFamily.BOARD_WIPE_SPAM), "Rimbalzo unilaterale a velocità istantanea", "One-sided instant-speed board wipe"),
        "farewell" to CuratedSaltEntry(2.55, listOf(SaltFamily.BOARD_WIPE_SPAM), "Esilia fino a 4 categorie di permanenti/cimiteri", "Exiles up to 4 card types and all graveyards"),
        "toxic deluge" to CuratedSaltEntry(1.75, listOf(SaltFamily.BOARD_WIPE_SPAM), "Wipe a costo 3 che supera Indistruttibile", "3-mana sweeper that bypasses Indestructible"),
        "worldfire" to CuratedSaltEntry(2.85, listOf(SaltFamily.BOARD_WIPE_SPAM, SaltFamily.LAND_DENIAL), "Azzera punti vita, mani e l'intero campo", "Resets life totals, hands, and the entire board"),
        "devastation" to CuratedSaltEntry(2.75, listOf(SaltFamily.LAND_DENIAL, SaltFamily.BOARD_WIPE_SPAM), "Distrugge tutte le creature e le terre", "Destroys all creatures and all lands"),

        // Infect & Poison
        "triumph of the hordes" to CuratedSaltEntry(2.45, listOf(SaltFamily.INFECT_POISON), "Chiude all'improvviso con 10 segnalini veleno", "Sudden overrun kill via 10 poison counters"),
        "blightsteel colossus" to CuratedSaltEntry(2.40, listOf(SaltFamily.INFECT_POISON), "Eliminazione in un solo colpo con Infect 11", "One-hit knockout via Infect 11"),
        "skithiryx, the blight dragon" to CuratedSaltEntry(2.25, listOf(SaltFamily.INFECT_POISON), "Drago volare/rapidità con Infettare", "Flying/Haste dragon with Infect"),
        "grafted exoskeleton" to CuratedSaltEntry(2.10, listOf(SaltFamily.INFECT_POISON), "Trasforma il Comandante in kill da veleno", "Turns any Commander into a poison kill"),
        "tainted strike" to CuratedSaltEntry(2.15, listOf(SaltFamily.INFECT_POISON), "Kill istantanea a sorpresa con veleno", "Surprise instant-speed poison kill"),

        // Chaos & Group Slug
        "warp world" to CuratedSaltEntry(2.60, listOf(SaltFamily.CHAOS_GROUP_SLUG), "Rimescola e riassegna tutto il tavolo in modo caotico", "Shuffles and randomly redeals the whole board"),
        "scrambleverse" to CuratedSaltEntry(2.85, listOf(SaltFamily.CHAOS_GROUP_SLUG, SaltFamily.THEFT_CONTROL), "Ridistribuisce casualmente tutti i permanenti", "Randomly redistributes every permanent"),
        "thieves' auction" to CuratedSaltEntry(2.90, listOf(SaltFamily.CHAOS_GROUP_SLUG, SaltFamily.THEFT_CONTROL), "Asta lunghissima di tutti i permanenti in gioco", "Time-consuming draft of every permanent in play"),
        "grip of chaos" to CuratedSaltEntry(2.30, listOf(SaltFamily.CHAOS_GROUP_SLUG), "Bersagli casuali su ogni magia e abilità", "Randomizes targets for every spell and ability"),
        "nekusar, the mindrazer" to CuratedSaltEntry(1.90, listOf(SaltFamily.CHAOS_GROUP_SLUG, SaltFamily.HAND_HATE), "Punisce ogni pescata con wheel continui", "Punishes draws alongside repeated wheels"),
        "zo-zu the punisher" to CuratedSaltEntry(1.95, listOf(SaltFamily.CHAOS_GROUP_SLUG, SaltFamily.LAND_DENIAL), "Punisce ogni terra giocata", "Punishes every land drop"),

        // Wallet Pressure / Fast Mana / Mega Staples
        "the one ring" to CuratedSaltEntry(2.45, listOf(SaltFamily.WALLET_PRESSURE, SaltFamily.STAX_TAX), "Protezione da tutto + motore di pesca imbattibile", "Protection from everything + unmatched draw engine"),
        "gaea's cradle" to CuratedSaltEntry(2.50, listOf(SaltFamily.WALLET_PRESSURE), "Terra esplosiva di altissimo valore", "Explosive high-value creature land"),
        "mox diamond" to CuratedSaltEntry(2.25, listOf(SaltFamily.WALLET_PRESSURE), "Fast mana permanente a costo 0", "0-mana permanent fast mana"),
        "chrome mox" to CuratedSaltEntry(2.05, listOf(SaltFamily.WALLET_PRESSURE), "Fast mana permanente a costo 0", "0-mana permanent fast mana"),
        "ancient tomb" to CuratedSaltEntry(2.00, listOf(SaltFamily.WALLET_PRESSURE), "Terra da 2 mana dal turno 1", "2-mana land starting turn 1"),
        "mana vault" to CuratedSaltEntry(2.05, listOf(SaltFamily.WALLET_PRESSURE), "Accelerazione esplosiva +2 mana a costo 1", "Explosive +2 mana net ramp for 1"),
        "grim monolith" to CuratedSaltEntry(2.05, listOf(SaltFamily.WALLET_PRESSURE), "Fast mana esplosivo", "Explosive fast mana rock"),
        "lion's eye diamond" to CuratedSaltEntry(2.20, listOf(SaltFamily.WALLET_PRESSURE, SaltFamily.FAST_COMBO_LOCK), "Fast mana chiave per combo Breach", "Key fast mana for Breach lines"),
        "serra's sanctum" to CuratedSaltEntry(2.05, listOf(SaltFamily.WALLET_PRESSURE), "Terra esplosiva da incantesimi", "Explosive enchantment mana land"),
        "demonic tutor" to CuratedSaltEntry(1.70, listOf(SaltFamily.WALLET_PRESSURE, SaltFamily.FAST_COMBO_LOCK), "Tutore universale più forte del formato", "Strongest unconditional tutor in the format"),
        "vampiric tutor" to CuratedSaltEntry(1.80, listOf(SaltFamily.WALLET_PRESSURE, SaltFamily.FAST_COMBO_LOCK), "Tutore istantaneo a costo 1", "1-mana instant tutor"),
        "imperial seal" to CuratedSaltEntry(1.85, listOf(SaltFamily.WALLET_PRESSURE, SaltFamily.FAST_COMBO_LOCK), "Tutore a costo 1 di fascia cEDH", "cEDH-tier 1-mana tutor"),
        "mystical tutor" to CuratedSaltEntry(1.45, listOf(SaltFamily.FAST_COMBO_LOCK), "Tutore istantaneo a costo 1", "1-mana instant tutor"),
        "urza, lord high artificer" to CuratedSaltEntry(2.60, listOf(SaltFamily.STAX_TAX, SaltFamily.FAST_COMBO_LOCK), "Trasforma ogni artefatto in Mox Sapphire e rompe la simmetria stax", "Turns every artifact into a Mox Sapphire and breaks stax parity"),
        "koma, cosmos serpent" to CuratedSaltEntry(2.25, listOf(SaltFamily.STAX_TAX), "Incontrerabile, genera serpenti ogni mantenimento e tappa permanenti", "Uncounterable token engine that taps down permanents"),
        "edgar markov" to CuratedSaltEntry(2.15, listOf(SaltFamily.WALLET_PRESSURE), "Eminenza: genera valore gratuito dalla zona di comando", "Eminence: free token value from the command zone"),
        "yuriko, the tiger's shadow" to CuratedSaltEntry(2.40, listOf(SaltFamily.CHAOS_GROUP_SLUG), "Aggira la tassa del Comandante e drena tutto il tavolo", "Dodges commander tax and drains the whole table"),
        "atraxa, praetors' voice" to CuratedSaltEntry(1.90, listOf(SaltFamily.INFECT_POISON), "Proliferazione costante su veleno e planeswalker", "Relentless proliferate on poison and planeswalkers"),
        "korvold, fae-cursed king" to CuratedSaltEntry(2.10, listOf(SaltFamily.FAST_COMBO_LOCK), "Motore di pesca e chiusura esplosivo", "Explosive sacrifice draw engine and closer"),
        "winota, joiner of forces" to CuratedSaltEntry(2.45, listOf(SaltFamily.STAX_TAX, SaltFamily.FAST_COMBO_LOCK), "Esplosività estrema dal turno 3–4 con pezzi stax", "Explosive turn 3–4 triggers backed by stax"),
        "najeela, the blade-blossom" to CuratedSaltEntry(2.35, listOf(SaltFamily.FAST_COMBO_LOCK), "Combo facili a 2 carte per fasi di combattimento infinite", "Easy 2-card combos for infinite combat phases"),
    )

    fun analyze(
        cards: List<DeckCardView>,
        bracketAnalysis: CommanderDeckAnalysis? = null,
        edhrecCommanderSalt: Double? = null,
        lang: ResolvedAppLanguage = AppLocalization.current,
    ): DeckSaltReport {
        val playable = cards.filter { it.entry.board.countsTowardPlayableDeck }
        if (playable.isEmpty()) return DeckSaltReport()

        val contributions = mutableListOf<SaltyCardContribution>()
        val comboCardNamesLower = bracketAnalysis?.includedCombos
            ?.flatMap { it.cardNames }
            ?.map { it.trim().lowercase() }
            ?.toSet()
            .orEmpty()
        val twoCardComboNamesLower = bracketAnalysis?.twoCardCombos
            ?.flatMap { it.cardNames }
            ?.map { it.trim().lowercase() }
            ?.toSet()
            .orEmpty()
        val lockComboCardNamesLower = bracketAnalysis?.includedCombos
            ?.filter { it.isLock }
            ?.flatMap { it.cardNames }
            ?.map { it.trim().lowercase() }
            ?.toSet()
            .orEmpty()

        var counterSpellCount = 0
        var boardWipeCount = 0

        playable.distinctBy { it.entry.oracleId }.forEach { card ->
            val nameLower = card.cardName.trim().lowercase()
            val oracleLower = card.oracleText.orEmpty().lowercase()
            val typeLower = card.typeLine.lowercase()

            if (oracleLower.contains("counter target")) counterSpellCount++
            if (isBoardWipeText(oracleLower)) boardWipeCount++

            val curated = CURATED_SALT_CARDS[nameLower]
            val families = mutableSetOf<SaltFamily>()
            val reasonsIt = mutableListOf<String>()
            val reasonsEn = mutableListOf<String>()
            var score = 0.0

            if (curated != null) {
                score = curated.score
                families += curated.families
                reasonsIt += curated.reasonIt
                reasonsEn += curated.reasonEn
            } else {
                // Offline Oracle-text heuristics for non-curated cards (handles brand new sets seamlessly!)
                if (CommanderBracketKnowledge.isMassLandDenial(card.cardName) ||
                    oracleLower.contains("destroy all lands") ||
                    oracleLower.contains("each player sacrifices all lands")
                ) {
                    score = maxOf(score, 2.50)
                    families += SaltFamily.LAND_DENIAL
                    reasonsIt += "Effetto di Mass Land Denial"
                    reasonsEn += "Mass Land Denial effect"
                }
                if (CommanderBracketKnowledge.isExtraTurn(card.cardName) ||
                    oracleLower.contains("take an extra turn")
                ) {
                    score = maxOf(score, 1.85)
                    families += SaltFamily.EXTRA_TURNS
                    reasonsIt += "Concede un turno extra"
                    reasonsEn += "Grants an extra turn"
                }
                if (oracleLower.contains("gain control of target") || oracleLower.contains("control target player during their next turn")) {
                    score = maxOf(score, 1.45)
                    families += SaltFamily.THEFT_CONTROL
                    reasonsIt += "Prende il controllo di risorse avversarie"
                    reasonsEn += "Takes control of opponents' resources"
                }
                if (oracleLower.contains("each opponent discards") || oracleLower.contains("players can't draw more than")) {
                    score = maxOf(score, 1.35)
                    families += SaltFamily.HAND_HATE
                    reasonsIt += "Limita mano o pescata degli avversari"
                    reasonsEn += "Restricts opponents' hands or card draw"
                }
                if (oracleLower.contains("opponents can't cast") || oracleLower.contains("spells your opponents cast cost") ||
                    oracleLower.contains("don't untap during their controllers' untap steps")
                ) {
                    score = maxOf(score, 1.55)
                    families += SaltFamily.STAX_TAX
                    reasonsIt += "Effetto stax / tassa sugli avversari"
                    reasonsEn += "Stax / tax effect on opponents"
                }
                if (oracleLower.contains("infect") || oracleLower.contains("poison counter") || oracleLower.contains("toxic ")) {
                    score = maxOf(score, 1.15)
                    families += SaltFamily.INFECT_POISON
                    reasonsIt += "Strategia veleno / Infect"
                    reasonsEn += "Poison / Infect strategy"
                }
                if (oracleLower.contains("counter target") && card.cmc <= 2.0) {
                    score = maxOf(score, 0.85)
                    families += SaltFamily.COUNTER_PERMISSION
                    reasonsIt += "Contromagia efficiente a basso costo"
                    reasonsEn += "Efficient low-cost counterspell"
                }
                if (Regex("""unless [^.]*pays?""").containsMatchIn(oracleLower)) {
                    score = maxOf(score, 0.90)
                    families += SaltFamily.STAX_TAX
                    reasonsIt += "Tassa continua sulle azioni avversarie"
                    reasonsEn += "Recurring \"pay the tax\" trigger"
                }
                if (oracleLower.contains("can't cast") || oracleLower.contains("can't activate") || oracleLower.contains("can't untap") || oracleLower.contains("can't draw")) {
                    score = maxOf(score, 1.45)
                    families += SaltFamily.STAX_TAX
                    reasonsIt += "Blocco / restrizione delle azioni avversarie"
                    reasonsEn += "Lockout / action restriction effect"
                }
                if (oracleLower.contains("each player discards their hand") || (oracleLower.contains("discard") && oracleLower.contains("draws seven"))) {
                    score = maxOf(score, 1.35)
                    families += SaltFamily.HAND_HATE
                    reasonsIt += "Effetto Wheel / reset delle mani"
                    reasonsEn += "Wheel / hand-reset effect"
                }
                if (oracleLower.contains("each opponent sacrifices")) {
                    score = maxOf(score, 0.95)
                    families += SaltFamily.CHAOS_GROUP_SLUG
                    reasonsIt += "Sacrificio forzato per tutti gli avversari"
                    reasonsEn += "Forced sacrifice for all opponents"
                }
                if (isBoardWipeText(oracleLower) && oracleLower.contains("exile all")) {
                    score = maxOf(score, 1.35)
                    families += SaltFamily.BOARD_WIPE_SPAM
                    reasonsIt += "Rimozione globale con esilio"
                    reasonsEn += "Mass exile board wipe"
                }
                if (CommanderBracketKnowledge.isPermanentFastMana(card.cardName)) {
                    score = maxOf(score, 1.95)
                    families += SaltFamily.WALLET_PRESSURE
                    reasonsIt += "Permanent Fast Mana (pilastro WotC)"
                    reasonsEn += "Permanent Fast Mana (WotC pillar)"
                } else if (CommanderBracketKnowledge.isGameChanger(card.cardName)) {
                    score = maxOf(score, 1.75)
                    families += SaltFamily.WALLET_PRESSURE
                    reasonsIt += "Carta nella lista Game Changers WotC"
                    reasonsEn += "WotC Game Changer staple"
                }
            }

            // Boost score for cards participating in detected Spellbook 2-card combos or hard locks
            if (nameLower in lockComboCardNamesLower) {
                score = (score + 0.85).coerceAtMost(4.0)
                families += SaltFamily.FAST_COMBO_LOCK
                if (reasonsIt.isEmpty()) {
                    reasonsIt += "Parte di un hard-lock rilevato nel mazzo"
                    reasonsEn += "Part of a hard lock detected in the deck"
                }
            } else if (nameLower in twoCardComboNamesLower) {
                score = (score + 0.65).coerceAtMost(4.0)
                families += SaltFamily.FAST_COMBO_LOCK
                if (reasonsIt.isEmpty()) {
                    reasonsIt += "Parte di una combo da 2 carte"
                    reasonsEn += "Part of a 2-card combo"
                }
            } else if (nameLower in comboCardNamesLower && score == 0.0) {
                score = 0.70
                families += SaltFamily.FAST_COMBO_LOCK
                reasonsIt += "Pezzo di combo presente nel mazzo"
                reasonsEn += "Combo piece included in the deck"
            }

            // High-budget staple pressure (> €45 unit price for non-basic cards)
            val price = card.unitPrice ?: 0.0
            if (!card.isBasicLand && price >= 45.0 && SaltFamily.WALLET_PRESSURE !in families) {
                val walletBump = if (price >= 150.0) 0.75 else 0.45
                score = (score + walletBump).coerceAtMost(4.0)
                families += SaltFamily.WALLET_PRESSURE
                if (reasonsIt.isEmpty()) {
                    reasonsIt += "Staple ad alto valore economico"
                    reasonsEn += "High-budget staple card"
                }
            }

            // Commander EDHREC live salt signal if available and higher than offline estimate
            if (card.entry.board == DeckBoard.COMMANDER && edhrecCommanderSalt != null && edhrecCommanderSalt >= 0.8) {
                if (edhrecCommanderSalt > score) {
                    score = edhrecCommanderSalt.coerceAtMost(4.0)
                    if (families.isEmpty()) {
                        families += if (typeLower.contains("creature")) SaltFamily.CHAOS_GROUP_SLUG else SaltFamily.STAX_TAX
                    }
                    if (reasonsIt.isEmpty()) {
                        reasonsIt += "Comandante noto ad alto Salt Score su EDHREC"
                        reasonsEn += "Notorious high-Salt Commander on EDHREC"
                    }
                }
            }

            if (score >= 0.60 && families.isNotEmpty()) {
                contributions += SaltyCardContribution(
                    deckCardId = card.entry.id,
                    scryfallId = card.entry.scryfallId,
                    cardName = card.cardName,
                    saltScore = (score * 100.0).roundToInt() / 100.0,
                    families = families.toList(),
                    reasonIt = reasonsIt.firstOrNull() ?: families.first().labelIt,
                    imageUriSmall = card.imageUriSmall,
                    reasonEn = reasonsEn.firstOrNull() ?: families.first().labelEn,
                )
            }
        }

        // Deck-level density salt penalties (excessive board wipes or counterspell walls)
        val densityBonus = mutableMapOf<SaltFamily, Double>()
        if (boardWipeCount >= 6) {
            densityBonus[SaltFamily.BOARD_WIPE_SPAM] = (boardWipeCount - 5) * 1.15
        }
        if (counterSpellCount >= 10) {
            densityBonus[SaltFamily.COUNTER_PERMISSION] = (counterSpellCount - 9) * 0.85
        }

        val sortedContributions = contributions.sortedByDescending { it.saltScore }
        val totalPlayableCount = playable.sumOf { it.entry.totalQuantity }.coerceAtLeast(1)
        val rawTotalSalt = sortedContributions.sumOf { it.saltScore } + densityBonus.values.sum()
        val totalSalt = (rawTotalSalt * 10.0).roundToInt() / 10.0
        val avgSalt = ((rawTotalSalt / totalPlayableCount.toDouble()) * 100.0).roundToInt() / 100.0

        // Aggregate Salt Families (split a multi-family card's score across its families to avoid double counting)
        val familyBreakdowns = SaltFamily.entries.mapNotNull { family ->
            val familyCards = sortedContributions.filter { family in it.families }
            val extra = densityBonus[family] ?: 0.0
            if (familyCards.isEmpty() && extra <= 0.0) return@mapNotNull null
            val sum = familyCards.sumOf { it.saltScore / it.families.size.coerceAtLeast(1) } + extra
            SaltFamilyBreakdown(
                family = family,
                totalScore = (sum * 10.0).roundToInt() / 10.0,
                cardCount = familyCards.size,
                cards = familyCards,
            )
        }.sortedByDescending { it.totalScore }

        val tier = when {
            totalSalt < 12.0 -> SaltTier.LOW
            totalSalt < 26.0 -> SaltTier.MODERATE
            totalSalt < 42.0 -> SaltTier.HIGH
            else -> SaltTier.EXTREME
        }

        val personality = resolvePersonality(totalSalt, familyBreakdowns)

        val rageMeterPercent = ((totalSalt / 55.0) * 100.0).roundToInt().coerceIn(0, 100)
        val (rageIt, rageEn) = when {
            rageMeterPercent >= 80 -> "ALLERTA MASSIMA" to "CHEF'S KISS"
            rageMeterPercent >= 55 -> "ALTO RISCHIO" to "HIGH HEAT"
            rageMeterPercent >= 25 -> "PEPERONCINO" to "SPICY"
            else -> "TRANQUILLO" to "MILD"
        }

        val secondaryBadges = mutableListOf<Pair<String, String>>()
        val famMap = familyBreakdowns.associateBy { it.family }
        if ((famMap[SaltFamily.WALLET_PRESSURE]?.totalScore ?: 0.0) >= 3.0) secondaryBadges += "Wallet Flex" to "Wallet Flex"
        if ((famMap[SaltFamily.STAX_TAX]?.totalScore ?: 0.0) >= 3.0) secondaryBadges += "Barone Tasse" to "Tax Baron"
        if ((famMap[SaltFamily.COUNTER_PERMISSION]?.totalScore ?: 0.0) >= 2.5) secondaryBadges += "Guardiano Stack" to "Cast Warden"
        if ((famMap[SaltFamily.FAST_COMBO_LOCK]?.totalScore ?: 0.0) >= 3.0) secondaryBadges += "Cacciatore Combo" to "Combo Hunter"
        if ((famMap[SaltFamily.BOARD_WIPE_SPAM]?.totalScore ?: 0.0) >= 3.0) secondaryBadges += "Re dei Wipe" to "Wipe Enthusiast"
        if ((famMap[SaltFamily.EXTRA_TURNS]?.totalScore ?: 0.0) >= 2.0) secondaryBadges += "Turni Solitari" to "Turn Hog"
        if ((famMap[SaltFamily.LAND_DENIAL]?.totalScore ?: 0.0) >= 2.5) secondaryBadges += "Terre Negate" to "Land Scorcher"
        if (sortedContributions.any { it.cardName.equals("Rhystic Study", ignoreCase = true) || it.cardName.equals("Smothering Tithe", ignoreCase = true) }) {
            secondaryBadges += "Paghi l'1?" to "Rhystic Enjoyer"
        }

        val compoundingCount = familyBreakdowns.count { it.totalScore >= 2.5 }
        val (compIt, compEn) = if (compoundingCount >= 3) {
            "Il salt arriva da $compoundingCount direzioni diverse: l'effetto cumulativo può risultare più opprimente dei singoli pezzi." to
                "Salt arrives from $compoundingCount distinct directions: the compounding effect can feel harsher than individual cards."
        } else {
            null to null
        }

        val top3 = sortedContributions.take(3)
        val reduction = (top3.sumOf { it.saltScore } * 10.0).roundToInt() / 10.0
        val resultingSalt = ((totalSalt - reduction).coerceAtLeast(0.0) * 10.0).roundToInt() / 10.0
        val pctReduction = if (totalSalt > 0.0) ((reduction / totalSalt) * 100.0).roundToInt().coerceIn(0, 100) else 0
        val resultingTier = when {
            resultingSalt < 12.0 -> SaltTier.LOW
            resultingSalt < 26.0 -> SaltTier.MODERATE
            resultingSalt < 42.0 -> SaltTier.HIGH
            else -> SaltTier.EXTREME
        }
        val swapImpact = SaltSwapImpact(
            topCards = top3,
            totalSaltReduction = reduction,
            percentReduction = pctReduction,
            resultingSaltScore = resultingSalt,
            resultingTier = resultingTier,
        )

        val mellowOut = mutableListOf<Pair<String, String>>()
        if (top3.isNotEmpty() && reduction >= 3.0) {
            mellowOut += "Rimuovere le 3 carte più salty (${top3.joinToString(", ") { it.cardName }}) riduce il Salt di $reduction (-$pctReduction%)." to
                "Cutting the top 3 salt cards (${top3.joinToString(", ") { it.cardName }}) drops Salt by $reduction (-$pctReduction%)."
        }
        if ((famMap[SaltFamily.LAND_DENIAL]?.totalScore ?: 0.0) >= 2.0) {
            mellowOut += "Sostituisci gli effetti di Land Denial con rimozioni mirate o ramp." to
                "Swap mass land denial effects for targeted removal or ramp."
        }
        if ((famMap[SaltFamily.STAX_TAX]?.totalScore ?: 0.0) >= 4.0) {
            mellowOut += "Riduci le tasse simmetriche se vuoi partite più scorrevoli." to
                "Trim symmetric tax pieces if you want smoother casual games."
        }

        val disclosures = mutableListOf<Pair<String, String>>()
        familyBreakdowns.take(3).forEach { fb ->
            disclosures += "Segnala ${fb.family.labelIt} (${fb.cardCount} carte)." to
                "Mention ${fb.family.labelEn} (${fb.cardCount} cards)."
        }

        return DeckSaltReport(
            totalSaltScore = totalSalt,
            averageSaltScore = avgSalt,
            tier = tier,
            personality = personality,
            loudestCard = sortedContributions.firstOrNull(),
            topSaltyCards = sortedContributions.take(5),
            familyBreakdowns = familyBreakdowns,
            saltyCardCount = sortedContributions.size,
            rageMeterPercent = rageMeterPercent,
            rageVerdictIt = rageIt,
            rageVerdictEn = rageEn,
            secondaryBadges = secondaryBadges.take(5),
            compoundingFamilyCount = compoundingCount,
            compoundingWarningIt = compIt,
            compoundingWarningEn = compEn,
            swapImpactDropTop3 = swapImpact,
            mellowOutSuggestions = mellowOut,
            ruleZeroDisclosures = disclosures,
        )
    }

    private fun isBoardWipeText(oracleLower: String): Boolean =
        oracleLower.contains("destroy all creatures") ||
            oracleLower.contains("exile all creatures") ||
            oracleLower.contains("destroy all nonland permanents") ||
            oracleLower.contains("exile all nonland permanents") ||
            oracleLower.contains("return all nonland permanents you don't control")

    /**
     * Deterministically assigns one of 22 distinct Italian Salt Personalities based on
     * total deck salt and the top 1–2 dominant Salt Families.
     */
    private fun resolvePersonality(
        totalSalt: Double,
        breakdowns: List<SaltFamilyBreakdown>,
    ): SaltPersonality {
        if (totalSalt < 4.5 || breakdowns.isEmpty()) {
            return DEFAULT_PERSONALITY
        }
        if (totalSalt < 9.5) {
            return SaltPersonality(
                id = "beer_and_pretzels",
                titleIt = "Tavolo da Birra & Pretzel",
                subtitleIt = "Mazzo amichevole e onesto, con giusto un pizzico di pepe.",
                titleEn = "Beer & Pretzels",
                subtitleEn = "Friendly, honest deck with just a dash of spice.",
            )
        }
        if (totalSalt < 13.0 && breakdowns.first().totalScore < 4.5) {
            return SaltPersonality(
                id = "gentleman_commander",
                titleIt = "Gentiluomo del Tavolo",
                subtitleIt = "Qualche risposta incisiva ma sempre nello spirito del Commander classico.",
                titleEn = "Table Gentleman",
                subtitleEn = "A few sharp answers while keeping classic Commander spirit alive.",
            )
        }

        val top1 = breakdowns.first().family
        val top2 = breakdowns.getOrNull(1)?.takeIf { it.totalScore >= breakdowns.first().totalScore * 0.55 }?.family
        val pair = if (top2 != null) setOf(top1, top2) else emptySet()

        // Signature dual-family personalities
        when {
            totalSalt >= 46.0 && breakdowns.size >= 4 -> return SaltPersonality(
                id = "salt_tsunami",
                titleIt = "Tsunami di Sale",
                subtitleIt = "Stax, lock e carte esplosive ovunque: porta i fazzoletti per il tavolo!",
                titleEn = "Salt Tsunami",
                subtitleEn = "Stax, locks, and haymakers everywhere: pass the tissues around!",
            )
            pair == setOf(SaltFamily.STAX_TAX, SaltFamily.COUNTER_PERMISSION) -> return SaltPersonality(
                id = "azorius_tyrant",
                titleIt = "Tiranno Azorius",
                subtitleIt = "Tasse continue e risposte gratuite: nessuno gioca senza il tuo permesso.",
                titleEn = "Azorius Tyrant",
                subtitleEn = "Non-stop taxes and free counters: nobody casts a spell without your permission.",
            )
            pair == setOf(SaltFamily.STAX_TAX, SaltFamily.LAND_DENIAL) -> return SaltPersonality(
                id = "frozen_wasteland",
                titleIt = "Signore del Gelo",
                subtitleIt = "Terre bloccate e tasse opprimenti: il mana diventa un bene di lusso.",
                titleEn = "Frozen Wasteland",
                subtitleEn = "Frozen lands and crushing taxes: mana becomes a scarce luxury.",
            )
            pair == setOf(SaltFamily.THEFT_CONTROL, SaltFamily.HAND_HATE) -> return SaltPersonality(
                id = "dimir_nightmare",
                titleIt = "Incubo Dimir",
                subtitleIt = "Le carte degli altri stanno molto meglio nella tua mano e sul tuo campo.",
                titleEn = "Dimir Nightmare",
                subtitleEn = "Everyone else's cards look much better in your hand and on your board.",
            )
            pair == setOf(SaltFamily.EXTRA_TURNS, SaltFamily.FAST_COMBO_LOCK) -> return SaltPersonality(
                id = "solitaire_mage",
                titleIt = "Maestro del Solitario",
                subtitleIt = "Quando parte il tuo turno, gli altri possono andare a prendere un caffè.",
                titleEn = "Solitaire Maestro",
                subtitleEn = "Once your turn begins, everyone else might as well grab a coffee.",
            )
            pair == setOf(SaltFamily.LAND_DENIAL, SaltFamily.BOARD_WIPE_SPAM) -> return SaltPersonality(
                id = "scorched_apocalypse",
                titleIt = "Araldo dell'Apocalisse",
                subtitleIt = "Ricominciare la partita da zero al turno 7 è la tua passione.",
                titleEn = "Apocalypse Herald",
                subtitleEn = "Restarting the whole game from scratch on turn 7 is your true calling.",
            )
            pair == setOf(SaltFamily.FAST_COMBO_LOCK, SaltFamily.WALLET_PRESSURE) -> return SaltPersonality(
                id = "cedh_overlord",
                titleIt = "Sovrano del Fast Combo",
                subtitleIt = "Accelerazione fulminea e chiusure chirurgiche: qui si gioca per vincere subito.",
                titleEn = "Fast-Combo Overlord",
                subtitleEn = "Lightning mana and surgical finishes: you're here to win fast.",
            )
            pair == setOf(SaltFamily.STAX_TAX, SaltFamily.THEFT_CONTROL) -> return SaltPersonality(
                id = "opportunist_warden",
                titleIt = "Esattore Opportunista",
                subtitleIt = "Prima tassi il tavolo, poi ti appropri di ciò che resta in campo.",
                titleEn = "Opportunist Warden",
                subtitleEn = "First you tax the table, then you claim whatever survives.",
            )
        }

        // Primary single-family personalities
        return when (top1) {
            SaltFamily.LAND_DENIAL -> SaltPersonality(
                id = "earth_scorcher",
                titleIt = "Inceneritore di Terre",
                subtitleIt = "Le terre degli avversari hanno vita molto breve contro questo mazzo.",
                titleEn = "Earth Scorcher",
                subtitleEn = "Opponents' lands live a dangerously short life against this list.",
            )
            SaltFamily.STAX_TAX -> SaltPersonality(
                id = "tax_baron",
                titleIt = "Barone delle Tasse",
                subtitleIt = "\"Paghi 1? Paghi 2?\" — il mantra ufficiale del tuo mazzo.",
                titleEn = "Tax Baron",
                subtitleEn = "\"Pay the 1? Pay the 2?\" — the official anthem of your deck.",
            )
            SaltFamily.EXTRA_TURNS -> SaltPersonality(
                id = "time_lord",
                titleIt = "Signore del Tempo",
                subtitleIt = "Un turno solo a giro non ti basta mai.",
                titleEn = "Time Lord",
                subtitleEn = "One turn per round was never going to be enough for you.",
            )
            SaltFamily.THEFT_CONTROL -> SaltPersonality(
                id = "table_thief",
                titleIt = "Ladro di Tavolo",
                subtitleIt = "Il tuo mazzo scala con il potere dei mazzi degli avversari… perché glieli rubi.",
                titleEn = "Table Thief",
                subtitleEn = "Your deck scales to the power of the pod… because you steal their cards.",
            )
            SaltFamily.HAND_HATE -> SaltPersonality(
                id = "mind_shredder",
                titleIt = "Divoratore di Mani",
                subtitleIt = "Giocare al topdeck dal turno 4 è la tua definizione di divertimento.",
                titleEn = "Mind Shredder",
                subtitleEn = "Topdeck mode by turn 4 is your definition of a good time.",
            )
            SaltFamily.COUNTER_PERMISSION -> SaltPersonality(
                id = "king_of_no",
                titleIt = "Dittatore del 'No'",
                subtitleIt = "Due mana stappati (o zero!) bastano per far tremare l'intero tavolo.",
                titleEn = "Monarch of 'No'",
                subtitleEn = "Two untapped mana (or zero!) is all it takes to freeze the stack.",
            )
            SaltFamily.FAST_COMBO_LOCK -> SaltPersonality(
                id = "lock_architect",
                titleIt = "Architetto della Combo",
                subtitleIt = "Tutto il mazzo converge verso una chiusura improvvisa o un lock totale.",
                titleEn = "Combo Architect",
                subtitleEn = "The entire 99 funnels toward a sudden combo finish or hard lock.",
            )
            SaltFamily.BOARD_WIPE_SPAM -> SaltPersonality(
                id = "board_janitor",
                titleIt = "Spazzino Cosmico",
                subtitleIt = "Nessuna creatura sopravvive più di due giri sul tuo tavolo.",
                titleEn = "Cosmic Janitor",
                subtitleEn = "No creature survives longer than two turn cycles at your table.",
            )
            SaltFamily.INFECT_POISON -> SaltPersonality(
                id = "venom_alchemist",
                titleIt = "Alchimista del Veleno",
                subtitleIt = "40 punti vita? A te bastano 10 segnalini veleno.",
                titleEn = "Venom Alchemist",
                subtitleEn = "40 life totals? You only ever need to count to 10 poison.",
            )
            SaltFamily.CHAOS_GROUP_SLUG -> SaltPersonality(
                id = "chaos_agent",
                titleIt = "Agente del Caos",
                subtitleIt = "Vuoi solo vedere il tavolo bruciare in modo imprevedibile.",
                titleEn = "Chaos Agent",
                subtitleEn = "You just want to watch the game state warp in unpredictable ways.",
            )
            SaltFamily.WALLET_PRESSURE -> SaltPersonality(
                id = "fast_mana_tycoon",
                titleIt = "Magnate del Fast Mana",
                subtitleIt = "Partenze razzo e staple d'élite mettono pressione fin dal turno 1.",
                titleEn = "Fast-Mana Tycoon",
                subtitleEn = "Explosive starts and elite staples put pressure on turn 1.",
            )
        }
    }
}
