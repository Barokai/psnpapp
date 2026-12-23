package components

import Session
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Button
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import repository.PageError
import screens.LoginScreen

/** A page being loaded. After a failed reload, [content] keeps the last good version. */
class PageState<T : Any> {
    var content by mutableStateOf<T?>(null)
        private set
    var error by mutableStateOf<PageError?>(null)
        private set
    var isLoading by mutableStateOf(true)
        private set

    /** Loading again, as opposed to the first time, when the screen shows a placeholder. */
    val isReloading: Boolean get() = isLoading && (content != null || error != null)
    internal var attempt by mutableStateOf(0)
        private set

    fun reload() {
        if (isLoading) return
        isLoading = true
        attempt++
    }

    internal suspend fun load(fetch: suspend () -> T) {
        try {
            content = fetch()
            error = null
        } catch (e: PageError) {
            error = e
        }
        isLoading = false
    }
}

@Composable
fun <T : Any> rememberPage(fetch: suspend () -> T): PageState<T> =
    remember { PageState<T>() }.also { LoadPage(it, fetch) }

/** Loads [state] unless it already is: one that outlives the screen is not loaded again when coming back. */
@Composable
fun <T : Any> LoadPage(state: PageState<T>, fetch: suspend () -> T) {
    LaunchedEffect(state, state.attempt) { if (state.isLoading) state.load(fetch) }
}

/** Says what went wrong and offers the way out: retry, or sign in again. */
@Composable
fun PageErrorMessage(error: PageError, onRetry: () -> Unit) {
    val navigator = LocalNavigator.current
    val signedOut = error is PageError.SignedOut
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(error.userMessage(), textAlign = TextAlign.Center)
        Button(onClick = {
            if (signedOut) {
                Session.forget()
                navigator?.replaceAll(LoginScreen())
            } else {
                onRetry()
            }
        }) {
            Text(if (signedOut) "Sign in again" else "Try again")
        }
    }
}

internal fun PageError.userMessage() = when (this) {
    is PageError.Offline -> "Could not reach PSNProfiles. Check your connection."

    is PageError.SignedOut -> "Your PSNProfiles session has expired."

    is PageError.Unreadable -> "PSNProfiles sent a page this app cannot read."

    is PageError.HttpStatus -> when (code) {
        403, 429 -> "PSNProfiles blocked the request (error $code). Wait a moment before trying again."
        404 -> "PSNProfiles does not have this page."
        else -> "PSNProfiles has a problem right now (error $code)."
    }
}
