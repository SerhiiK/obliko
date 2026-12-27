package app.obliko

import androidx.room.Room
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LedgerTest {
    private fun openDatabase() = Room.databaseBuilder(
        RuntimeEnvironment.getApplication(), LedgerDatabase::class.java, "ledger-test.db"
    ).build()

    @Test
    fun expenseSurvivesReopeningAndIsScopedToItsOwner() = runBlocking {
        val today = LocalDate.of(2026, 12, 27)
        val first = openDatabase()
        try {
            val ledger = first.ledger()
            ledger.createAccount("owner", "Wallet", 100_000)
            val account = ledger.balances("owner").first().single()
            ledger.recordExpense("owner", account.id, "Fuel", 25_001, today)
            val result = runCatching {
                ledger.recordExpense("other", account.id, "Fuel", 1, today)
            }
            check(result.isFailure)
            first.openHelper.readableDatabase.query("SELECT COUNT(*) FROM categories").use {
                check(it.moveToFirst())
                assertEquals(1, it.getInt(0))
            }
        } finally {
            first.close()
        }

        val reopened = openDatabase()
        try {
            val ledger = reopened.ledger()
            assertEquals(74_999L, ledger.balances("owner").first().single().balanceMinor)
            check(ledger.balances("other").first().isEmpty())
        } finally {
            reopened.close()
        }
    }

    @Test
    fun exactCategoryMatchesAreReusedAndZeroExpensesAreRejected() = runBlocking {
        val database = openDatabase()
        try {
            val ledger = database.ledger()
            val today = LocalDate.of(2026, 12, 27)
            ledger.createAccount("owner", "Cash", 0)
            val account = ledger.balances("owner").first().single()
            ledger.recordExpense("owner", account.id, "Fuel", 100, today)
            ledger.recordExpense("owner", account.id, " Fuel ", 25, today)
            val invalid = runCatching {
                ledger.recordExpense("owner", account.id, "Coffee", 0, today)
            }
            check(invalid.exceptionOrNull() is IllegalArgumentException)
            assertEquals(-125L, ledger.balances("owner").first().single().balanceMinor)
            database.openHelper.readableDatabase.query("SELECT COUNT(*) FROM categories").use {
                check(it.moveToFirst())
                assertEquals(1, it.getInt(0))
            }
        } finally {
            database.close()
        }
    }

    @Test
    fun historyAndTotalsRespectCalendarBoundariesAndCombinedFilters() = runBlocking {
        val database = openDatabase()
        try {
            val ledger = database.ledger()
            val month = YearMonth.of(2028, 2)
            ledger.createAccount("owner", "Card", 10_000)
            ledger.createAccount("owner", "Cash", 20_000)
            val (card, cash) = ledger.balances("owner").first()
            ledger.recordExpense("owner", card.id, "Fuel", 99, month.atDay(1).minusDays(1))
            ledger.recordExpense("owner", card.id, "Fuel", 101, month.atDay(1))
            ledger.recordExpense("owner", cash.id, "Fuel", 203, month.atDay(10))
            ledger.recordExpense("owner", card.id, "Food", 305, month.atEndOfMonth())
            ledger.recordExpense("owner", card.id, "Food", 400, month.atEndOfMonth().plusDays(1))

            val rows = ledger.expenses("owner", month).first()
            assertEquals(listOf("2028-02-29", "2028-02-10", "2028-02-01"), rows.map { it.occurredOn })
            val fuel = rows.last().categoryId
            fun total(filter: HistoryFilter) = rows.filter(filter::matches).sumOf { it.amountMinor }
            assertEquals(609L, total(HistoryFilter()))
            assertEquals(406L, total(HistoryFilter(accountId = card.id)))
            assertEquals(304L, total(HistoryFilter(categoryId = fuel)))
            assertEquals(101L, total(HistoryFilter(card.id, fuel)))
            assertEquals(0L, total(HistoryFilter(cash.id, rows.first().categoryId)))
            check(ledger.expenses("other", month).first().isEmpty())
        } finally {
            database.close()
        }
    }

    @Test
    fun movingAnExpenseUpdatesBothBalancesAndPreservesItsIdAcrossRestarts() = runBlocking {
        val month = YearMonth.of(2026, 12)
        val first = openDatabase()
        val expenseId: String
        try {
            val ledger = first.ledger()
            ledger.createAccount("owner", "Card", 100_000)
            ledger.createAccount("owner", "Cash", 50_000)
            val (card, cash) = ledger.balances("owner").first()
            ledger.recordExpense("owner", card.id, "Fuel", 25_001, month.atEndOfMonth())
            expenseId = ledger.expenses("owner", month).first().single().id
            ledger.recordExpense("owner", cash.id, "Food", 12_345, LocalDate.of(2027, 1, 1), expenseId)
            check(ledger.expenses("owner", month).first().isEmpty())
        } finally {
            first.close()
        }

        val reopened = openDatabase()
        try {
            val ledger = reopened.ledger()
            val expense = ledger.expenses("owner", month.plusMonths(1)).first().single()
            assertEquals(expenseId, expense.id)
            assertEquals("Cash", expense.accountName)
            assertEquals("Food", expense.categoryName)
            assertEquals(12_345L, expense.amountMinor)
            assertEquals(listOf(100_000L, 37_655L), ledger.balances("owner").first().map { it.balanceMinor })
        } finally {
            reopened.close()
        }
    }

    @Test
    fun editsAreOwnerScopedAndFailedEditsRollBackNewCategories() = runBlocking {
        val database = openDatabase()
        try {
            val ledger = database.ledger()
            val date = LocalDate.of(2026, 12, 27)
            ledger.createAccount("owner", "Card", 500)
            ledger.createAccount("other", "Wallet", 100)
            val card = ledger.balances("owner").first().single()
            val wallet = ledger.balances("other").first().single()
            ledger.recordExpense("owner", card.id, "Fuel", 10, date)
            val history = ledger.expenses("owner", YearMonth.from(date))
            val original = history.first().single()
            val attempts = listOf("other" to wallet.id, "owner" to wallet.id)
            for ((user, account) in attempts) {
                val result = runCatching {
                    ledger.recordExpense(user, account, "New category", 50, date, original.id)
                }
                check(result.isFailure)
            }
            assertEquals(original, history.first().single())
            database.openHelper.readableDatabase.query("SELECT COUNT(*) FROM categories").use {
                check(it.moveToFirst())
                assertEquals(1, it.getInt(0))
            }
        } finally {
            database.close()
        }
    }

    @Test
    fun parsesDecimalAmountsWithoutRounding() {
        assertEquals(1234L, parseKopecks("12,34"))
        assertEquals(10L, parseKopecks("0.1"))
        for (invalid in listOf("", "-1", "0.001", "1e2", "12345678901234567890")) {
            assertNull(parseKopecks(invalid))
        }
    }
}
