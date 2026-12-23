package screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import components.SavedGuideList
import repository.savedGuides

/** The guides on the device, without the way through their games. */
class SavedGuidesScreen : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        Column(Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text("Guides") },
                navigationIcon = {
                    IconButton(onClick = { navigator?.pop() }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
            if (savedGuides.guides.isEmpty()) {
                Text("The guides you open are kept here.", Modifier.padding(16.dp))
            } else {
                SavedGuideList()
            }
        }
    }
}
