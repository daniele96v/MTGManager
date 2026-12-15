package com.mtgmanager.core.model

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/**
 * Official WotC Commander Bracket levels (Oct 21, 2025 Beta Update) as surfaced by ManaBox 4.4.0
 * and Commander Spellbook (`/estimate-bracket`).
 */
@Serializable
enum class CommanderBracket(
    val level: Int,
    val shortBadge: String,
    val nameEn: String,
    val labelIt: String,
    val turnExpectationIt: String,
    val summaryIt: String,
) {
    EXHIBITION(
        level = 1,
        shortBadge = "B1",
        nameEn = "Exhibition",
        labelIt = "Bracket 1 · Esibizione",
        turnExpectationIt = "9+ turni",
        summaryIt = "Mazzi ultra-casual e tematici: 0 Game Changers, nessuna Mass Land Denial, nessun turno extra a catena e nessuna combo da 2 carte.",
    ),
    CORE(
        level = 2,
        shortBadge = "B2",
        nameEn = "Core",
        labelIt = "Bracket 2 · Core / Base",
        turnExpectationIt = "8+ turni",
        summaryIt = "Esperienza Commander bilanciata (livello Precon moderno): 0 Game Changers, 0 Mass Land Denial, 0 combo infinite da 2 carte.",
    ),
    UPGRADED(
        level = 3,
        shortBadge = "B3",
        nameEn = "Upgraded",
        labelIt = "Bracket 3 · Potenziato",
        turnExpectationIt = "6+ turni",
        summaryIt = "Mazzi sinergici potenziati: fino a 3 Game Changers, nessuna Mass Land Denial, eventuali combo da 2 carte solo in late-game.",
    ),
    OPTIMIZED(
        level = 4,
        shortBadge = "B4",
        nameEn = "Optimized",
        labelIt = "Bracket 4 · Ottimizzato",
        turnExpectationIt = "4+ turni",
        summaryIt = "Alta potenza senza restrizioni: 4+ Game Changers, Mass Land Denial, turni extra a catena o combo da 2 carte veloci.",
    ),
    CEDH(
        level = 5,
        shortBadge = "B5",
        nameEn = "cEDH",
        labelIt = "Bracket 5 · cEDH",
        turnExpectationIt = "1–4 turni",
        summaryIt = "Commander competitivo costruito specificamente per il metagame cEDH (intento massimo).",
    );

    companion object {
        /**
         * Maps Commander Spellbook `BracketTagEnum` single-letter codes:
         * `E` (Exhibition) -> B1
         * `C` (Core) / `O` (Oddball) -> B2
         * `P` (Powerful) / `S` (Spicy) -> B3
         * `R` (Ruthless) / `B` (Banned) -> B4
         */
        fun fromSpellbookTag(tag: String?): CommanderBracket? = when (tag?.trim()?.uppercase()) {
            "E" -> EXHIBITION
            "C", "O" -> CORE
            "P", "S" -> UPGRADED
            "R", "B" -> OPTIMIZED
            else -> null
        }

        fun spellbookTagLabelIt(tag: String?): String? = when (tag?.trim()?.uppercase()) {
            "E" -> "Exhibition (B1)"
            "C" -> "Core (B2)"
            "O" -> "Oddball (B2)"
            "P" -> "Powerful (B3)"
            "S" -> "Spicy (B3)"
            "R" -> "Ruthless (B4)"
            "B" -> "Contiene carte bandite"
            else -> null
        }
    }
}

@Serializable
enum class BracketCardCategory(val labelIt: String, val subtitleIt: String) {
    GAME_CHANGER(
        labelIt = "Game Changers",
        subtitleIt = "Lista ufficiale WotC di carte ad altissimo impatto in Commander",
    ),
    MASS_LAND_DENIAL(
        labelIt = "Mass Land Denial",
        subtitleIt = "Distruzione di massa o blocco prolungato delle terre",
    ),
    EXTRA_TURNS(
        labelIt = "Turni Extra",
        subtitleIt = "Carte che concedono turni aggiuntivi (critiche se concatenabili)",
    ),
    TWO_CARD_COMBO(
        labelIt = "Combo da 2 Carte",
        subtitleIt = "Interazioni da 2 carte che generano loop infiniti o vittoria immediata",
    ),
    NONLAND_TUTOR(
        labelIt = "Tutori Non-Terra",
        subtitleIt = "Carte che cercano pezzi chiave nel grimorio aumentando la consistenza",
    ),
    BANNED(
        labelIt = "Carte Bandite",
        subtitleIt = "Carte non legali nella banlist ufficiale di Commander",
    ),
}

