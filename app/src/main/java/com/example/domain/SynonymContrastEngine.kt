package com.example.domain

import com.example.data.model.ContrastDimension
import com.example.data.model.PhraseCategory
import com.example.data.model.PhraseEntry
import com.example.data.model.PhraseRegister
import com.example.data.model.SynonymComparisonItem
import com.example.data.model.SynonymNuance
import java.util.Locale

/**
 * Generates instant, linguistically grounded Semantic & Pragmatic contrasts
 * comparing the target word/phrase against two of its close synonyms so learners
 * understand both how they differ and when to apply each one properly.
 */
object SynonymContrastEngine {

    private data class CuratedContrastSeed(
        val dimension: ContrastDimension,
        val keyDifference: String,
        val whenToUseTarget: String,
        val whenToUseSynonym: String
    )

    private val genericFillerMarkers = listOf(
        "closest everyday substitute",
        "slightly different rhythm or tone",
        "useful related alternative",
        "close substitute in similar contexts",
        "alternative phrasing with slightly different tone"
    )

    private val pragmaticCueKeywords = listOf(
        "formal", "informal", "casual", "slang", "polite", "blunt", "diplomatic",
        "workplace", "corporate", "executive", "board", "memo", "email", "slack",
        "spoken", "written", "conversational", "playful", "candid", "humorous",
        "sarcastic", "audience", "tone", "register", "clinical", "academic",
        "elevated", "stiff", "warm", "colloquial", "jargon", "business", "everyday"
    )

    private val semanticCueKeywords = listOf(
        "emphasizes", "focuses on", "implies", "means", "meaning", "scope",
        "broader", "narrower", "specific", "literal", "figurative", "stronger",
        "milder", "intensity", "permanent", "temporary", "active", "passive",
        "deliberate", "accidental", "negative", "positive", "pejorative", "neutral",
        "adverb", "adjective", "noun", "verb", "rather than", "instead of", "guarantee",
        "risk", "confidential", "insider", "cause", "result", "degree"
    )

    private val commonPhrasalParticles = setOf(
        "up", "down", "out", "in", "off", "on", "over", "back", "away",
        "through", "around", "about", "along", "by", "into", "across", "for"
    )

    private val latinateSuffixes = listOf(
        "tion", "sion", "ment", "ity", "ance", "ence", "ous", "ious", "eous",
        "ive", "ative", "ize", "ise", "ify", "ate", "al", "ical", "ic", "ary", "ory"
    )

