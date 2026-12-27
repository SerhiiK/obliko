package app.obliko

import androidx.room.Room
import java.time.LocalDate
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
    fun parsesDecimalAmountsWithoutRounding() {
        assertEquals(1234L, parseKopecks("12,34"))
        assertEquals(10L, parseKopecks("0.1"))
        for (invalid in listOf("", "-1", "0.001", "1e2", "12345678901234567890")) {
            assertNull(parseKopecks(invalid))
        }
    }
}
