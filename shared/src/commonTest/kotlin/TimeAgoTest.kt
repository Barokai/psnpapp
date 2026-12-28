import components.timeAgo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class TimeAgoTest {
    private fun ago(time: Duration) = timeAgo(then = 86_400_000, now = 86_400_000 + time.inWholeMilliseconds)

    @Test
    fun usesTheLargestUnit() {
        assertEquals(
            listOf(
                "just now",
                "1 minute ago",
                "59 minutes ago",
                "1 hour ago",
                "23 hours ago",
                "1 day ago",
                "40 days ago"
            ),
            listOf(59.seconds, 1.minutes, 59.minutes, 1.hours, 23.hours, 1.days, 40.days).map(::ago)
        )
    }

    @Test
    fun copesWithAChangedClock() {
        assertEquals("just now", ago((-5).hours))
    }
}