    /**
     * Hand-crafted editorial contrasts for frequently studied high-value pairs across
     * GRE, Workplace, Phrasal Verbs, Idioms, and Slang.
     * Key format: "normalizedTarget|normalizedSynonym"
     */
    private val curatedPairLexicon: Map<String, CuratedContrastSeed> = mapOf(
        "ubiquitous|omnipresent" to CuratedContrastSeed(
            dimension = ContrastDimension.BOTH,
            keyDifference = "'Ubiquitous' describes everyday things encountered everywhere in modern life, while 'omnipresent' sounds loftier and often carries a sweeping or watchful undertone.",
            whenToUseTarget = "Tech, trends, and cultural staples you see on every street or screen.",
            whenToUseSynonym = "Abstract forces, themes, or an overarching presence in formal writing."
        ),
        "ubiquitous|pervasive" to CuratedContrastSeed(
            dimension = ContrastDimension.SEMANTIC,
            keyDifference = "'Ubiquitous' is mostly neutral (simply found everywhere), whereas 'pervasive' often suggests something spreading deeply through a system—frequently an unwanted influence.",
            whenToUseTarget = "Neutral observations about widespread tools, habits, or trends.",
            whenToUseSynonym = "Systemic problems, moods, or influences that seep into everything (e.g., pervasive bias)."
        ),
        "abate|subside" to CuratedContrastSeed(
            dimension = ContrastDimension.SEMANTIC,
            keyDifference = "'Abate' emphasizes a sharp drop in intensity or force (storms, pain, public outcry), while 'subside' suggests a gradual settling down back to calm or a lower level.",
            whenToUseTarget = "Formal writing about strong pressure, anger, or danger easing off.",
            whenToUseSynonym = "Everyday or formal descriptions of noise, floodwaters, or feelings gradually settling."
        ),
        "abate|wane" to CuratedContrastSeed(
            dimension = ContrastDimension.SEMANTIC,
            keyDifference = "'Abate' focuses on relief from something intense or unwelcome, whereas 'wane' highlights fading strength, influence, or enthusiasm over time.",
            whenToUseTarget = "When a storm, crisis, or painful force finally loses intensity.",
            whenToUseSynonym = "When interest, power, support, or momentum slowly dwindles."
        ),
        "apathy|indifference" to CuratedContrastSeed(
            dimension = ContrastDimension.SEMANTIC,
            keyDifference = "'Apathy' signals a deep lack of energy, motivation, or emotional engagement, while 'indifference' is a cooler, more neutral lack of preference or concern.",
            whenToUseTarget = "Civic disengagement, burnout, or a listless refusal to get involved.",
            whenToUseSynonym = "Detached neutrality toward a specific choice, proposal, or outcome."
        ),
        "apathy|detachment" to CuratedContrastSeed(
            dimension = ContrastDimension.SEMANTIC,
            keyDifference = "'Apathy' is usually negative (not caring enough to act), whereas 'detachment' can be positive and intentional—staying objective and emotionally unentangled.",
            whenToUseTarget = "Critiquing sluggish morale, low turnout, or emotional numbness.",
            whenToUseSynonym = "Describing calm, clinical objectivity or deliberate emotional distance."
        ),
        "exacerbate|aggravate" to CuratedContrastSeed(
            dimension = ContrastDimension.BOTH,
            keyDifference = "'Exacerbate' is formal and applies strictly to problems or symptoms getting worse, while 'aggravate' works in everyday speech and can also mean annoying a person.",
            whenToUseTarget = "Analytical writing, policy, medical, or executive breakdowns of worsening risks.",
            whenToUseSynonym = "Conversational speech about worsening an injury or irritating someone."
        ),
        "exacerbate|worsen" to CuratedContrastSeed(
            dimension = ContrastDimension.PRAGMATIC,
            keyDifference = "Both mean making a bad state worse, but 'exacerbate' implies an active trigger intensifying an existing problem in formal or analytical register.",
            whenToUseTarget = "Reports, essays, and formal presentations pinpointing a compounding cause.",
            whenToUseSynonym = "Direct, plain-English updates when you want zero formality."
        ),
        "alleviate|mitigate" to CuratedContrastSeed(
            dimension = ContrastDimension.SEMANTIC,
            keyDifference = "'Alleviate' focuses on easing human pain, stress, or hardship, while 'mitigate' is about reducing the severity or likelihood of risks, penalties, or damage.",
            whenToUseTarget = "Discomfort, suffering, workload strain, or symptoms.",
            whenToUseSynonym = "Business, legal, or engineering risks and potential losses."
        ),
        "alleviate|relieve" to CuratedContrastSeed(
            dimension = ContrastDimension.PRAGMATIC,
            keyDifference = "'Alleviate' is slightly more formal and implies partial easing without necessarily removing the root cause, while 'relieve' is everyday and can mean full immediate relief.",
            whenToUseTarget = "Formal writing about easing chronic strain, poverty, or congestion.",
            whenToUseSynonym = "Everyday speech about pain, anxiety, or taking over someone's shift."
        ),
        "ephemeral|fleeting" to CuratedContrastSeed(
            dimension = ContrastDimension.BOTH,
            keyDifference = "'Ephemeral' is a scholarly, aesthetic word for things built to last only briefly, while 'fleeting' is more accessible and emphasizes swift passing moments or thoughts.",
            whenToUseTarget = "Art, trends, internet fame, or nature in elevated writing.",
            whenToUseSynonym = "A quick glimpse, smile, or passing thought in everyday or literary prose."
        ),
        "ephemeral|transient" to CuratedContrastSeed(
            dimension = ContrastDimension.SEMANTIC,
            keyDifference = "'Ephemeral' evokes delicate, poetic brevity, whereas 'transient' is technical or sociological—describing things or populations passing through temporarily.",
            whenToUseTarget = "Cultural moments, beauty, or short-lived media.",
            whenToUseSynonym = "Temporary medical symptoms, voltage spikes, or mobile populations."
        ),
        "candid|frank" to CuratedContrastSeed(
            dimension = ContrastDimension.PRAGMATIC,
            keyDifference = "'Candid' feels warm, open, and unguarded (sharing honest feelings), while 'frank' is brisker and signals an unfiltered, sometimes uncomfortable truth.",
            whenToUseTarget = "Trust-building feedback or honest reflections without harshness.",
            whenToUseSynonym = "Direct, no-nonsense talks where you skip diplomatic cushioning."
        ),
        "candid|blunt" to CuratedContrastSeed(
            dimension = ContrastDimension.PRAGMATIC,
            keyDifference = "'Candid' praises openness and sincerity, whereas 'blunt' warns that the speaker's honesty lacks tact and may sting.",
            whenToUseTarget = "Constructive honesty you want received positively.",
            whenToUseSynonym = "Abrupt, unvarnished remarks that prioritize speed over politeness."
        ),
        "pragmatic|practical" to CuratedContrastSeed(
            dimension = ContrastDimension.BOTH,
            keyDifference = "'Pragmatic' highlights strategic, results-first compromise over ideology, while 'practical' is broader and covers everyday usefulness (like practical shoes or tips).",
            whenToUseTarget = "Leadership decisions, policy trade-offs, and problem-solving mindsets.",
            whenToUseSynonym = "Everyday objects, advice, or hands-on skills."
        ),
        "reticent|reserved" to CuratedContrastSeed(
            dimension = ContrastDimension.SEMANTIC,
            keyDifference = "'Reticent' specifically means reluctant to share thoughts or personal details aloud, while 'reserved' describes a broader quiet, self-contained personality.",
            whenToUseTarget = "Someone holding back information or hesitating to speak on a topic.",
            whenToUseSynonym = "Someone's general demeanor or calm, understated social style."
        ),
        "bolster|reinforce" to CuratedContrastSeed(
            dimension = ContrastDimension.SEMANTIC,
            keyDifference = "'Bolster' implies propping up something vulnerable (confidence, a weak argument, an economy), while 'reinforce' strengthens something already solid or repeats a pattern.",
            whenToUseTarget = "Boosting morale, credibility, or a case that needs extra support.",
            whenToUseSynonym = "Adding structural strength, repeating key messages, or strengthening habits."
        ),
        "ambiguous|vague" to CuratedContrastSeed(
            dimension = ContrastDimension.SEMANTIC,
            keyDifference = "'Ambiguous' means a phrase can be read in two or more distinct ways, whereas 'vague' simply means fuzzy, incomplete, or lacking detail.",
            whenToUseTarget = "Contract clauses, statements, or signals with multiple competing interpretations.",
            whenToUseSynonym = "Hazy memories, unclear instructions, or missing specifics."
        ),
        "touch base|check in" to CuratedContrastSeed(
            dimension = ContrastDimension.PRAGMATIC,
            keyDifference = "'Touch base' is breezy US workplace shorthand for a quick alignment ping, while 'check in' is warmer and works equally well for personal wellbeing or formal status updates.",
            whenToUseTarget = "Brief, low-pressure work follow-ups to stay aligned.",
            whenToUseSynonym = "Caring personal follow-ups or structured progress updates with a manager."
        ),
        "touch base|sync briefly" to CuratedContrastSeed(
            dimension = ContrastDimension.PRAGMATIC,
            keyDifference = "'Touch base' sounds idiomatic and friendly in everyday American emails, whereas 'sync briefly' is tech-team jargon focused tightly on coordinating deliverables.",
            whenToUseTarget = "Clients, cross-functional partners, or general US office communication.",
            whenToUseSynonym = "Fast internal engineering or product Slack messages."
        ),
        "break the ice|ease tension" to CuratedContrastSeed(
            dimension = ContrastDimension.BOTH,
            keyDifference = "'Break the ice' is a warm idiom specifically for starting conversation among strangers, while 'ease tension' is literal and usually refers to calming existing conflict or stress.",
            whenToUseTarget = "Kickoff meetings, networking mixers, or awkward first introductions.",
            whenToUseSynonym = "De-escalating a heated debate, negotiation, or tense room."
        ),
        "cut corners|skimp" to CuratedContrastSeed(
            dimension = ContrastDimension.SEMANTIC,
            keyDifference = "'Cut corners' emphasizes skipping required safety, process, or quality steps for speed, while 'skimp' focuses mainly on spending or supplying too little money or material.",
            whenToUseTarget = "Rushed procedures, sloppy QA, or bypassing rules to hit a deadline.",
            whenToUseSynonym = "Being stingy with ingredients, budget, or resources."
        )
    )

