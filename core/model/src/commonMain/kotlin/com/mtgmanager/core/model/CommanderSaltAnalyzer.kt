package com.mtgmanager.core.model

import kotlin.math.roundToInt

/**
 * Distinct categories of Commander table frustration ("Salt Families"), inspired by Commander Salt.
 */
enum class SaltFamily(
    val labelIt: String,
    val shortLabelIt: String,
    val descriptionIt: String,
) {
    LAND_DENIAL(
        labelIt = "Distruzione / Blocco Terre",
        shortLabelIt = "Land Denial",
        descriptionIt = "Distruzione di massa delle terre, blocco dello stap o limitazione del mana altrui.",
    ),
    STAX_TAX(
        labelIt = "Stax & Tasse",
        shortLabelIt = "Stax / Tasse",
        descriptionIt = "Tasse continue sulle azioni, restrizioni al lancio e rallentamento forzato del tavolo.",
    ),
    EXTRA_TURNS(
        labelIt = "Turni Extra",
        shortLabelIt = "Turni Extra",
        descriptionIt = "Turni aggiuntivi che allungano i tempi di attesa degli altri giocatori.",
    ),
    THEFT_CONTROL(
        labelIt = "Furto & Controllo",
        shortLabelIt = "Furto",
        descriptionIt = "Prendere il controllo di permanenti, magie o turni degli avversari.",
    ),
    HAND_HATE(
        labelIt = "Scarto & Hand Hate",
        shortLabelIt = "Hand Hate",
        descriptionIt = "Svuotamento delle mani avversarie o blocco della pescata (wheel + lock).",
    ),
    COUNTER_PERMISSION(
        labelIt = "Counter & Permessi",
        shortLabelIt = "Counter",
        descriptionIt = "Alta densità di contromagie, specialmente gratuite o con effetto ruba-mana.",
    ),
    FAST_COMBO_LOCK(
        labelIt = "Combo Veloci & Lock",
        shortLabelIt = "Combo / Lock",
        descriptionIt = "Chiusure istantanee da 2 carte, combo infinite o hard-lock del tavolo.",
    ),
    BOARD_WIPE_SPAM(
        labelIt = "Board Wipe & Reset",
        shortLabelIt = "Board Wipe",
        descriptionIt = "Reset frequenti o asimmetrici del campo di battaglia (esilio globale, rimbalzo unilaterale).",
    ),
    INFECT_POISON(
        labelIt = "Infettare & Veleno",
        shortLabelIt = "Veleno",
        descriptionIt = "Eliminazioni improvvise tramite segnalini veleno / Infect / Toxic.",
    ),
    CHAOS_GROUP_SLUG(
        labelIt = "Caos & Pressione Tavolo",
        shortLabelIt = "Caos / Slug",
        descriptionIt = "Effetti caotici che stravolgono lo stato di gioco o puniscono ogni azione base.",
    ),
    WALLET_PRESSURE(
        labelIt = "Fast Mana & Pressione Budget",
        shortLabelIt = "Fast Mana",
        descriptionIt = "Accelerazione esplosiva nei primi turni e staple di fascia altissima.",
    ),
}

enum class SaltTier(val labelIt: String, val summaryIt: String) {
    LOW("Basso", "Tavolo rilassato: poche o nessuna meccanica frustrante."),
    MODERATE("Moderato", "Qualche carta incisiva, ben gestibile in una partita standard."),
    HIGH("Alto", "Contiene diversi motori fastidiosi o oppressivi: parlatene in Rule 0."),
    EXTREME("Estremo", "Alta concentrazione di stax, lock, MLD o combo letali: ideale per tavoli preparati."),
}

data class SaltPersonality(
    val id: String,
    val titleIt: String,
    val subtitleIt: String,
)

data class SaltyCardContribution(
    val deckCardId: String,
    val scryfallId: String,
    val cardName: String,
    val saltScore: Double,
    val families: List<SaltFamily>,
    val reasonIt: String,
    val imageUriSmall: String?,
)

