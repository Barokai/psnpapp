import components.sizeText
import kotlin.test.Test
import kotlin.test.assertEquals

class SizeTextTest {
    @Test
    fun showsKilobytesAndMegabytes() {
        val expected = mapOf(
            0L to "0 KB",
            1L to "1 KB",
            340_000L to "340 KB",
            999_500L to "1.0 MB",
            1_250_000L to "1.2 MB",
            9_990_000L to "9.9 MB",
            24_300_000L to "24 MB"
        )
        assertEquals(expected, expected.mapValues { sizeText(it.key) })
    }
}
