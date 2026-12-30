package com.vs.schoolmessenger

import com.vs.schoolmessenger.Parent.QuizExam.Model.GetQuestion.GetQuestionDetails
import com.vs.schoolmessenger.Parent.QuizExam.QuizAnswers
import com.vs.schoolmessenger.Parent.QuizExam.percentOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuizAnswersTest {

    private val first = question("11")
    private val second = question("12")
    private val answers = QuizAnswers(listOf(first, second))

    private fun question(id: String) = GetQuestionDetails(id, null, 1, null, null)

    @Test
    fun `an answer can be changed and taken away`() {
        answers.choose(first, "2")
        answers.choose(first, "3")
        assertEquals("3", answers.answerOf(first))
        assertEquals(1, answers.answered)
        answers.choose(first, "3")
        assertNull(answers.answerOf(first))
        assertEquals(0, answers.answered)
    }

    @Test
    fun `every question is sent, 0 without an answer`() {
        answers.choose(second, "4")
        assertEquals("""{"id":"7","answers":{"11":"0","12":"4"}}""", answers.toRequest("7").toString())
    }

    @Test
    fun `the percentage needs a total`() {
        assertEquals(75, percentOf("15/20"))
        assertEquals(0, percentOf("0/2"))
        assertNull(percentOf("0/0"))
        assertNull(percentOf("15"))
        assertNull(percentOf(null))
    }
}
