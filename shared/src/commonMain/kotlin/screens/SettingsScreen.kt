package screens

import AppSettings
import Session
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.RadioButton
import androidx.compose.material.Switch
import androidx.compose.material.Text
import androidx.compose.material.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import components.ThemeChoice
import components.rememberLinkSettings
import components.secondaryText
import repository.SavedGuides
import repository.savedGuides

class SettingsScreen : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        var saveGuides by remember { mutableStateOf(savedGuides.isEnabled) }
        var hideEarnedTrophies by remember { mutableStateOf(AppSettings.hideEarnedTrophies) }

        Column(Modifier.fillMaxWidth()) {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = { navigator?.pop() }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )

            Column(Modifier.verticalScroll(rememberScrollState())) {
                Spacer(Modifier.height(16.dp))

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                    Text("Hide earned trophies", modifier = Modifier.weight(1f))
                    Switch(
                        checked = hideEarnedTrophies,
                        onCheckedChange = { newState ->
                            hideEarnedTrophies = newState
                            AppSettings.hideEarnedTrophies = newState
                        }
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Keep guides for offline reading")
                        Text(
                            "The text of the last ${SavedGuides.MAX_GUIDES} guides you opened, and guides you keep with pictures",
                            style = MaterialTheme.typography.caption,
                            color = MaterialTheme.colors.secondaryText
                        )
                    }
                    Switch(
                        checked = saveGuides,
                        onCheckedChange = { newState ->
                            saveGuides = newState
                            savedGuides.isEnabled = newState
                        }
                    )
                }

                rememberLinkSettings()?.let { openLinkSettings ->
                    Column(Modifier.fillMaxWidth().clickable(onClick = openLinkSettings).padding(16.dp)) {
                        Text("Open links in this app")
                        Text(
                            "Tap “Add link” on the next page and choose psnprofiles.com, then guides and games open here",
                            style = MaterialTheme.typography.caption,
                            color = MaterialTheme.colors.secondaryText
                        )
                    }
                }

                Text("Theme", Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.subtitle2)
                Column(Modifier.padding(bottom = 16.dp).selectableGroup()) {
                    ThemeChoice.entries.forEach { choice ->
                        val isSelected = choice == AppSettings.theme
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .selectable(isSelected, role = Role.RadioButton) { AppSettings.theme = choice }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(isSelected, onClick = null)
                            Text(choice.label, Modifier.padding(start = 16.dp))
                        }
                    }
                }

                Column(Modifier.fillMaxWidth().clickable { navigator?.push(AboutScreen()) }.padding(16.dp)) {
                    Text("About this app")
                    Text(
                        "Not affiliated with PSNProfiles, and your data stays on this device",
                        style = MaterialTheme.typography.caption,
                        color = MaterialTheme.colors.secondaryText
                    )
                }

                OutlinedButton(
                    onClick = {
                        Session.signOut()
                        navigator?.replaceAll(LoginScreen())
                    },
                    modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()
                ) {
                    Text("Log out")
                }
            }
        }
    }
}
