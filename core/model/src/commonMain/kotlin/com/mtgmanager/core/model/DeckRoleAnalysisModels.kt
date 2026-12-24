package com.mtgmanager.core.model

import kotlinx.serialization.Serializable

/**
 * Functional deckbuilding roles modeled on Archidekt / EDHREC / The Command Zone templates.
 * Cards can belong to multiple overlapping roles (e.g. Cyclonic Rift = Board Wipe + Spot Removal,
 * The One Ring = Card Draw + Protection).
 */
@Serializable
enum class DeckCardRole(
    val labelIt: String,
    val shortLabelIt: String,
    val descriptionIt: String,
    val labelEn: String,
    val shortLabelEn: String,
    val descriptionEn: String,
    val commanderTargetMin: Int?,
    val commanderTargetMax: Int?,
) {
    LANDS(
        labelIt = "Terre",
        shortLabelIt = "Terre",
        descriptionIt = "Fonti di mana base e non-base (inclusi MDFC terra).",
        labelEn = "Lands",
        shortLabelEn = "Lands",
        descriptionEn = "Basic and nonbasic mana sources (including land MDFCs).",
        commanderTargetMin = 35,
        commanderTargetMax = 38,
    ),
    RAMP(
        labelIt = "Ramp & Mana",
        shortLabelIt = "Ramp",
        descriptionIt = "Artefatti da mana, creature da mana, land ramp, tesori e riduttori di costo.",
        labelEn = "Ramp & Mana",
        shortLabelEn = "Ramp",
        descriptionEn = "Mana rocks, mana dorks, land ramp, treasures, and cost reducers.",
        commanderTargetMin = 10,
        commanderTargetMax = 12,
    ),
    CARD_DRAW(
        labelIt = "Pesca & Vantaggio",
        shortLabelIt = "Pesca",
        descriptionIt = "Motori di pesca, vantaggio carte continuo, impulse draw e cantrip.",
        labelEn = "Card Draw & Advantage",
        shortLabelEn = "Draw",
        descriptionEn = "Draw engines, recurring card advantage, impulse draw, and cantrips.",
        commanderTargetMin = 10,
        commanderTargetMax = 12,
    ),
    SPOT_REMOVAL(
        labelIt = "Rimozioni Mirate",
        shortLabelIt = "Removal",
        descriptionIt = "Interazione mirata su creature, artefatti, incantesimi e permanenti.",
        labelEn = "Spot Removal",
        shortLabelEn = "Removal",
        descriptionEn = "Targeted interaction for creatures, artifacts, enchantments, and permanents.",
        commanderTargetMin = 8,
        commanderTargetMax = 12,
    ),
    BOARD_WIPES(
        labelIt = "Board Wipes",
        shortLabelIt = "Wipe",
        descriptionIt = "Rimozioni di massa (distruzione, esilio, rimbalzo globale o -X/-X).",
        labelEn = "Board Wipes",
        shortLabelEn = "Wipes",
        descriptionEn = "Mass removal (destroy, exile, mass bounce, or -X/-X sweepers).",
        commanderTargetMin = 3,
        commanderTargetMax = 6,
    ),
    PROTECTION_COUNTER(
        labelIt = "Counter & Protezione",
        shortLabelIt = "Counter/Prot.",
        descriptionIt = "Counterspell, protezione del comandante/board, hexproof, indistruttibile e fasi.",
        labelEn = "Counters & Protection",
        shortLabelEn = "Counter/Prot.",
        descriptionEn = "Counterspells, commander/board protection, hexproof, indestructible, and phasing.",
        commanderTargetMin = 4,
        commanderTargetMax = 8,
    ),
    TUTORS(
        labelIt = "Tutori",
        shortLabelIt = "Tutori",
        descriptionIt = "Ricerca di carte specifiche non-terra nel grimorio (varia in base al Bracket).",
        labelEn = "Tutors",
        shortLabelEn = "Tutors",
        descriptionEn = "Nonland library searches for key pieces (varies by Commander Bracket).",
        commanderTargetMin = null,
        commanderTargetMax = null,
    ),
    RECURSION(
        labelIt = "Ricorsione / Cimitero",
        shortLabelIt = "Ricorsione",
        descriptionIt = "Rianimazione e recupero di carte dal cimitero alla mano o al campo.",
        labelEn = "Recursion / Graveyard",
        shortLabelEn = "Recursion",
        descriptionEn = "Reanimation and recovering cards from the graveyard to hand or battlefield.",
        commanderTargetMin = null,
        commanderTargetMax = null,
    );

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    fun localizedShortLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) shortLabelEn else shortLabelIt

    fun localizedDescription(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) descriptionEn else descriptionIt
}

