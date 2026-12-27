package app.obliko

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import kotlinx.coroutines.flow.Flow

private fun newId() = UUID.randomUUID().toString()

@Entity(tableName = "accounts", primaryKeys = ["userId", "id"])
data class Account(
    val userId: String,
    val name: String,
    val openingBalanceMinor: Long,
    val id: String = newId(),
)

@Entity(tableName = "categories", primaryKeys = ["userId", "id"])
data class Category(
    val userId: String,
    val name: String,
    val id: String = newId(),
)

@Entity(
    tableName = "transactions",
    primaryKeys = ["userId", "id"],
    foreignKeys = [
        ForeignKey(Account::class, ["userId", "id"], ["userId", "accountId"]),
        ForeignKey(Category::class, ["userId", "id"], ["userId", "categoryId"]),
    ],
    indices = [Index("userId", "accountId"), Index("userId", "categoryId")],
)
data class Expense(
    val userId: String,
    val accountId: String,
    val categoryId: String,
    val amountMinor: Long,
    val occurredOn: String,
    val id: String = newId(),
)

data class AccountBalance(val id: String, val name: String, val balanceMinor: Long)

data class ExpenseRow(
    val id: String,
    val accountId: String,
    val accountName: String,
    val categoryId: String,
    val categoryName: String,
    val amountMinor: Long,
    val occurredOn: String,
)

@Dao
abstract class LedgerDao {
    @Query(
        """
        SELECT a.id, a.name, a.openingBalanceMinor - COALESCE(SUM(t.amountMinor), 0) AS balanceMinor
        FROM accounts AS a
        LEFT JOIN transactions AS t ON t.userId = a.userId AND t.accountId = a.id
        WHERE a.userId = :userId
        GROUP BY a.userId, a.id
        ORDER BY a.name, a.id
        """
    )
    abstract fun balances(userId: String): Flow<List<AccountBalance>>

    @Query(
        """
        SELECT t.id, t.accountId, a.name AS accountName, t.categoryId, c.name AS categoryName,
               t.amountMinor, t.occurredOn
        FROM transactions AS t
        JOIN accounts AS a ON a.userId = t.userId AND a.id = t.accountId
        JOIN categories AS c ON c.userId = t.userId AND c.id = t.categoryId
        WHERE t.userId = :userId AND t.occurredOn >= :start AND t.occurredOn < :endExclusive
        ORDER BY t.occurredOn DESC, t.id DESC
        """
    )
    protected abstract fun expensesBetween(
        userId: String,
        start: String,
        endExclusive: String,
    ): Flow<List<ExpenseRow>>

    fun expenses(userId: String, month: YearMonth): Flow<List<ExpenseRow>> =
        expensesBetween(userId, month.atDay(1).toString(), month.plusMonths(1).atDay(1).toString())

    @Insert
    protected abstract suspend fun insertAccount(account: Account)

    @Insert
    protected abstract suspend fun insertCategory(category: Category)

    @Insert
    protected abstract suspend fun insertExpense(expense: Expense)

    @Update
    protected abstract suspend fun updateExpense(expense: Expense): Int

    @Query("SELECT id FROM categories WHERE userId = :userId AND name = :name LIMIT 1")
    protected abstract suspend fun categoryId(userId: String, name: String): String?

    suspend fun createAccount(userId: String, name: String, openingBalanceMinor: Long) {
        require(name.isNotBlank() && openingBalanceMinor >= 0)
        insertAccount(Account(userId, name.trim(), openingBalanceMinor))
    }

    @Transaction
    open suspend fun recordExpense(
        userId: String,
        accountId: String,
        categoryName: String,
        amountMinor: Long,
        date: LocalDate,
        expenseId: String? = null,
    ) {
        val name = categoryName.trim()
        require(name.isNotEmpty() && amountMinor > 0)
        val categoryId = categoryId(userId, name) ?: Category(userId, name).also {
            insertCategory(it)
        }.id
        val expense = Expense(userId, accountId, categoryId, amountMinor, date.toString(), expenseId ?: newId())
        if (expenseId == null) {
            insertExpense(expense)
        } else {
            check(updateExpense(expense) == 1) { "Expense unavailable" }
        }
    }
}

@Database(entities = [Account::class, Category::class, Expense::class], version = 1)
abstract class LedgerDatabase : RoomDatabase() {
    abstract fun ledger(): LedgerDao
}
