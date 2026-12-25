package com.mtgmanager.core.model

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/**
 * Official WotC Commander Bracket levels updated to the December 14, 2026 Commander Format Panel overhaul:
 * - B1 Exhibition (0 GC, 0 Fast Mana, 0 2-card combos, 0 MLD, ~9+ turns)
 * - B2 Battlecruiser (0 GC, 0 Fast Mana, 0 2-card combos, 0 MLD, ~8 turns)
 * - B3 Clash (max 3 GC, 0 Permanent Fast Mana, 0 2-card combos, 0 MLD, max 1 non-chained extra turn, ~6-7 turns)
 * - B4 High-Power (max 6 GC, max 3 Permanent Fast Mana, 2-card combos & chained extra turns allowed, 0 MLD, ~5 turns)
 * - B5 Unlimited (7+ GC, 4+ Permanent Fast Mana, any MLD, or cEDH / unrestricted)
 */
@Serializable
enum class CommanderBracket(
    val level: Int,
    val shortBadge: String,
    val nameEn: String,
    val labelIt: String,
    val turnExpectationIt: String,
    val summaryIt: String,
    val labelEn: String,
    val turnExpectationEn: String,
    val summaryEn: String,
) {
    EXHIBITION(
        level = 1,
        shortBadge = "B1",
        nameEn = "Exhibition",
        labelIt = "Bracket 1 · Exhibition",
        turnExpectationIt = "9+ turni",
        summaryIt = "Mazzi tematici ed espressivi: 0 Game Changers, 0 Permanent Fast Mana, 0 combo da 2 carte, 0 Mass Land Denial e nessun turno extra a catena.",
        labelEn = "Bracket 1 · Exhibition",
        turnExpectationEn = "9+ turns",
        summaryEn = "Theme-first & expressive decks: 0 Game Changers, 0 Permanent Fast Mana, 0 2-card combos, 0 Mass Land Denial, and no chained extra turns.",
    ),
    BATTLECRUISER(
        level = 2,
        shortBadge = "B2",
        nameEn = "Battlecruiser",
        labelIt = "Bracket 2 · Battlecruiser",
        turnExpectationIt = "8+ turni",
        summaryIt = "Commander classico e lineare: 0 Game Changers, 0 Permanent Fast Mana, 0 combo da 2 carte, 0 Mass Land Denial e nessun turno extra a catena.",
        labelEn = "Bracket 2 · Battlecruiser",
        turnExpectationEn = "8+ turns",
        summaryEn = "Classic core Commander: 0 Game Changers, 0 Permanent Fast Mana, 0 2-card combos, 0 Mass Land Denial, and no chained extra turns.",
    ),
    CLASH(
        level = 3,
        shortBadge = "B3",
        nameEn = "Clash",
        labelIt = "Bracket 3 · Clash",
        turnExpectationIt = "6–7 turni",
        summaryIt = "Mazzi sinergici potenziati: fino a 3 Game Changers, 0 Permanent Fast Mana, 0 combo da 2 carte, 0 Mass Land Denial e niente turni extra a catena.",
        labelEn = "Bracket 3 · Clash",
        turnExpectationEn = "6–7 turns",
        summaryEn = "Upgraded synergistic decks: up to 3 Game Changers, 0 Permanent Fast Mana, 0 2-card combos, 0 Mass Land Denial, and no chained extra turns.",
    ),
    HIGH_POWER(
        level = 4,
        shortBadge = "B4",
        nameEn = "High-Power",
        labelIt = "Bracket 4 · High-Power",
        turnExpectationIt = "5 turni",
        summaryIt = "Alta potenza pre-cEDH: fino a 6 Game Changers (max 3 Permanent Fast Mana), ammesse combo da 2 carte e turni extra a catena, ma ancora 0 Mass Land Denial.",
        labelEn = "Bracket 4 · High-Power",
        turnExpectationEn = "5 turns",
        summaryEn = "High-power pre-cEDH: up to 6 Game Changers (max 3 Permanent Fast Mana), 2-card combos & chained extra turns allowed, still 0 Mass Land Denial.",
    ),
    UNLIMITED(
        level = 5,
        shortBadge = "B5",
        nameEn = "Unlimited",
        labelIt = "Bracket 5 · Unlimited",
        turnExpectationIt = "1–4 turni / cEDH",
        summaryIt = "Nessuna restrizione oltre alla banlist ufficiale: 7+ Game Changers, 4+ Permanent Fast Mana, Mass Land Denial e metagame competitivo cEDH.",
        labelEn = "Bracket 5 · Unlimited",
        turnExpectationEn = "1–4 turns / cEDH",
        summaryEn = "No restrictions beyond the official banlist: 7+ Game Changers, 4+ Permanent Fast Mana, Mass Land Denial, and competitive cEDH meta.",
    );

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    fun localizedTurnExpectation(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) turnExpectationEn else turnExpectationIt

    fun localizedSummary(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) summaryEn else summaryIt

    companion object {
        /**
         * Maps Commander Spellbook `BracketTagEnum` single-letter codes onto the Dec 14, 2026 tiers:
         * `E` (Exhibition) -> B1
         * `C` (Core) / `O` (Oddball) -> B2 Battlecruiser
         * `P` (Powerful) / `S` (Spicy) -> B3 Clash
         * `R` (Ruthless) -> B4 High-Power (elevated to B5 by Dec 2026 rules if MLD / 7+ GC / 4+ Fast Mana)
         * `B` (Banned) -> B5 Unlimited
         */
        fun fromSpellbookTag(tag: String?): CommanderBracket? = when (tag?.trim()?.uppercase()) {
            "E" -> EXHIBITION
            "C", "O" -> BATTLECRUISER
            "P", "S" -> CLASH
            "R" -> HIGH_POWER
            "B" -> UNLIMITED
            else -> null
        }

        fun spellbookTagLabelIt(tag: String?): String? =
            spellbookTagLabel(tag, ResolvedAppLanguage.IT)

        fun spellbookTagLabel(tag: String?, lang: ResolvedAppLanguage = AppLocalization.current): String? =
            when (tag?.trim()?.uppercase()) {
                "E" -> "Exhibition (B1)"
                "C" -> "Core / Battlecruiser (B2)"
                "O" -> "Oddball (B2)"
                "P" -> "Powerful / Clash (B3)"
                "S" -> "Spicy / Clash (B3)"
                "R" -> "Ruthless (B4+)"
                "B" -> tr("Contiene carte bandite", "Contains banned cards", lang)
                else -> null
            }
    }
}

/**
 * The 5 official Game Changers pillars introduced in the Dec 14, 2026 WotC update (59 cards total).
 */
@Serializable
enum class GameChangerPillar(
    val labelIt: String,
    val shortTagIt: String,
    val labelEn: String,
    val shortTagEn: String,
) {
    PERMANENT_FAST_MANA("Permanent Fast Mana", "Fast Mana", "Permanent Fast Mana", "Fast Mana"),
    TUTORS("Tutori", "Tutore", "Tutors", "Tutor"),
    DISRUPTION("Disruption", "Disruption", "Disruption", "Disruption"),
    RESOURCE_ADVANTAGE("Vantaggio Risorse", "Risorse", "Resource Advantage", "Resources"),
    COMBO_PIECES("Pezzi Combo", "Combo", "Combo Pieces", "Combo");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    fun localizedShortTag(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) shortTagEn else shortTagIt
}