    fun normalizeTermKey(raw: String): String =
        raw.lowercase(Locale.US)
            .replace(Regex("\\([^)]*\\)"), "")
            .replace(Regex("[^a-z0-9']+"), " ")
            .trim()

    fun isSpecificNuanceNote(note: String?): Boolean {
        val cleaned = note?.trim().orEmpty()
        if (cleaned.length < 16) return false
        val lower = cleaned.lowercase(Locale.US)
        return genericFillerMarkers.none { lower.contains(it) }
    }

    /**
     * Generates a crisp one-sentence catalog contrast note for TSV ingestion so
     * PhraseEntry.synonyms never contain generic placeholder filler.
     */
    fun summarizeCatalogNuance(
        term: String,
        category: PhraseCategory,
        register: PhraseRegister,
        definition: String,
        synonymTerm: String,
        index: Int
    ): String {
        val pairKey = "${normalizeTermKey(term)}|${normalizeTermKey(synonymTerm)}"
        curatedPairLexicon[pairKey]?.let { return it.keyDifference }

        val comparison = analyzeStructuralContrast(
            term = term,
            category = category,
            register = register,
            definition = definition,
            synonymTerm = synonymTerm,
            index = index
        )
        return comparison.keyDifference
    }

    /**
     * Builds exactly 2 structured synonym comparison items (or as many as available if < 2)
     * for the learning interface and phrase detail view.
     */
    fun buildComparisons(
        target: PhraseEntry,
        catalogByNormalizedTerm: Map<String, PhraseEntry> = emptyMap()
    ): List<SynonymComparisonItem> {
        val targetKey = normalizeTermKey(target.term)
        val distinctSynonyms = LinkedHashMap<String, SynonymNuance>()
        target.synonyms.forEach { syn ->
            val cleanedTerm = syn.term.trim()
            val key = normalizeTermKey(cleanedTerm)
            if (cleanedTerm.isNotEmpty() && key.isNotEmpty() && key != targetKey && key !in distinctSynonyms) {
                distinctSynonyms[key] = syn.copy(term = cleanedTerm)
            }
        }

        // Guarantee 2 distinct synonyms whenever possible by pulling a close same-category peer if < 2
        if (distinctSynonyms.size < 2 && catalogByNormalizedTerm.isNotEmpty()) {
            val targetWords = extractMeaningKeywords(target.definition)
            val fallbackPeers = catalogByNormalizedTerm.values
                .asSequence()
                .filter { it.id != target.id && it.category == target.category }
                .filter { normalizeTermKey(it.term) !in distinctSynonyms && normalizeTermKey(it.term) != targetKey }
                .map { peer ->
                    val overlap = extractMeaningKeywords(peer.definition).intersect(targetWords).size
                    peer to overlap
                }
                .filter { it.second >= 2 }
                .sortedByDescending { it.second }
                .take(2 - distinctSynonyms.size)
                .toList()

            fallbackPeers.forEach { (peer, _) ->
                val key = normalizeTermKey(peer.term)
                distinctSynonyms[key] = SynonymNuance(peer.term, "")
            }
        }

        val chosen = distinctSynonyms.values.take(2)
        return chosen.mapIndexed { idx, syn ->
            buildSingleComparison(
                target = target,
                synonym = syn,
                index = idx,
                catalogByNormalizedTerm = catalogByNormalizedTerm
            )
        }
    }

