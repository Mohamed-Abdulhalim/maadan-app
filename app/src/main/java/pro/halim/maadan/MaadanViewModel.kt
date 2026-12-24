package pro.halim.maadan

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pro.halim.maadan.data.Card
import pro.halim.maadan.data.CardPack
import pro.halim.maadan.data.CardStore
import pro.halim.maadan.data.Download
import pro.halim.maadan.data.Progress
import pro.halim.maadan.data.Scheduler
import pro.halim.maadan.data.UpdateResult

class MaadanViewModel(application: Application) : AndroidViewModel(application) {
    private val store = CardStore(application) { Download.text(BuildConfig.CARDS_URL) }

    var pack: CardPack by mutableStateOf(store.load())
        private set
    var progress: Progress by mutableStateOf(
        Scheduler.open(store.loadProgress(), pack.cards, today()),
    )
        private set
    var updating by mutableStateOf(false)
        private set
    var updateNote by mutableStateOf<String?>(null)
        private set

    init {
        store.saveProgress(progress)
    }

    fun refreshDay() = change(Scheduler.open(progress, pack.cards, today()))

    fun visit(position: Int) = change(Scheduler.visit(progress, position, progress.day))

    fun toggleSaved(card: Card) = change(Scheduler.toggleSaved(progress, card.id, today()))

    fun pick(card: Card, option: String) =
        change(progress.copy(picks = progress.picks + (card.id to option)))

    fun grade(card: Card, remembered: Boolean) =
        change(Scheduler.grade(progress, card.id, remembered, today()))

    fun resize(size: Int) = change(progress.copy(size = size))

    fun update() {
        if (updating) return
        updating = true
        updateNote = null
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { store.update(pack) }
            updateNote = when (result) {
                is UpdateResult.Updated -> {
                    pack = result.pack
                    change(Scheduler.open(progress, result.pack.cards, today()))
                    when (result.added) {
                        0 -> "Cards revised. Nothing new to unlock."
                        1 -> "1 new card. It joins your deck from tomorrow."
                        else -> "${result.added} new cards. They join your deck from tomorrow."
                    }
                }
                UpdateResult.Current -> "You already have the latest cards."
                UpdateResult.Offline -> "Couldn’t reach the update. Your cards still work offline."
                UpdateResult.Rejected -> "The new cards failed a check, so your current ones were kept."
            }
            updating = false
        }
    }

    private fun change(next: Progress) {
        if (next == progress) return
        progress = next
        store.saveProgress(next)
    }

    private fun today() = LocalDate.now().toEpochDay()
}