enum class RoleTargetStatus(val labelIt: String, val labelEn: String) {
    LOW("Sotto target", "Below target"),
    OPTIMAL("Bilanciato", "On target"),
    HIGH("Sopra target", "Above target"),
    INFO("Informativo", "Info only");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

data class DeckRoleCardRef(
    val deckCardId: String,
    val scryfallId: String,
    val cardName: String,
    val quantity: Int,
    val manaCost: String?,
    val typeLine: String,
    val imageUriSmall: String?,
)

data class DeckRoleBucket(
    val role: DeckCardRole,
    val count: Int,
    val cards: List<DeckRoleCardRef>,
    val targetMin: Int?,
    val targetMax: Int?,
    val status: RoleTargetStatus,
)

enum class ConstructedArchetype(
    val labelIt: String,
    val labelEn: String,
    val descIt: String,
    val descEn: String,
) {
    AGGRO(
        labelIt = "Aggro",
        labelEn = "Aggro",
        descIt = "Curva bassa e alta densità di minacce veloci per chiudere presto.",
        descEn = "Low mana curve and dense early threats to close games quickly.",
    ),
    TEMPO(
        labelIt = "Tempo",
        labelEn = "Tempo",
        descIt = "Minacce efficienti protette da interazione leggera e cantrip.",
        descEn = "Efficient threats backed by cheap interaction and cantrips.",
    ),
    MIDRANGE(
        labelIt = "Midrange",
        labelEn = "Midrange",
        descIt = "Equilibrio tra minacce solide, rimozioni e vantaggio carte.",
        descEn = "Balanced mix of resilient threats, removal, and card advantage.",
    ),
    CONTROL(
        labelIt = "Control",
        labelEn = "Control",
        descIt = "Molte risposte, counter e peschini per dominare il late game.",
        descEn = "Heavy answers, counters, and card draw to win the late game.",
    ),
    COMBO(
        labelIt = "Combo",
        labelEn = "Combo",
        descIt = "Alta consistenza di pesca/tutori per assemblare chiusure sinergiche.",
        descEn = "High draw/tutor density focused on assembling synergistic wins.",
    ),
    RAMP(
        labelIt = "Ramp",
        labelEn = "Ramp",
        descIt = "Accelerazione di mana per lanciare minacce ad alto costo in anticipo.",
        descEn = "Mana acceleration to deploy high-impact threats ahead of curve.",
    );

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    fun localizedDescription(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) descEn else descIt
}

data class DeckRoleAnalysis(
    val format: MtgFormat,
    val totalPlayableCards: Int,
    val buckets: List<DeckRoleBucket>,
    val coreSynergyCount: Int,
    val coreSynergyCards: List<DeckRoleCardRef>,
    val typeCounts: Map<String, Int>,
    val detectedArchetype: ConstructedArchetype? = null,
)

/**
 * Live community benchmark fetched from EDHREC (`json.edhrec.com/pages/commanders/<slug>.json`)
 * for a Commander deck's chosen Commander.
 */
@Serializable
data class EdhrecCommanderProfile(
    val commanderName: String,
    val slug: String,
    val numDecks: Int = 0,
    val rank: Int? = null,
    val salt: Double? = null,
    val avgCreature: Int = 0,
    val avgInstant: Int = 0,
    val avgSorcery: Int = 0,
    val avgArtifact: Int = 0,
    val avgEnchantment: Int = 0,
    val avgPlaneswalker: Int = 0,
    val avgLand: Int = 0,
    val avgBasicLand: Int = 0,
    val avgNonbasicLand: Int = 0,
    val avgBattle: Int = 0,
    val topThemes: List<EdhrecThemeStat> = emptyList(),
    val bracketDistribution: Map<Int, Int> = emptyMap(),
    val recommendationSections: List<EdhrecRecommendationSection> = emptyList(),
)

@Serializable
data class EdhrecThemeStat(
    val name: String,
    val count: Int,
)

@Serializable
data class EdhrecRecommendationCard(
    val name: String,
    val oracleId: String? = null,
    val inclusionPercent: Int = 0,
    val synergyPercent: Int = 0,
    val numDecks: Int = 0,
    val potentialDecks: Int = 0,
)

@Serializable
data class EdhrecRecommendationSection(
    val key: String,
    val headerEn: String,
    val labelIt: String,
    val cards: List<EdhrecRecommendationCard>,
) {
    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) headerEn.ifBlank { labelIt } else labelIt
}

