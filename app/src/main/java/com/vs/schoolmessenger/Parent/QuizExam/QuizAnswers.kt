package com.vs.schoolmessenger.Parent.QuizExam

import com.google.gson.JsonObject
import com.vs.schoolmessenger.Parent.QuizExam.Model.GetQuestion.GetQuestionDetails
import com.vs.schoolmessenger.Repository.APIKeyNames

/** The answers of a quiz that is being taken. An answer is the "option" of the API: "1" to "4". */
class QuizAnswers(private val questions: List<GetQuestionDetails>) {

    private val chosen = mutableMapOf<String, String>()

    val total = questions.size
    val answered: Int
        get() = chosen.size

    fun answerOf(question: GetQuestionDetails): String? = chosen[question.id]

    /** The same answer once more takes it away. */
    fun choose(question: GetQuestionDetails, option: String) {
        if (chosen[question.id] == option) chosen.remove(question.id) else chosen[question.id] = option
    }

    /** What quiz/submit needs: the answer of every question. */
    fun toRequest(quizId: String) = JsonObject().apply {
        addProperty(APIKeyNames.id, quizId)
        add(APIKeyNames.answers, JsonObject().apply {
            questions.forEach { addProperty(it.id, chosen[it.id] ?: NO_ANSWER) }
        })
    }

    private companion object {
        const val NO_ANSWER = "0"
    }
}
