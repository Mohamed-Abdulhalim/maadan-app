package pro.halim.maadan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import pro.halim.maadan.ui.CardSheet
import pro.halim.maadan.ui.DeckScreen
import pro.halim.maadan.ui.FinderSheet
import pro.halim.maadan.ui.LocalMotion
import pro.halim.maadan.ui.metal
import pro.halim.maadan.ui.VaultScreen
import pro.halim.maadan.ui.motionAllowed

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val motion = motionAllowed(this)
        setContent {
            CompositionLocalProvider(LocalMotion provides motion) {
                MaadanApp(viewModel())
            }
        }
    }
}

@Composable
fun MaadanApp(model: MaadanViewModel) {
    var vault by rememberSaveable { mutableStateOf(false) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var finder by rememberSaveable { mutableStateOf(false) }
    var full by rememberSaveable { mutableStateOf(false) }
    var last by remember { mutableStateOf(open) }
    if (open != null) last = open
    val progress = model.progress
    val sheet = open != null || finder
    val light = progress.deck.getOrNull(progress.position)?.let { model.pack.byId.getValue(it.id).kind.metal.ink.luminance() < 0.5f } ?: true

    LifecycleResumeEffect(Unit) {
        model.refreshDay()
        onPauseOrDispose { }
    }
    StatusBarIcons(dark = (vault || light) && !sheet)

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.hideBehind(vault || sheet)) {
            key(progress.day) {
                DeckScreen(
                    pack = model.pack,
                    progress = progress,
                    covered = vault || sheet,
                    onVisit = model::visit,
                    onSave = model::toggleSaved,
                    onPick = model::pick,
                    onGrade = model::grade,
                    onOpen = {
                        full = false
                        open = it.id
                    },
                    onFind = { finder = true },
                    onVault = { vault = true },
                )
            }
        }
        AnimatedVisibility(vault, enter = slideInVertically { it / 3 } + fadeIn(), exit = slideOutVertically { it / 3 } + fadeOut()) {
            BackHandler { vault = false }
            Box(Modifier.hideBehind(sheet)) {
                VaultScreen(
                    pack = model.pack,
                    progress = progress,
                    updating = model.updating,
                    updateNote = model.updateNote,
                    onOpen = {
                        full = true
                        open = it.id
                    },
                    onResize = model::resize,
                    onUpdate = model::update,
                    onClose = { vault = false },
                )
            }
        }
        AnimatedVisibility(sheet, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f))
                    .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Close") {
                        open = null
                        finder = false
                    },
            )
        }
        AnimatedVisibility(
            finder,
            modifier = Modifier.align(Alignment.BottomCenter).statusBarsPadding().padding(top = 32.dp),
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
        ) {
            BackHandler { finder = false }
            FinderSheet(
                pack = model.pack,
                onOpen = {
                    finder = false
                    full = true
                    open = it.id
                },
                onClose = { finder = false },
            )
        }
        AnimatedVisibility(
            open != null,
            modifier = Modifier.align(Alignment.BottomCenter).statusBarsPadding().padding(top = 32.dp),
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
        ) {
            BackHandler { open = null }
            model.pack.byId[last]?.let { card ->
                CardSheet(
                    card = card,
                    full = full,
                    saved = card.id in progress.saved,
                    onSave = { model.toggleSaved(card) },
                    onClose = { open = null },
                )
            }
        }
    }
}

private fun Modifier.hideBehind(covered: Boolean) =
    if (covered) this.clearAndSetSemantics { } else this

@Composable
private fun StatusBarIcons(dark: Boolean) {
    val view = LocalView.current
    val activity = view.context as? ComponentActivity ?: return
    SideEffect {
        WindowCompat.getInsetsController(activity.window, view).run {
            isAppearanceLightStatusBars = dark
            isAppearanceLightNavigationBars = dark
        }
    }
}
