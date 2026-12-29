package app.learnnihongo.ui.placeholder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.learnnihongo.ui.Placeholder
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.skill
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Type

@Composable
fun PlaceholderScreen(screen: Placeholder, onClose: () -> Unit) {
    val ground = screen.part?.skill?.tint ?: Palette.GroundMe
    Column(Modifier.fillMaxSize().background(ground)) {
        TopBar(onClose)
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${screen.code} ${screen.title}", style = Type.headline, modifier = Modifier.semantics { heading() })
            Text("Màn hình này chưa được làm.")
        }
    }
}
