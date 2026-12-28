import components.userMessage
import kotlin.test.Test
import kotlin.test.assertEquals
import repository.PageError

class ErrorMessageTest {
    private fun message(code: Int) = PageError.HttpStatus(code).userMessage()

    @Test
    fun tellsWhatTheUserCanDo() {
        assertEquals(
            "Could not reach PSNProfiles. Check your connection.",
            PageError.Offline(Exception()).userMessage()
        )
        assertEquals("Your PSNProfiles session has expired.", PageError.SignedOut().userMessage())
        assertEquals("PSNProfiles sent a page this app cannot read.", PageError.Unreadable().userMessage())
    }

    @Test
    fun explainsTheAnswersOfTheWebsite() {
        for (code in listOf(403, 429)) {
            assertEquals(
                "PSNProfiles blocked the request (error $code). Wait a moment before trying again.",
                message(code)
            )
        }
        assertEquals("PSNProfiles does not have this page.", message(404))
        assertEquals("PSNProfiles has a problem right now (error 503).", message(503))
    }
}