@Serializable
enum class BracketCardCategory(
    val labelIt: String,
    val subtitleIt: String,
    val labelEn: String,
    val subtitleEn: String,
) {
    GAME_CHANGER(
        labelIt = "Game Changers",
        subtitleIt = "Lista ufficiale WotC (59 carte · max 0 in B1–B2, max 3 in B3 Clash, max 6 in B4 High-Power)",
        labelEn = "Game Changers",
        subtitleEn = "Official WotC list (59 cards · max 0 in B1–B2, max 3 in B3 Clash, max 6 in B4 High-Power)",
    ),
    PERMANENT_FAST_MANA(
        labelIt = "Permanent Fast Mana",
        subtitleIt = "12 acceleratori permanenti WotC (vietati in B1–B3 Clash, max 3 in B4 High-Power, 4+ → B5 Unlimited)",
        labelEn = "Permanent Fast Mana",
        subtitleEn = "12 WotC permanent mana rocks/lands (banned in B1–B3 Clash, max 3 in B4 High-Power, 4+ → B5 Unlimited)",
    ),
    MASS_LAND_DENIAL(
        labelIt = "Mass Land Denial",
        subtitleIt = "Vietata in B1–B4: qualsiasi effetto di MLD spinge automaticamente il mazzo in B5 Unlimited",
        labelEn = "Mass Land Denial",
        subtitleEn = "Prohibited in B1–B4: any MLD effect automatically moves the deck to B5 Unlimited",
    ),
    EXTRA_TURNS(
        labelIt = "Turni Extra",
        subtitleIt = "Max 1 non concatenabile in B1–B3; turni extra a catena ammessi da B4 High-Power",
        labelEn = "Extra Turns",
        subtitleEn = "Max 1 non-chained in B1–B3; chained extra turns allowed from B4 High-Power",
    ),
    TWO_CARD_COMBO(
        labelIt = "Combo da 2 Carte",
        subtitleIt = "Vietate in B1–B3 Clash (rimossa la vecchia regola del turno 6): ammesse da B4 High-Power",
        labelEn = "2-Card Combos",
        subtitleEn = "Prohibited in B1–B3 Clash (turn-6 exception removed): allowed from B4 High-Power",
    ),
    COMMANDER_COMBO(
        labelIt = "Combo con il Comandante (3+ Carte)",
        subtitleIt = "Combo da 3 o più carte che includono il Comandante (informative per Rule 0: non alzano il bracket a B4)",
        labelEn = "Commander Combos (3+ Cards)",
        subtitleEn = "3+ card combos including your Commander (informational for Rule 0: do not raise bracket to B4)",
    ),
    NONLAND_TUTOR(
        labelIt = "Tutori Non-Terra",
        subtitleIt = "Carte che cercano pezzi chiave nel grimorio (utili nel confronto pre-partita Rule 0)",
        labelEn = "Nonland Tutors",
        subtitleEn = "Cards that tutor key pieces from your library (useful for pre-game Rule 0 discussion)",
    ),
    BANNED(
        labelIt = "Carte Bandite",
        subtitleIt = "Carte non legali nella banlist ufficiale di Commander",
        labelEn = "Banned Cards",
        subtitleEn = "Cards not legal on the official Commander banlist",
    );

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    fun localizedSubtitle(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) subtitleEn else subtitleIt
}

