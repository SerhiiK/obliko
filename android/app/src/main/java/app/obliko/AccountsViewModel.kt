package app.obliko

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class HistoryFilter(val accountId: String? = null, val categoryId: String? = null) {
    fun matches(row: ExpenseRow): Boolean =
        (accountId == null || row.accountId == accountId) &&
            (categoryId == null || row.categoryId == categoryId)
}

sealed interface EntryForm {
    data object NewAccount : EntryForm
    data class ExpenseEntry(val accountId: String, val original: ExpenseRow? = null) : EntryForm
}

class AccountsViewModel(application: Application) : AndroidViewModel(application) {
    private val database = Room.databaseBuilder(application, LedgerDatabase::class.java, "ledger.db").build()
    private val ledger = database.ledger()
    private val profile = "local"
    val balances = ledger.balances(profile)

    var month by mutableStateOf(YearMonth.now())
        private set
    var filter by mutableStateOf(HistoryFilter())
    var form by mutableStateOf<EntryForm?>(null)
        private set
    var saving by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set

    fun expensesFor(month: YearMonth) = ledger.expenses(profile, month)

    fun selectMonth(target: YearMonth) {
        month = target
        filter = filter.copy(categoryId = null)
    }

    fun openForm(target: EntryForm) {
        failed = false
        form = target
    }

    fun closeForm() {
        if (!saving) form = null
    }

    fun save(name: String, amount: Long, accountId: String?, date: LocalDate) {
        if (saving) return
        val target = form ?: return
        saving = true
        failed = false
        viewModelScope.launch {
            try {
                when (target) {
                    EntryForm.NewAccount -> ledger.createAccount(profile, name, amount)
                    is EntryForm.ExpenseEntry -> {
                        ledger.recordExpense(
                            profile, requireNotNull(accountId), name, amount, date, target.original?.id,
                        )
                        month = YearMonth.from(date)
                        filter = HistoryFilter(
                            accountId = filter.accountId?.takeIf { it == accountId },
                            categoryId = filter.categoryId?.takeIf { target.original?.categoryName == name.trim() },
                        )
                    }
                }
                form = null
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failed = true
            } finally {
                saving = false
            }
        }
    }

    override fun onCleared() {
        database.close()
    }
}
