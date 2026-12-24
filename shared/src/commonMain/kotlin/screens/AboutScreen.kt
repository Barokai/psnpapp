package screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import components.rememberAppVersion
import components.secondaryText

/** Who makes the app, where its content comes from and what happens to the user's data. Keep it true. */
class AboutScreen : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        Column(Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text("About PSNPapp") },
                navigationIcon = {
                    IconButton(onClick = { navigator?.pop() }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
            Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                Section(
                    "Unofficial app for PSNProfiles",
                    "PSNPapp is an independent app made by a fan. It is not affiliated with, endorsed by or " +
                        "connected to PSNProfiles or Sony Interactive Entertainment. All trademarks belong to " +
                        "their owners."
                )
                Section(
                    "Where the content comes from",
                    "Profiles, games, trophies and guides are read from the pages of psnprofiles.com. The " +
                        "guides are the work of their authors there. Some pictures and videos in guides " +
                        "come from other websites, such as YouTube."
                )
                Section(
                    "Your data stays on this device",
                    "The app has no server of its own, no ads and no tracking. It never stores your password. " +
                        "Your session, your settings and the games and guides you opened are kept on this device. " +
                        "Logging out deletes the session and the saved games and guides."
                )
                Section(
                    "What the app connects to",
                    "PSNProfiles, with your own session, and the websites that guides take pictures and " +
                        "videos from. The sign-in page and the video player are shown as those websites " +
                        "deliver them, so their privacy policies apply."
                )
                Divider(Modifier.padding(vertical = 8.dp))
                LinkRow("PSNProfiles", "psnprofiles.com")
                LinkRow("Source code, Apache License 2.0", "github.com/Barokai/psnprofiles-app")
                rememberAppVersion()?.let {
                    Text(
                        "Version $it",
                        Modifier.padding(16.dp),
                        style = MaterialTheme.typography.caption,
                        color = MaterialTheme.colors.secondaryText
                    )
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, text: String) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.h6)
        Spacer(Modifier.height(4.dp))
        Text(text, style = MaterialTheme.typography.body1)
    }
}

@Composable
private fun LinkRow(title: String, address: String) {
    val uriHandler = LocalUriHandler.current
    Column(Modifier.fillMaxWidth().clickable { uriHandler.openUri("https://$address") }.padding(16.dp)) {
        Text(title)
        Text(address, style = MaterialTheme.typography.caption, color = MaterialTheme.colors.secondaryText)
    }
}