/**
 * EDHREC recommendation enriched with local `catalog.db` metadata (Scryfall printing, HD artwork,
 * Cardmarket/active-store price) and the user's owned quantity in Collection.
 */
data class ResolvedEdhrecRecommendation(
    val recommendation: EdhrecRecommendationCard,
    val sectionKey: String,
    val scryfallId: String?,
    val oracleId: String?,
    val manaCost: String?,
    val typeLine: String?,
    val setCode: String?,
    val imageUriSmall: String?,
    val imageUriNormal: String?,
    val imageUriArtCrop: String? = null,
    val unitPrice: Double?,
    val priceCurrency: Currency,
    val ownedQuantity: Int,
)

/**
 * Pure offline functional role classifier for MTG decks using Oracle text + type line + curated staples.
 * Runs instantaneously on Android and Desktop with zero network latency.
 */
object DeckRoleAnalyzer {
    private val REMINDER_TEXT_REGEX = Regex("""\([^)]*\)""")

    private val RAMP_STAPLES = setOf(
        "sol ring", "arcane signet", "mana crypt", "mana vault", "chrome mox", "mox diamond",
        "mox opal", "mox amber", "lotus petal", "jeweled lotus", "grim monolith", "basalt monolith",
        "fellwar stone", "mind stone", "thought vessel", "command sphere", "commander's sphere",
        "chromatic lantern", "gilded lotus", "thran dynamo", "hedrons archive", "hedron archive",
        "everflowing chalice", "wayfarer's bauble", "smothering tithe", "dockside extortionist",
        "dark ritual", "cabal ritual", "jeska's will", "culling the weak", "songs of the damned",
        "seething song", "pyretic ritual", "desperate ritual", "mana geyser", "high tide",
        "bubbling muck", "exploration", "burgeoning", "azusa, lost but seeking", "oracle of mul daya",
        "dryad of the ilysian grove", "cultivate", "kodama's reach", "rampant growth", "farseek",
        "nature's lore", "three visits", "skyshroud claim", "explosive vegetation", "migration path",
        "harrow", "roiling regrowth", "springbloom druid", "wood elves", "sakura-tribe elder",
        "llanowar elves", "elvish mystic", "fyndhorn elves", "birds of paradise", "delighted halfling",
        "noble hierarch", "ignoble hierarch", "bloom tender", "faeburrow elder", "selvala, heart of the wilds",
        "priest of titania", "deathrite shaman", "orcish lumberjack", "simian spirit guide",
        "elvish spirit guide", "solemn simulacrum", "burnished hart", "sword of the animist",
        "black market connections", "monologue tax", "land tax", "archaeomancer's map", "keeper of the accord",
        "knight of the white orchid", "loyal warhound", "deep gnome terramancer", "weathered wayfarer",
        "pearl medallion", "sapphire medallion", "jet medallion", "ruby medallion", "emerald medallion",
        "goblin electromancer", "baral, chief of compliance", "urza, lord high artificer",
    )

    private val DRAW_STAPLES = setOf(
        "rhystic study", "mystic remora", "esper sentinel", "the one ring", "necropotence",
        "sylvan library", "phyrexian arena", "black market connections", "trouble in pairs",
        "pollywog prodigy", "ledger shredder", "faerie mastermind", "consecrated sphinx",
        "tymna the weaver", "dark confidant", "bob", "night's whisper", "sign in blood",
        "read the bones", "stinging study", "ad nauseam", "peer into the abyss", "bolas's citadel",
        "brainstorm", "ponder", "preordain", "opt", "consider", "gitaxian probe", "frantic search",
        "windfall", "wheel of fortune", "timetwister", "jeska's will", "valakut awakening",
        "skullclamp", "guardian project", "beast whisperer", "the great henge", "toski, bearer of secrets",
        "ohran frostfang", "return of the wildspeaker", "rishkar's expertise", "shamanic revelation",
        "harmonize", "garruk's uprising", "elemental bond", "up the beanstalk", "mangara, the diplomat",
        "lotho, corrupt shirriff", "smuggler's share", "welcoming vampire", "tocasia's welcome",
        "caretaker's talent", "archivist of oghma", "pull from tomorrow", "blue sun's zenith",
        "stroke of genius", "fact or fiction", "dig through time", "treasure cruise",
        "expressive iteration", "deadly dispute", "village rites", "corrupted conviction",
        "midnight reaper", "grim haruspex", "morbid opportunist", "sythis, harvest's hand",
        "enchantress's presence", "eidolon of blossoms", "setessan champion", "mesa enchantress",
    )

