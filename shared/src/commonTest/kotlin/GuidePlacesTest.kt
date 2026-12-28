import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import repository.GuidePlace
import repository.GuidePlaces
import repository.indexOf
import repository.placeAt

class GuidePlacesTest {
    private val farm = "https://psnprofiles.com/guide/1-moon-farm"
    private val sections = mapOf("1-overview" to 1, "2-roadmap" to 4, "3-seeds" to 10)

    @Test
    fun returnsToTheSamePlace() {
        val place = sections.placeAt(6, 120)
        assertEquals(GuidePlace("2-roadmap", 2, 6, 120), place)
        assertEquals(6, sections.indexOf(place))
    }

    @Test
    fun findsTheSectionAfterTrophiesAboveWereHidden() {
        assertEquals(5, mapOf("2-roadmap" to 3, "3-seeds" to 9).indexOf(sections.placeAt(6, 0)))
    }

    @Test
    fun staysInASectionThatBecameShorter() {
        assertEquals(4, mapOf("2-roadmap" to 3, "3-seeds" to 5).indexOf(sections.placeAt(9, 0)))
    }

    @Test
    fun usesThePositionInTheListWithoutASection() {
        assertEquals(0, sections.indexOf(sections.placeAt(0, 30)))
        assertEquals(6, mapOf("3-seeds" to 8).indexOf(sections.placeAt(6, 0)))
    }

    @Test
    fun remembersEachGuideForTheNextStart() {
        val settings = MapSettings()
        GuidePlaces(settings)["$farm#3-seeds"] = sections.placeAt(6, 120)
        assertEquals(sections.placeAt(6, 120), GuidePlaces(settings)[farm])
        assertNull(GuidePlaces(settings)["https://psnprofiles.com/guide/2-night"])
    }

    @Test
    fun forgetsAGuideThatIsBackAtItsStart() {
        val places = GuidePlaces(MapSettings())
        places[farm] = sections.placeAt(6, 120)
        places[farm] = sections.placeAt(0, 0)
        assertNull(places[farm])
    }

    @Test
    fun keepsOnlyTheGuidesReadLast() {
        val places = GuidePlaces(MapSettings(), limit = 2)
        places["a"] = sections.placeAt(1, 0)
        places["b"] = sections.placeAt(2, 0)
        places["a"] = sections.placeAt(3, 0)
        places["c"] = sections.placeAt(4, 0)
        assertEquals(listOf(3, null, 4), listOf("a", "b", "c").map { places[it]?.index })
    }

    @Test
    fun startsAgainAfterUnreadableData() {
        assertNull(GuidePlaces(MapSettings("guide_places" to "[old]"))[farm])
    }

    @Test
    fun theFirstItemOfASectionBelongsToIt() {
        assertEquals(GuidePlace("2-roadmap", 0, 4, 0), sections.placeAt(4, 0))
    }

    @Test
    fun remembersAPlaceInsideOfTheFirstItem() {
        val places = GuidePlaces(MapSettings())
        places[farm] = sections.placeAt(0, 30)
        assertEquals(30, places[farm]?.offset)
    }
}