@Serializable
data class DeckComboModel(
    val id: String,
    val cardNames: List<String>,
    val cardImageUrls: Map<String, String?> = emptyMap(),
    val manaNeeded: String = "",
    val manaValueNeeded: Int = 0,
    val prerequisites: String? = null,
    val steps: String = "",
    val results: List<String> = emptyList(),
    val bracketTag: String? = null,
    val isTwoCard: Boolean = false,
    val speed: Int? = null,
    val isMassLandDenial: Boolean = false,
    val isExtraTurn: Boolean = false,
    val isLock: Boolean = false,
    val salt: Double? = null,
    val popularity: Int = 0,
    val isAlmostIncluded: Boolean = false,
    val missingCardNames: List<String> = emptyList(),
) {
    val spellbookUrl: String?
        get() = id.takeIf { it.isNotBlank() && !it.startsWith("offline-") }
            ?.let { "https://commanderspellbook.com/combo/$it/" }
}

@Serializable
data class CommanderDeckAnalysis(
    val calculatedBracket: CommanderBracket,
    val spellbookBracketTag: String? = null,
    val isFromOnlineSpellbook: Boolean = false,
    val gameChangers: List<String> = emptyList(),
    val massLandDenial: List<String> = emptyList(),
    val extraTurns: List<String> = emptyList(),
    val nonlandTutors: List<String> = emptyList(),
    val bannedCards: List<String> = emptyList(),
    val twoCardCombos: List<DeckComboModel> = emptyList(),
    val includedCombos: List<DeckComboModel> = emptyList(),
    val almostIncludedCombos: List<DeckComboModel> = emptyList(),
    val averageComboSalt: Double? = null,
    val reasonsIt: List<String> = emptyList(),
    val analyzedAtMillis: Long = 0L,
    val onlineError: String? = null,
) {
    val totalFlaggedCardsCount: Int
        get() = gameChangers.size + massLandDenial.size + extraTurns.size + nonlandTutors.size + bannedCards.size

    val formattedAverageSalt: String?
        get() = averageComboSalt?.let {
            val rounded = (it * 100.0).roundToInt() / 100.0
            rounded.toString()
        }
}

/**
 * Curated offline Commander Bracket & iconic 2-card combo reference sets, mirroring ManaBox 4.4.0's
 * 5-category model (`game_changer`, `mass_land_denial`, `extra_turns`, `two_card_infinite_combos`,
 * `nonland_tutors`) so every Commander deck gets an instant minimum Bracket offline even before
 * Commander Spellbook online enrichment completes.
 */
object CommanderBracketKnowledge {
    /** Official WotC Commander Game Changers list (synced with Scryfall `is:gamechanger`). */
    val OFFICIAL_GAME_CHANGERS: Set<String> = setOf(
        "Ad Nauseam",
        "Ancient Tomb",
        "Aura Shards",
        "Bolas's Citadel",
        "Braids, Cabal Minion",
        "Chrome Mox",
        "Crop Rotation",
        "Cyclonic Rift",
        "Demonic Consultation",
        "Demonic Tutor",
        "Displacer Kitten",
        "Drannith Magistrate",
        "Enlightened Tutor",
        "Entomb",
        "Farewell",
        "Field of the Dead",
        "Fierce Guardianship",
        "Force of Will",
        "Gaea's Cradle",
        "Gamble",
        "Gemstone Caverns",
        "Gifts Ungiven",
        "Glacial Chasm",
        "Grand Arbiter Augustin IV",
        "Grim Monolith",
        "Griselbrand",
        "Humility",
        "Imperial Seal",
        "Intuition",
        "Jeska's Will",
        "Lion's Eye Diamond",
        "Mana Drain",
        "Mana Vault",
        "Mishra's Workshop",
        "Mox Amber",
        "Mox Diamond",
        "Mox Opal",
        "Mystical Tutor",
        "Narset, Parter of Veils",
        "Natural Order",
        "Necropotence",
        "Notion Thief",
        "Opposition Agent",
        "Orcish Bowmasters",
        "Rhystic Study",
        "Seedborn Muse",
        "Serra's Sanctum",
        "Smothering Tithe",
        "Survival of the Fittest",
        "Sylvan Primordial",
        "Tainted Pact",
        "Teferi's Protection",
        "Tergrid, God of Fright // Tergrid's Lantern",
        "Thassa's Oracle",
        "The One Ring",
        "The Tabernacle at Pendrell Vale",
        "Underworld Breach",
        "Vampiric Tutor",
        "Worldly Tutor",
    )

