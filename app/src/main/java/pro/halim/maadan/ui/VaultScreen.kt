package pro.halim.maadan.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import pro.halim.maadan.data.Card
import pro.halim.maadan.data.CardPack
import pro.halim.maadan.data.Kind
import pro.halim.maadan.data.Progress
import pro.halim.maadan.data.Scheduler

@Composable
fun VaultScreen(
    pack: CardPack,
    progress: Progress,
    updating: Boolean,
    updateNote: String?,
    onOpen: (Card) -> Unit,
    onResize: (Int) -> Unit,
    onUpdate: () -> Unit,
    onClose: () -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf("all") }
    val kind = Kind.of(filter)
    val saved = pack.cards
        .filter { it.id in progress.saved && (kind == null || it.kind == kind) }
        .sortedBy { progress.saved.getValue(it.id).due }
    LazyColumn(Modifier.fillMaxSize().background(Paper.ground).statusBarsPadding().navigationBarsPadding()) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 14.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Vault", style = Type.closing, color = Paper.ink, modifier = Modifier.weight(1f).semantics { heading() })
                Box(
                    Modifier.clip(Pill).clickable(role = Role.Button, onClick = onClose).heightIn(min = 48.dp).padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Close", style = Type.label, color = Paper.ink)
                }
            }
            Text(
                "You’ve read ${pack.cards.count { it.id in progress.seen }} of ${pack.cards.size} cards.",
                style = Type.body,
                color = Paper.soft,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
        }
        item {
            Column(Modifier.padding(horizontal = 24.dp).padding(top = 18.dp)) {
                Text("Saved cards", style = Type.sheet, color = Paper.ink, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(12.dp))
                Dropdown(
                    current = kind?.label ?: "Every kind",
                    options = listOf("all" to "Every kind") + Kind.entries.map { it.key to it.label },
                    onSelect = { filter = it },
                )
                Spacer(Modifier.height(6.dp))
                if (saved.isEmpty()) {
                    Text(
                        if (kind == null) "Nothing here yet. Tap the bookmark on a card and it comes back in three days as a question."
                        else "You haven’t saved any of this kind.",
                        style = Type.body,
                        color = Paper.soft,
                        modifier = Modifier.padding(vertical = 14.dp),
                    )
                }
            }
        }
        items(saved, key = { it.id }) { card ->
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(card) }.padding(horizontal = 24.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Dot(card.kind.metal, 30)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(card.title, style = Type.label.copy(lineHeight = Type.small.lineHeight), color = Paper.ink)
                    Text(comesBack(progress.saved.getValue(card.id).due), style = Type.small, color = Paper.soft)
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 24.dp).padding(top = 34.dp, bottom = 32.dp)) {
                Text("Daily deck", style = Type.sheet, color = Paper.ink, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(12.dp))
                Dropdown(
                    current = "${progress.size} cards a day",
                    options = Scheduler.sizes.map { it.toString() to "$it cards a day" },
                    onSelect = { onResize(it.toInt()) },
                )
                Text("A change starts with tomorrow’s deck.", style = Type.small, color = Paper.soft, modifier = Modifier.padding(top = 8.dp))
                Spacer(Modifier.height(34.dp))
                Text("New cards", style = Type.sheet, color = Paper.ink, modifier = Modifier.semantics { heading() })
                Text(
                    "Maadan works offline and never updates by itself. It only goes online when you tap this.",
                    style = Type.body,
                    color = Paper.soft,
                    modifier = Modifier.padding(top = 8.dp, bottom = 14.dp),
                )
                FillAction(if (updating) "Checking" else "Update cards", Paper.ink, Paper.ground, Modifier.fillMaxWidth(), onUpdate)
                Text(
                    updateNote ?: "Card pack ${pack.version}, ${pack.cards.size} cards.",
                    style = Type.small,
                    color = Paper.ink,
                    modifier = Modifier.padding(top = 10.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

private fun comesBack(due: Long): String {
    val today = LocalDate.now().toEpochDay()
    return when {
        due <= today -> "Comes back in your next deck"
        due == today + 1 -> "Comes back tomorrow"
        else -> "Comes back on " + LocalDate.ofEpochDay(due).format(DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH))
    }
}

@Composable
private fun Dropdown(current: String, options: List<Pair<String, String>>, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth().clip(Pill).border(1.dp, Paper.soft, Pill).clickable(role = Role.DropdownList) { open = true }
                .heightIn(min = 52.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(current, style = Type.body, color = Paper.ink)
            Chevron(Paper.ink)
        }
        DropdownMenu(open, { open = false }, containerColor = Paper.ground) {
            options.forEach { (key, label) ->
                DropdownMenuItem(
                    text = { Text(label, style = Type.body, color = Paper.ink) },
                    onClick = {
                        open = false
                        onSelect(key)
                    },
                )
            }
        }
    }
}

@Composable
fun Dot(metal: Metal, size: Int) {
    Canvas(Modifier.size(size.dp)) {
        drawCircle(
            Brush.radialGradient(
                0f to metal.light,
                0.14f to metal.light,
                0.5f to metal.mid,
                1f to metal.dark,
                center = Offset(this.size.width * 0.35f, this.size.height * 0.28f),
                radius = this.size.width * 0.85f,
            ),
        )
    }
}

@Composable
private fun Sheet(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(Paper.ground)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 26.dp, bottom = 24.dp),
        content = content,
    )
}