@Serializable
data class DeckComboModel(
    val id: String,
    val cardNames: List<String>,
    val cardImageUrls: Map<String, String?> = emptyMap(),
    val cardArtCropUrls: Map<String, String?> = emptyMap(),
    val manaNeeded: String = "",
    val manaValueNeeded: Int = 0,
    val prerequisites: String? = null,
    val steps: String = "",
    val results: List<String> = emptyList(),
    val bracketTag: String? = null,
    val isTwoCard: Boolean = false,
    val includesCommander: Boolean = false,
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
data class BracketReferenceCard(
    val name: String,
    val manaCost: String? = null,
    val typeLine: String? = null,
    val imageUriSmall: String? = null,
    val imageUriNormal: String? = null,
    val imageUriArtCrop: String? = null,
    val scryfallId: String? = null,
    val pillar: GameChangerPillar? = null,
    val isPermanentFastMana: Boolean = false,
)

@Serializable
data class BracketReferenceSnapshot(
    val isFromLiveScryfall: Boolean = false,
    val fetchedAtMillis: Long? = null,
    val errorMessage: String? = null,
    val gameChangers: List<BracketReferenceCard> = emptyList(),
    val permanentFastMana: List<BracketReferenceCard> = emptyList(),
    val massLandDenial: List<BracketReferenceCard> = emptyList(),
    val extraTurns: List<BracketReferenceCard> = emptyList(),
    val commanderBanned: List<BracketReferenceCard> = emptyList(),
    val nonlandTutors: List<BracketReferenceCard> = emptyList(),
    val addedGameChangersLive: List<String> = emptyList(),
    val removedGameChangersLive: List<String> = emptyList(),
)

data class BracketRuleDefinition(
    val id: String,
    val titleIt: String,
    val titleEn: String,
    val summaryIt: String,
    val summaryEn: String,
    val bracketImpactIt: String,
    val bracketImpactEn: String,
    val sourceIt: String,
    val sourceEn: String,
) {
    fun localizedTitle(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) titleEn else titleIt

    fun localizedSummary(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) summaryEn else summaryIt

    fun localizedBracketImpact(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) bracketImpactEn else bracketImpactIt

    fun localizedSource(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) sourceEn else sourceIt
}

@Serializable
data class CommanderDeckAnalysis(
    val calculatedBracket: CommanderBracket,
    val spellbookBracketTag: String? = null,
    val isFromOnlineSpellbook: Boolean = false,
    val gameChangers: List<String> = emptyList(),
    val permanentFastMana: List<String> = emptyList(),
    val massLandDenial: List<String> = emptyList(),
    val extraTurns: List<String> = emptyList(),
    val nonlandTutors: List<String> = emptyList(),
    val bannedCards: List<String> = emptyList(),
    val twoCardCombos: List<DeckComboModel> = emptyList(),
    val commanderCombos: List<DeckComboModel> = emptyList(),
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
 * Curated offline Commander Bracket & iconic 2-card combo reference sets using a
 * 5-category model (`game_changer`, `mass_land_denial`, `extra_turns`, `two_card_infinite_combos`,
 * `nonland_tutors`) so every Commander deck gets an instant minimum Bracket offline even before
 * Commander Spellbook online enrichment completes.
 */
object CommanderBracketKnowledge {
    const val RULES_UPDATED_DATE_IT = "14 dicembre 2026"
    const val RULES_UPDATED_DATE_EN = "December 14, 2026"
    const val RULES_UPDATED_SHORT_IT = "14 Dic 2026"
    const val RULES_UPDATED_SHORT_EN = "Dec 14, 2026"
    const val RULES_SOURCE_SHORT_IT = "Wizards of the Coast (Commander Format Panel) + Commander Spellbook + Scryfall"
    const val RULES_SOURCE_SHORT_EN = "Wizards of the Coast (Commander Format Panel) + Commander Spellbook + Scryfall"

    fun localizedRulesUpdatedDate(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) RULES_UPDATED_DATE_EN else RULES_UPDATED_DATE_IT

    fun localizedRulesSourceShort(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) RULES_SOURCE_SHORT_EN else RULES_SOURCE_SHORT_IT

    fun localizedLegalityRefreshPopup(
        lang: ResolvedAppLanguage = AppLocalization.current,
        startedOnlineSync: Boolean = true,
    ): String = if (lang == ResolvedAppLanguage.EN) {
        "${if (startedOnlineSync) "Legality refresh started. " else "Legality checked. "}Bracket rules from Wizards of the Coast (Commander Format Panel), Commander Spellbook API & Scryfall · Updated $RULES_UPDATED_DATE_EN."
    } else {
        "${if (startedOnlineSync) "Aggiornamento legalità avviato. " else "Legalità verificata. "}Regole Bracket da Wizards of the Coast (Commander Format Panel), Commander Spellbook API e Scryfall · Aggiornate al $RULES_UPDATED_DATE_IT."
    }

    val PECULIAR_DEFINITIONS: List<BracketRuleDefinition> = listOf(
        BracketRuleDefinition(
            id = "game-changers",
            titleIt = "Game Changers (5 Pilastri WotC)",
            titleEn = "Game Changers (5 WotC Pillars)",
            summaryIt = "Lista ufficiale di 59 carte ad alto impatto divise in 5 pilastri: Permanent Fast Mana, Tutori, Disruption, Vantaggio Risorse e Pezzi Combo. Sono carte che possono alterare fortemente l'andamento della partita anche da sole.",
            summaryEn = "Official list of 59 high-impact cards grouped into 5 pillars: Permanent Fast Mana, Tutors, Disruption, Resource Advantage, and Combo Pieces. These cards can drastically swing games on their own.",
            bracketImpactIt = "0 in B1–B2 · max 3 in B3 Clash · max 6 in B4 High-Power · illimitati in B5",
            bracketImpactEn = "0 in B1–B2 · max 3 in B3 Clash · max 6 in B4 High-Power · unlimited in B5",
            sourceIt = "WotC CFP ($RULES_UPDATED_SHORT_IT) + Scryfall is:gamechanger",
            sourceEn = "WotC CFP ($RULES_UPDATED_SHORT_EN) + Scryfall is:gamechanger",
        ),
        BracketRuleDefinition(
            id = "permanent-fast-mana",
            titleIt = "Permanent Fast Mana (ed eccezione Sol Ring)",
            titleEn = "Permanent Fast Mana (and Sol Ring Exception)",
            summaryIt = "12 acceleratori permanenti di mana ad alto impatto (es. Ancient Tomb, Chrome Mox, Mana Vault, Mox Opal, Mox Amber, Gemstone Caverns). Sol Ring è esplicitamente escluso dalla lista per la sua presenza capillare nei mazzi precon.",
            summaryEn = "12 high-impact permanent mana accelerators (e.g. Ancient Tomb, Chrome Mox, Mana Vault, Mox Opal, Mox Amber, Gemstone Caverns). Sol Ring is explicitly excluded because of its ubiquity in precons.",
            bracketImpactIt = "Vietata in B1–B3 Clash · max 3 in B4 High-Power · 4+ → B5 Unlimited",
            bracketImpactEn = "Banned in B1–B3 Clash · max 3 in B4 High-Power · 4+ → B5 Unlimited",
            sourceIt = "WotC CFP ($RULES_UPDATED_SHORT_IT)",
            sourceEn = "WotC CFP ($RULES_UPDATED_SHORT_EN)",
        ),
        BracketRuleDefinition(
            id = "mass-land-denial",
            titleIt = "Mass Land Denial (MLD)",
            titleEn = "Mass Land Denial (MLD)",
            summaryIt = "Carte o strategie che distruggono, esiliano, rimbalzano o bloccano regolarmente 4 o più terre per giocatore senza rimpiazzarle (es. Armageddon, Winter Orb, Blood Moon, Gilt-Leaf Archdruid). Vorinclex, Voice of Hunger è stato rimosso dai Game Changers e non rientra nella definizione tecnica MLD.",
            summaryEn = "Cards or strategies that regularly destroy, exile, bounce, or lock down 4 or more lands per player without replacing them (e.g. Armageddon, Winter Orb, Blood Moon, Gilt-Leaf Archdruid). Vorinclex, Voice of Hunger was removed from Game Changers and does not fit the technical MLD definition.",
            bracketImpactIt = "Vietata in B1–B4 · qualsiasi effetto MLD spinge in B5 Unlimited",
            bracketImpactEn = "Prohibited in B1–B4 · any MLD effect pushes into B5 Unlimited",
            sourceIt = "WotC CFP + Scryfall otag:mass-land-denial + Commander Spellbook",
            sourceEn = "WotC CFP + Scryfall otag:mass-land-denial + Commander Spellbook",
        ),
        BracketRuleDefinition(
            id = "two-card-vs-commander-combos",
            titleIt = "Combo da 2 Carte vs Combo con il Comandante (3+ Carte)",
            titleEn = "2-Card Combos vs Commander Combos (3+ Cards)",
            summaryIt = "La vecchia eccezione del turno 6 è stata rimossa: qualsiasi vera combo da 2 carte che chiude la partita o crea un loop/lock infinito è vietata fino a B3 Clash. Le combo da 3+ carte (incluse quelle che usano il Comandante più altre 2 carte nel 99) sono consentite in B3 Clash.",
            summaryEn = "The old turn-6 exception was removed: any true 2-card combo that wins the game or creates an infinite loop/lock is prohibited up to B3 Clash. 3+ card combos (including ones using your Commander plus 2 cards in the 99) are allowed in B3 Clash.",
            bracketImpactIt = "Vere 2-carte → almeno B4 High-Power · 3+ carte (anche con Comandante) → ammesse in B3",
            bracketImpactEn = "True 2-card → at least B4 High-Power · 3+ card (even with Commander) → allowed in B3",
            sourceIt = "WotC CFP ($RULES_UPDATED_SHORT_IT) + Commander Spellbook",
            sourceEn = "WotC CFP ($RULES_UPDATED_SHORT_EN) + Commander Spellbook",
        ),
        BracketRuleDefinition(
            id = "extra-turns",
            titleIt = "Turni Extra (No Chaining in B1–B3)",
            titleEn = "Extra Turns (No Chaining in B1–B3)",
            summaryIt = "Fino a B3 Clash è consentita al massimo 1 carta che concede un turno extra, purché il mazzo non sia costruito per copiarla, ricastarla o concatenarla (es. motori ripetibili come Time Sieve, Nexus of Fate, Sage of Hours, Magistrate's Scepter).",
            summaryEn = "Up to B3 Clash at most 1 extra-turn card is allowed, provided the deck is not built to copy, recast, or chain it (e.g. repeatable engines like Time Sieve, Nexus of Fate, Sage of Hours, Magistrate's Scepter).",
            bracketImpactIt = "Max 1 non concatenabile in B1–B3 · turni extra multipli/a catena ammessi da B4",
            bracketImpactEn = "Max 1 non-chained in B1–B3 · multiple/chained extra turns allowed from B4",
            sourceIt = "WotC CFP ($RULES_UPDATED_SHORT_IT) + Scryfall otag:extra-turn",
            sourceEn = "WotC CFP ($RULES_UPDATED_SHORT_EN) + Scryfall otag:extra-turn",
        ),
        BracketRuleDefinition(
            id = "tutors-and-rule-zero",
            titleIt = "Tutori Non-Terra, Intento & Rule 0 (Minimo)",
            titleEn = "Nonland Tutors, Intent & Rule 0 (Floor)",
            summaryIt = "Il bracket calcolato dall'app è sempre un minimo strutturale: la densità di tutori non-terra, l'intento del mazzo, la sinergia e la velocità reale possono collocarlo in un bracket superiore durante il confronto pre-partita (Rule 0).",
            summaryEn = "The calculated bracket is always a structural floor: nonland tutor density, deck intent, synergy, and actual speed may place a deck in a higher bracket during the pre-game Rule 0 conversation.",
            bracketImpactIt = "Informativo · aiuta la valutazione Rule 0 pre-partita",
            bracketImpactEn = "Informational · guides pre-game Rule 0 evaluation",
            sourceIt = "WotC CFP ($RULES_UPDATED_SHORT_IT)",
            sourceEn = "WotC CFP ($RULES_UPDATED_SHORT_EN)",
        ),
    )

    fun defaultOfflineReferenceSnapshot(): BracketReferenceSnapshot {
        val gameChangers = OFFICIAL_GAME_CHANGERS.sorted().map { name ->
            BracketReferenceCard(
                name = name,
                pillar = gameChangerPillar(name),
                isPermanentFastMana = isPermanentFastMana(name),
            )
        }
        val fastMana = PERMANENT_FAST_MANA_CARDS.sorted().map { name ->
            BracketReferenceCard(
                name = name,
                pillar = GameChangerPillar.PERMANENT_FAST_MANA,
                isPermanentFastMana = true,
            )
        }
        val mld = MASS_LAND_DENIAL_CARDS.sorted().map { name ->
            BracketReferenceCard(name = name)
        }
        val extraTurns = EXTRA_TURN_CARDS.sorted().map { name ->
            BracketReferenceCard(name = name)
        }
        val tutors = NONLAND_TUTOR_CARDS.sorted().map { name ->
            BracketReferenceCard(
                name = name,
                pillar = gameChangerPillar(name),
            )
        }
        return BracketReferenceSnapshot(
            isFromLiveScryfall = false,
            fetchedAtMillis = null,
            errorMessage = null,
            gameChangers = gameChangers,
            permanentFastMana = fastMana,
            massLandDenial = mld,
            extraTurns = extraTurns,
            commanderBanned = emptyList(),
            nonlandTutors = tutors,
        )
    }

    /** The 12 official WotC Permanent Fast Mana Game Changers (Dec 14, 2026: 0 in B1–B3, max 3 in B4, 4+ -> B5). */
    val PERMANENT_FAST_MANA_CARDS: Set<String> = setOf(
        "Ancient Tomb",
        "Chrome Mox",
        "Gaea's Cradle",
        "Gemstone Caverns",
        "Grim Monolith",
        "Lion's Eye Diamond",
        "Mana Vault",
        "Mishra's Workshop",
        "Mox Amber",
        "Mox Diamond",
        "Mox Opal",
        "Serra's Sanctum",
    )

    val GAME_CHANGER_COMBO_PIECES: Set<String> = setOf(
        "Ad Nauseam",
        "Displacer Kitten",
        "Thassa's Oracle",
        "Underworld Breach",
    )

    val GAME_CHANGER_TUTORS: Set<String> = setOf(
        "Crop Rotation",
        "Demonic Consultation",
        "Demonic Tutor",
        "Enlightened Tutor",
        "Entomb",
        "Gamble",
        "Gifts Ungiven",
        "Imperial Seal",
        "Intuition",
        "Mystical Tutor",
        "Natural Order",
        "Survival of the Fittest",
        "Tainted Pact",
        "Vampiric Tutor",
        "Worldly Tutor",
    )

    val GAME_CHANGER_RESOURCE_ADVANTAGE: Set<String> = setOf(
        "Bolas's Citadel",
        "Field of the Dead",
        "Griselbrand",
        "Jeska's Will",
        "Necropotence",
        "Notion Thief",
        "Rhystic Study",
        "Seedborn Muse",
        "Smothering Tithe",
        "Sylvan Primordial",
        "The One Ring",
    )

    val GAME_CHANGER_DISRUPTION: Set<String> = setOf(
        "Aura Shards",
        "Braids, Cabal Minion",
        "Cyclonic Rift",
        "Drannith Magistrate",
        "Farewell",
        "Fierce Guardianship",
        "Force of Will",
        "Glacial Chasm",
        "Grand Arbiter Augustin IV",
        "Humility",
        "Mana Drain",
        "Narset, Parter of Veils",
        "Opposition Agent",
        "Orcish Bowmasters",
        "Teferi's Protection",
        "Tergrid, God of Fright // Tergrid's Lantern",
        "The Tabernacle at Pendrell Vale",
    )

    /** Official WotC Commander Game Changers list (59 cards, Dec 14, 2026, synced with Scryfall `is:gamechanger`). */
    val OFFICIAL_GAME_CHANGERS: Set<String> =
        PERMANENT_FAST_MANA_CARDS +
            GAME_CHANGER_COMBO_PIECES +
            GAME_CHANGER_TUTORS +
            GAME_CHANGER_RESOURCE_ADVANTAGE +
            GAME_CHANGER_DISRUPTION

    private val GAME_CHANGERS_NORMALIZED: Set<String> = buildNormalizedNameSet(OFFICIAL_GAME_CHANGERS)
    private val FAST_MANA_NORMALIZED: Set<String> = buildNormalizedNameSet(PERMANENT_FAST_MANA_CARDS)
    private val PILLAR_BY_NORMALIZED: Map<String, GameChangerPillar> = buildMap {
        fun register(names: Set<String>, pillar: GameChangerPillar) {
            names.forEach { raw ->
                put(raw.trim().lowercase(), pillar)
                put(normalizeCardName(raw), pillar)
            }
        }
        register(PERMANENT_FAST_MANA_CARDS, GameChangerPillar.PERMANENT_FAST_MANA)
        register(GAME_CHANGER_COMBO_PIECES, GameChangerPillar.COMBO_PIECES)
        register(GAME_CHANGER_TUTORS, GameChangerPillar.TUTORS)
        register(GAME_CHANGER_RESOURCE_ADVANTAGE, GameChangerPillar.RESOURCE_ADVANTAGE)
        register(GAME_CHANGER_DISRUPTION, GameChangerPillar.DISRUPTION)
    }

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
        "Gilt-Leaf Archdruid",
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
        val resultsEn: List<String> = results,
        val stepsEn: String = steps,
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
            resultsEn = listOf("Win the game"),
            stepsEn = "Cast Thassa's Oracle; with its trigger on the stack cast Demonic Consultation naming a card not in your deck to exile your library and win on resolution.",
        ),
        OfflineComboTemplate(
            id = "offline-thoracle-pact",
            cards = listOf("Thassa's Oracle", "Tainted Pact"),
            manaNeeded = "{1}{U}{U}{B}",
            manaValueNeeded = 4,
            earlyGame = true,
            results = listOf("Vinci la partita"),
            steps = "Lancia Thassa's Oracle; con il trigger in pila lancia Tainted Pact esiliando l'intero grimorio per vincere la partita.",
            resultsEn = listOf("Win the game"),
            stepsEn = "Cast Thassa's Oracle; with its trigger on the stack cast Tainted Pact exiling your library to win the game.",
        ),
        OfflineComboTemplate(
            id = "offline-exquisite-sanguine",
            cards = listOf("Exquisite Blood", "Sanguine Bond"),
            manaNeeded = "{8}{B}{B}",
            manaValueNeeded = 10,
            earlyGame = false,
            results = listOf("Perdita di vita infinita agli avversari", "Guadagno di vita infinito"),
            steps = "Con entrambi gli incantesimi in campo, fai perdere vita a un avversario o guadagna vita per innescare un loop infinito di drenaggio.",
            resultsEn = listOf("Infinite lifeloss for opponents", "Infinite lifegain"),
            stepsEn = "With both enchantments on the battlefield, have an opponent lose life or gain life to start an infinite drain loop.",
        ),
        OfflineComboTemplate(
            id = "offline-exquisite-vito",
            cards = listOf("Exquisite Blood", "Vito, Thorn of the Dusk Rose"),
            manaNeeded = "{6}{B}{B}",
            manaValueNeeded = 8,
            earlyGame = false,
            results = listOf("Perdita di vita infinita agli avversari", "Guadagno di vita infinito"),
            steps = "Con Exquisite Blood e Vito in gioco, qualsiasi guadagno di vita o perdita di vita avversaria innesca un loop letale.",
            resultsEn = listOf("Infinite lifeloss for opponents", "Infinite lifegain"),
            stepsEn = "With Exquisite Blood and Vito on the battlefield, any lifegain or opponent lifeloss triggers a lethal loop.",
        ),
        OfflineComboTemplate(
            id = "offline-exquisite-bloodthirsty",
            cards = listOf("Exquisite Blood", "Bloodthirsty Conqueror"),
            manaNeeded = "{7}{B}{B}{B}",
            manaValueNeeded = 10,
            earlyGame = false,
            results = listOf("Perdita di vita infinita agli avversari", "Guadagno di vita infinito"),
            steps = "Qualsiasi perdita di vita di un avversario o guadagno di vita attiva un loop infinito di vita e danni.",
            resultsEn = listOf("Infinite lifeloss for opponents", "Infinite lifegain"),
            stepsEn = "Any opponent lifeloss or lifegain triggers an infinite life and damage loop.",
        ),
        OfflineComboTemplate(
            id = "offline-bloodthirsty-sanguine",
            cards = listOf("Bloodthirsty Conqueror", "Sanguine Bond"),
            manaNeeded = "{6}{B}{B}{B}{B}",
            manaValueNeeded = 10,
            earlyGame = false,
            results = listOf("Perdita di vita infinita agli avversari", "Guadagno di vita infinito"),
            steps = "Guadagna vita o infliggi danni a un avversario per innescare il loop infinito tra Bloodthirsty Conqueror e Sanguine Bond.",
            resultsEn = listOf("Infinite lifeloss for opponents", "Infinite lifegain"),
            stepsEn = "Gain life or deal damage to an opponent to start the infinite loop between Bloodthirsty Conqueror and Sanguine Bond.",
        ),
        OfflineComboTemplate(
            id = "offline-bloodthirsty-vito",
            cards = listOf("Bloodthirsty Conqueror", "Vito, Thorn of the Dusk Rose"),
            manaNeeded = "{5}{B}{B}{B}",
            manaValueNeeded = 8,
            earlyGame = false,
            results = listOf("Perdita di vita infinita agli avversari", "Guadagno di vita infinito"),
            steps = "Guadagna vita o fai perdere vita a un avversario per chiudere il tavolo in loop infinito.",
            resultsEn = listOf("Infinite lifeloss for opponents", "Infinite lifegain"),
            stepsEn = "Gain life or cause an opponent to lose life to drain the table in an infinite loop.",
        ),
        OfflineComboTemplate(
            id = "offline-heliod-ballista",
            cards = listOf("Heliod, Sun-Crowned", "Walking Ballista"),
            manaNeeded = "{5}{W}{W}",
            manaValueNeeded = 7,
            earlyGame = true,
            results = listOf("Danno infinito", "Guadagno di vita infinito"),
            steps = "Dai Legame Vitale a Walking Ballista (con almeno 2 segnalini +1/+1) tramite Heliod, poi rimuovi un segnalino per infliggere 1 danno, guadagnare 1 vita e rimettere un segnalino +1/+1 in loop.",
            resultsEn = listOf("Infinite damage", "Infinite lifegain"),
            stepsEn = "Give Walking Ballista (with at least 2 +1/+1 counters) lifelink via Heliod, then remove a counter to deal 1 damage, gain 1 life, and put a +1/+1 counter back in a loop.",
        ),
        OfflineComboTemplate(
            id = "offline-dramatic-scepter",
            cards = listOf("Isochron Scepter", "Dramatic Reversal"),
            manaNeeded = "{4}",
            manaValueNeeded = 4,
            earlyGame = true,
            results = listOf("Mana infinito", "STAP infinito dei permanenti non-terra", "Storm infinito"),
            steps = "Imprimi Dramatic Reversal su Isochron Scepter con artefatti/creature da mana che generano almeno 3 mana; attiva lo Scettro per stappare tutto e generare mana infinito.",
            resultsEn = listOf("Infinite mana", "Infinite untap of nonland permanents", "Infinite storm count"),
            stepsEn = "Imprint Dramatic Reversal onto Isochron Scepter with nonland mana sources producing at least 3 mana; activate Scepter to untap everything and net infinite mana.",
        ),
        OfflineComboTemplate(
            id = "offline-kiki-conscripts",
            cards = listOf("Kiki-Jiki, Mirror Breaker", "Zealous Conscripts"),
            manaNeeded = "{6}{R}{R}{R}{R}",
            manaValueNeeded = 10,
            earlyGame = false,
            results = listOf("Pedine creatura con rapidità infinite"),
            steps = "Attiva Kiki-Jiki copiando Zealous Conscripts; la copia entra e stappa Kiki-Jiki. Ripeti per pedine infinite con rapidità.",
            resultsEn = listOf("Infinite creature tokens with haste"),
            stepsEn = "Activate Kiki-Jiki copying Zealous Conscripts; the token enters and untaps Kiki-Jiki. Repeat for infinite hasty tokens.",
        ),
        OfflineComboTemplate(
            id = "offline-kiki-felidar",
            cards = listOf("Kiki-Jiki, Mirror Breaker", "Felidar Guardian"),
            manaNeeded = "{5}{R}{R}{R}{W}",
            manaValueNeeded = 9,
            earlyGame = false,
            results = listOf("Pedine creatura con rapidità infinite"),
            steps = "Copia Felidar Guardian con Kiki-Jiki; la copia esilia e rimette in campo Kiki-Jiki stappato. Ripeti per attaccanti infiniti.",
            resultsEn = listOf("Infinite creature tokens with haste"),
            stepsEn = "Copy Felidar Guardian with Kiki-Jiki; the token blinks Kiki-Jiki untapped. Repeat for infinite attackers.",
        ),
        OfflineComboTemplate(
            id = "offline-kiki-restoration",
            cards = listOf("Kiki-Jiki, Mirror Breaker", "Restoration Angel"),
            manaNeeded = "{5}{R}{R}{R}{W}",
            manaValueNeeded = 9,
            earlyGame = false,
            results = listOf("Pedine creatura con rapidità e volare infinite"),
            steps = "Copia Restoration Angel con Kiki-Jiki; la copia blinka Kiki-Jiki stappato per pedine infinite con volare e rapidità.",
            resultsEn = listOf("Infinite creature tokens with flying and haste"),
            stepsEn = "Copy Restoration Angel with Kiki-Jiki; the token blinks Kiki-Jiki untapped for infinite flying hasty tokens.",
        ),
        OfflineComboTemplate(
            id = "offline-niv-curiosity",
            cards = listOf("Niv-Mizzet, Parun", "Curiosity"),
            manaNeeded = "{U}{U}{U}{U}{R}{R}{R}",
            manaValueNeeded = 7,
            earlyGame = false,
            results = listOf("Pesca quasi infinita", "Danni pari alle carte nel grimorio"),
            steps = "Incanta Niv-Mizzet, Parun con Curiosity; pescare 1 carta infligge 1 danno e fa pescare un'altra carta in loop.",
            resultsEn = listOf("Near-infinite card draw", "Damage equal to cards in library"),
            stepsEn = "Enchant Niv-Mizzet, Parun with Curiosity; drawing a card deals 1 damage and triggers another draw in a loop.",
        ),
        OfflineComboTemplate(
            id = "offline-niv-ophidian",
            cards = listOf("Niv-Mizzet, Parun", "Ophidian Eye"),
            manaNeeded = "{2}{U}{U}{U}{U}{R}{R}{R}",
            manaValueNeeded = 9,
            earlyGame = false,
            results = listOf("Pesca quasi infinita", "Danni pari alle carte nel grimorio"),
            steps = "Incanta Niv-Mizzet, Parun con Ophidian Eye per innescare il loop danno-pesca.",
            resultsEn = listOf("Near-infinite card draw", "Damage equal to cards in library"),
            stepsEn = "Enchant Niv-Mizzet, Parun with Ophidian Eye to start the damage-draw loop.",
        ),
        OfflineComboTemplate(
            id = "offline-basalt-rings",
            cards = listOf("Basalt Monolith", "Rings of Brighthearth"),
            manaNeeded = "{6}",
            manaValueNeeded = 6,
            earlyGame = true,
            results = listOf("Mana incolore infinito"),
            steps = "Tappa Basalt Monolith per {C}{C}{C}, paga {3} per stapparlo e copia l'abilità con {2} tramite Rings of Brighthearth per ottenere +1 mana netto a ciclo.",
            resultsEn = listOf("Infinite colorless mana"),
            stepsEn = "Tap Basalt Monolith for {C}{C}{C}, pay {3} to untap it, and copy the untap ability with {2} via Rings of Brighthearth for +1 net mana per cycle.",
        ),
        OfflineComboTemplate(
            id = "offline-basalt-kinnan",
            cards = listOf("Basalt Monolith", "Kinnan, Bonder Prodigy"),
            manaNeeded = "{3}{G}{U}",
            manaValueNeeded = 5,
            earlyGame = true,
            results = listOf("Mana incolore infinito"),
            steps = "Con Kinnan in campo, Basalt Monolith genera 4 mana incolori e costa 3 per stapparsi: mana incolore infinito.",
            resultsEn = listOf("Infinite colorless mana"),
            stepsEn = "With Kinnan on the battlefield, Basalt Monolith taps for 4 colorless mana and untaps for 3: infinite colorless mana.",
        ),
        OfflineComboTemplate(
            id = "offline-basalt-forsaken",
            cards = listOf("Basalt Monolith", "Forsaken Monument"),
            manaNeeded = "{8}",
            manaValueNeeded = 8,
            earlyGame = false,
            results = listOf("Mana incolore infinito"),
            steps = "Forsaken Monument fa produrre 4 mana incolori a Basalt Monolith, permettendo di stapparlo a 3 in loop.",
            resultsEn = listOf("Infinite colorless mana"),
            stepsEn = "Forsaken Monument makes Basalt Monolith tap for 4 colorless mana while costing 3 to untap in a loop.",
        ),
        OfflineComboTemplate(
            id = "offline-mikaeus-triskelion",
            cards = listOf("Mikaeus, the Unhallowed", "Triskelion"),
            manaNeeded = "{9}{B}{B}{B}",
            manaValueNeeded = 12,
            earlyGame = false,
            results = listOf("Danno infinito"),
            steps = "Rimuovi 1 segnalino da Triskelion per infliggere 1 danno a un avversario e 2 segnalini su se stesso; rientra con Immortale grazie a Mikaeus con 4 segnalini e ripete all'infinito.",
            resultsEn = listOf("Infinite damage"),
            stepsEn = "Remove 1 counter from Triskelion to deal 1 damage to an opponent and 2 counters to itself; it returns via Undying from Mikaeus with 4 counters and loops.",
        ),
        OfflineComboTemplate(
            id = "offline-godo-helm",
            cards = listOf("Godo, Bandit Warlord", "Helm of the Host"),
            manaNeeded = "{10}{R}",
            manaValueNeeded = 11,
            earlyGame = true,
            results = listOf("Fasi di combattimento infinite"),
            steps = "Godo cerca Helm of the Host; equipaggiandolo, all'inizio del combattimento crea una copia non leggendaria di Godo che genera una nuova fase di combattimento in loop.",
            resultsEn = listOf("Infinite combat phases"),
            stepsEn = "Godo tutors Helm of the Host; equipped at combat, it creates a nonlegendary copy of Godo generating another combat phase infinitely.",
        ),
        OfflineComboTemplate(
            id = "offline-rosie-scurry-oak",
            cards = listOf("Rosie Cotton of South Lane", "Scurry Oak"),
            manaNeeded = "{4}{W}{G}",
            manaValueNeeded = 6,
            earlyGame = false,
            results = listOf("Pedine Scoiattolo 1/1 infinite", "Segnalini +1/+1 infiniti su Scurry Oak"),
            steps = "Quando entra una pedina (es. Cibo di Rosie), Rosie mette un segnalino +1/+1 su Scurry Oak, che crea uno Scoiattolo e riattiva Rosie all'infinito.",
            resultsEn = listOf("Infinite 1/1 Squirrel tokens", "Infinite +1/+1 counters on Scurry Oak"),
            stepsEn = "When a token enters, Rosie puts a +1/+1 counter on Scurry Oak, creating a Squirrel token that re-triggers Rosie infinitely.",
        ),
        OfflineComboTemplate(
            id = "offline-rosie-herd-baloth",
            cards = listOf("Rosie Cotton of South Lane", "Herd Baloth"),
            manaNeeded = "{5}{W}{G}{G}",
            manaValueNeeded = 8,
            earlyGame = false,
            results = listOf("Pedine Bestia 4/4 infinite", "Segnalini +1/+1 infiniti su Herd Baloth"),
            steps = "Creando una pedina, Rosie mette un +1/+1 su Herd Baloth che genera una Bestia 4/4 riattivando Rosie all'infinito.",
            resultsEn = listOf("Infinite 4/4 Beast tokens", "Infinite +1/+1 counters on Herd Baloth"),
            stepsEn = "When a token enters, Rosie puts a +1/+1 counter on Herd Baloth, creating a 4/4 Beast token that loops endlessly.",
        ),
        OfflineComboTemplate(
            id = "offline-painter-grindstone",
            cards = listOf("Painter's Servant", "Grindstone"),
            manaNeeded = "{6}",
            manaValueNeeded = 6,
            earlyGame = true,
            results = listOf("Macina l'intero grimorio di un avversario"),
            steps = "Painter's Servant rende tutte le carte dello stesso colore; attivare Grindstone macina l'intero mazzo dell'avversario.",
            resultsEn = listOf("Mill an opponent's entire library"),
            stepsEn = "Painter's Servant makes every card share the chosen color; activating Grindstone mills the target opponent's whole library.",
        ),
        OfflineComboTemplate(
            id = "offline-bruvac-maddening",
            cards = listOf("Bruvac the Grandiloquent", "Maddening Cacophony"),
            manaNeeded = "{6}{U}{U}{U}",
            manaValueNeeded = 9,
            earlyGame = false,
            results = listOf("Macina l'intero grimorio di tutti gli avversari"),
            steps = "Con Bruvac in campo, lancia Maddening Cacophony potenziato (kicked): metà grimorio raddoppiato macina il 100% del mazzo avversario.",
            resultsEn = listOf("Mill every opponent's entire library"),
            stepsEn = "With Bruvac on the battlefield, cast a kicked Maddening Cacophony: doubled half-library mills 100% of every opponent's deck.",
        ),
        OfflineComboTemplate(
            id = "offline-worldgorger-animate",
            cards = listOf("Worldgorger Dragon", "Animate Dead"),
            manaNeeded = "{1}{B}",
            manaValueNeeded = 2,
            earlyGame = true,
            results = listOf("Mana infinito", "ETB infiniti dei permanenti"),
            steps = "Rianima Worldgorger Dragon dal cimitero con Animate Dead; esilia i tuoi permanenti incluso Animate Dead, che sacrifica il drago e rimette tutto in campo stappato in loop.",
            resultsEn = listOf("Infinite mana", "Infinite ETB triggers"),
            stepsEn = "Reanimate Worldgorger Dragon with Animate Dead; it exiles your permanents including Animate Dead, sacrificing the Dragon and returning everything untapped in a loop.",
        ),
    )

    fun normalizeCardName(name: String): String =
        name.substringBefore(" // ").trim().lowercase()

    fun isGameChanger(cardName: String): Boolean {
        val full = cardName.trim().lowercase()
        val front = normalizeCardName(cardName)
        return full in GAME_CHANGERS_NORMALIZED || front in GAME_CHANGERS_NORMALIZED
    }

    fun isPermanentFastMana(cardName: String): Boolean {
        val full = cardName.trim().lowercase()
        val front = normalizeCardName(cardName)
        return full in FAST_MANA_NORMALIZED || front in FAST_MANA_NORMALIZED
    }

    fun gameChangerPillar(cardName: String): GameChangerPillar? {
        val full = cardName.trim().lowercase()
        val front = normalizeCardName(cardName)
        return PILLAR_BY_NORMALIZED[full] ?: PILLAR_BY_NORMALIZED[front]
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
        lang: ResolvedAppLanguage = AppLocalization.current,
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

        val permanentFastMana = distinctByNorm.values
            .filter { CommanderBracketKnowledge.isPermanentFastMana(it.cardName) }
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
        val commanderNormNames = playableCards
            .filter { it.entry.board == DeckBoard.COMMANDER }
            .map { CommanderBracketKnowledge.normalizeCardName(it.cardName) }
            .toSet()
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
            val hasCommanderPiece = template.cards.any { reqName ->
                CommanderBracketKnowledge.normalizeCardName(reqName) in commanderNormNames
            }
            if (missing.isEmpty()) {
                includedCombos += DeckComboModel(
                    id = template.id,
                    cardNames = template.cards,
                    cardImageUrls = matchedCards.associate { it.cardName to (it.imageUriSmall ?: it.imageUriNormal) },
                    cardArtCropUrls = matchedCards.associate { it.cardName to it.imageUriArtCrop },
                    manaNeeded = template.manaNeeded,
                    manaValueNeeded = template.manaValueNeeded,
                    steps = if (lang == ResolvedAppLanguage.EN) template.stepsEn else template.steps,
                    results = if (lang == ResolvedAppLanguage.EN) template.resultsEn else template.results,
                    bracketTag = if (template.earlyGame) "R" else "S",
                    isTwoCard = true,
                    includesCommander = hasCommanderPiece,
                    speed = if (template.earlyGame) 4 else 7,
                    isAlmostIncluded = false,
                )
            } else if (missing.size == 1 && matchedCards.isNotEmpty()) {
                almostIncluded += DeckComboModel(
                    id = "${template.id}-almost",
                    cardNames = template.cards,
                    cardImageUrls = matchedCards.associate { it.cardName to (it.imageUriSmall ?: it.imageUriNormal) },
                    cardArtCropUrls = matchedCards.associate { it.cardName to it.imageUriArtCrop },
                    manaNeeded = template.manaNeeded,
                    manaValueNeeded = template.manaValueNeeded,
                    steps = if (lang == ResolvedAppLanguage.EN) template.stepsEn else template.steps,
                    results = if (lang == ResolvedAppLanguage.EN) template.resultsEn else template.results,
                    bracketTag = if (template.earlyGame) "R" else "S",
                    isTwoCard = true,
                    includesCommander = hasCommanderPiece,
                    speed = if (template.earlyGame) 4 else 7,
                    isAlmostIncluded = true,
                    missingCardNames = missing,
                )
            }
        }

        val twoCardCombos = includedCombos.filter { it.isTwoCard }
        val commanderCombos = includedCombos.filter { it.includesCommander && !it.isTwoCard }
        val bracket = evaluateBracketDec2026(
            gameChangers = gameChangers,
            permanentFastMana = permanentFastMana,
            massLandDenial = massLandDenial,
            extraTurns = extraTurns,
            twoCardCombos = twoCardCombos,
            nonlandTutors = nonlandTutors,
            spellbookBracketTag = null,
        )

        val reasons = buildReasons(
            bracket = bracket,
            gameChangers = gameChangers,
            permanentFastMana = permanentFastMana,
            massLandDenial = massLandDenial,
            extraTurns = extraTurns,
            twoCardCombos = twoCardCombos,
            nonlandTutors = nonlandTutors,
            bannedCards = bannedCards,
            lang = lang,
            commanderCombos = commanderCombos,
        )

        return CommanderDeckAnalysis(
            calculatedBracket = bracket,
            isFromOnlineSpellbook = false,
            gameChangers = gameChangers,
            permanentFastMana = permanentFastMana,
            massLandDenial = massLandDenial,
            extraTurns = extraTurns,
            nonlandTutors = nonlandTutors,
            bannedCards = bannedCards,
            twoCardCombos = twoCardCombos,
            commanderCombos = commanderCombos,
            includedCombos = includedCombos,
            almostIncludedCombos = almostIncluded,
            averageComboSalt = null,
            reasonsIt = reasons,
            analyzedAtMillis = analyzedAtMillis,
            onlineError = onlineError,
        )
    }

    /**
     * Authoritative December 14, 2026 WotC Commander Brackets rule engine (shared by both
     * offline estimator and online Commander Spellbook merger):
     * - B5 Unlimited: any Mass Land Denial OR 7+ Game Changers OR 4+ Permanent Fast Mana
     * - B4 High-Power: 4–6 Game Changers OR 1–3 Permanent Fast Mana OR any 2-card combo OR chained extra turns
     * - B3 Clash: 1–3 Game Changers (0 Fast Mana, 0 2-card combos, 0 MLD, max 1 non-chained extra turn)
     * - B1 Exhibition: Spellbook explicitly tags "E" with zero flagged cards/combos/tutors
     * - B2 Battlecruiser: default minimum when 0 Game Changers, 0 2-card combos, 0 MLD
     */
    fun evaluateBracketDec2026(
        gameChangers: List<String>,
        permanentFastMana: List<String>,
        massLandDenial: List<String>,
        extraTurns: List<String>,
        twoCardCombos: List<DeckComboModel>,
        nonlandTutors: List<String>,
        spellbookBracketTag: String?,
        hasMldCombo: Boolean = false,
        hasExtraTurnCombo: Boolean = false,
    ): CommanderBracket {
        val hasChainedExtraTurns = extraTurns.size >= 2 || extraTurns.any {
            val n = CommanderBracketKnowledge.normalizeCardName(it)
            n == "time sieve" || n == "nexus of fate" || n == "sage of hours" || n == "magistrate's scepter"
        }

        return when {
            massLandDenial.isNotEmpty() || hasMldCombo || gameChangers.size > 6 || permanentFastMana.size > 3 ->
                CommanderBracket.UNLIMITED

            gameChangers.size >= 4 || permanentFastMana.isNotEmpty() || twoCardCombos.isNotEmpty() || hasChainedExtraTurns || hasExtraTurnCombo ->
                CommanderBracket.HIGH_POWER

            gameChangers.isNotEmpty() ->
                CommanderBracket.CLASH

            spellbookBracketTag.equals("E", ignoreCase = true) &&
                extraTurns.isEmpty() &&
                nonlandTutors.isEmpty() ->
                CommanderBracket.EXHIBITION

            else ->
                CommanderBracket.BATTLECRUISER
        }
    }

    fun buildReasonsIt(
        bracket: CommanderBracket,
        gameChangers: List<String>,
        permanentFastMana: List<String>,
        massLandDenial: List<String>,
        extraTurns: List<String>,
        twoCardCombos: List<DeckComboModel>,
        nonlandTutors: List<String>,
        bannedCards: List<String>,
    ): List<String> = buildReasons(
        bracket = bracket,
        gameChangers = gameChangers,
        permanentFastMana = permanentFastMana,
        massLandDenial = massLandDenial,
        extraTurns = extraTurns,
        twoCardCombos = twoCardCombos,
        nonlandTutors = nonlandTutors,
        bannedCards = bannedCards,
        lang = ResolvedAppLanguage.IT,
    )

    fun buildReasons(
        bracket: CommanderBracket,
        gameChangers: List<String>,
        permanentFastMana: List<String>,
        massLandDenial: List<String>,
        extraTurns: List<String>,
        twoCardCombos: List<DeckComboModel>,
        nonlandTutors: List<String>,
        bannedCards: List<String>,
        lang: ResolvedAppLanguage = AppLocalization.current,
        hasMldCombo: Boolean = false,
        hasExtraTurnCombo: Boolean = false,
        commanderCombos: List<DeckComboModel> = emptyList(),
    ): List<String> = buildList {
        if (bannedCards.isNotEmpty()) {
            add(
                tr(
                    "Contiene ${bannedCards.size} carta/e bandita/e in Commander.",
                    "Contains ${bannedCards.size} banned Commander card(s).",
                    lang,
                ),
            )
        }
        if (massLandDenial.isNotEmpty()) {
            add(
                tr(
                    "${massLandDenial.size} effetto/i di Mass Land Denial: vietati in B1–B4, collocano il mazzo in Bracket 5 · Unlimited.",
                    "${massLandDenial.size} Mass Land Denial effect(s): prohibited in B1–B4, placing the deck in Bracket 5 · Unlimited.",
                    lang,
                ),
            )
        } else if (hasMldCombo) {
            add(
                tr(
                    "Combo di Mass Land Denial rilevata: vietata in B1–B4, colloca il mazzo in Bracket 5 · Unlimited.",
                    "Mass Land Denial combo detected: prohibited in B1–B4, placing the deck in Bracket 5 · Unlimited.",
                    lang,
                ),
            )
        }
        when {
            gameChangers.size > 6 -> add(
                tr(
                    "${gameChangers.size} Game Changers (limite B4 High-Power: max 6) → Bracket 5 · Unlimited.",
                    "${gameChangers.size} Game Changers (B4 High-Power cap: max 6) → Bracket 5 · Unlimited.",
                    lang,
                ),
            )
            gameChangers.size >= 4 -> add(
                tr(
                    "${gameChangers.size} Game Changers (4–6 consentiti in B4 High-Power, limite B3: max 3).",
                    "${gameChangers.size} Game Changers (4–6 allowed in B4 High-Power, B3 cap: max 3).",
                    lang,
                ),
            )
            gameChangers.isNotEmpty() -> add(
                tr(
                    "${gameChangers.size} Game Changer${if (gameChangers.size == 1) "" else "s"} (1–3 consentiti in Bracket 3 · Clash).",
                    "${gameChangers.size} Game Changer${if (gameChangers.size == 1) "" else "s"} (1–3 allowed in Bracket 3 · Clash).",
                    lang,
                ),
            )
        }
        when {
            permanentFastMana.size > 3 -> add(
                tr(
                    "${permanentFastMana.size} carte Permanent Fast Mana (limite B4: max 3) → Bracket 5 · Unlimited.",
                    "${permanentFastMana.size} Permanent Fast Mana cards (B4 cap: max 3) → Bracket 5 · Unlimited.",
                    lang,
                ),
            )
            permanentFastMana.isNotEmpty() -> add(
                tr(
                    "${permanentFastMana.size} carta/e Permanent Fast Mana: vietate in B3 Clash, collocano il mazzo almeno in Bracket 4 · High-Power.",
                    "${permanentFastMana.size} Permanent Fast Mana card(s): banned in B3 Clash, placing the deck at least in Bracket 4 · High-Power.",
                    lang,
                ),
            )
        }
        if (twoCardCombos.isNotEmpty()) {
            add(
                tr(
                    "${twoCardCombos.size} combo da 2 carte rilevata: vietate in B1–B3 Clash (regole 14 Dic 2026), collocano il mazzo almeno in Bracket 4 · High-Power.",
                    "${twoCardCombos.size} 2-card combo(s) detected: prohibited in B1–B3 Clash (Dec 14, 2026 rules), placing the deck at least in Bracket 4 · High-Power.",
                    lang,
                ),
            )
        }
        if (commanderCombos.isNotEmpty()) {
            add(
                tr(
                    "${commanderCombos.size} combo da 3+ carte con il Comandante (non alza il bracket a B4; utile da segnalare in Rule 0).",
                    "${commanderCombos.size} 3+ card Commander combo(s) (does not raise bracket to B4; worth mentioning in Rule 0).",
                    lang,
                ),
            )
        }
        if (extraTurns.size >= 2) {
            add(
                tr(
                    "${extraTurns.size} carte per Turni Extra (turni extra a catena ammessi da Bracket 4 · High-Power).",
                    "${extraTurns.size} Extra Turn cards (chained extra turns allowed from Bracket 4 · High-Power).",
                    lang,
                ),
            )
        } else if (extraTurns.size == 1) {
            val n = CommanderBracketKnowledge.normalizeCardName(extraTurns.first())
            if (n == "time sieve" || n == "nexus of fate" || n == "sage of hours" || n == "magistrate's scepter") {
                add(
                    tr(
                        "Motore di turni extra ripetibili (${extraTurns.first()}) → almeno Bracket 4 · High-Power.",
                        "Repeatable extra-turn engine (${extraTurns.first()}) → at least Bracket 4 · High-Power.",
                        lang,
                    ),
                )
            } else {
                add(
                    tr(
                        "1 carta per Turno Extra (${extraTurns.first()}, consentita fino a B3 se non concatenabile).",
                        "1 Extra Turn card (${extraTurns.first()}, allowed up to B3 if non-chained).",
                        lang,
                    ),
                )
            }
        }
        if (hasExtraTurnCombo && extraTurns.size < 2) {
            add(
                tr(
                    "Combo per turni extra ripetibili/infiniti rilevata → almeno Bracket 4 · High-Power.",
                    "Repeatable/infinite extra-turn combo detected → at least Bracket 4 · High-Power.",
                    lang,
                ),
            )
        }
        if (nonlandTutors.isNotEmpty()) {
            add(
                tr(
                    "${nonlandTutors.size} tutore/i non-terra rilevati (da segnalare nel confronto pre-partita).",
                    "${nonlandTutors.size} nonland tutor(s) detected (worth mentioning in pre-game Rule 0).",
                    lang,
                ),
            )
        }
        if (isEmpty()) {
            add(
                tr(
                    "Nessun Game Changer, nessuna Permanent Fast Mana, nessuna MLD e nessuna combo da 2 carte (${bracket.localizedLabel(lang)}).",
                    "No Game Changers, Permanent Fast Mana, MLD, or 2-card combos (${bracket.localizedLabel(lang)}).",
                    lang,
                ),
            )
        }
    }
}