    private val SPOT_REMOVAL_STAPLES = setOf(
        "swords to plowshares", "path to exile", "generous gift", "beast within", "anguished unmaking",
        "vindicate", "despark", "void rend", "assassin's trophy", "abrupt decay", "maelstrom pulse",
        "deadly rollick", "dismember", "snuff out", "fatal push", "go for the throat", "infernal grasp",
        "bitter triumph", "heartless act", "feed the swarm", "withering torment", "baleful mastery",
        "pongify", "rapid hybridization", "reality shift", "resculpt", "ravenform", "imprisoned in the moon",
        "darksteel mutation", "kenrith's transformation", "song of the dryads", "lignify", "witness protection",
        "chaos warp", "wild magic surge", "abrade", "lightning bolt", "galvanic discharge", "pyroblast",
        "red elemental blast", "nature's claim", "force of vigor", "boseiju, who endures", "otawara, soaring city",
        "krosan grip", "return to nature", "wear // tear", "heliod's intervention", "stroke of midnight",
        "get lost", "march of otherworldly light", "skyclave apparition", "grasp of fate", "oblivion ring",
        "cyclonic rift", "chain of vapor", "into the roil", "snap", "sink into stupor", "fell the profane",
        "witch enchanter", "vandalblast", "tear asunder", "bovine intervention", "sheoldred's edict",
        "soul shatter", "accursed marauder", "plaguecrafter", "fleshbag marauder", "ravenous chupacabra",
        "shriekmaw", "solitude", "fury", "grief", "reclamation sage", "haywire mite", "caustic caterpillar",
    )

    private val BOARD_WIPE_STAPLES = setOf(
        "cyclonic rift", "farewell", "toxic deluge", "wrath of god", "damnation", "blasphemous act",
        "vanquish the horde", "supreme verdict", "austere command", "merciless eviction", "vandalblast",
        "bane of progress", "the meathook massacre", "black sun's zenith", "mutilate", "languish",
        "crippling fear", "living death", "in garruk's wake", "plague wind", "kindred dominance",
        "ruinous ultimatum", "hour of revelation", "cleansing nova", "fumigate", "day of judgment",
        "sunfall", "depopulate", "shatter the sky", "doomskar", "winds of abandon", "settle the wreckage",
        "evacuation", "whelming wave", "devastation tide", "river's rebuke", "aetherize", "aetherspouts",
        "chain reaction", "star of extinction", "chandras ignition", "chandra's ignition", "rolling earthquake",
        "earthquake", "fire covenant", "pyroclasm", "anger of the gods", "brotherhood's end",
        "culling ritual", "pernicious deed", "nevinyrral's disk", "oblivion stone", "all is dust",
        "ugin, the spirit dragon", "ezuri's predation", "blood on the snow", "deadly tempest",
        "bontu's last reckoning", "blasphemous edict", "split up",
    )

    private val PROTECTION_COUNTER_STAPLES = setOf(
        "counterspell", "fierce guardianship", "force of will", "force of negation", "mana drain",
        "pact of negation", "swan song", "an offer you can't refuse", "arcane denial", "negate",
        "dovin's veto", "flusterstorm", "mental misstep", "dispel", "spell pierce", "miscast",
        "delay", "remand", "strix serenade", "wash away", "mana leak", "stubborn denial",
        "mindbreak trap", "deflecting swat", "bolt bend", "untimely malfunction", "tibalt's trickery",
        "veil of summer", "autumn's veil", "teferi's protection", "heroic intervention",
        "flawless maneuver", "clever concealment", "galadriel's dismissal", "akroma's will",
        "boros charm", "unbreakable formation", "dawn's truce", "flare of fortitude", "and they shall know no fear",
        "lightning greaves", "swiftfoot boots", "mithril coat", "darksteel plate", "whispersilk cloak",
        "mother of runes", "giver of runes", "skrelv, defector mite", "grand abolisher", "silence",
        "orim's chant", "ranger-captain of eos", "the one ring", "tamiyo's safekeeping", "snakeskin veil",
        "tyvar's stand", "blacksmith's skill", "loran's escape", "surge of salvation", "slip out the back",
        "march of swirling mist", "malakir rebirth", "undying malice", "not dead after all",
    )