    private fun buildSingleComparison(
        target: PhraseEntry,
        synonym: SynonymNuance,
        index: Int,
        catalogByNormalizedTerm: Map<String, PhraseEntry>
    ): SynonymComparisonItem {
        val targetKey = normalizeTermKey(target.term)
        val synKey = normalizeTermKey(synonym.term)

        // 1. Curated editorial pair match
        curatedPairLexicon["$targetKey|$synKey"]?.let { seed ->
            return SynonymComparisonItem(
                synonymTerm = synonym.term,
                dimension = seed.dimension,
                keyDifference = seed.keyDifference,
                whenToUseTarget = seed.whenToUseTarget,
                whenToUseSynonym = seed.whenToUseSynonym
            )
        }

        val matchedCatalogSyn = catalogByNormalizedTerm[synKey]?.takeIf { it.id != target.id }

        // 2. Preserve rich hand-written or AI-authored nuanceDifference (flagship 40 + AI lookup)
        if (isSpecificNuanceNote(synonym.nuanceDifference)) {
            val note = synonym.nuanceDifference.trim().ensurePeriod()
            val dimension = classifyDimensionFromNote(
                note = note,
                targetRegister = target.register,
                synRegister = matchedCatalogSyn?.register
            )
            val targetRule = buildTargetApplicationRule(target)
            val synRule = buildSynonymRuleFromSpecificNote(
                synTerm = synonym.term,
                note = note,
                matchedSyn = matchedCatalogSyn,
                target = target
            )
            return SynonymComparisonItem(
                synonymTerm = synonym.term,
                dimension = dimension,
                keyDifference = note,
                whenToUseTarget = targetRule,
                whenToUseSynonym = synRule
            )
        }

        // 3. Cross-catalog comparison when the synonym itself is an entry in the Lexicon catalog
        if (matchedCatalogSyn != null) {
            return buildCrossCatalogComparison(target, matchedCatalogSyn)
        }

        // 4. Linguistic & pragmatic structural analysis (never generic filler)
        return analyzeStructuralContrast(
            term = target.term,
            category = target.category,
            register = target.register,
            definition = target.definition,
            synonymTerm = synonym.term,
            index = index
        )
    }

