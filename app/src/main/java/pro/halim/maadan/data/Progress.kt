package pro.halim.maadan.data

import org.json.JSONArray
import org.json.JSONObject

data class Entry(val id: String, val recall: Boolean)

data class Review(val step: Int, val due: Long)

data class Progress(
    val day: Long = -1,
    val deck: List<Entry> = emptyList(),
    val position: Int = 0,
    val seen: Map<String, Long> = emptyMap(),
    val saved: Map<String, Review> = emptyMap(),
    val picks: Map<String, String> = emptyMap(),
    val graded: Set<String> = emptySet(),
    val size: Int = 5,
)

object Scheduler {
    val sizes = listOf(5, 10, 15)
    private val gaps = listOf(3L, 7L, 21L, 60L)

    fun open(progress: Progress, cards: List<Card>, today: Long): Progress {
        val known = cards.map { it.id }.toSet()
        if (progress.day == today) {
            val deck = progress.deck.filter { it.id in known }
            if (deck.isNotEmpty()) {
                return progress.copy(deck = deck, position = progress.position.coerceIn(0, deck.size))
            }
        }
        val due = progress.saved
            .filter { (id, review) -> id in known && review.due <= today }
            .entries.sortedBy { it.value.due }
            .take((progress.size + 1) / 2)
            .map { it.key }
        val rest = cards.map { it.id }.filter { it !in due }
        val fresh = rest.filter { it !in progress.seen }
        val again = rest.filter { it in progress.seen }.sortedBy { progress.seen.getValue(it) }
        val read = (fresh + again).take(progress.size - due.size)
        return progress.copy(
            day = today,
            deck = due.map { Entry(it, true) } + read.map { Entry(it, false) },
            position = 0,
            picks = emptyMap(),
            graded = emptySet(),
        )
    }

    fun visit(progress: Progress, position: Int, today: Long): Progress {
        val entry = progress.deck.getOrNull(position) ?: return progress.copy(position = position)
        return progress.copy(position = position, seen = progress.seen + (entry.id to today))
    }

    fun toggleSaved(progress: Progress, id: String, today: Long): Progress =
        if (id in progress.saved) {
            progress.copy(saved = progress.saved - id)
        } else {
            progress.copy(saved = progress.saved + (id to Review(0, today + gaps[0])))
        }

    fun grade(progress: Progress, id: String, remembered: Boolean, today: Long): Progress {
        val review = progress.saved[id] ?: return progress.copy(graded = progress.graded + id)
        val next = if (remembered) {
            val step = (review.step + 1).coerceAtMost(gaps.lastIndex)
            Review(step, today + gaps[step])
        } else {
            Review(0, today + 1)
        }
        return progress.copy(saved = progress.saved + (id to next), graded = progress.graded + id)
    }
}

object ProgressCodec {
    fun encode(p: Progress): String = JSONObject()
        .put("day", p.day)
        .put("deck", JSONArray(p.deck.map { JSONObject().put("id", it.id).put("recall", it.recall) }))
        .put("position", p.position)
        .put("seen", JSONObject(p.seen))
        .put("saved", JSONObject().apply {
            p.saved.forEach { (id, r) -> put(id, JSONObject().put("step", r.step).put("due", r.due)) }
        })
        .put("picks", JSONObject(p.picks))
        .put("graded", JSONArray(p.graded.toList()))
        .put("size", p.size)
        .toString()

    fun decode(text: String?): Progress {
        if (text == null) return Progress()
        return try {
            val o = JSONObject(text)
            val deck = o.getJSONArray("deck")
            val seen = o.getJSONObject("seen")
            val saved = o.getJSONObject("saved")
            val picks = o.getJSONObject("picks")
            val graded = o.getJSONArray("graded")
            Progress(
                day = o.getLong("day"),
                deck = (0 until deck.length()).map {
                    val e = deck.getJSONObject(it)
                    Entry(e.getString("id"), e.getBoolean("recall"))
                },
                position = o.getInt("position"),
                seen = seen.keys().asSequence().associateWith { seen.getLong(it) },
                saved = saved.keys().asSequence().associateWith {
                    val r = saved.getJSONObject(it)
                    Review(r.getInt("step"), r.getLong("due"))
                },
                picks = picks.keys().asSequence().associateWith { picks.getString(it) },
                graded = (0 until graded.length()).map { graded.getString(it) }.toSet(),
                size = o.getInt("size").takeIf { it in Scheduler.sizes } ?: 5,
            )
        } catch (e: Exception) {
            Progress()
        }
    }
}
