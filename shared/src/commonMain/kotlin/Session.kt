import repository.guidePlaces
import repository.savedGames
import repository.savedGuides

/** The signed-in PSNProfiles session stored on this device. */
object Session {
    val isStored: Boolean get() = AppSettings.sessionCookies != null

    fun store(cookies: String) {
        AppSettings.sessionCookies = cookies
    }

    /** Drops an expired session but keeps the browser cookies, so signing in again is quick. */
    fun forget() {
        AppSettings.sessionCookies = null
    }

    /** Also clears the browser cookies, so another account can sign in. */
    fun signOut() {
        forget()
        lastProfile.clear()
        savedProfile.clear()
        savedGames.clear()
        guidePlaces.clear()
        savedGuides.clear()
        clearWebCookies()
    }
}

expect fun clearWebCookies()