    private fun buildCrossCatalogComparison(
        target: PhraseEntry,
        synEntry: PhraseEntry
    ): SynonymComparisonItem {
        val sameRegister = target.register == synEntry.register
        val sameCategory = target.category == synEntry.category
        val targetDef = cleanDefinitionClause(target.definition)
        val synDef = cleanDefinitionClause(synEntry.definition)

        val dimension = when {
            !sameRegister && !sameCategory -> ContrastDimension.BOTH
            !sameRegister -> ContrastDimension.BOTH
            else -> ContrastDimension.SEMANTIC
        }

        val registerClause = if (!sameRegister) {
            "'${target.term}' carries a ${target.register.label.lowercase(Locale.US)} ${target.category.shortLabel.lowercase(Locale.US)} register, whereas '${synEntry.term}' sits in a ${synEntry.register.label.lowercase(Locale.US)} register."
        } else if (!sameCategory) {
            "Both fit ${target.register.label.lowercase(Locale.US)} contexts, but '${target.term}' is framed as ${categoryNounPhrase(target.category)} while '${synEntry.term}' works as ${categoryNounPhrase(synEntry.category)}."
        } else {
            "Both share a ${target.register.label.lowercase(Locale.US)} tone, but they emphasize different angles: '${target.term}' means $targetDef, while '${synEntry.term}' specifically points to $synDef."
        }

        val keyDifference = if (!sameRegister) {
            "$registerClause Semantically, '${synEntry.term}' focuses on $synDef."
        } else {
            registerClause
        }

        val targetRule = "${registerContextHint(target.register)}—especially when you mean $targetDef."
        val synRule = "${registerContextHint(synEntry.register)}—better when you specifically mean $synDef."

        return SynonymComparisonItem(
            synonymTerm = synEntry.term,
            dimension = dimension,
            keyDifference = keyDifference,
            whenToUseTarget = targetRule,
            whenToUseSynonym = synRule
        )
    }