data class SaltFamilyBreakdown(
    val family: SaltFamily,
    val totalScore: Double,
    val cardCount: Int,
    val cards: List<SaltyCardContribution>,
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
)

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
    )

    private data class CuratedSaltEntry(
        val score: Double,
        val families: List<SaltFamily>,
        val reasonIt: String,
    )

    /**
     * Curated high-signal EDHREC-inspired salt dictionary (0.0 – 4.0 scale).
     * Covers iconic Commander salt drivers so scoring is immediately accurate offline.
     */
    private val CURATED_SALT_CARDS: Map<String, CuratedSaltEntry> = mapOf(
        // Land Denial / MLD
        "armageddon" to CuratedSaltEntry(3.15, listOf(SaltFamily.LAND_DENIAL), "Distruzione di massa di tutte le terre"),
        "ravages of war" to CuratedSaltEntry(3.05, listOf(SaltFamily.LAND_DENIAL, SaltFamily.WALLET_PRESSURE), "Distruzione di massa di tutte le terre"),
        "jokulhaups" to CuratedSaltEntry(3.10, listOf(SaltFamily.LAND_DENIAL, SaltFamily.BOARD_WIPE_SPAM), "Reset totale di terre, creature e artefatti"),
        "obliterate" to CuratedSaltEntry(3.05, listOf(SaltFamily.LAND_DENIAL, SaltFamily.BOARD_WIPE_SPAM), "Reset incontrerabile di terre e campo"),
        "winter orb" to CuratedSaltEntry(3.18, listOf(SaltFamily.LAND_DENIAL, SaltFamily.STAX_TAX), "Blocca lo stap delle terre a tutto il tavolo"),
        "static orb" to CuratedSaltEntry(3.05, listOf(SaltFamily.STAX_TAX, SaltFamily.LAND_DENIAL), "Congela quasi tutti i permanenti del tavolo"),
        "stasis" to CuratedSaltEntry(3.35, listOf(SaltFamily.STAX_TAX, SaltFamily.LAND_DENIAL), "Salta la sottofase di stap di tutti i giocatori"),
        "winter moon" to CuratedSaltEntry(2.55, listOf(SaltFamily.LAND_DENIAL, SaltFamily.STAX_TAX), "Blocca lo stap delle terre non-base"),
        "blood moon" to CuratedSaltEntry(2.60, listOf(SaltFamily.LAND_DENIAL, SaltFamily.STAX_TAX), "Trasforma tutte le terre non-base in Montagne"),
        "back to basics" to CuratedSaltEntry(2.65, listOf(SaltFamily.LAND_DENIAL, SaltFamily.STAX_TAX), "Le terre non-base non stappano"),
        "vorinclex, voice of hunger" to CuratedSaltEntry(2.90, listOf(SaltFamily.LAND_DENIAL, SaltFamily.STAX_TAX), "Raddoppia il tuo mana e blocca le terre altrui"),
        "ruination" to CuratedSaltEntry(2.65, listOf(SaltFamily.LAND_DENIAL), "Distrugge tutte le terre non-base"),
        "strip mine" to CuratedSaltEntry(1.75, listOf(SaltFamily.LAND_DENIAL), "Distruzione terra ripetibile con ricorsione"),
        "cataclysm" to CuratedSaltEntry(2.70, listOf(SaltFamily.LAND_DENIAL, SaltFamily.BOARD_WIPE_SPAM), "Sacrificio globale di terre e permanenti"),
        "sunder" to CuratedSaltEntry(2.85, listOf(SaltFamily.LAND_DENIAL), "Rimbalza tutte le terre in mano"),
        "fall of the thran" to CuratedSaltEntry(2.40, listOf(SaltFamily.LAND_DENIAL), "Distrugge tutte le terre in campo"),
        "harbinger of the seas" to CuratedSaltEntry(2.30, listOf(SaltFamily.LAND_DENIAL, SaltFamily.STAX_TAX), "Trasforma le terre non-base in Isole"),
        "contamination" to CuratedSaltEntry(2.75, listOf(SaltFamily.LAND_DENIAL, SaltFamily.STAX_TAX), "Lock del mana nero sul tavolo"),
        "hokori, dust drinker" to CuratedSaltEntry(2.80, listOf(SaltFamily.LAND_DENIAL, SaltFamily.STAX_TAX), "Winter Orb su creatura"),

        // Stax & Taxes
        "rhystic study" to CuratedSaltEntry(2.75, listOf(SaltFamily.STAX_TAX), "\"Paghi 1?\" — tassa costante e pesca enorme"),
        "smothering tithe" to CuratedSaltEntry(2.40, listOf(SaltFamily.STAX_TAX), "\"Paghi 2?\" — genera valanghe di Tesori"),
        "drannith magistrate" to CuratedSaltEntry(2.90, listOf(SaltFamily.STAX_TAX), "Impedisce agli avversari di lanciare il Comandante"),
        "grand arbiter augustin iv" to CuratedSaltEntry(2.75, listOf(SaltFamily.STAX_TAX), "Tassa +1 su tutte le magie avversarie"),
        "mystic remora" to CuratedSaltEntry(1.65, listOf(SaltFamily.STAX_TAX), "Tassa pesante nei primi turni"),
        "esper sentinel" to CuratedSaltEntry(1.55, listOf(SaltFamily.STAX_TAX), "Tassa precoce sulle magie non-creatura"),
        "orcish bowmasters" to CuratedSaltEntry(2.15, listOf(SaltFamily.STAX_TAX, SaltFamily.CHAOS_GROUP_SLUG), "Punisce ogni pescata extra a velocità istantanea"),
        "trinisphere" to CuratedSaltEntry(2.50, listOf(SaltFamily.STAX_TAX), "Alza il costo minimo di ogni magia a 3"),
        "aura shards" to CuratedSaltEntry(2.35, listOf(SaltFamily.STAX_TAX), "Distruzione ripetibile di artefatti e incantesimi"),
        "grave pact" to CuratedSaltEntry(2.45, listOf(SaltFamily.STAX_TAX, SaltFamily.BOARD_WIPE_SPAM), "Sacrificio forzato continuo delle creature altrui"),
        "dictate of erebos" to CuratedSaltEntry(2.35, listOf(SaltFamily.STAX_TAX, SaltFamily.BOARD_WIPE_SPAM), "Grave Pact con Lampo"),
        "humility" to CuratedSaltEntry(2.95, listOf(SaltFamily.STAX_TAX), "Spegne tutte le abilità di tutte le creature"),
        "smokestack" to CuratedSaltEntry(2.70, listOf(SaltFamily.STAX_TAX), "Stax puro a sacrificio cumulativo"),
        "tangle wire" to CuratedSaltEntry(2.15, listOf(SaltFamily.STAX_TAX), "Tappa permanenti a inizio turno"),
        "nether void" to CuratedSaltEntry(2.95, listOf(SaltFamily.STAX_TAX, SaltFamily.WALLET_PRESSURE), "Tassa +3 su ogni magia lanciata"),
        "the tabernacle at pendrell vale" to CuratedSaltEntry(3.05, listOf(SaltFamily.STAX_TAX, SaltFamily.WALLET_PRESSURE), "Tassa di mantenimento su ogni creatura"),
        "elesh norn, grand cenobite" to CuratedSaltEntry(2.10, listOf(SaltFamily.STAX_TAX, SaltFamily.BOARD_WIPE_SPAM), "Blocca e spazza via le creature piccole avversarie"),
        "elesh norn, mother of machines" to CuratedSaltEntry(2.05, listOf(SaltFamily.STAX_TAX), "Spegne tutti gli ETB avversari"),
        "grand abolisher" to CuratedSaltEntry(1.75, listOf(SaltFamily.STAX_TAX, SaltFamily.FAST_COMBO_LOCK), "Impedisce interazione durante il tuo turno"),
        "collector ouphe" to CuratedSaltEntry(1.90, listOf(SaltFamily.STAX_TAX), "Spegne tutti gli artefatti al tavolo"),
        "null rod" to CuratedSaltEntry(1.95, listOf(SaltFamily.STAX_TAX), "Spegne tutte le abilità attivate degli artefatti"),
        "rule of law" to CuratedSaltEntry(1.95, listOf(SaltFamily.STAX_TAX), "Limita a 1 magia per turno"),
        "deafening silence" to CuratedSaltEntry(1.80, listOf(SaltFamily.STAX_TAX), "Limita a 1 magia non-creatura per turno"),
        "archon of emeria" to CuratedSaltEntry(1.90, listOf(SaltFamily.STAX_TAX, SaltFamily.LAND_DENIAL), "1 magia per turno + terre non-base tappate"),
        "teferi, time raveler" to CuratedSaltEntry(2.30, listOf(SaltFamily.STAX_TAX, SaltFamily.COUNTER_PERMISSION), "Impedisce agli avversari di giocare a velocità istantanea"),
        "lavinia, azorius renegade" to CuratedSaltEntry(1.95, listOf(SaltFamily.STAX_TAX, SaltFamily.FAST_COMBO_LOCK), "Neutralizza magie gratis e accelerazioni"),
        "void winnower" to CuratedSaltEntry(2.35, listOf(SaltFamily.STAX_TAX), "Gli avversari non possono lanciare magie di costo pari"),

        // Extra Turns
        "expropriate" to CuratedSaltEntry(3.15, listOf(SaltFamily.EXTRA_TURNS, SaltFamily.THEFT_CONTROL), "Turni extra multipli o furto di permanenti"),
        "time stretch" to CuratedSaltEntry(2.45, listOf(SaltFamily.EXTRA_TURNS), "Due turni extra di fila"),
        "nexus of fate" to CuratedSaltEntry(2.40, listOf(SaltFamily.EXTRA_TURNS, SaltFamily.FAST_COMBO_LOCK), "Turno extra istantaneo riciclabile all'infinito"),
        "time warp" to CuratedSaltEntry(2.05, listOf(SaltFamily.EXTRA_TURNS), "Turno extra facilmente riciclabile"),
        "temporal manipulation" to CuratedSaltEntry(2.05, listOf(SaltFamily.EXTRA_TURNS), "Turno extra a costo 5"),
        "capture of jingzhou" to CuratedSaltEntry(2.05, listOf(SaltFamily.EXTRA_TURNS), "Turno extra a costo 5"),
        "extra turns" to CuratedSaltEntry(1.95, listOf(SaltFamily.EXTRA_TURNS), "Turno aggiuntivo"),
        "alrund's epiphany" to CuratedSaltEntry(1.80, listOf(SaltFamily.EXTRA_TURNS), "Turno extra con pedine"),
        "beacon of tomorrows" to CuratedSaltEntry(2.00, listOf(SaltFamily.EXTRA_TURNS), "Turno extra che si rimescola nel grimorio"),
        "time sieve" to CuratedSaltEntry(2.45, listOf(SaltFamily.EXTRA_TURNS, SaltFamily.FAST_COMBO_LOCK), "Facile motore di turni infiniti"),

        // Theft & Control
        "tergrid, god of fright" to CuratedSaltEntry(3.30, listOf(SaltFamily.THEFT_CONTROL, SaltFamily.HAND_HATE), "Ruba tutto ciò che gli avversari scartano o sacrificano"),
        "opposition agent" to CuratedSaltEntry(2.75, listOf(SaltFamily.THEFT_CONTROL, SaltFamily.STAX_TAX), "Ruba i tutori avversari con Lampo"),
        "agent of treachery" to CuratedSaltEntry(2.35, listOf(SaltFamily.THEFT_CONTROL), "Ruba qualsiasi permanente in modo definitivo"),
        "gilded drake" to CuratedSaltEntry(2.35, listOf(SaltFamily.THEFT_CONTROL, SaltFamily.WALLET_PRESSURE), "Ruba il Comandante avversario a costo 2"),
        "mindslaver" to CuratedSaltEntry(2.75, listOf(SaltFamily.THEFT_CONTROL, SaltFamily.FAST_COMBO_LOCK), "Controlla il turno di un altro giocatore"),
        "emrakul, the promised end" to CuratedSaltEntry(2.55, listOf(SaltFamily.THEFT_CONTROL), "Prende il controllo del prossimo turno avversario"),
        "sen triplets" to CuratedSaltEntry(2.85, listOf(SaltFamily.THEFT_CONTROL, SaltFamily.HAND_HATE), "Gioca direttamente dalla mano avversaria"),
        "bribery" to CuratedSaltEntry(2.20, listOf(SaltFamily.THEFT_CONTROL), "Cerca e ruba la migliore creatura del mazzo avversario"),
        "dauthi voidwalker" to CuratedSaltEntry(1.95, listOf(SaltFamily.THEFT_CONTROL, SaltFamily.STAX_TAX), "Esilia i cimiteri altrui e lancia gratis le loro carte"),
        "etali, primal conqueror" to CuratedSaltEntry(2.05, listOf(SaltFamily.THEFT_CONTROL, SaltFamily.INFECT_POISON), "Lancia gratis magie da tutti i mazzi e chiude di veleno"),
        "ragavan, nimble pilferer" to CuratedSaltEntry(1.85, listOf(SaltFamily.THEFT_CONTROL, SaltFamily.WALLET_PRESSURE), "Accelerazione e furto dal turno 1"),
        "toxrill, the corrosive" to CuratedSaltEntry(2.80, listOf(SaltFamily.BOARD_WIPE_SPAM, SaltFamily.STAX_TAX), "Svuota continuamente le creature di tutto il tavolo"),

        // Hand Hate
        "jin-gitaxias, core augur" to CuratedSaltEntry(2.90, listOf(SaltFamily.HAND_HATE, SaltFamily.STAX_TAX), "Riduce a zero la mano degli avversari"),
        "jin-gitaxias, progress tyrant" to CuratedSaltEntry(2.40, listOf(SaltFamily.COUNTER_PERMISSION, SaltFamily.STAX_TAX), "Neutralizza la prima magia avversaria ogni turno"),
        "narset, parter of veils" to CuratedSaltEntry(2.45, listOf(SaltFamily.HAND_HATE, SaltFamily.STAX_TAX), "Impedisce di pescare più di una carta a turno"),
        "notion thief" to CuratedSaltEntry(2.45, listOf(SaltFamily.HAND_HATE, SaltFamily.THEFT_CONTROL), "Ruba tutte le pescate extra degli avversari"),
        "sire of insanity" to CuratedSaltEntry(2.55, listOf(SaltFamily.HAND_HATE), "Svuota le mani di tutti a ogni fine turno"),
        "mindslicer" to CuratedSaltEntry(2.35, listOf(SaltFamily.HAND_HATE), "Fa scartare l'intera mano a tutto il tavolo"),
        "oppression" to CuratedSaltEntry(2.25, listOf(SaltFamily.HAND_HATE, SaltFamily.STAX_TAX), "Costringe a scartare a ogni magia giocata"),
        "tinybones, trinket thief" to CuratedSaltEntry(2.05, listOf(SaltFamily.HAND_HATE), "Strategia focalizzata sullo scarto continuo"),
        "sheoldred, the apocalypse" to CuratedSaltEntry(2.20, listOf(SaltFamily.CHAOS_GROUP_SLUG, SaltFamily.WALLET_PRESSURE), "Punisce pesantemente ogni carta pescata"),

        // Counter & Permission
        "fierce guardianship" to CuratedSaltEntry(2.30, listOf(SaltFamily.COUNTER_PERMISSION, SaltFamily.WALLET_PRESSURE), "Contromagia gratuita con il Comandante in campo"),
        "force of will" to CuratedSaltEntry(2.20, listOf(SaltFamily.COUNTER_PERMISSION, SaltFamily.WALLET_PRESSURE), "Contromagia gratuita a velocità istantanea"),
        "force of negation" to CuratedSaltEntry(1.95, listOf(SaltFamily.COUNTER_PERMISSION, SaltFamily.WALLET_PRESSURE), "Contromagia gratuita difensiva"),
        "mana drain" to CuratedSaltEntry(2.35, listOf(SaltFamily.COUNTER_PERMISSION, SaltFamily.WALLET_PRESSURE), "Counter che trasforma la magia altrui in mana"),
        "deflecting swat" to CuratedSaltEntry(2.05, listOf(SaltFamily.COUNTER_PERMISSION, SaltFamily.WALLET_PRESSURE), "Deviazione gratuita di magie e abilità"),
        "pact of negation" to CuratedSaltEntry(1.85, listOf(SaltFamily.COUNTER_PERMISSION, SaltFamily.FAST_COMBO_LOCK), "Protezione gratuita per chiudere di combo"),

        // Fast Combo & Locks
        "thassa's oracle" to CuratedSaltEntry(3.10, listOf(SaltFamily.FAST_COMBO_LOCK), "Wincon immediata più efficiente del formato"),
        "demonic consultation" to CuratedSaltEntry(2.75, listOf(SaltFamily.FAST_COMBO_LOCK), "Combo letale a 2 carte con Thassa's Oracle"),
        "tainted pact" to CuratedSaltEntry(2.40, listOf(SaltFamily.FAST_COMBO_LOCK), "Tutore istantaneo e pezzo combo con Thassa's Oracle"),
        "underworld breach" to CuratedSaltEntry(2.65, listOf(SaltFamily.FAST_COMBO_LOCK), "Motore di chiusura Storm/Combo esplosivo"),
        "ad nauseam" to CuratedSaltEntry(2.55, listOf(SaltFamily.FAST_COMBO_LOCK), "Pesca decine di carte per vincere istantaneamente"),
        "food chain" to CuratedSaltEntry(2.40, listOf(SaltFamily.FAST_COMBO_LOCK), "Motore di mana infinito da combo"),
        "isochron scepter" to CuratedSaltEntry(2.15, listOf(SaltFamily.FAST_COMBO_LOCK), "Combo facile con Dramatic Reversal"),
        "bolas's citadel" to CuratedSaltEntry(2.25, listOf(SaltFamily.FAST_COMBO_LOCK), "Lancia enormi catene di magie dalla cima del grimorio"),
        "craterhoof behemoth" to CuratedSaltEntry(1.75, listOf(SaltFamily.FAST_COMBO_LOCK), "Chiusura improvvisa per tutto il tavolo"),
        "exquisite blood" to CuratedSaltEntry(2.25, listOf(SaltFamily.FAST_COMBO_LOCK), "Combo infinita a 2 carte con effetti di drain"),
        "sanguine bond" to CuratedSaltEntry(1.85, listOf(SaltFamily.FAST_COMBO_LOCK), "Pezzo classico di combo infinita drain"),
        "kiki-jiki, mirror breaker" to CuratedSaltEntry(2.00, listOf(SaltFamily.FAST_COMBO_LOCK), "Chiusura combo immediata a 2 carte"),
        "helio, sun-crowned" to CuratedSaltEntry(2.00, listOf(SaltFamily.FAST_COMBO_LOCK), "Combo infinita con Walking Ballista"),
        "heliod, sun-crowned" to CuratedSaltEntry(2.00, listOf(SaltFamily.FAST_COMBO_LOCK), "Combo infinita a 2 carte con Walking Ballista"),
        "walking ballista" to CuratedSaltEntry(1.90, listOf(SaltFamily.FAST_COMBO_LOCK), "Outlet universale per mana infinito"),
        "knowledge pool" to CuratedSaltEntry(2.45, listOf(SaltFamily.FAST_COMBO_LOCK, SaltFamily.CHAOS_GROUP_SLUG), "Hard-lock immediato con Drannith/Teferi/Lavinia"),
        "possibility storm" to CuratedSaltEntry(2.50, listOf(SaltFamily.CHAOS_GROUP_SLUG, SaltFamily.FAST_COMBO_LOCK), "Caos estremo e hard-lock con effetti Rule of Law"),

        // Board Wipes
        "cyclonic rift" to CuratedSaltEntry(2.75, listOf(SaltFamily.BOARD_WIPE_SPAM), "Rimbalzo unilaterale a velocità istantanea"),
        "farewell" to CuratedSaltEntry(2.55, listOf(SaltFamily.BOARD_WIPE_SPAM), "Esilia fino a 4 categorie di permanenti/cimiteri"),
        "toxic deluge" to CuratedSaltEntry(1.75, listOf(SaltFamily.BOARD_WIPE_SPAM), "Wipe a costo 3 che supera Indistruttibile"),
        "worldfire" to CuratedSaltEntry(2.85, listOf(SaltFamily.BOARD_WIPE_SPAM, SaltFamily.LAND_DENIAL), "Azzera punti vita, mani e l'intero campo"),
        "devastation" to CuratedSaltEntry(2.75, listOf(SaltFamily.LAND_DENIAL, SaltFamily.BOARD_WIPE_SPAM), "Distrugge tutte le creature e le terre"),

        // Infect & Poison
        "triumph of the hordes" to CuratedSaltEntry(2.45, listOf(SaltFamily.INFECT_POISON), "Chiude all'improvviso con 10 segnalini veleno"),
        "blightsteel colossus" to CuratedSaltEntry(2.40, listOf(SaltFamily.INFECT_POISON), "Eliminazione in un solo colpo con Infect 11"),
        "skithiryx, the blight dragon" to CuratedSaltEntry(2.25, listOf(SaltFamily.INFECT_POISON), "Drago volare/rapidità con Infettare"),
        "grafted exoskeleton" to CuratedSaltEntry(2.10, listOf(SaltFamily.INFECT_POISON), "Trasforma il Comandante in kill da veleno"),
        "tainted strike" to CuratedSaltEntry(2.15, listOf(SaltFamily.INFECT_POISON), "Kill istantanea a sorpresa con veleno"),

        // Chaos & Group Slug
        "warp world" to CuratedSaltEntry(2.60, listOf(SaltFamily.CHAOS_GROUP_SLUG), "Rimescola e riassegna tutto il tavolo in modo caotico"),
        "scrambleverse" to CuratedSaltEntry(2.85, listOf(SaltFamily.CHAOS_GROUP_SLUG, SaltFamily.THEFT_CONTROL), "Ridistribuisce casualmente tutti i permanenti"),
        "thieves' auction" to CuratedSaltEntry(2.90, listOf(SaltFamily.CHAOS_GROUP_SLUG, SaltFamily.THEFT_CONTROL), "Asta lunghissima di tutti i permanenti in gioco"),
        "grip of chaos" to CuratedSaltEntry(2.30, listOf(SaltFamily.CHAOS_GROUP_SLUG), "Bersagli casuali su ogni magia e abilità"),
        "nekusar, the mindrazer" to CuratedSaltEntry(1.90, listOf(SaltFamily.CHAOS_GROUP_SLUG, SaltFamily.HAND_HATE), "Punisce ogni pescata con wheel continui"),
        "zo-zu the punisher" to CuratedSaltEntry(1.95, listOf(SaltFamily.CHAOS_GROUP_SLUG, SaltFamily.LAND_DENIAL), "Punisce ogni terra giocata"),

        // Wallet Pressure / Fast Mana / Mega Staples
        "the one ring" to CuratedSaltEntry(2.45, listOf(SaltFamily.WALLET_PRESSURE, SaltFamily.STAX_TAX), "Protezione da tutto + motore di pesca imbattibile"),
        "gaea's cradle" to CuratedSaltEntry(2.50, listOf(SaltFamily.WALLET_PRESSURE), "Terra esplosiva di altissimo valore"),
        "mox diamond" to CuratedSaltEntry(2.25, listOf(SaltFamily.WALLET_PRESSURE), "Fast mana permanente a costo 0"),
        "chrome mox" to CuratedSaltEntry(2.05, listOf(SaltFamily.WALLET_PRESSURE), "Fast mana permanente a costo 0"),
        "ancient tomb" to CuratedSaltEntry(2.00, listOf(SaltFamily.WALLET_PRESSURE), "Terra da 2 mana dal turno 1"),
        "mana vault" to CuratedSaltEntry(2.05, listOf(SaltFamily.WALLET_PRESSURE), "Accelerazione esplosiva +2 mana a costo 1"),
        "grim monolith" to CuratedSaltEntry(2.05, listOf(SaltFamily.WALLET_PRESSURE), "Fast mana esplosivo"),
        "lion's eye diamond" to CuratedSaltEntry(2.20, listOf(SaltFamily.WALLET_PRESSURE, SaltFamily.FAST_COMBO_LOCK), "Fast mana chiave per combo Breach"),
        "serra's sanctum" to CuratedSaltEntry(2.05, listOf(SaltFamily.WALLET_PRESSURE), "Terra esplosiva da incantesimi"),
        "demonic tutor" to CuratedSaltEntry(1.70, listOf(SaltFamily.WALLET_PRESSURE, SaltFamily.FAST_COMBO_LOCK), "Tutore universale più forte del formato"),
        "vampiric tutor" to CuratedSaltEntry(1.80, listOf(SaltFamily.WALLET_PRESSURE, SaltFamily.FAST_COMBO_LOCK), "Tutore istantaneo a costo 1"),
        "imperial seal" to CuratedSaltEntry(1.85, listOf(SaltFamily.WALLET_PRESSURE, SaltFamily.FAST_COMBO_LOCK), "Tutore a costo 1 di fascia cEDH"),
        "mystical tutor" to CuratedSaltEntry(1.45, listOf(SaltFamily.FAST_COMBO_LOCK), "Tutore istantaneo a costo 1"),
        "urza, lord high artificer" to CuratedSaltEntry(2.60, listOf(SaltFamily.STAX_TAX, SaltFamily.FAST_COMBO_LOCK), "Trasforma ogni artefatto in Mox Sapphire e rompe la simmetria stax"),
        "koma, cosmos serpent" to CuratedSaltEntry(2.25, listOf(SaltFamily.STAX_TAX), "Incontrerabile, genera serpenti ogni mantenimento e tappa permanenti"),
        "edgar markov" to CuratedSaltEntry(2.15, listOf(SaltFamily.WALLET_PRESSURE), "Eminenza: genera valore gratuito dalla zona di comando"),
        "yuriko, the tiger's shadow" to CuratedSaltEntry(2.40, listOf(SaltFamily.CHAOS_GROUP_SLUG), "Aggira la tassa del Comandante e drena tutto il tavolo"),
        "atraxa, praetors' voice" to CuratedSaltEntry(1.90, listOf(SaltFamily.INFECT_POISON), "Proliferazione costante su veleno e planeswalker"),
        "korvold, fae-cursed king" to CuratedSaltEntry(2.10, listOf(SaltFamily.FAST_COMBO_LOCK), "Motore di pesca e chiusura esplosivo"),
        "winota, joiner of forces" to CuratedSaltEntry(2.45, listOf(SaltFamily.STAX_TAX, SaltFamily.FAST_COMBO_LOCK), "Esplosività estrema dal turno 3–4 con pezzi stax"),
        "najeela, the blade-blossom" to CuratedSaltEntry(2.35, listOf(SaltFamily.FAST_COMBO_LOCK), "Combo facili a 2 carte per fasi di combattimento infinite"),
    )

    fun analyze(
        cards: List<DeckCardView>,
        bracketAnalysis: CommanderDeckAnalysis? = null,
        edhrecCommanderSalt: Double? = null,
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
            val reasons = mutableListOf<String>()
            var score = 0.0

            if (curated != null) {
                score = curated.score
                families += curated.families
                reasons += curated.reasonIt
            } else {
                // Offline Oracle-text heuristics for non-curated cards (handles brand new sets seamlessly!)
                if (CommanderBracketKnowledge.isMassLandDenial(card.cardName) ||
                    oracleLower.contains("destroy all lands") ||
                    oracleLower.contains("each player sacrifices all lands")
                ) {
                    score = maxOf(score, 2.50)
                    families += SaltFamily.LAND_DENIAL
                    reasons += "Effetto di Mass Land Denial"
                }
                if (CommanderBracketKnowledge.isExtraTurn(card.cardName) ||
                    oracleLower.contains("take an extra turn")
                ) {
                    score = maxOf(score, 1.85)
                    families += SaltFamily.EXTRA_TURNS
                    reasons += "Concede un turno extra"
                }
                if (oracleLower.contains("gain control of target") || oracleLower.contains("control target player during their next turn")) {
                    score = maxOf(score, 1.45)
                    families += SaltFamily.THEFT_CONTROL
                    reasons += "Prende il controllo di risorse avversarie"
                }
                if (oracleLower.contains("each opponent discards") || oracleLower.contains("players can't draw more than")) {
                    score = maxOf(score, 1.35)
                    families += SaltFamily.HAND_HATE
                    reasons += "Limita mano o pescata degli avversari"
                }
                if (oracleLower.contains("opponents can't cast") || oracleLower.contains("spells your opponents cast cost") ||
                    oracleLower.contains("don't untap during their controllers' untap steps")
                ) {
                    score = maxOf(score, 1.55)
                    families += SaltFamily.STAX_TAX
                    reasons += "Effetto stax / tassa sugli avversari"
                }
                if (oracleLower.contains("infect") || oracleLower.contains("poison counter") || oracleLower.contains("toxic ")) {
                    score = maxOf(score, 1.15)
                    families += SaltFamily.INFECT_POISON
                    reasons += "Strategia veleno / Infect"
                }
                if (oracleLower.contains("counter target") && card.cmc <= 2.0) {
                    score = maxOf(score, 0.85)
                    families += SaltFamily.COUNTER_PERMISSION
                    reasons += "Contromagia efficiente a basso costo"
                }
                if (isBoardWipeText(oracleLower) && oracleLower.contains("exile all")) {
                    score = maxOf(score, 1.35)
                    families += SaltFamily.BOARD_WIPE_SPAM
                    reasons += "Rimozione globale con esilio"
                }
                if (CommanderBracketKnowledge.isPermanentFastMana(card.cardName)) {
                    score = maxOf(score, 1.95)
                    families += SaltFamily.WALLET_PRESSURE
                    reasons += "Permanent Fast Mana (pilastro WotC)"
                } else if (CommanderBracketKnowledge.isGameChanger(card.cardName)) {
                    score = maxOf(score, 1.75)
                    families += SaltFamily.WALLET_PRESSURE
                    reasons += "Carta nella lista Game Changers WotC"
                }
            }

            // Boost score for cards participating in detected Spellbook 2-card combos or hard locks
            if (nameLower in lockComboCardNamesLower) {
                score = (score + 0.85).coerceAtMost(4.0)
                families += SaltFamily.FAST_COMBO_LOCK
                if (reasons.isEmpty()) reasons += "Parte di un hard-lock rilevato nel mazzo"
            } else if (nameLower in twoCardComboNamesLower) {
                score = (score + 0.65).coerceAtMost(4.0)
                families += SaltFamily.FAST_COMBO_LOCK
                if (reasons.isEmpty()) reasons += "Parte di una combo da 2 carte"
            } else if (nameLower in comboCardNamesLower && score == 0.0) {
                score = 0.70
                families += SaltFamily.FAST_COMBO_LOCK
                reasons += "Pezzo di combo presente nel mazzo"
            }

            // High-budget staple pressure (> €45 unit price for non-basic cards)
            val price = card.unitPrice ?: 0.0
            if (!card.isBasicLand && price >= 45.0 && SaltFamily.WALLET_PRESSURE !in families) {
                val walletBump = if (price >= 150.0) 0.75 else 0.45
                score = (score + walletBump).coerceAtMost(4.0)
                families += SaltFamily.WALLET_PRESSURE
                if (reasons.isEmpty()) reasons += "Staple ad alto valore economico"
            }

            // Commander EDHREC live salt signal if available and higher than offline estimate
            if (card.entry.board == DeckBoard.COMMANDER && edhrecCommanderSalt != null && edhrecCommanderSalt >= 0.8) {
                if (edhrecCommanderSalt > score) {
                    score = edhrecCommanderSalt.coerceAtMost(4.0)
                    if (families.isEmpty()) {
                        families += if (typeLower.contains("creature")) SaltFamily.CHAOS_GROUP_SLUG else SaltFamily.STAX_TAX
                    }
                    if (reasons.isEmpty()) reasons += "Comandante noto ad alto Salt Score su EDHREC"
                }
            }

            if (score >= 0.60 && families.isNotEmpty()) {
                contributions += SaltyCardContribution(
                    deckCardId = card.entry.id,
                    scryfallId = card.entry.scryfallId,
                    cardName = card.cardName,
                    saltScore = (score * 100.0).roundToInt() / 100.0,
                    families = families.toList(),
                    reasonIt = reasons.firstOrNull() ?: families.first().labelIt,
                    imageUriSmall = card.imageUriSmall,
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

        return DeckSaltReport(
            totalSaltScore = totalSalt,
            averageSaltScore = avgSalt,
            tier = tier,
            personality = personality,
            loudestCard = sortedContributions.firstOrNull(),
            topSaltyCards = sortedContributions.take(5),
            familyBreakdowns = familyBreakdowns,
            saltyCardCount = sortedContributions.size,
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
            )
        }
        if (totalSalt < 13.0 && breakdowns.first().totalScore < 4.5) {
            return SaltPersonality(
                id = "gentleman_commander",
                titleIt = "Gentiluomo del Tavolo",
                subtitleIt = "Qualche risposta incisiva ma sempre nello spirito del Commander classico.",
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
            )
            pair == setOf(SaltFamily.STAX_TAX, SaltFamily.COUNTER_PERMISSION) -> return SaltPersonality(
                id = "azorius_tyrant",
                titleIt = "Tiranno Azorius",
                subtitleIt = "Tasse continue e risposte gratuite: nessuno gioca senza il tuo permesso.",
            )
            pair == setOf(SaltFamily.STAX_TAX, SaltFamily.LAND_DENIAL) -> return SaltPersonality(
                id = "frozen_wasteland",
                titleIt = "Signore del Gelo",
                subtitleIt = "Terre bloccate e tasse opprimenti: il mana diventa un bene di lusso.",
            )
            pair == setOf(SaltFamily.THEFT_CONTROL, SaltFamily.HAND_HATE) -> return SaltPersonality(
                id = "dimir_nightmare",
                titleIt = "Incubo Dimir",
                subtitleIt = "Le carte degli altri stanno molto meglio nella tua mano e sul tuo campo.",
            )
            pair == setOf(SaltFamily.EXTRA_TURNS, SaltFamily.FAST_COMBO_LOCK) -> return SaltPersonality(
                id = "solitaire_mage",
                titleIt = "Maestro del Solitario",
                subtitleIt = "Quando parte il tuo turno, gli altri possono andare a prendere un caffè.",
            )
            pair == setOf(SaltFamily.LAND_DENIAL, SaltFamily.BOARD_WIPE_SPAM) -> return SaltPersonality(
                id = "scorched_apocalypse",
                titleIt = "Araldo dell'Apocalisse",
                subtitleIt = "Ricominciare la partita da zero al turno 7 è la tua passione.",
            )
            pair == setOf(SaltFamily.FAST_COMBO_LOCK, SaltFamily.WALLET_PRESSURE) -> return SaltPersonality(
                id = "cedh_overlord",
                titleIt = "Sovrano del Fast Combo",
                subtitleIt = "Accelerazione fulminea e chiusure chirurgiche: qui si gioca per vincere subito.",
            )
            pair == setOf(SaltFamily.STAX_TAX, SaltFamily.THEFT_CONTROL) -> return SaltPersonality(
                id = "opportunist_warden",
                titleIt = "Esattore Opportunista",
                subtitleIt = "Prima tassi il tavolo, poi ti appropri di ciò che resta in campo.",
            )
        }

        // Primary single-family personalities
        return when (top1) {
            SaltFamily.LAND_DENIAL -> SaltPersonality(
                id = "earth_scorcher",
                titleIt = "Inceneritore di Terre",
                subtitleIt = "Le terre degli avversari hanno vita molto breve contro questo mazzo.",
            )
            SaltFamily.STAX_TAX -> SaltPersonality(
                id = "tax_baron",
                titleIt = "Barone delle Tasse",
                subtitleIt = "\"Paghi 1? Paghi 2?\" — il mantra ufficiale del tuo mazzo.",
            )
            SaltFamily.EXTRA_TURNS -> SaltPersonality(
                id = "time_lord",
                titleIt = "Signore del Tempo",
                subtitleIt = "Un turno solo a giro non ti basta mai.",
            )
            SaltFamily.THEFT_CONTROL -> SaltPersonality(
                id = "table_thief",
                titleIt = "Ladro di Tavolo",
                subtitleIt = "Il tuo mazzo scala con il potere dei mazzi degli avversari… perché glieli rubi.",
            )
            SaltFamily.HAND_HATE -> SaltPersonality(
                id = "mind_shredder",
                titleIt = "Divoratore di Mani",
                subtitleIt = "Giocare al topdeck dal turno 4 è la tua definizione di divertimento.",
            )
            SaltFamily.COUNTER_PERMISSION -> SaltPersonality(
                id = "king_of_no",
                titleIt = "Dittatore del 'No'",
                subtitleIt = "Due mana stappati (o zero!) bastano per far tremare l'intero tavolo.",
            )
            SaltFamily.FAST_COMBO_LOCK -> SaltPersonality(
                id = "lock_architect",
                titleIt = "Architetto della Combo",
                subtitleIt = "Tutto il mazzo converge verso una chiusura improvvisa o un lock totale.",
            )
            SaltFamily.BOARD_WIPE_SPAM -> SaltPersonality(
                id = "board_janitor",
                titleIt = "Spazzino Cosmico",
                subtitleIt = "Nessuna creatura sopravvive più di due giri sul tuo tavolo.",
            )
            SaltFamily.INFECT_POISON -> SaltPersonality(
                id = "venom_alchemist",
                titleIt = "Alchimista del Veleno",
                subtitleIt = "40 punti vita? A te bastano 10 segnalini veleno.",
            )
            SaltFamily.CHAOS_GROUP_SLUG -> SaltPersonality(
                id = "chaos_agent",
                titleIt = "Agente del Caos",
                subtitleIt = "Vuoi solo vedere il tavolo bruciare in modo imprevedibile.",
            )
            SaltFamily.WALLET_PRESSURE -> SaltPersonality(
                id = "fast_mana_tycoon",
                titleIt = "Magnate del Fast Mana",
                subtitleIt = "Partenze razzo e staple d'élite mettono pressione fin dal turno 1.",
            )
        }
    }
}