    private val RECURSION_STAPLES = setOf(
        "reanimate", "animate dead", "necromancy", "dance of the dead", "exhume", "dread return",
        "victimize", "living death", "patriarch's bidding", "agadeem's awakening", "unburial rites",
        "eternal witness", "timeless witness", "bala ged recovery", "regrowth", "noxious revival",
        "sun titan", "sevinne's reclamation", "karmic guide", "reveilark", "reveillark", "lurrus of the dream-den",
        "underworld breach", "yawgmoth's will", "snapcaster mage", "mission briefing", "archaeomancer",
        "mnemonic wall", "mystic sanctuary", "crucible of worlds", "ramunap excavator", "conduit of worlds",
        "six", "muldrotha, the gravetide", "meren of clan nel toth", "karador, ghost chieftain",
        "phyrexian reclamation", "oversold cemetery", "tortured existence", "recursion", "rise of the dark realms",
        "emry, lurker of the loch", "goblin welder", "goblin engineer", "scrap trawler", "myr retriever",
        "hall of heliod's generosity", "volrath's stronghold", "takenuma, abandoned mire",
    )

    // Oracle-text patterns (run on reminder-text-stripped lowercase text)
    private val RAMP_ADD_MANA_REGEX = Regex("""(\{t\}|sacrifice [^:]*): add (\{[wubrgc0-9]+\}|one mana|two mana|three mana|an amount of)""")
    private val RAMP_RITUAL_REGEX = Regex("""add (\{[wubrgc]\}\{[wubrgc]\}|\{[wubrgc]\} for each|three mana|four mana|five mana)""")
    private val RAMP_LAND_FETCH_REGEX = Regex("""search your library for (an? |up to \w+ )?(basic |snow )?(land|plains|island|swamp|mountain|forest)[^.]*put [^.]*onto the battlefield""")
    private val RAMP_EXTRA_LAND_REGEX = Regex("""play an additional land|put a land card from your hand onto the battlefield""")
    private val RAMP_TREASURE_REGEX = Regex("""create (a|an|one|two|three|x|that many|\d+) (tapped )?treasure tokens?""")
    private val RAMP_COST_REDUCER_REGEX = Regex("""spells you cast cost \{[0-9wubrg]+\} less to cast""")

    private val DRAW_TEXT_REGEX = Regex("""\bdraws? (a|\d+|two|three|four|five|six|seven|x|that many) cards?\b|draw cards equal to""")
    private val IMPULSE_DRAW_REGEX = Regex("""exile the top (\w+ )?cards? of your library[^.]*(you may (play|cast)|until the end of)""")
    private val TOPDECK_PLAY_REGEX = Regex("""you may (play lands and )?(cast|play) [^.]*from the top of your library|become the monarch""")

    private val BOARD_WIPE_REGEX = Regex(
        """(destroy|exile) all (other )?(creatures|nonland permanents|permanents|artifacts|enchantments|artifacts and enchantments)|""" +
            """all creatures get -(\d+|x)/-(\d+|x)|each creature gets -(\d+|x)/-(\d+|x)|""" +
            """deals? (\d+|x) damage to each (other )?creature|""" +
            """return all (other )?(creatures|nonland permanents|permanents)[^.]*to their owners' hands|""" +
            """each player sacrifices (all|half|each|two|three|x)""",
    )

    private val SPOT_REMOVAL_REGEX = Regex(
        """(destroy|exile) (up to \w+ )?target (nonland |nonblack |nonwhite |nonartifact |attacking |blocking |tapped |untapped )?(creature|permanent|artifact|enchantment|planeswalker)|""" +
            """return target (nonland )?(creature|permanent|artifact|enchantment|planeswalker)[^.]*to its owner's (hand|library)|""" +
            """target creature gets -(\d+|x)/-(\d+|x)|""" +
            """deals? (\d+|x) damage to (any target|target creature|target planeswalker|target creature or planeswalker)|""" +
            """target (opponent|player) sacrifices (a|an) (creature|permanent)|""" +
            """enchanted creature loses all abilities""",
    )

    private val COUNTER_PROTECTION_REGEX = Regex(
        """counter target (\w+ )?(spell|activated|triggered)|""" +
            """gains? (hexproof|indestructible|shroud|protection from)|""" +
            """phases? out|change the target|choose new targets|spells you control can't be countered""",
    )

    private val RECURSION_REGEX = Regex(
        """return (up to \w+ )?target [^.]*from your graveyard to (your hand|the battlefield)|""" +
            """put target [^.]*card from (a|your) graveyard onto the battlefield|""" +
            """you may (cast|play) [^.]*from your graveyard""",
    )