    private val GAME_CHANGERS_NORMALIZED: Set<String> = buildNormalizedNameSet(OFFICIAL_GAME_CHANGERS)

    val MASS_LAND_DENIAL_CARDS: Set<String> = setOf(
        "Acid Rain",
        "Apocalypse",
        "Armageddon",
        "Back to Basics",
        "Blood Moon",
        "Boil",
        "Boiling Seas",
        "Boom // Bust",
        "Cataclysm",
        "Catastrophe",
        "Contamination",
        "Death Cloud",
        "Decree of Annihilation",
        "Devastation",
        "Epicenter",
        "Fall of the Thran",
        "Harbinger of the Seas",
        "Hokori, Dust Drinker",
        "Impending Disaster",
        "Jokulhaups",
        "Keldon Firebombers",
        "Magus of the Moon",
        "Obliterate",
        "Price of Glory",
        "Ravages of War",
        "Ruination",
        "Stasis",
        "Static Orb",
        "Sunder",
        "Tectonic Break",
        "Thoughts of Ruin",
        "Vorinclex, Voice of Hunger",
        "Wake of Destruction",
        "Winter Moon",
        "Winter Orb",
        "Worldfire",
        "Worldslayer",
    )
    private val MLD_NORMALIZED: Set<String> = buildNormalizedNameSet(MASS_LAND_DENIAL_CARDS)

    val EXTRA_TURN_CARDS: Set<String> = setOf(
        "Alrund's Epiphany",
        "Beacon of Tomorrows",
        "Capture of Jingzhou",
        "Chance for Glory",
        "Emrakul, the Promised End",
        "Expropriate",
        "Final Fortune",
        "Gonti's Aether Heart",
        "Ichormoon Gauntlet",
        "Karn's Temporal Sundering",
        "Last Chance",
        "Magistrate's Scepter",
        "Medomai the Ageless",
        "Nexus of Fate",
        "Notorious Throng",
        "Part the Waterveil",
        "Plea for Power",
        "Ral Zarek",
        "Sage of Hours",
        "Savor the Moment",
        "Second Chance",
        "Stitch in Time",
        "Temporal Extortion",
        "Temporal Manipulation",
        "Temporal Mastery",
        "Temporal Trespass",
        "Time Sieve",
        "Time Stretch",
        "Time Warp",
        "Ugin's Nexus",
        "Walk the Aeons",
        "Warrior's Oath",
    )
    private val EXTRA_TURNS_NORMALIZED: Set<String> = buildNormalizedNameSet(EXTRA_TURN_CARDS)

    val NONLAND_TUTOR_CARDS: Set<String> = setOf(
        "Academy Rector",
        "Arena Rector",
        "Beseech the Mirror",
        "Beseech the Queen",
        "Birthing Pod",
        "Chord of Calling",
        "Dark Petition",
        "Defense of the Heart",
        "Demonic Tutor",
        "Diabolic Intent",
        "Diabolic Tutor",
        "Eldritch Evolution",
        "Eladamri's Call",
        "Enlightened Tutor",
        "Entomb",
        "Fabricate",
        "Finale of Devastation",
        "Gamble",
        "Gifts Ungiven",
        "Green Sun's Zenith",
        "Grim Tutor",
        "Idyllic Tutor",
        "Imperial Recruiter",
        "Imperial Seal",
        "Intuition",
        "Invasion of Ikoria // Zilortha, Apex of Ikoria",
        "Lim-Dûl's Vault",
        "Merchant Scroll",
        "Moon-Blessed Cleric",
        "Muddle the Mixture",
        "Mystical Teachings",
        "Mystical Tutor",
        "Natural Order",
        "Neoform",
        "Open the Armory",
        "Oswald Fiddlebender",
        "Personal Tutor",
        "Praetor's Grasp",
        "Profane Tutor",
        "Ranger-Captain of Eos",
        "Recruiter of the Guard",
        "Reshape",
        "Scheming Symmetry",
        "Sidisi, Undead Vizier",
        "Solve the Equation",
        "Spellseeker",
        "Steelshaper's Gift",
        "Stoneforge Mystic",
        "Summoner's Pact",
        "Survival of the Fittest",
        "Tainted Pact",
        "Tooth and Nail",
        "Trinket Mage",
        "Tribute Mage",
        "Trophy Mage",
        "Unmarked Grave",
        "Urza's Saga",
        "Vampiric Tutor",
        "Whir of Invention",
        "Wishclaw Talisman",
        "Worldly Tutor",
    )
    private val NONLAND_TUTORS_NORMALIZED: Set<String> = buildNormalizedNameSet(NONLAND_TUTOR_CARDS)

