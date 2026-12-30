package app.learnnihongo.core.speech

/** Who reads a line: the narrator, a woman or a man. */
enum class VoiceKind { NARRATOR, WOMAN, MAN }

/** The voice for one speaker. [variant] tells apart two speakers of the same kind. */
data class LineVoice(val kind: VoiceKind, val variant: Int = 0)

/** An installed voice that works without a network. [features] as the engine reports them. */
data class VoiceOption(val name: String, val features: Set<String> = emptySet())

/** The voice to select and the pitch to speak with. */
data class VoicePick(val name: String, val pitch: Float)

object VoiceCast {
    /** Exam scripts number their speakers: 0 narrator, 1 woman, 2 man (docs/exam-format.md). */
    fun forExam(speaker: Int): LineVoice = when (speaker) {
        1 -> LineVoice(VoiceKind.WOMAN)
        2 -> LineVoice(VoiceKind.MAN)
        else -> LineVoice(VoiceKind.NARRATOR)
    }

    /**
     * The people of the lesson dialogues, as the lessons describe them: the texts call Tanaka "anh"
     * and Mai "cô ấy". Linh is not described; the app gives her a woman's voice. Shop staff, the
     * doctor and the man asked for directions get a man's voice so that they differ from Linh.
     */
    private val dialogue = mapOf(
        "linh" to LineVoice(VoiceKind.WOMAN, 0), "リン" to LineVoice(VoiceKind.WOMAN, 0),
        "mai" to LineVoice(VoiceKind.WOMAN, 1), "マイ" to LineVoice(VoiceKind.WOMAN, 1),
        "tanaka" to LineVoice(VoiceKind.MAN, 0), "田中" to LineVoice(VoiceKind.MAN, 0),
        "người đàn ông" to LineVoice(VoiceKind.MAN, 1), "người bán" to LineVoice(VoiceKind.MAN, 1),
        "nhân viên" to LineVoice(VoiceKind.MAN, 1), "bác sĩ" to LineVoice(VoiceKind.MAN, 1),
    )

    /**
     * One voice per speaker of a lesson dialogue, in the order of [speakers]. Linh and Mai always
     * have their own woman's voice, and Tanaka his own man's voice, so a learner knows them by ear
     * in every lesson. Someone not in the list gets the kind that is least used so far, and a
     * variant that no one else in the dialogue has.
     */
    fun forDialogue(speakers: List<String>): List<LineVoice> {
        val known = speakers.map { dialogue[it.trim().lowercase()] }
        val taken = known.filterNotNull().toMutableSet()
        return speakers.indices.map { i ->
            known[i]?.takeIf { v -> known.indexOf(v) == i } ?: run {
                val kind = known[i]?.kind ?: listOf(VoiceKind.WOMAN, VoiceKind.MAN).minBy { k -> taken.count { it.kind == k } }
                val variant = generateSequence(0) { it + 1 }.first { LineVoice(kind, it) !in taken }
                LineVoice(kind, variant).also { taken += it }
            }
        }
    }

    /**
     * Whether an engine's voice sounds like a woman or a man, when its features or its name say so.
     * Google names its Japanese voices ja-jp-x-htm, -jab (women) and -jac, -jad (men); Samsung
     * marks them with SMTf and SMTm.
     */
    fun kindOf(option: VoiceOption): VoiceKind? {
        val features = option.features.map { it.lowercase() }
        if ("female" in features || "gender=female" in features) return VoiceKind.WOMAN
        if ("male" in features || "gender=male" in features) return VoiceKind.MAN
        val name = option.name.lowercase()
        return when {
            Regex("""-x-(htm|jab)(-|$)""").containsMatchIn(name) -> VoiceKind.WOMAN
            Regex("""-x-(jac|jad)(-|$)""").containsMatchIn(name) -> VoiceKind.MAN
            Regex("""smtf\d""").containsMatchIn(name) -> VoiceKind.WOMAN
            Regex("""smtm\d""").containsMatchIn(name) -> VoiceKind.MAN
            else -> null
        }
    }

    /**
     * The voice for [voice] among [options], which are in order of preference and hold [default].
     * The narrator keeps [default]. A woman or a man gets an installed voice of that kind; when
     * there are fewer such voices than speakers, or none, the pitch makes the difference.
     */
    fun pick(options: List<VoiceOption>, default: String, voice: LineVoice): VoicePick {
        if (voice.kind == VoiceKind.NARRATOR) return VoicePick(default, 1.0f)
        val matching = options.filter { kindOf(it) == voice.kind }.map { it.name }
        val woman = voice.kind == VoiceKind.WOMAN
        if (matching.isEmpty()) {
            val base = if (woman) WOMAN_PITCH else MAN_PITCH
            return VoicePick(default, base + if (woman) STEP * voice.variant else -STEP * voice.variant)
        }
        val name = matching[voice.variant % matching.size]
        val round = voice.variant / matching.size
        return VoicePick(name, 1.0f + if (woman) STEP * round else -STEP * round)
    }

    const val WOMAN_PITCH = 1.15f
    const val MAN_PITCH = 0.8f
    private const val STEP = 0.1f
}