    fun classifyCard(card: DeckCardView): Set<DeckCardRole> {
        val roles = linkedSetOf<DeckCardRole>()
        val normName = CommanderBracketKnowledge.normalizeCardName(card.cardName)
        val fullLower = card.cardName.trim().lowercase()
        val typeLower = card.typeLine.lowercase()
        val rawOracle = card.oracleText.orEmpty()
        val cleanOracle = REMINDER_TEXT_REGEX.replace(rawOracle, " ").lowercase()

        val isLand = typeLower.contains("land")
        val isPureLand = isLand && !typeLower.contains("//")

        if (isLand) {
            roles += DeckCardRole.LANDS
        }

        // 1. Ramp (exclude ordinary lands unless named staple or non-land MDFC face)
        if (normName in RAMP_STAPLES || fullLower in RAMP_STAPLES) {
            roles += DeckCardRole.RAMP
        } else if (!isPureLand) {
            if (
                RAMP_ADD_MANA_REGEX.containsMatchIn(cleanOracle) ||
                RAMP_RITUAL_REGEX.containsMatchIn(cleanOracle) ||
                RAMP_LAND_FETCH_REGEX.containsMatchIn(cleanOracle) ||
                RAMP_EXTRA_LAND_REGEX.containsMatchIn(cleanOracle) ||
                RAMP_TREASURE_REGEX.containsMatchIn(cleanOracle) ||
                RAMP_COST_REDUCER_REGEX.containsMatchIn(cleanOracle)
            ) {
                roles += DeckCardRole.RAMP
            }
        }

        // 2. Card Draw / Advantage
        if (
            normName in DRAW_STAPLES ||
            fullLower in DRAW_STAPLES ||
            DRAW_TEXT_REGEX.containsMatchIn(cleanOracle) ||
            IMPULSE_DRAW_REGEX.containsMatchIn(cleanOracle) ||
            TOPDECK_PLAY_REGEX.containsMatchIn(cleanOracle)
        ) {
            roles += DeckCardRole.CARD_DRAW
        }

        // 3. Board Wipes
        if (
            normName in BOARD_WIPE_STAPLES ||
            fullLower in BOARD_WIPE_STAPLES ||
            BOARD_WIPE_REGEX.containsMatchIn(cleanOracle)
        ) {
            roles += DeckCardRole.BOARD_WIPES
        }

        // 4. Spot Removal
        if (
            normName in SPOT_REMOVAL_STAPLES ||
            fullLower in SPOT_REMOVAL_STAPLES ||
            SPOT_REMOVAL_REGEX.containsMatchIn(cleanOracle)
        ) {
            roles += DeckCardRole.SPOT_REMOVAL
        }

        // 5. Counterspells & Protection
        if (
            normName in PROTECTION_COUNTER_STAPLES ||
            fullLower in PROTECTION_COUNTER_STAPLES ||
            COUNTER_PROTECTION_REGEX.containsMatchIn(cleanOracle)
        ) {
            roles += DeckCardRole.PROTECTION_COUNTER
        }

        // 6. Nonland Tutors
        if (CommanderBracketKnowledge.isNonlandTutor(card.cardName, rawOracle.takeIf { it.isNotBlank() })) {
            roles += DeckCardRole.TUTORS
        }

        // 7. Recursion / Graveyard
        if (
            normName in RECURSION_STAPLES ||
            fullLower in RECURSION_STAPLES ||
            RECURSION_REGEX.containsMatchIn(cleanOracle)
        ) {
            roles += DeckCardRole.RECURSION
        }

        return roles
    }

