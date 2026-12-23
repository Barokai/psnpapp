import com.russhwolf.settings.Settings
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.isSuccess
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import repository.PageError

/** What the home screen widgets show. [trophies] has the counts by name, e.g. "Plat" to "62". */
@Serializable
data class ProfileSnapshot(
    val psnId: String,
    val trophies: Map<String, String>,
    val games: List<SnapshotGame>,
    val updatedAt: Long
)

@Serializable
data class SnapshotGame(
    val title: String,
    val platform: String,
    val percent: Int,
    val earned: String,
    val total: String,
    val href: String,
    val imageUrl: String
)

/** Why the last refresh of the widgets did not work. */
enum class RefreshProblem { SIGNED_OUT, FAILED }

/** More games than fit into a widget. */
private const val MAX_GAMES = 10

/** Less than the time between two updates of the widgets by Android, `updatePeriodMillis`. */
private val maxAge = 2.hours

/** Shorter than Android lets a widget work in the background. */
private val refreshTimeout = 20.seconds

/** The profile as last loaded, kept on the device so that widgets can show it without a request. */
class LastProfile(
    private val settings: Settings,
    private val isSignedIn: () -> Boolean,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
    /** Called when the app itself loads another profile or signs out. */
    var onChange: () -> Unit = {}

    var snapshot: ProfileSnapshot?
        get() = settings.getStringOrNull("last_profile")?.let {
            try {
                Json.decodeFromString<ProfileSnapshot>(it)
            } catch (_: IllegalArgumentException) { // written by another version
                null
            }
        }
        private set(value) {
            if (value != null) {
                settings.putString("last_profile", Json.encodeToString(value))
            } else {
                settings.remove("last_profile")
            }
        }

    var problem: RefreshProblem?
        get() = settings.getStringOrNull("last_profile_problem")
            ?.let { name -> RefreshProblem.entries.find { it.name == name } }
        private set(value) {
            if (value != null) {
                settings.putString("last_profile_problem", value.name)
            } else {
                settings.remove("last_profile_problem")
            }
        }

    /** Whether widgets should load the profile again by themselves. */
    val isOld: Boolean
        get() {
            val age = now() - (snapshot ?: return true).updatedAt
            return age !in 0 until maxAge.inWholeMilliseconds
        }

    fun store(profile: ProfileOverview) {
        save(profile)
        onChange()
    }

    fun clear() {
        snapshot = null
        problem = null
        onChange()
    }

    /**
     * Loads the profile again. If that fails, [snapshot] keeps the last data and [problem] says why. An automatic refresh
     * does not report a failure that the next one may solve, such as a missing connection.
     */
    suspend fun refresh(repository: ProfileRepository = ProfileRepository(), isAutomatic: Boolean = false) =
        withContext(Dispatchers.Default) {
            fun reportFailure() {
                if (!isAutomatic || snapshot == null) problem = RefreshProblem.FAILED
            }
            if (!isSignedIn()) {
                problem = RefreshProblem.SIGNED_OUT
                return@withContext
            }
            try {
                val profile = withTimeoutOrNull(refreshTimeout) { repository.fetchProfileOverview() }
                when {
                    !isSignedIn() -> problem = RefreshProblem.SIGNED_OUT
                    profile == null -> reportFailure()
                    else -> save(profile)
                }
            } catch (_: PageError.SignedOut) {
                problem = RefreshProblem.SIGNED_OUT
            } catch (_: PageError) {
                reportFailure()
            }
        }

    private fun save(profile: ProfileOverview) {
        snapshot = profile.toSnapshot(now())
        problem = null
    }
}

val lastProfile by lazy { LastProfile(AppSettings.settings, { Session.isStored }) }

private fun ProfileOverview.toSnapshot(time: Long) = ProfileSnapshot(
    psnId = psnId,
    trophies = barStats.map { it.split(": ") }.filter { it.size == 2 }.associate { (name, count) -> name to count },
    games = games.games.take(MAX_GAMES).map {
        SnapshotGame(
            title = it.title,
            platform = it.platform,
            percent = it.progress.removeSuffix("%").toIntOrNull() ?: 0,
            earned = it.earnedTrophies,
            total = it.totalTrophies,
            href = it.gameIdUrl,
            imageUrl = it.imageUrl
        )
    },
    updatedAt = time
)

private val imageClient by lazy { HttpClient() }

/** Loads a picture without the session, which image servers do not need. Null if that fails. */
suspend fun loadImage(url: String): ByteArray? = try {
    imageClient.get(url).takeIf { it.status.isSuccess() }?.bodyAsBytes()
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    null
}
