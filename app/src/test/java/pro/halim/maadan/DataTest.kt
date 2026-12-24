package pro.halim.maadan

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.io.IOException
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import pro.halim.maadan.data.BadPack
import pro.halim.maadan.data.CardParser
import pro.halim.maadan.data.CardStore
import pro.halim.maadan.data.Entry
import pro.halim.maadan.data.Kind
import pro.halim.maadan.data.Progress
import pro.halim.maadan.data.ProgressCodec
import pro.halim.maadan.data.Scheduler
import pro.halim.maadan.data.UpdateResult

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class DataTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val text = context.assets.open("cards.json").bufferedReader().use { it.readText() }
    private val pack = CardParser.parse(text)
    private val cards = pack.cards

    private fun newer(edit: (JSONObject) -> Unit = {}): String {
        val root = JSONObject(text).put("version", pack.version + 1)
        val list = root.getJSONArray("cards")
        list.put(JSONObject(list.getJSONObject(0).toString()).put("id", "brand-new"))
        edit(root)
        return root.toString()
    }

    @Test
    fun cardsFitTheScreenAndTheHouseStyle() {
        cards.forEach {
            assertTrue("${it.id} title", it.title.length <= 54)
            assertTrue("${it.id} body", it.body.length <= 180)
            assertTrue("${it.id} answer", (it.choice?.answer?.length ?: 0) <= 185)
            assertTrue("${it.id} finder", (it.finder?.length ?: 0) <= 46)
            assertTrue("${it.id} finder", it.finder != null || it.kind == Kind.Fool)
        }
        assertFalse(text.contains("\u2014"))
        cards.zipWithNext().forEach { (a, b) -> assertTrue("${a.id} then ${b.id}", a.kind != b.kind) }
    }

    @Test
    fun everyCardAppearsBeforeAnyRepeats() {
        var p = Progress()
        val read = mutableListOf<String>()
        for (day in 100L until 106L) {
            p = Scheduler.open(p, cards, day)
            assertEquals(5, p.deck.size)
            p.deck.forEachIndexed { i, entry ->
                read += entry.id
                p = Scheduler.visit(p, i, day)
            }
        }
        assertEquals(cards.map { it.id }, read)
        assertEquals(cards.first().id, Scheduler.open(p, cards, 106).deck.first().id)
    }

    @Test
    fun deckStaysPutDuringTheDay() {
        val p = Scheduler.visit(Scheduler.open(Progress(), cards, 100), 3, 100)
        assertEquals(p, Scheduler.open(p, cards, 100))
    }

    @Test
    fun unreadCardsAreNotSkippedTomorrow() {
        val p = Scheduler.visit(Scheduler.open(Progress(), cards, 100), 0, 100)
        assertEquals(cards[1].id, Scheduler.open(p, cards, 101).deck.first().id)
    }

    @Test
    fun savedCardReturnsAsAQuestionAfterThreeDaysThenSeven() {
        val id = cards[0].id
        var p = Scheduler.visit(Scheduler.open(Progress(), cards, 100), 0, 100)
        p = Scheduler.toggleSaved(p, id, 100)
        assertFalse(Scheduler.open(p, cards, 102).deck.any { it.recall })
        p = Scheduler.open(p, cards, 103)
        assertEquals(Entry(id, true), p.deck.first())
        assertEquals(1, p.deck.count { it.id == id })
        assertEquals(110, Scheduler.grade(p, id, true, 103).saved.getValue(id).due)
        assertEquals(104, Scheduler.grade(p, id, false, 103).saved.getValue(id).due)
    }

    @Test
    fun questionsNeverTakeOverTheDeck() {
        var p = Progress(size = 5)
        cards.take(12).forEach { p = Scheduler.toggleSaved(p, it.id, 100) }
        p = Scheduler.open(p, cards, 200)
        assertEquals(3, p.deck.count { it.recall })
        assertEquals(5, p.deck.size)
    }

    @Test
    fun progressSurvivesARestartAndGarbage() {
        var p = Scheduler.visit(Scheduler.open(Progress(size = 10), cards, 100), 2, 100)
        p = Scheduler.toggleSaved(p, cards[2].id, 100).copy(picks = mapOf("favour" to "a"), graded = setOf("credit"))
        assertEquals(p, ProgressCodec.decode(ProgressCodec.encode(p)))
        assertEquals(Progress(), ProgressCodec.decode("{broken"))
    }

    @Test
    fun updateIsStoredAndUsedOffline() {
        val result = CardStore(context) { newer() }.update(pack)
        assertEquals(1, (result as UpdateResult.Updated).added)
        val offline = CardStore(context) { throw IOException() }
        assertEquals(pack.version + 1, offline.load().version)
        assertEquals(UpdateResult.Offline, offline.update(offline.load()))
        assertEquals(cards.size + 1, offline.load().cards.size)
    }

    @Test
    fun badUpdatesNeverReplaceGoodCards() {
        val bad = listOf(
            "<html>404</html>",
            "{}",
            newer { it.put("schema", 2) },
            newer { it.getJSONArray("cards").getJSONObject(4).remove("move") },
            newer { it.getJSONArray("cards").getJSONObject(4).put("id", "credit") },
            newer { it.getJSONArray("cards").getJSONObject(3).remove("options") },
        )
        bad.forEach {
            assertEquals(UpdateResult.Rejected, CardStore(context) { it }.update(pack))
            assertEquals(pack, CardStore(context) { it }.load())
        }
        assertEquals(UpdateResult.Current, CardStore(context) { text }.update(pack))
    }

    @Test
    fun aDamagedDownloadFallsBackToTheBundledCards() {
        File(context.filesDir, "cards.json").writeText("half a fi")
        assertEquals(pack, CardStore(context) { "" }.load())
    }

    @Test
    fun aRemovedCardLeavesTodaysDeck() {
        val p = Scheduler.open(Progress(), cards, 100)
        val next = Scheduler.open(p, cards.drop(1), 100)
        assertNull(next.deck.firstOrNull { it.id == cards[0].id })
        assertEquals(4, next.deck.size)
    }

    @Test(expected = BadPack::class)
    fun emptyPackIsRefused() {
        CardParser.parse("""{"schema":1,"version":9,"cards":[]}""")
    }
}