    fun analyze(format: MtgFormat, cards: List<DeckCardView>): DeckRoleAnalysis {
        val playable = cards.filter { it.entry.board.countsTowardPlayableDeck && it.entry.totalQuantity > 0 }
        val totalPlayable = playable.sumOf { it.entry.totalQuantity }
        val isCommanderScale = format == MtgFormat.COMMANDER || format == MtgFormat.DUEL_COMMANDER
        val scaleFactor = if (format == MtgFormat.BRAWL) 0.6 else 1.0

        val roleCards = DeckCardRole.entries.associateWith { mutableListOf<DeckRoleCardRef>() }
        val coreCards = mutableListOf<DeckRoleCardRef>()

        var creatureCount = 0
        var instantCount = 0
        var sorceryCount = 0
        var artifactCount = 0
        var enchantmentCount = 0
        var planeswalkerCount = 0
        var battleCount = 0
        var landCount = 0
        var basicLandCount = 0
        var nonbasicLandCount = 0

        playable.forEach { card ->
            val qty = card.entry.totalQuantity
            val frontLower = card.typeLine.substringBefore(" // ").lowercase()
            if (frontLower.contains("land")) {
                landCount += qty
                if (frontLower.contains("basic")) basicLandCount += qty else nonbasicLandCount += qty
            } else {
                if (frontLower.contains("creature")) creatureCount += qty
                if (frontLower.contains("instant")) instantCount += qty
                if (frontLower.contains("sorcery")) sorceryCount += qty
                if (frontLower.contains("artifact")) artifactCount += qty
                if (frontLower.contains("enchantment")) enchantmentCount += qty
                if (frontLower.contains("planeswalker")) planeswalkerCount += qty
                if (frontLower.contains("battle")) battleCount += qty
            }

            val ref = DeckRoleCardRef(
                deckCardId = card.entry.id,
                scryfallId = card.entry.scryfallId,
                cardName = card.cardName,
                quantity = qty,
                manaCost = card.manaCost,
                typeLine = card.typeLine,
                imageUriSmall = card.imageUriSmall ?: card.imageUriNormal,
            )

            val roles = classifyCard(card)
            roles.forEach { r -> roleCards[r]?.add(ref) }
            if (roles.isEmpty() && !frontLower.contains("land")) {
                coreCards += ref
            }
        }

        val detectedArchetype = if (!format.usesCommander) {
            val roleCounts = DeckCardRole.entries.associateWith { r ->
                roleCards[r].orEmpty().sumOf { it.quantity }
            }
            val nonLandTotal = (totalPlayable - landCount).coerceAtLeast(0)
            val cmcSum = playable
                .filter { !it.isLand }
                .sumOf { it.cmc * it.entry.totalQuantity }
            val avgCmc = if (nonLandTotal > 0) cmcSum / nonLandTotal else 0.0
            detectConstructedArchetype(
                totalPlayable = totalPlayable,
                creatureCount = creatureCount,
                landCount = landCount,
                avgCmc = avgCmc,
                roleCounts = roleCounts,
            )
        } else {
            null
        }

        val buckets = DeckCardRole.entries.map { role ->
            val list = roleCards[role].orEmpty().sortedBy { it.cardName }
            val count = list.sumOf { it.quantity }
            val targetPair: Pair<Int, Int>? = when {
                format.usesCommander -> {
                    val min = if (isCommanderScale) role.commanderTargetMin else role.commanderTargetMin?.let { (it * scaleFactor).toInt().coerceAtLeast(1) }
                    val max = if (isCommanderScale) role.commanderTargetMax else role.commanderTargetMax?.let { (it * scaleFactor).toInt().coerceAtLeast(1) }
                    if (min != null && max != null) min to max else null
                }
                detectedArchetype != null -> constructedRoleTarget(role, detectedArchetype)
                else -> null
            }
            val tMin = targetPair?.first
            val tMax = targetPair?.second
            val status = when {
                tMin == null || tMax == null -> RoleTargetStatus.INFO
                count < tMin -> RoleTargetStatus.LOW
                count > tMax -> RoleTargetStatus.HIGH
                else -> RoleTargetStatus.OPTIMAL
            }
            DeckRoleBucket(
                role = role,
                count = count,
                cards = list,
                targetMin = tMin,
                targetMax = tMax,
                status = status,
            )
        }

        val typeCounts = linkedMapOf(
            "Creature" to creatureCount,
            "Instant" to instantCount,
            "Sorcery" to sorceryCount,
            "Artifact" to artifactCount,
            "Enchantment" to enchantmentCount,
            "Planeswalker" to planeswalkerCount,
            "Battle" to battleCount,
            "Land" to landCount,
            "Basic Land" to basicLandCount,
            "Nonbasic Land" to nonbasicLandCount,
        )

        return DeckRoleAnalysis(
            format = format,
            totalPlayableCards = totalPlayable,
            buckets = buckets,
            coreSynergyCount = coreCards.sumOf { it.quantity },
            coreSynergyCards = coreCards.sortedBy { it.cardName },
            typeCounts = typeCounts,
            detectedArchetype = detectedArchetype,
        )
    }

