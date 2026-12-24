package pro.halim.maadan.data

import org.json.JSONObject

enum class Kind(val key: String, val label: String) {
    Work("work", "At work"),
    Life("life", "In life"),
    Defence("defence", "Self-defence"),
    Call("call", "Your call"),
    Fool("fool", "Fool\u2019s gold");

    companion object {
        fun of(key: String) = entries.firstOrNull { it.key == key }
    }
}

enum class Bond(val key: String) {
    Swallow("swallow"),
    Apart("apart"),
    Press("press"),
    Even("even"),
    Reach("reach"),
    One("one");

    companion object {
        fun of(key: String) = entries.firstOrNull { it.key == key }
    }
}

enum class Solid(val key: String, val label: String) {
    Research("research", "Research"),
    Mixed("mixed", "Mixed evidence"),
    Experience("experience", "Experience, not research"),
    Shaky("shaky", "Popular but shaky");

    companion object {
        fun of(key: String) = entries.firstOrNull { it.key == key }
    }
}

data class Choice(
    val a: String,
    val b: String,
    val verdictA: String,
    val verdictB: String,
    val answer: String,
)

data class Card(
    val id: String,
    val kind: Kind,
    val bond: Bond,
    val finder: String?,
    val title: String,
    val body: String,
    val move: String,
    val avoid: String,
    val words: String,
    val wrong: String,
    val solid: Solid,
    val source: String,
    val question: String,
    val choice: Choice?,
)

data class CardPack(val version: Int, val cards: List<Card>) {
    val byId = cards.associateBy { it.id }
}

class BadPack(message: String) : Exception(message)

object CardParser {
    const val SCHEMA = 1

    fun parse(text: String): CardPack {
        val root = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw BadPack("not valid JSON")
        }
        if (root.optInt("schema") != SCHEMA) throw BadPack("schema ${root.optInt("schema")}")
        val version = root.optInt("version")
        if (version < 1) throw BadPack("no version")
        val list = root.optJSONArray("cards") ?: throw BadPack("no cards")
        if (list.length() == 0) throw BadPack("empty pack")
        val cards = (0 until list.length()).map { card(list.optJSONObject(it) ?: throw BadPack("card $it")) }
        if (cards.map { it.id }.toSet().size != cards.size) throw BadPack("duplicate ids")
        return CardPack(version, cards)
    }

    private fun card(o: JSONObject): Card {
        val id = o.text("id", "a card")
        val kind = Kind.of(o.text("kind", id)) ?: throw BadPack("$id: kind")
        val solid = Solid.of(o.text("solid", id)) ?: throw BadPack("$id: solid")
        val choice = o.optJSONObject("options")?.let { options ->
            val verdict = o.optJSONObject("verdict") ?: throw BadPack("$id: verdict")
            Choice(
                a = options.text("a", id),
                b = options.text("b", id),
                verdictA = verdict.text("a", id),
                verdictB = verdict.text("b", id),
                answer = o.text("answer", id),
            )
        }
        if ((kind == Kind.Call) != (choice != null)) throw BadPack("$id: options")
        return Card(
            id = id,
            kind = kind,
            bond = Bond.of(o.text("bond", id)) ?: throw BadPack("$id: bond"),
            finder = if (o.has("finder")) o.text("finder", id) else null,
            title = o.text("title", id),
            body = o.text("body", id),
            move = o.text("move", id),
            avoid = o.text("avoid", id),
            words = o.text("words", id),
            wrong = o.text("wrong", id),
            solid = solid,
            source = o.text("source", id),
            question = o.text("question", id),
            choice = choice,
        )
    }

    private fun JSONObject.text(key: String, owner: String): String {
        val value = opt(key) as? String
        if (value.isNullOrBlank()) throw BadPack("$owner: $key")
        return value
    }
}