    internal data class OfflineComboTemplate(
        val id: String,
        val cards: List<String>,
        val manaNeeded: String,
        val manaValueNeeded: Int,
        val earlyGame: Boolean,
        val results: List<String>,
        val steps: String,
    )

    internal val ICONIC_TWO_CARD_COMBOS: List<OfflineComboTemplate> = listOf(
        OfflineComboTemplate(
            id = "offline-thoracle-consult",
            cards = listOf("Thassa's Oracle", "Demonic Consultation"),
            manaNeeded = "{U}{U}{B}",
            manaValueNeeded = 3,
            earlyGame = true,
            results = listOf("Vinci la partita"),
            steps = "Lancia Thassa's Oracle; con il suo trigger in pila lancia Demonic Consultation nominando una carta non presente nel mazzo per esiliare il grimorio e vincere alla risoluzione.",
        ),
        OfflineComboTemplate(
            id = "offline-thoracle-pact",
            cards = listOf("Thassa's Oracle", "Tainted Pact"),
            manaNeeded = "{1}{U}{U}{B}",
            manaValueNeeded = 4,
            earlyGame = true,
            results = listOf("Vinci la partita"),
            steps = "Lancia Thassa's Oracle; con il trigger in pila lancia Tainted Pact esiliando l'intero grimorio per vincere la partita.",
        ),
        OfflineComboTemplate(
            id = "offline-exquisite-sanguine",
            cards = listOf("Exquisite Blood", "Sanguine Bond"),
            manaNeeded = "{8}{B}{B}",
            manaValueNeeded = 10,
            earlyGame = false,
            results = listOf("Perdita di vita infinita agli avversari", "Guadagno di vita infinito"),
            steps = "Con entrambi gli incantesimi in campo, fai perdere vita a un avversario o guadagna vita per innescare un loop infinito di drenaggio.",
        ),
        OfflineComboTemplate(
            id = "offline-exquisite-vito",
            cards = listOf("Exquisite Blood", "Vito, Thorn of the Dusk Rose"),
            manaNeeded = "{6}{B}{B}",
            manaValueNeeded = 8,
            earlyGame = false,
            results = listOf("Perdita di vita infinita agli avversari", "Guadagno di vita infinito"),
            steps = "Con Exquisite Blood e Vito in gioco, qualsiasi guadagno di vita o perdita di vita avversaria innesca un loop letale.",
        ),
        OfflineComboTemplate(
            id = "offline-exquisite-bloodthirsty",
            cards = listOf("Exquisite Blood", "Bloodthirsty Conqueror"),
            manaNeeded = "{7}{B}{B}{B}",
            manaValueNeeded = 10,
            earlyGame = false,
            results = listOf("Perdita di vita infinita agli avversari", "Guadagno di vita infinito"),
            steps = "Qualsiasi perdita di vita di un avversario o guadagno di vita attiva un loop infinito di vita e danni.",
        ),
        OfflineComboTemplate(
            id = "offline-bloodthirsty-sanguine",
            cards = listOf("Bloodthirsty Conqueror", "Sanguine Bond"),
            manaNeeded = "{6}{B}{B}{B}{B}",
            manaValueNeeded = 10,
            earlyGame = false,
            results = listOf("Perdita di vita infinita agli avversari", "Guadagno di vita infinito"),
            steps = "Guadagna vita o infliggi danni a un avversario per innescare il loop infinito tra Bloodthirsty Conqueror e Sanguine Bond.",
        ),
        OfflineComboTemplate(
            id = "offline-bloodthirsty-vito",
            cards = listOf("Bloodthirsty Conqueror", "Vito, Thorn of the Dusk Rose"),
            manaNeeded = "{5}{B}{B}{B}",
            manaValueNeeded = 8,
            earlyGame = false,
            results = listOf("Perdita di vita infinita agli avversari", "Guadagno di vita infinito"),
            steps = "Guadagna vita o fai perdere vita a un avversario per chiudere il tavolo in loop infinito.",
        ),
        OfflineComboTemplate(
            id = "offline-heliod-ballista",
            cards = listOf("Heliod, Sun-Crowned", "Walking Ballista"),
            manaNeeded = "{5}{W}{W}",
            manaValueNeeded = 7,
            earlyGame = true,
            results = listOf("Danno infinito", "Guadagno di vita infinito"),
            steps = "Dai Legame Vitale a Walking Ballista (con almeno 2 segnalini +1/+1) tramite Heliod, poi rimuovi un segnalino per infliggere 1 danno, guadagnare 1 vita e rimettere un segnalino +1/+1 in loop.",
        ),
        OfflineComboTemplate(
            id = "offline-dramatic-scepter",
            cards = listOf("Isochron Scepter", "Dramatic Reversal"),
            manaNeeded = "{4}",
            manaValueNeeded = 4,
            earlyGame = true,
            results = listOf("Mana infinito", "STAP infinito dei permanenti non-terra", "Storm infinito"),
            steps = "Imprimi Dramatic Reversal su Isochron Scepter con artefatti/creature da mana che generano almeno 3 mana; attiva lo Scettro per stappare tutto e generare mana infinito.",
        ),
        OfflineComboTemplate(
            id = "offline-kiki-conscripts",
            cards = listOf("Kiki-Jiki, Mirror Breaker", "Zealous Conscripts"),
            manaNeeded = "{6}{R}{R}{R}{R}",
            manaValueNeeded = 10,
            earlyGame = false,
            results = listOf("Pedine creatura con rapidità infinite"),
            steps = "Attiva Kiki-Jiki copiando Zealous Conscripts; la copia entra e stappa Kiki-Jiki. Ripeti per pedine infinite con rapidità.",
        ),
        OfflineComboTemplate(
            id = "offline-kiki-felidar",
            cards = listOf("Kiki-Jiki, Mirror Breaker", "Felidar Guardian"),
            manaNeeded = "{5}{R}{R}{R}{W}",
            manaValueNeeded = 9,
            earlyGame = false,
            results = listOf("Pedine creatura con rapidità infinite"),
            steps = "Copia Felidar Guardian con Kiki-Jiki; la copia esilia e rimette in campo Kiki-Jiki stappato. Ripeti per attaccanti infiniti.",
        ),
        OfflineComboTemplate(
            id = "offline-kiki-restoration",
            cards = listOf("Kiki-Jiki, Mirror Breaker", "Restoration Angel"),
            manaNeeded = "{5}{R}{R}{R}{W}",
            manaValueNeeded = 9,
            earlyGame = false,
            results = listOf("Pedine creatura con rapidità e volare infinite"),
            steps = "Copia Restoration Angel con Kiki-Jiki; la copia blinka Kiki-Jiki stappato per pedine infinite con volare e rapidità.",
        ),
        OfflineComboTemplate(
            id = "offline-niv-curiosity",
            cards = listOf("Niv-Mizzet, Parun", "Curiosity"),
            manaNeeded = "{U}{U}{U}{U}{R}{R}{R}",
            manaValueNeeded = 7,
            earlyGame = false,
            results = listOf("Pesca quasi infinita", "Danni pari alle carte nel grimorio"),
            steps = "Incanta Niv-Mizzet, Parun con Curiosity; pescare 1 carta infligge 1 danno e fa pescare un'altra carta in loop.",
        ),
        OfflineComboTemplate(
            id = "offline-niv-ophidian",
            cards = listOf("Niv-Mizzet, Parun", "Ophidian Eye"),
            manaNeeded = "{2}{U}{U}{U}{U}{R}{R}{R}",
            manaValueNeeded = 9,
            earlyGame = false,
            results = listOf("Pesca quasi infinita", "Danni pari alle carte nel grimorio"),
            steps = "Incanta Niv-Mizzet, Parun con Ophidian Eye per innescare il loop danno-pesca.",
        ),
        OfflineComboTemplate(
            id = "offline-basalt-rings",
            cards = listOf("Basalt Monolith", "Rings of Brighthearth"),
            manaNeeded = "{6}",
            manaValueNeeded = 6,
            earlyGame = true,
            results = listOf("Mana incolore infinito"),
            steps = "Tappa Basalt Monolith per {C}{C}{C}, paga {3} per stapparlo e copia l'abilità con {2} tramite Rings of Brighthearth per ottenere +1 mana netto a ciclo.",
        ),
        OfflineComboTemplate(
            id = "offline-basalt-kinnan",
            cards = listOf("Basalt Monolith", "Kinnan, Bonder Prodigy"),
            manaNeeded = "{3}{G}{U}",
            manaValueNeeded = 5,
            earlyGame = true,
            results = listOf("Mana incolore infinito"),
            steps = "Con Kinnan in campo, Basalt Monolith genera 4 mana incolori e costa 3 per stapparsi: mana incolore infinito.",
        ),
        OfflineComboTemplate(
            id = "offline-basalt-forsaken",
            cards = listOf("Basalt Monolith", "Forsaken Monument"),
            manaNeeded = "{8}",
            manaValueNeeded = 8,
            earlyGame = false,
            results = listOf("Mana incolore infinito"),
            steps = "Forsaken Monument fa produrre 4 mana incolori a Basalt Monolith, permettendo di stapparlo a 3 in loop.",
        ),
        OfflineComboTemplate(
            id = "offline-mikaeus-triskelion",
            cards = listOf("Mikaeus, the Unhallowed", "Triskelion"),
            manaNeeded = "{9}{B}{B}{B}",
            manaValueNeeded = 12,
            earlyGame = false,
            results = listOf("Danno infinito"),
            steps = "Rimuovi 1 segnalino da Triskelion per infliggere 1 danno a un avversario e 2 segnalini su se stesso; rientra con Immortale grazie a Mikaeus con 4 segnalini e ripete all'infinito.",
        ),
        OfflineComboTemplate(
            id = "offline-godo-helm",
            cards = listOf("Godo, Bandit Warlord", "Helm of the Host"),
            manaNeeded = "{10}{R}",
            manaValueNeeded = 11,
            earlyGame = true,
            results = listOf("Fasi di combattimento infinite"),
            steps = "Godo cerca Helm of the Host; equipaggiandolo, all'inizio del combattimento crea una copia non leggendaria di Godo che genera una nuova fase di combattimento in loop.",
        ),
        OfflineComboTemplate(
            id = "offline-rosie-scurry-oak",
            cards = listOf("Rosie Cotton of South Lane", "Scurry Oak"),
            manaNeeded = "{4}{W}{G}",
            manaValueNeeded = 6,
            earlyGame = false,
            results = listOf("Pedine Scoiattolo 1/1 infinite", "Segnalini +1/+1 infiniti su Scurry Oak"),
            steps = "Quando entra una pedina (es. Cibo di Rosie), Rosie mette un segnalino +1/+1 su Scurry Oak, che crea uno Scoiattolo e riattiva Rosie all'infinito.",
        ),
        OfflineComboTemplate(
            id = "offline-rosie-herd-baloth",
            cards = listOf("Rosie Cotton of South Lane", "Herd Baloth"),
            manaNeeded = "{5}{W}{G}{G}",
            manaValueNeeded = 8,
            earlyGame = false,
            results = listOf("Pedine Bestia 4/4 infinite", "Segnalini +1/+1 infiniti su Herd Baloth"),
            steps = "Creando una pedina, Rosie mette un +1/+1 su Herd Baloth che genera una Bestia 4/4 riattivando Rosie all'infinito.",
        ),
        OfflineComboTemplate(
            id = "offline-painter-grindstone",
            cards = listOf("Painter's Servant", "Grindstone"),
            manaNeeded = "{6}",
            manaValueNeeded = 6,
            earlyGame = true,
            results = listOf("Macina l'intero grimorio di un avversario"),
            steps = "Painter's Servant rende tutte le carte dello stesso colore; attivare Grindstone macina l'intero mazzo dell'avversario.",
        ),
        OfflineComboTemplate(
            id = "offline-bruvac-maddening",
            cards = listOf("Bruvac the Grandiloquent", "Maddening Cacophony"),
            manaNeeded = "{6}{U}{U}{U}",
            manaValueNeeded = 9,
            earlyGame = false,
            results = listOf("Macina l'intero grimorio di tutti gli avversari"),
            steps = "Con Bruvac in campo, lancia Maddening Cacophony potenziato (kicked): metà grimorio raddoppiato macina il 100% del mazzo avversario.",
        ),
        OfflineComboTemplate(
            id = "offline-worldgorger-animate",
            cards = listOf("Worldgorger Dragon", "Animate Dead"),
            manaNeeded = "{1}{B}",
            manaValueNeeded = 2,
            earlyGame = true,
            results = listOf("Mana infinito", "ETB infiniti dei permanenti"),
            steps = "Rianima Worldgorger Dragon dal cimitero con Animate Dead; esilia i tuoi permanenti incluso Animate Dead, che sacrifica il drago e rimette tutto in campo stappato in loop.",
        ),
    )