    fun detectConstructedArchetype(
        totalPlayable: Int,
        creatureCount: Int,
        landCount: Int,
        avgCmc: Double,
        roleCounts: Map<DeckCardRole, Int>,
    ): ConstructedArchetype {
        val ramp = roleCounts[DeckCardRole.RAMP] ?: 0
        val draw = roleCounts[DeckCardRole.CARD_DRAW] ?: 0
        val removal = roleCounts[DeckCardRole.SPOT_REMOVAL] ?: 0
        val wipes = roleCounts[DeckCardRole.BOARD_WIPES] ?: 0
        val counters = roleCounts[DeckCardRole.PROTECTION_COUNTER] ?: 0
        val tutors = roleCounts[DeckCardRole.TUTORS] ?: 0
        val interaction = removal + wipes + counters
        val nonLand = (totalPlayable - landCount).coerceAtLeast(1)
        val creatureRatio = creatureCount.toDouble() / nonLand.toDouble()

        return when {
            tutors >= 4 && draw >= 8 -> ConstructedArchetype.COMBO
            ramp >= 8 && avgCmc >= 2.6 -> ConstructedArchetype.RAMP
            interaction >= 16 || (counters + wipes >= 10 && creatureRatio <= 0.25) -> ConstructedArchetype.CONTROL
            avgCmc <= 2.15 && creatureRatio >= 0.45 && landCount <= 22 -> ConstructedArchetype.AGGRO
            avgCmc <= 2.4 && counters >= 6 && draw >= 6 -> ConstructedArchetype.TEMPO
            else -> ConstructedArchetype.MIDRANGE
        }
    }

    fun constructedRoleTarget(role: DeckCardRole, archetype: ConstructedArchetype): Pair<Int, Int>? = when (archetype) {
        ConstructedArchetype.AGGRO -> when (role) {
            DeckCardRole.LANDS -> 18 to 22
            DeckCardRole.SPOT_REMOVAL -> 4 to 10
            DeckCardRole.CARD_DRAW -> 0 to 6
            DeckCardRole.PROTECTION_COUNTER -> 0 to 4
            else -> null
        }
        ConstructedArchetype.TEMPO -> when (role) {
            DeckCardRole.LANDS -> 18 to 22
            DeckCardRole.CARD_DRAW -> 6 to 12
            DeckCardRole.SPOT_REMOVAL -> 4 to 10
            DeckCardRole.PROTECTION_COUNTER -> 6 to 12
            else -> null
        }
        ConstructedArchetype.MIDRANGE -> when (role) {
            DeckCardRole.LANDS -> 22 to 25
            DeckCardRole.SPOT_REMOVAL -> 6 to 12
            DeckCardRole.CARD_DRAW -> 4 to 10
            DeckCardRole.PROTECTION_COUNTER -> 2 to 8
            DeckCardRole.BOARD_WIPES -> 0 to 3
            else -> null
        }
        ConstructedArchetype.CONTROL -> when (role) {
            DeckCardRole.LANDS -> 24 to 27
            DeckCardRole.SPOT_REMOVAL -> 6 to 12
            DeckCardRole.BOARD_WIPES -> 3 to 6
            DeckCardRole.PROTECTION_COUNTER -> 6 to 12
            DeckCardRole.CARD_DRAW -> 8 to 14
            else -> null
        }
        ConstructedArchetype.COMBO -> when (role) {
            DeckCardRole.LANDS -> 18 to 23
            DeckCardRole.CARD_DRAW -> 8 to 14
            DeckCardRole.TUTORS -> 4 to 10
            DeckCardRole.PROTECTION_COUNTER -> 4 to 10
            DeckCardRole.RAMP -> 4 to 10
            else -> null
        }
        ConstructedArchetype.RAMP -> when (role) {
            DeckCardRole.LANDS -> 22 to 26
            DeckCardRole.RAMP -> 8 to 14
            DeckCardRole.SPOT_REMOVAL -> 4 to 8
            DeckCardRole.CARD_DRAW -> 4 to 10
            else -> null
        }
    }

    /** Converts a Commander card name to an EDHREC URL slug (e.g. "Y'shtola, Night's Blessed" -> "yshtola-nights-blessed"). */
    fun toEdhrecSlug(cardName: String): String {
        val front = cardName.substringBefore(" // ").trim().lowercase()
        val noDiacritics = front
            .replace("û", "u").replace("ú", "u").replace("ù", "u").replace("ü", "u")
            .replace("á", "a").replace("à", "a").replace("â", "a").replace("ä", "a").replace("æ", "ae")
            .replace("é", "e").replace("è", "e").replace("ê", "e").replace("ë", "e")
            .replace("í", "i").replace("ì", "i").replace("î", "i").replace("ï", "i")
            .replace("ó", "o").replace("ò", "o").replace("ô", "o").replace("ö", "o")
            .replace("ñ", "n").replace("ç", "c")
        val noPunct = noDiacritics.replace("'", "").replace("’", "").replace("\"", "").replace(",", "").replace(".", "")
        return noPunct.replace(Regex("[^a-z0-9]+"), "-").trim('-')
    }
}