    private fun analyzeStructuralContrast(
        term: String,
        category: PhraseCategory,
        register: PhraseRegister,
        definition: String,
        synonymTerm: String,
        index: Int
    ): SynonymComparisonItem {
        val synClean = synonymTerm.trim()
        val synTokens = synClean.split(Regex("\\s+")).filter { it.isNotBlank() }
        val isSynMultiWord = synTokens.size >= 2
        val isSynPhrasal = synTokens.size in 2..3 && synTokens.last().lowercase(Locale.US) in commonPhrasalParticles
        val isSynLatinate = !isSynMultiWord && isLatinateWord(synClean)
        val isSynShortDirect = !isSynMultiWord && synClean.length <= 6 && !isSynLatinate
        val defClause = cleanDefinitionClause(definition)

        return when (category) {
            PhraseCategory.SLANG -> {
                if (isSynMultiWord || isSynLatinate) {
                    SynonymComparisonItem(
                        synonymTerm = synClean,
                        dimension = ContrastDimension.PRAGMATIC,
                        keyDifference = "'$term' signals relaxed, in-group American slang energy, whereas '$synClean' states the same idea plainly without cultural or generational informality.",
                        whenToUseTarget = "With friends, peers, or casual chats where playful American tone fits.",
                        whenToUseSynonym = "In neutral, professional, or cross-generational settings where slang could feel out of place."
                    )
                } else {
                    SynonymComparisonItem(
                        synonymTerm = synClean,
                        dimension = ContrastDimension.BOTH,
                        keyDifference = "'$term' carries expressive social attitude around $defClause, while '$synClean' is a punchier, more direct alternative with less slang coloring.",
                        whenToUseTarget = "When you want contemporary US conversational flair and emotional color.",
                        whenToUseSynonym = "When you want a brisk, widely understood word that avoids slang."
                    )
                }
            }

            PhraseCategory.IDIOM -> {
                if (isSynMultiWord && !isSynPhrasal) {
                    SynonymComparisonItem(
                        synonymTerm = synClean,
                        dimension = ContrastDimension.BOTH,
                        keyDifference = "'$term' uses a vivid figurative image to convey $defClause, while '$synClean' delivers the meaning literally with zero metaphor to decode.",
                        whenToUseTarget = "Storytelling, lively discussions, or persuasive remarks where imagery adds impact.",
                        whenToUseSynonym = "Clear, direct explanations or formal writing where literal precision matters most."
                    )
                } else {
                    SynonymComparisonItem(
                        synonymTerm = synClean,
                        dimension = ContrastDimension.PRAGMATIC,
                        keyDifference = "'$term' adds conversational warmth and idiomatic punch, whereas '$synClean' is more compact and understated in tone.",
                        whenToUseTarget = "Spoken American English when you want memorable, expressive phrasing.",
                        whenToUseSynonym = "Tight summaries, memos, or concise speech where an idiom feels too wordy."
                    )
                }
            }

            PhraseCategory.PHRASAL_VERB -> {
                if (isSynLatinate) {
                    SynonymComparisonItem(
                        synonymTerm = synClean,
                        dimension = ContrastDimension.PRAGMATIC,
                        keyDifference = "'$term' follows natural spoken American verb-particle cadence, whereas '$synClean' is a single-word Latinate option that sounds more formal and written.",
                        whenToUseTarget = "Everyday conversation, podcasts, and natural spoken workplace updates.",
                        whenToUseSynonym = "Formal reports, academic writing, or polished executive summaries."
                    )
                } else if (isSynPhrasal) {
                    SynonymComparisonItem(
                        synonymTerm = synClean,
                        dimension = ContrastDimension.SEMANTIC,
                        keyDifference = "Both are conversational phrasal verbs, but '$term' specifically frames $defClause, whereas '$synClean' shifts the directional nuance and typical verb pairings.",
                        whenToUseTarget = "When your sentence centers directly on $defClause.",
                        whenToUseSynonym = "When '$synClean' fits the surrounding object or everyday collocation more smoothly."
                    )
                } else {
                    SynonymComparisonItem(
                        synonymTerm = synClean,
                        dimension = ContrastDimension.PRAGMATIC,
                        keyDifference = "'$term' sounds more idiomatic and conversational in American speech, while '$synClean' is plainer and slightly more neutral across spoken and written styles.",
                        whenToUseTarget = "Fluid spoken dialogue where a multi-word verb feels more natural.",
                        whenToUseSynonym = "Concise writing or international contexts where a plain verb is clearer."
                    )
                }
            }

            PhraseCategory.WORKPLACE -> {
                if (isSynLatinate) {
                    SynonymComparisonItem(
                        synonymTerm = synClean,
                        dimension = ContrastDimension.PRAGMATIC,
                        keyDifference = "'$term' is pragmatic US team shorthand for fast alignment, whereas '$synClean' reads as more formal, structured language for official documentation.",
                        whenToUseTarget = "Slack threads, stand-ups, and collaborative team meetings.",
                        whenToUseSynonym = "Board decks, contracts, or formal external communications."
                    )
                } else {
                    SynonymComparisonItem(
                        synonymTerm = synClean,
                        dimension = ContrastDimension.BOTH,
                        keyDifference = "'$term' signals US workplace framing around $defClause, while '$synClean' is plainer everyday wording that avoids corporate jargon.",
                        whenToUseTarget = "Cross-functional meetings and status updates with US teammates.",
                        whenToUseSynonym = "Plain-spoken conversations with non-corporate audiences or clients who dislike jargon."
                    )
                }
            }

            PhraseCategory.GRE_VOCAB -> {
                if (isSynShortDirect || isSynMultiWord) {
                    SynonymComparisonItem(
                        synonymTerm = synClean,
                        dimension = ContrastDimension.BOTH,
                        keyDifference = "'$term' delivers pinpoint ${register.label.lowercase(Locale.US)} precision for $defClause, whereas '$synClean' is broader everyday phrasing that sounds less analytical.",
                        whenToUseTarget = "Essays, literary/civic analysis, and high-precision formal writing.",
                        whenToUseSynonym = "Everyday conversation where an elevated GRE word might feel overly bookish."
                    )
                } else if (index == 0) {
                    SynonymComparisonItem(
                        synonymTerm = synClean,
                        dimension = ContrastDimension.SEMANTIC,
                        keyDifference = "Both belong to elevated vocabulary, but '$term' zeros in specifically on $defClause, whereas '$synClean' covers a slightly different semantic scope and typical collocations.",
                        whenToUseTarget = "When you want exact alignment with $defClause in formal prose.",
                        whenToUseSynonym = "When '$synClean' matches the broader context or established phrase pairing better."
                    )
                } else {
                    SynonymComparisonItem(
                        synonymTerm = synClean,
                        dimension = ContrastDimension.BOTH,
                        keyDifference = "'$term' highlights the distinct angle of $defClause, while '$synClean' shifts the emphasis in intensity or formal connotation depending on the argument.",
                        whenToUseTarget = "When the nuance of $defClause is central to your claim.",
                        whenToUseSynonym = "When '$synClean' conveys a softer, broader, or more familiar tone for your reader."
                    )
                }
            }
        }
    }

