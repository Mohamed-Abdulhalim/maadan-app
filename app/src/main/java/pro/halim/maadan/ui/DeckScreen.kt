package pro.halim.maadan.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.floor
import kotlin.math.min
import kotlinx.coroutines.launch
import pro.halim.maadan.data.Bond
import pro.halim.maadan.data.Card
import pro.halim.maadan.data.CardPack
import pro.halim.maadan.data.Entry
import pro.halim.maadan.data.Progress

val Pill = RoundedCornerShape(50)

@Composable
fun DeckScreen(
    pack: CardPack,
    progress: Progress,
    covered: Boolean,
    onVisit: (Int) -> Unit,
    onSave: (Card) -> Unit,
    onPick: (Card, String) -> Unit,
    onGrade: (Card, Boolean) -> Unit,
    onOpen: (Card) -> Unit,
    onFind: () -> Unit,
    onVault: () -> Unit,
) {
    val deck = progress.deck
    val pager = rememberPagerState(initialPage = progress.position) { deck.size + 1 }
    val scope = rememberCoroutineScope()
    val tilt = rememberTilt()
    val tops = remember { mutableStateMapOf<Int, Float>() }
    var screen by remember { mutableStateOf(IntSize.Zero) }
    var header by remember { mutableFloatStateOf(0f) }
    val picks by rememberUpdatedState(progress.picks)
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect(onVisit)
    }

    fun metal(page: Int) = deck.getOrNull(page)?.let { pack.byId.getValue(it.id).kind.metal } ?: Silver

    fun look(page: Int): FloatArray? {
        val top = tops[page] ?: return null
        val height = screen.height.toFloat()
        val room = top - header
        val center = 1f - (header + room / 2f) / height
        val unit = min(0.92f, room / 0.84f / screen.width)
        val entry = deck.getOrNull(page) ?: return Look.of("closed", Bond.One, Silver, center, unit)
        val card = pack.byId.getValue(entry.id)
        val answered = card.choice != null && !entry.recall && picks[card.id] != null
        return Look.of(card.id, if (answered) Bond.One else card.bond, card.kind.metal, center, unit)
    }

    fun goal(): FloatArray? {
        if (screen.height == 0 || header == 0f) return null
        val at = (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, deck.size.toFloat())
        val page = floor(at).toInt()
        val here = look(page) ?: look(pager.currentPage) ?: return null
        val next = look(min(page + 1, deck.size)) ?: here
        return Look.mix(here, next, at - page)
    }

    val done = pager.currentPage >= deck.size
    val current = metal(pager.currentPage)
    val ink by animateColorAsState(current.ink, label = "ink")
    Box(Modifier.fillMaxSize().onSizeChanged { screen = it }) {
        if (LocalSurface.current) {
            MetalSurface(!covered, { tilt.value }, ::goal, Modifier.fillMaxSize())
        } else {
            Box(Modifier.fillMaxSize().background(current.ground))
        }
        VerticalPager(
            state = pager,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
            flingBehavior = PagerDefaults.flingBehavior(pager, snapPositionalThreshold = 0.15f),
        ) { page ->
            Box(Modifier.fillMaxSize()) {
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .onGloballyPositioned { tops[page] = it.boundsInParent().top }
                        .navigationBarsPadding()
                        .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
                ) {
                    val entry = deck.getOrNull(page)
                    if (entry == null) {
                        Closing(
                            saved = deck.count { it.id in progress.saved },
                            onAgain = { scope.launch { pager.animateScrollToPage(0) } },
                            onVault = onVault,
                        )
                    } else {
                        CardText(
                            entry = entry,
                            card = pack.byId.getValue(entry.id),
                            pick = progress.picks[entry.id],
                            saved = entry.id in progress.saved,
                            graded = entry.id in progress.graded,
                            onSave = onSave,
                            onPick = onPick,
                            onGrade = onGrade,
                            onOpen = onOpen,
                        )
                    }
                }
            }
        }
        Column(
            Modifier.statusBarsPadding().fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp)
                .onGloballyPositioned { header = it.boundsInRoot().bottom },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Maadan", style = Type.brand, color = ink, modifier = Modifier.weight(1f).semantics { heading() })
                Text(if (done) "Done for today" else "${pager.currentPage + 1} of ${deck.size}", style = Type.small, color = ink)
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier.clip(Pill).clickable(role = Role.Button, onClick = onVault).heightIn(min = 48.dp).padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Vault", style = Type.label, color = ink)
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                Modifier.fillMaxWidth().clip(Pill).border(1.5.dp, ink, Pill)
                    .clickable(role = Role.DropdownList, onClick = onFind).heightIn(min = 50.dp).padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("What’s happening?", style = Type.choice, color = ink, modifier = Modifier.weight(1f))
                Chevron(ink)
            }
        }
    }
}