enum class ComboCategoryFilter(val labelIt: String, val labelEn: String) {
    ALL("Tutte", "All"),
    WINCON("Wincon", "Wincons"),
    LOCK("Lock", "Locks"),
    ENABLER("Enabler", "Enablers");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

data class ComboOutcomeBucket(
    val key: String,
    val labelIt: String,
    val labelEn: String,
    val count: Int,
    val sharePercent: Double,
    val comboIds: List<String>,
) {
    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

data class ComboAnchorStat(
    val cardName: String,
    val comboCount: Int,
    val isCommander: Boolean,
)

data class DeckComboReport(
    val comboScore: Double = 0.0,
    val letterGrade: ReportLetterGrade = ReportLetterGrade.C,
    val verdictLabelIt: String = "Nessuna combo rilevata",
    val verdictLabelEn: String = "No combos detected",
    val verdictSummaryIt: String = "Il mazzo vince tramite combattimento o valore incrementale.",
    val verdictSummaryEn: String = "The deck wins via combat or incremental value.",
    val characteristicTags: List<Pair<String, String>> = emptyList(),
    val totalCombos: Int = 0,
    val twoCardCount: Int = 0,
    val threePlusCardCount: Int = 0,
    val winconCount: Int = 0,
    val lockCount: Int = 0,
    val enablerCount: Int = 0,
    val nonLandCardsTouchingCombo: Int = 0,
    val nonLandComboTouchPercent: Double = 0.0,
    val avgCombosPerComboCard: Double = 0.0,
    val primaryAnchor: ComboAnchorStat? = null,
    val topAnchors: List<ComboAnchorStat> = emptyList(),
    val outcomeBuckets: List<ComboOutcomeBucket> = emptyList(),
    val speedLabelIt: String = "—",
    val speedLabelEn: String = "—",
    val comboCategoryById: Map<String, ComboCategoryFilter> = emptyMap(),
) {
    fun localizedVerdictLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) verdictLabelEn else verdictLabelIt

    fun localizedVerdictSummary(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) verdictSummaryEn else verdictSummaryIt

    fun localizedSpeedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) speedLabelEn else speedLabelIt
}