@Composable
fun FinderSheet(pack: CardPack, onOpen: (Card) -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    Sheet(modifier) {
        Text("What’s happening?", style = Type.title, color = Paper.ink, modifier = Modifier.semantics { heading() })
        Kind.entries.forEach { kind ->
            val cards = pack.cards.filter { it.kind == kind && it.finder != null }
            if (cards.isNotEmpty()) {
                Row(Modifier.padding(top = 24.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Dot(kind.metal, 20)
                    Spacer(Modifier.width(10.dp))
                    Text(if (kind == Kind.Call) "Not sure how it’ll go" else kind.label, style = Type.label, color = Paper.soft, modifier = Modifier.semantics { heading() })
                }
                cards.forEach { card ->
                    Box(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(card) }.heightIn(min = 52.dp).padding(vertical = 10.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(card.finder.orEmpty(), style = Type.body, color = Paper.ink)
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Paper.rule))
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        FillAction("Close", Paper.ink, Paper.ground, Modifier.fillMaxWidth(), onClose)
    }
}

@Composable
fun CardSheet(card: Card, full: Boolean, saved: Boolean, onSave: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val metal = card.kind.metal
    val clipboard = LocalClipboardManager.current
    var copied by remember(card.id) { mutableStateOf(false) }
    Sheet(modifier) {
        if (full) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Dot(metal, 20)
                Spacer(Modifier.width(10.dp))
                Text(card.kind.label, style = Type.label, color = Paper.soft)
            }
            Text(card.title, style = Type.title, color = Paper.ink, modifier = Modifier.padding(top = 8.dp, bottom = 10.dp).semantics { heading() })
            Text(card.choice?.answer ?: card.body, style = Type.body, color = Paper.ink)
            Box(Modifier.fillMaxWidth().padding(vertical = 20.dp).height(1.dp).background(Paper.rule))
        }
        Text("Do this", style = Type.sheet, color = Paper.ink, modifier = Modifier.semantics { heading() })
        Text(card.move, style = Type.move, color = Paper.ink, modifier = Modifier.padding(top = 6.dp))
        Text("Not this", style = Type.sheet, color = Paper.alarm, modifier = Modifier.padding(top = 20.dp).semantics { heading() })
        Text(card.avoid, style = Type.body, color = Paper.ink, modifier = Modifier.padding(top = 6.dp))
        Column(
            Modifier.padding(top = 20.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(metal.ground)
                .padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Words you can send", style = Type.label, color = metal.ink, modifier = Modifier.weight(1f))
                Box(
                    Modifier.clip(Pill).clickable(role = Role.Button) {
                        clipboard.setText(AnnotatedString(card.words))
                        copied = true
                    }.heightIn(min = 48.dp).padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (copied) "Copied" else "Copy", style = Type.label, color = metal.ink)
                }
            }
            Text("“${card.words}”", style = Type.move, color = metal.ink, modifier = Modifier.padding(end = 10.dp))
        }
        Text("When this advice is wrong", style = Type.label, color = Paper.ink, modifier = Modifier.padding(top = 20.dp).semantics { heading() })
        Text(card.wrong, style = Type.body, color = Paper.ink, modifier = Modifier.padding(top = 4.dp))
        Text(card.solid.label, style = Type.label, color = Paper.ink, modifier = Modifier.padding(top = 18.dp).semantics { heading() })
        Text(card.source, style = Type.small, color = Paper.soft, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(24.dp))
        FillAction(if (full) "Close" else "Back to the deck", Paper.ink, Paper.ground, Modifier.fillMaxWidth(), onClose)
        if (full) {
            Box(
                Modifier.fillMaxWidth().padding(top = 4.dp).clip(Pill).clickable(role = Role.Button, onClick = onSave).heightIn(min = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (saved) "Remove from saved" else "Save this card", style = Type.action, color = if (saved) Paper.alarm else Paper.ink)
            }
        }
    }
}