@Composable
fun Chevron(color: Color) {
    Canvas(Modifier.size(13.dp, 7.dp)) {
        val tip = Offset(size.width / 2, size.height)
        drawLine(color, Offset.Zero, tip, 2.dp.toPx(), StrokeCap.Round)
        drawLine(color, Offset(size.width, 0f), tip, 2.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
private fun CardText(
    entry: Entry,
    card: Card,
    pick: String?,
    saved: Boolean,
    graded: Boolean,
    onSave: (Card) -> Unit,
    onPick: (Card, String) -> Unit,
    onGrade: (Card, Boolean) -> Unit,
    onOpen: (Card) -> Unit,
) {
    val metal = card.kind.metal
    val haptic = LocalHapticFeedback.current
    var shown by rememberSaveable(entry.id, entry.recall) { mutableStateOf(graded) }
    val choice = card.choice
    val asking = !entry.recall && choice != null && pick == null
    val compact = LocalConfiguration.current.screenHeightDp < 700
    val title = when {
        entry.recall -> card.question
        choice != null && pick != null -> if (pick == "a") choice.verdictA else choice.verdictB
        else -> card.title
    }
    val body = when {
        entry.recall && shown -> card.move
        entry.recall -> "Answer in your head first, then check."
        choice != null && pick != null -> choice.answer
        else -> card.body
    }
    Text(if (entry.recall) "You saved this one" else card.kind.label, style = Type.label, color = metal.ink)
    Spacer(Modifier.height(8.dp))
    Text(
        title,
        style = if (compact || entry.recall) Type.title.copy(fontSize = 20.sp, lineHeight = 26.sp) else Type.title,
        color = metal.ink,
        modifier = Modifier.semantics { heading() },
    )
    Spacer(Modifier.height(10.dp))
    Text(body, style = Type.body, color = metal.ink)
    Spacer(Modifier.height(18.dp))
    if (asking) {
        listOf("a" to choice!!.a, "b" to choice.b).forEachIndexed { i, (key, text) ->
            if (i > 0) Spacer(Modifier.height(10.dp))
            OutlineAction(text, metal, Modifier.fillMaxWidth(), start = true) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onPick(card, key)
            }
        }
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        when {
            entry.recall && !shown -> FillAction("Show the answer", metal.ink, metal.onInk, Modifier.weight(1f)) { shown = true }
            entry.recall && !graded -> {
                OutlineAction("I forgot", metal, Modifier.weight(1f)) { onGrade(card, false) }
                FillAction("I knew it", metal.ink, metal.onInk, Modifier.weight(1f)) { onGrade(card, true) }
            }
            else -> FillAction(if (entry.recall) "Read the full card" else "What to do", metal.ink, metal.onInk, Modifier.weight(1f)) { onOpen(card) }
        }
        if (!entry.recall) {
            SaveButton(saved, metal) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onSave(card)
            }
        }
    }
}

@Composable
private fun Closing(saved: Int, onAgain: () -> Unit, onVault: () -> Unit) {
    Text("That’s everyone for today", style = Type.closing, color = Silver.ink, modifier = Modifier.semantics { heading() })
    Spacer(Modifier.height(12.dp))
    Text(
        when (saved) {
            0 -> "There’s nothing left to scroll. Next time, save the cards you want to be tested on."
            1 -> "There’s nothing left to scroll. The card you saved will come back as a question."
            else -> "There’s nothing left to scroll. The $saved cards you saved will come back as questions."
        },
        style = Type.body,
        color = Silver.ink,
    )
    Spacer(Modifier.height(20.dp))
    FillAction("Read today’s cards again", Silver.ink, Silver.onInk, Modifier.fillMaxWidth(), onAgain)
    Spacer(Modifier.height(4.dp))
    Box(
        Modifier.fillMaxWidth().clip(Pill).clickable(role = Role.Button, onClick = onVault).heightIn(min = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text("Open the vault", style = Type.action, color = Silver.ink)
    }
}

@Composable
fun FillAction(text: String, fill: Color, ink: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(Pill).background(fill).clickable(role = Role.Button, onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = Type.action, color = ink, textAlign = TextAlign.Center)
    }
}

@Composable
private fun OutlineAction(text: String, metal: Metal, modifier: Modifier = Modifier, start: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier.clip(Pill).border(1.5.dp, metal.ink, Pill).clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp).padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = if (start) Alignment.CenterStart else Alignment.Center,
    ) {
        Text(text, style = if (start) Type.choice else Type.action, color = metal.ink)
    }
}

@Composable
private fun SaveButton(saved: Boolean, metal: Metal, onClick: () -> Unit) {
    val path = remember { Path() }
    Box(
        Modifier.size(56.dp).clip(Pill).border(1.5.dp, metal.ink, Pill).clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "Save card"
                stateDescription = if (saved) "Saved" else "Not saved"
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(16.dp, 20.dp)) {
            path.reset()
            path.moveTo(size.width * 0.08f, size.height * 0.05f)
            path.lineTo(size.width * 0.92f, size.height * 0.05f)
            path.lineTo(size.width * 0.92f, size.height * 0.95f)
            path.lineTo(size.width * 0.5f, size.height * 0.7f)
            path.lineTo(size.width * 0.08f, size.height * 0.95f)
            path.close()
            if (saved) drawPath(path, metal.ink, style = Fill)
            drawPath(path, metal.ink, style = Stroke(1.8.dp.toPx(), join = StrokeJoin.Round))
        }
    }
}