    fun normalizeCardName(name: String): String =
        name.substringBefore(" // ").trim().lowercase()

    fun isGameChanger(cardName: String): Boolean {
        val full = cardName.trim().lowercase()
        val front = normalizeCardName(cardName)
        return full in GAME_CHANGERS_NORMALIZED || front in GAME_CHANGERS_NORMALIZED
    }

    fun isMassLandDenial(cardName: String): Boolean {
        val full = cardName.trim().lowercase()
        val front = normalizeCardName(cardName)
        return full in MLD_NORMALIZED || front in MLD_NORMALIZED
    }

    fun isExtraTurn(cardName: String): Boolean {
        val full = cardName.trim().lowercase()
        val front = normalizeCardName(cardName)
        return full in EXTRA_TURNS_NORMALIZED || front in EXTRA_TURNS_NORMALIZED
    }

    fun isNonlandTutor(cardName: String, oracleText: String? = null): Boolean {
        val full = cardName.trim().lowercase()
        val front = normalizeCardName(cardName)
        if (full in NONLAND_TUTORS_NORMALIZED || front in NONLAND_TUTORS_NORMALIZED) return true
        val oracle = oracleText?.lowercase() ?: return false
        if (!oracle.contains("search your library")) return false
        // Exclude pure land ramp / fetchlands ("search your library for a basic land", "for up to two forest cards", etc.)
        val isLandOnlySearch = Regex(
            """search your library for (an? |up to \w+ )?(basic |snow )?(land|plains|island|swamp|mountain|forest|gate|desert|locus|urza's)""",
        ).containsMatchIn(oracle)
        return !isLandOnlySearch
    }