    private fun classifyDimensionFromNote(
        note: String,
        targetRegister: PhraseRegister,
        synRegister: PhraseRegister?
    ): ContrastDimension {
        val lower = note.lowercase(Locale.US)
        val hasPragmatic = pragmaticCueKeywords.any { lower.contains(it) } ||
            (synRegister != null && synRegister != targetRegister)
        val hasSemantic = semanticCueKeywords.any { lower.contains(it) }
        return when {
            hasPragmatic && hasSemantic -> ContrastDimension.BOTH
            hasPragmatic -> ContrastDimension.PRAGMATIC
            hasSemantic -> ContrastDimension.SEMANTIC
            else -> ContrastDimension.BOTH
        }
    }

    private fun buildTargetApplicationRule(target: PhraseEntry): String {
        val defClause = cleanDefinitionClause(target.definition)
        return when (target.register) {
            PhraseRegister.CASUAL -> "In casual US chats with peers when conveying $defClause."
            PhraseRegister.CONVERSATIONAL -> "In everyday spoken English when you naturally mean $defClause."
            PhraseRegister.PROFESSIONAL -> "In US workplace meetings, Slack, or emails to signal $defClause."
            PhraseRegister.FORMAL -> "In polished writing, analysis, or presentations for precise emphasis on $defClause."
        }
    }

