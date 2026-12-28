import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.russhwolf.settings.Settings
import components.ThemeChoice

object AppSettings {
    val settings: Settings by lazy { Settings() }

    var hideEarnedTrophies: Boolean
        get() = settings.getBoolean("hide_earned_trophies", false)
        set(value) = settings.putBoolean("hide_earned_trophies", value)

    private var themeChoice by mutableStateOf(
        ThemeChoice.entries.find { it.name == settings.getStringOrNull("theme") } ?: ThemeChoice.SYSTEM
    )

    /** The whole app follows a change at once. */
    var theme: ThemeChoice
        get() = themeChoice
        set(value) {
            themeChoice = value
            settings.putString("theme", value.name)
        }

    /** The login browser's user agent; the session was created with it. */
    var userAgent: String?
        get() = settings.getStringOrNull("user_agent")
        set(value) = settings.putOrRemove("user_agent", value)

    var sessionCookies: String?
        get() = settings.getStringOrNull("session_cookies")
        set(value) = settings.putOrRemove("session_cookies", value)
}

/** Null means that nothing is stored. */
internal fun Settings.putOrRemove(key: String, value: String?) =
    if (value != null) putString(key, value) else remove(key)