    private fun buildNormalizedNameSet(names: Set<String>): Set<String> = buildSet {
        names.forEach { raw ->
            add(raw.trim().lowercase())
            add(normalizeCardName(raw))
        }
    }
}

/**
 * Pure offline minimum Commander Bracket estimator (instant, zero network).
 * Online Commander Spellbook results enrich and supersede this when available.
 */
object OfflineCommanderBracketEstimator {
    fun estimate(
        cards: List<DeckCardView>,
        analyzedAtMillis: Long = 0L,
        onlineError: String? = null,
    ): CommanderDeckAnalysis {
        val playableCards = cards.filter { it.entry.board.countsTowardLegality }
        val distinctByNorm = linkedMapOf<String, DeckCardView>()
        playableCards.forEach { card ->
            val norm = CommanderBracketKnowledge.normalizeCardName(card.cardName)
            distinctByNorm.putIfAbsent(norm, card)
        }

        val gameChangers = distinctByNorm.values
            .filter { CommanderBracketKnowledge.isGameChanger(it.cardName) }
            .map { it.cardName }
            .sorted()

        val massLandDenial = distinctByNorm.values
            .filter { CommanderBracketKnowledge.isMassLandDenial(it.cardName) }
            .map { it.cardName }
            .sorted()

        val extraTurns = distinctByNorm.values
            .filter { CommanderBracketKnowledge.isExtraTurn(it.cardName) }
            .map { it.cardName }
            .sorted()

        val nonlandTutors = distinctByNorm.values
            .filter { CommanderBracketKnowledge.isNonlandTutor(it.cardName, it.oracleText) }
            .map { it.cardName }
            .sorted()

        val bannedCards = distinctByNorm.values
            .filter { it.legalityStatus == LegalityStatus.BANNED }
            .map { it.cardName }
            .sorted()

        // Match iconic offline 2-card combos
        val includedCombos = mutableListOf<DeckComboModel>()
        val almostIncluded = mutableListOf<DeckComboModel>()
        CommanderBracketKnowledge.ICONIC_TWO_CARD_COMBOS.forEach { template ->
            val matchedCards = template.cards.mapNotNull { reqName ->
                val norm = CommanderBracketKnowledge.normalizeCardName(reqName)
                distinctByNorm[norm]
            }
            val missing = template.cards.filter { reqName ->
                CommanderBracketKnowledge.normalizeCardName(reqName) !in distinctByNorm
            }
            if (missing.isEmpty()) {
                includedCombos += DeckComboModel(
                    id = template.id,
                    cardNames = template.cards,
                    cardImageUrls = matchedCards.associate { it.cardName to (it.imageUriSmall ?: it.imageUriNormal) },
                    manaNeeded = template.manaNeeded,
                    manaValueNeeded = template.manaValueNeeded,
                    steps = template.steps,
                    results = template.results,
                    bracketTag = if (template.earlyGame) "R" else "S",
                    isTwoCard = true,
                    speed = if (template.earlyGame) 4 else 7,
                    isAlmostIncluded = false,
                )
            } else if (missing.size == 1 && matchedCards.isNotEmpty()) {
                almostIncluded += DeckComboModel(
                    id = "${template.id}-almost",
                    cardNames = template.cards,
                    cardImageUrls = matchedCards.associate { it.cardName to (it.imageUriSmall ?: it.imageUriNormal) },
                    manaNeeded = template.manaNeeded,
                    manaValueNeeded = template.manaValueNeeded,
                    steps = template.steps,
                    results = template.results,
                    bracketTag = if (template.earlyGame) "R" else "S",
                    isTwoCard = true,
                    speed = if (template.earlyGame) 4 else 7,
                    isAlmostIncluded = true,
                    missingCardNames = missing,
                )
            }
        }

        val hasEarlyTwoCardCombo = includedCombos.any { it.isTwoCard && (it.speed ?: 9) <= 6 }
        val hasLateTwoCardCombo = includedCombos.any { it.isTwoCard }
        val hasChainedExtraTurns = extraTurns.size >= 2 || extraTurns.any {
            val n = CommanderBracketKnowledge.normalizeCardName(it)
            n == "time sieve" || n == "nexus of fate" || n == "sage of hours"
        }

        val bracket = when {
            gameChangers.size >= 4 || massLandDenial.isNotEmpty() || hasEarlyTwoCardCombo || hasChainedExtraTurns ->
                CommanderBracket.OPTIMIZED

            gameChangers.isNotEmpty() || hasLateTwoCardCombo ->
                CommanderBracket.UPGRADED

            nonlandTutors.isEmpty() && extraTurns.isEmpty() ->
                CommanderBracket.CORE

            else ->
                CommanderBracket.CORE
        }

        val reasons = buildReasonsIt(
            bracket = bracket,
            gameChangers = gameChangers,
            massLandDenial = massLandDenial,
            extraTurns = extraTurns,
            twoCardCombos = includedCombos.filter { it.isTwoCard },
            nonlandTutors = nonlandTutors,
            bannedCards = bannedCards,
        )

        return CommanderDeckAnalysis(
            calculatedBracket = bracket,
            isFromOnlineSpellbook = false,
            gameChangers = gameChangers,
            massLandDenial = massLandDenial,
            extraTurns = extraTurns,
            nonlandTutors = nonlandTutors,
            bannedCards = bannedCards,
            twoCardCombos = includedCombos.filter { it.isTwoCard },
            includedCombos = includedCombos,
            almostIncludedCombos = almostIncluded,
            averageComboSalt = null,
            reasonsIt = reasons,
            analyzedAtMillis = analyzedAtMillis,
            onlineError = onlineError,
        )
    }

