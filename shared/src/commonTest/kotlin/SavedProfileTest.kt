import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.writeString

/** All games here are made up. */
class SavedProfileTest {
    private val file = Path(SystemTemporaryDirectory, "saved-profile-${Random.nextLong()}", "profile.json")
    private var time = 1000L
    private val saved = SavedProfile(file) { time }

    private fun game(name: String, progress: String = "10%") =
        GameListRow(name, "PS5", progress, "", "/trophies/$name/me", "", "1", "10", false)

    private fun profile(vararg games: GameListRow, id: String = "me") =
        ProfileOverview(id, "/$id", GamesPage(games.toList(), hasMore = true), listOf("Total: 1"), null)

    private fun titles() = saved.load()?.profile?.games?.games?.map { it.title }

    @AfterTest
    fun cleanUp() = saved.clear()

    @Test
    fun keepsTheProfileWithItsTime() {
        assertNull(saved.load())
        val first = profile(game("Moon Farm"))
        saved.store(first, first.games.games, isComplete = true)
        time = 5000L
        val copy = SavedProfile(file) { time }.load()
        assertEquals(1000L, copy?.savedAt)
        assertEquals(first.copy(games = first.games.copy(hasMore = false)), copy?.profile)
    }

    @Test
    fun keepsGamesThatWereNotLoadedAgain() {
        val games = listOf(game("a"), game("b"), game("c"))
        saved.store(profile(), games, isComplete = true)
        saved.store(profile(), listOf(game("c", "50%"), game("a")), isComplete = false)
        assertEquals(listOf("c", "a", "b"), titles())
        assertEquals("50%", saved.load()?.profile?.games?.games?.first()?.progress)
    }

    @Test
    fun dropsGamesThatACompleteListNoLongerHas() {
        saved.store(profile(), listOf(game("a"), game("b")), isComplete = true)
        saved.store(profile(), listOf(game("b")), isComplete = true)
        assertEquals(listOf("b"), titles())
    }

    @Test
    fun knowsWhetherGamesAreMissing() {
        saved.store(profile(), listOf(game("a")), isComplete = false)
        assertEquals(true, saved.load()?.profile?.games?.hasMore)
        saved.store(profile(), listOf(game("a"), game("b")), isComplete = true)
        assertEquals(false, saved.load()?.profile?.games?.hasMore)
        saved.store(profile(), listOf(game("a")), isComplete = false)
        assertEquals(false, saved.load()?.profile?.games?.hasMore, "the others are still there from before")
    }

    @Test
    fun neverMixesTwoProfiles() {
        saved.store(profile(), listOf(game("a")), isComplete = false)
        saved.store(profile(id = "other"), listOf(game("b")), isComplete = false)
        assertEquals(listOf("b"), titles())
    }

    @Test
    fun forgetsEverythingWhenCleared() {
        saved.store(profile(), listOf(game("a")), isComplete = false)
        saved.clear()
        assertNull(saved.load())
    }

    @Test
    fun ignoresAFileItCannotRead() {
        saved.store(profile(), listOf(game("a")), isComplete = false)
        SystemFileSystem.sink(file).buffered().use { it.writeString("{\"other\":1}") }
        assertNull(saved.load())
    }
}