    private fun buildSynonymRuleFromSpecificNote(
        synTerm: String,
        note: String,
        matchedSyn: PhraseEntry?,
        target: PhraseEntry
    ): String {
        if (matchedSyn != null) {
            return "${registerContextHint(matchedSyn.register)}—when you mean ${cleanDefinitionClause(matchedSyn.definition)}."
        }
        val lower = note.lowercase(Locale.US)
        return when {
            lower.contains("formal") || lower.contains("executive") || lower.contains("memo") || lower.contains("academic") ->
                "In formal writing, reports, or executive settings where '${target.term}' feels too informal."
            lower.contains("informal") || lower.contains("casual") || lower.contains("slang") || lower.contains("playful") ->
                "In relaxed, informal conversations where a looser tone fits better."
            lower.contains("literal") || lower.contains("neutral") || lower.contains("clinical") ->
                "When you need direct, neutral clarity without the figurative or tonal edge of '${target.term}'."
            lower.contains("stronger") || lower.contains("harsher") || lower.contains("sterner") || lower.contains("blunt") ->
                "When you intentionally want a firmer or more forceful impact than '${target.term}'."
            else ->
                "When the nuance noted above matches your exact intent better than '${target.term}'."
        }
    }

    private fun registerContextHint(register: PhraseRegister): String = when (register) {
        PhraseRegister.CASUAL -> "Best in casual chats with friends"
        PhraseRegister.CONVERSATIONAL -> "Best in natural everyday speech"
        PhraseRegister.PROFESSIONAL -> "Best in workplace discussions and Slack"
        PhraseRegister.FORMAL -> "Best in formal writing and presentations"
    }

    private fun categoryNounPhrase(category: PhraseCategory): String = when (category) {
        PhraseCategory.SLANG -> "contemporary slang"
        PhraseCategory.IDIOM -> "a figurative idiom"
        PhraseCategory.PHRASAL_VERB -> "a conversational phrasal verb"
        PhraseCategory.WORKPLACE -> "workplace shorthand"
        PhraseCategory.GRE_VOCAB -> "formal analytical vocabulary"
    }

    private fun isLatinateWord(word: String): Boolean {
        val lower = word.lowercase(Locale.US).replace(Regex("[^a-z]"), "")
        if (lower.length < 7) return false
        return latinateSuffixes.any { lower.endsWith(it) }
    }

    private fun cleanDefinitionClause(definition: String): String {
        val primary = definition
            .substringBefore(";")
            .trim()
            .trimEnd('.', '!', '?')
        val trimmed = if (primary.length > 82) {
            primary.take(82).substringBeforeLast(" ").trimEnd(',', ':', ';')
        } else {
            primary
        }
        return trimmed.replaceFirstChar { it.lowercase(Locale.US) }
    }

    private fun extractMeaningKeywords(definition: String): Set<String> {
        val stopWords = setOf(
            "the", "and", "for", "with", "that", "this", "from", "into", "over",
            "about", "something", "someone", "very", "more", "most", "make", "have",
            "being", "used", "when", "without", "through", "between", "under"
        )
        return definition.lowercase(Locale.US)
            .split(Regex("[^a-z]+"))
            .filter { it.length >= 4 && it !in stopWords }
            .toSet()
    }

    private fun String.ensurePeriod(): String =
        if (endsWith(".") || endsWith("!") || endsWith("?")) this else "$this."
}