/**
 * Pure Kotlin mechanical combo-shape analyzer inspired by Commander Salt's Combos tab.
 */
object DeckComboAnalyzer {
    fun analyze(
        cards: List<DeckCardView>,
        analysis: CommanderDeckAnalysis?,
        lang: ResolvedAppLanguage = AppLocalization.current,
    ): DeckComboReport {
        val combos = analysis?.includedCombos.orEmpty()
        if (combos.isEmpty()) {
            return DeckComboReport()
        }

        val playableNonLand = cards.filter { it.entry.board.countsTowardPlayableDeck && !it.isLand && it.entry.totalQuantity > 0 }
        val nonLandNames = playableNonLand.map { it.cardName.trim().lowercase() }.toSet()
        val commanderNames = cards
            .filter { it.entry.board == DeckBoard.COMMANDER }
            .map { it.cardName.trim().lowercase() }
            .toSet()

        val categoryById = mutableMapOf<String, ComboCategoryFilter>()
        val anchorCounts = mutableMapOf<String, Pair<String, Int>>()
        val touchingNonLand = mutableSetOf<String>()
        val outcomeIds = mutableMapOf<String, MutableList<String>>()
        var twoCard = 0
        var threePlus = 0
        var wincons = 0
        var locks = 0
        var enablers = 0
        var rawComboScore = 0.0

        val cardCmcByName = cards.associate { it.cardName.trim().lowercase() to it.cmc }

        var totalAvgPieceMv = 0.0
        combos.forEachIndexed { idx, combo ->
            val producesLower = combo.results.joinToString(" ").lowercase()
            val cat = when {
                combo.isExtraTurn ||
                    producesLower.contains("win the game") ||
                    producesLower.contains("infinite damage") ||
                    producesLower.contains("infinite life loss") ||
                    producesLower.contains("infinite mill") ||
                    producesLower.contains("infinite turns") -> ComboCategoryFilter.WINCON
                combo.isLock ||
                    combo.isMassLandDenial ||
                    producesLower.contains("lock") ||
                    producesLower.contains("opponents can't") ||
                    producesLower.contains("destroy all lands") -> ComboCategoryFilter.LOCK
                else -> ComboCategoryFilter.ENABLER
            }
            categoryById[combo.id] = cat
            when (cat) {
                ComboCategoryFilter.WINCON -> wincons++
                ComboCategoryFilter.LOCK -> locks++
                else -> enablers++
            }

            if (combo.isTwoCard) twoCard++ else threePlus++

            val basePts = when (cat) {
                ComboCategoryFilter.WINCON -> 25.0
                ComboCategoryFilter.LOCK -> 14.0
                else -> 10.0
            }
            val speedMult = if (combo.isTwoCard) 1.25 else 1.0
            val redundancyDecay = 1.0 / (1.0 + idx * 0.14)
            rawComboScore += basePts * speedMult * redundancyDecay

            val pieceMvs = combo.cardNames.mapNotNull { cardCmcByName[it.trim().lowercase()] }
            totalAvgPieceMv += if (pieceMvs.isNotEmpty()) pieceMvs.average() else 3.5

            combo.cardNames.forEach { name ->
                val norm = name.trim().lowercase()
                if (norm in nonLandNames) touchingNonLand += norm
                val prev = anchorCounts[norm]
                anchorCounts[norm] = name to ((prev?.second ?: 0) + 1)
            }

            val buckets = mutableSetOf<String>()
            if (producesLower.contains("win the game")) buckets += "win_game"
            if (producesLower.contains("infinite mana") || producesLower.contains("infinite colored mana")) buckets += "inf_mana"
            if (producesLower.contains("infinite damage") || producesLower.contains("infinite life loss")) buckets += "inf_damage"
            if (producesLower.contains("infinite draw") || producesLower.contains("draw your library")) buckets += "inf_draw"
            if (producesLower.contains("infinite etb") || producesLower.contains("infinite ltb") || producesLower.contains("infinite dies")) buckets += "inf_etb"
            if (producesLower.contains("infinite token") || producesLower.contains("infinite creature")) buckets += "inf_tokens"
            if (producesLower.contains("infinite turns")) buckets += "inf_turns"
            if (producesLower.contains("lock") || producesLower.contains("opponents can't")) buckets += "lock"
            if (producesLower.contains("infinite mill")) buckets += "inf_mill"
            if (buckets.isEmpty()) buckets += "other"
            buckets.forEach { b -> outcomeIds.getOrPut(b) { mutableListOf() } += combo.id }
        }

        val outcomeLabels = mapOf(
            "win_game" to ("Vince la partita" to "Win Game"),
            "inf_mana" to ("Mana Infinito" to "Infinite Mana"),
            "inf_damage" to ("Danno / Drain Infinito" to "Infinite Damage"),
            "inf_draw" to ("Pesca Infinita" to "Infinite Draw"),
            "inf_etb" to ("ETB / LTB Infiniti" to "Infinite ETB/LTB"),
            "inf_tokens" to ("Token Infiniti" to "Infinite Tokens"),
            "inf_turns" to ("Turni Infiniti" to "Infinite Turns"),
            "lock" to ("Lock del Tavolo" to "Table Lock"),
            "inf_mill" to ("Mill Infinito" to "Infinite Mill"),
            "other" to ("Altro Motore" to "Other Engine"),
        )
        val outcomeBuckets = outcomeIds.entries
            .map { (key, ids) ->
                val labels = outcomeLabels[key] ?: (key to key)
                ComboOutcomeBucket(
                    key = key,
                    labelIt = labels.first,
                    labelEn = labels.second,
                    count = ids.size,
                    sharePercent = ((ids.size.toDouble() / combos.size) * 100.0 * 10.0).roundToInt() / 10.0,
                    comboIds = ids,
                )
            }
            .sortedByDescending { it.count }

        val topAnchors = anchorCounts.entries
            .sortedByDescending { it.value.second }
            .take(5)
            .map { (norm, pair) ->
                ComboAnchorStat(
                    cardName = pair.first,
                    comboCount = pair.second,
                    isCommander = norm in commanderNames,
                )
            }

        val touchPct = if (playableNonLand.isNotEmpty()) {
            ((touchingNonLand.size.toDouble() / playableNonLand.size) * 100.0 * 10.0).roundToInt() / 10.0
        } else {
            0.0
        }
        val avgPerCard = if (touchingNonLand.isNotEmpty()) {
            ((combos.size.toDouble() / touchingNonLand.size) * 10.0).roundToInt() / 10.0
        } else {
            0.0
        }

        val meanPieceMv = totalAvgPieceMv / combos.size
        val (speedIt, speedEn) = when {
            meanPieceMv <= 3.0 -> "Veloce (MV medio ≤3)" to "Fast (avg MV ≤3)"
            meanPieceMv <= 4.5 -> "Moderata (MV medio ≤4.5)" to "Moderate (avg MV ≤4.5)"
            else -> "Lenta (MV medio >4.5)" to "Slow (avg MV >4.5)"
        }

        val comboScoreRounded = (rawComboScore * 10.0).roundToInt() / 10.0
        val normalized = (comboScoreRounded / 1.4).roundToInt().coerceIn(10, 100)
        val (verdictIt, verdictEn) = when {
            twoCard >= 2 && wincons >= 2 -> "Pacchetto Autowin" to "Autowin"
            twoCard >= 1 -> "Chiusura Combo Compatta" to "Compact combo finisher"
            locks >= 1 -> "Architettura Lock / Control" to "Lock-oriented combo"
            combos.size >= 3 -> "Rete di Motori Infiniti" to "Dense engine package"
            else -> "Combo Sinergica" to "Synergistic combo"
        }

        val tags = mutableListOf<Pair<String, String>>()
        if (combos.size >= 4) tags += "Pacchetto combo denso" to "Dense combo package"
        if (twoCard >= 1) tags += "Include combo da 2 carte" to "Two-card line included"
        if (topAnchors.firstOrNull()?.comboCount ?: 0 >= 3) tags += "Wincon clusterizzate" to "Clustered wincons"
        if (meanPieceMv <= 3.2) tags += "Rapida da assemblare" to "Quick to deploy"

        return DeckComboReport(
            comboScore = comboScoreRounded,
            letterGrade = ReportLetterGrade.fromScore(normalized),
            verdictLabelIt = verdictIt,
            verdictLabelEn = verdictEn,
            verdictSummaryIt = "${combos.size} combo (${twoCard} da 2 carte) · ${touchPct.roundToInt()}% delle magie non-terra coinvolte.",
            verdictSummaryEn = "${combos.size} combo(s) (${twoCard} 2-card) · ${touchPct.roundToInt()}% of nonland spells touch a combo.",
            characteristicTags = tags.take(4),
            totalCombos = combos.size,
            twoCardCount = twoCard,
            threePlusCardCount = threePlus,
            winconCount = wincons,
            lockCount = locks,
            enablerCount = enablers,
            nonLandCardsTouchingCombo = touchingNonLand.size,
            nonLandComboTouchPercent = touchPct,
            avgCombosPerComboCard = avgPerCard,
            primaryAnchor = topAnchors.firstOrNull(),
            topAnchors = topAnchors,
            outcomeBuckets = outcomeBuckets,
            speedLabelIt = speedIt,
            speedLabelEn = speedEn,
            comboCategoryById = categoryById,
        )
    }
}
