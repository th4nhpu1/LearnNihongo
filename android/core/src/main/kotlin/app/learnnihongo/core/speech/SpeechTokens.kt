package app.learnnihongo.core.speech

import app.learnnihongo.core.content.Token
import app.learnnihongo.core.content.Vocab

/**
 * The words of a phrase ready for [SpeechComparison]: each with its reading and the other ways a
 * recogniser may write it. One result per token, so indices stay those of [tokens].
 */
fun speechTokens(tokens: List<Token>, vocabById: Map<String, Vocab>): List<SpeechToken> = tokens.map { token ->
    // A token that shows another form than the dictionary one must not borrow its reading.
    val word = token.vocab?.let(vocabById::get)?.takeIf { it.ja == token.t }
    SpeechToken(
        text = token.t,
        kana = token.kana ?: word?.kana,
        spellings = (token.spellings + word?.spellings.orEmpty()).distinct(),
    )
}
