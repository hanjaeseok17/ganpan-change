package com.ganpanchange.app.adapter.store

import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.Question
import com.ganpanchange.domain.model.QuestionType
import com.ganpanchange.domain.model.QuizSession
import com.ganpanchange.domain.model.SignId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * `quizProgress.<deck>` value (design §7.6): a paused [QuizSession] as compact JSON. Only card ids and the
 * answer state are stored; texts are picked again when the quiz is drawn. Broken JSON reads as null.
 */
internal object QuizProgressJson {
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable private data class QuestionDto(
        @SerialName("s") val sign: String,
        @SerialName("t") val type: String,
        @SerialName("c") val choices: List<String>,
    )

    @Serializable private data class SessionDto(
        @SerialName("q") val questions: List<QuestionDto>,
        @SerialName("i") val index: Int,
        @SerialName("a") val answer: Int? = null,
        @SerialName("ok") val correct: Int,
        @SerialName("m") val missed: List<String> = emptyList(),
    )

    fun encode(s: QuizSession): String = json.encodeToString(
        SessionDto.serializer(),
        SessionDto(
            questions = s.questions.map { q -> QuestionDto(q.sign.value, q.type.key, q.choices.map { it.value }) },
            index = s.index, answer = s.answer, correct = s.correct, missed = s.missed.map { it.value },
        ),
    )

    fun decode(deck: DeckId, text: String): QuizSession? = try {
        val dto = json.decodeFromString(SessionDto.serializer(), text)
        val questions = dto.questions.map { q ->
            Question(SignId(q.sign), QuestionType.of(q.type) ?: return null, q.choices.map(::SignId))
        }
        val ok = questions.isNotEmpty() && dto.index in questions.indices &&
            (dto.answer == null || dto.answer in questions[dto.index].choices.indices) && dto.correct in 0..questions.size
        if (!ok) null
        else QuizSession(deck, questions, dto.index, dto.answer, dto.correct, dto.missed.map(::SignId), retry = false)
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}
