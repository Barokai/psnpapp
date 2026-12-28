package screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import components.SavedGuideList
import components.TitleBar
import repository.savedGuides

/** The guides on the device, without the way through their games. */
class SavedGuidesScreen : Screen {
    @Composable
    override fun Content() {
        Column(Modifier.fillMaxSize()) {
            TitleBar("Guides")
            if (savedGuides.guides.isEmpty()) {
                Text("The guides you open are kept here.", Modifier.padding(16.dp))
            } else {
                SavedGuideList()
            }
        }
    }
}