    fun buildReasonsIt(
        bracket: CommanderBracket,
        gameChangers: List<String>,
        massLandDenial: List<String>,
        extraTurns: List<String>,
        twoCardCombos: List<DeckComboModel>,
        nonlandTutors: List<String>,
        bannedCards: List<String>,
    ): List<String> = buildList {
        if (bannedCards.isNotEmpty()) {
            add("Contiene ${bannedCards.size} carta/e bandita/e in Commander.")
        }
        when {
            gameChangers.size >= 4 -> add("${gameChangers.size} Game Changers (4+ spingono automaticamente il mazzo almeno in Bracket 4).")
            gameChangers.isNotEmpty() -> add("${gameChangers.size} Game Changer${if (gameChangers.size == 1) "" else "s"} (1–3 collocano il mazzo almeno in Bracket 3).")
        }
        if (massLandDenial.isNotEmpty()) {
            add("${massLandDenial.size} effetto/i di Mass Land Denial (ammessi solo da Bracket 4 in su).")
        }
        if (twoCardCombos.isNotEmpty()) {
            val earlyCount = twoCardCombos.count { (it.speed ?: 9) <= 6 || it.bracketTag.equals("R", ignoreCase = true) }
            if (earlyCount > 0) {
                add("$earlyCount combo da 2 carte veloce/early-game rilevata (colloca il mazzo almeno in Bracket 4).")
            } else {
                add("${twoCardCombos.size} combo da 2 carte late-game rilevata (colloca il mazzo almeno in Bracket 3).")
            }
        }
        if (extraTurns.size >= 2) {
            add("${extraTurns.size} carte per Turni Extra (possibilità di concatenare turni extra).")
        } else if (extraTurns.size == 1) {
            add("1 carta per Turno Extra (${extraTurns.first()}).")
        }
        if (nonlandTutors.isNotEmpty()) {
            add("${nonlandTutors.size} tutore/i non-terra rilevati (aumentano la consistenza del mazzo).")
        }
        if (isEmpty()) {
            add("Nessun Game Changer, nessuna Mass Land Denial e nessuna combo da 2 carte rilevata (${bracket.labelIt}).")
        }
    }
}
