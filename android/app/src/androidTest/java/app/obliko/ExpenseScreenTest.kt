package app.obliko

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import org.junit.Rule
import org.junit.Test

class ExpenseScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun waitForText(text: String) {
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun saveEntry(name: String, amount: String) {
        val fields = compose.onAllNodes(hasSetTextAction())
        fields[0].performTextReplacement(name)
        fields[1].performTextReplacement(amount)
        compose.onNodeWithText(compose.activity.getString(R.string.save)).performClick()
    }

    @Test
    fun editFromHistoryRefreshesTheAccountBalance() {
        compose.onNodeWithText(compose.activity.getString(R.string.add_account)).performClick()
        saveEntry("Wallet", "1000")
        val addExpense = compose.activity.getString(R.string.add_expense)
        waitForText(addExpense)
        compose.onNodeWithText(addExpense).performClick()
        saveEntry("Fuel", "250,01")
        waitForText(formatUah(74_999))
        compose.onNodeWithText("Fuel").performScrollTo().performClick()
        saveEntry("Food", "100")
        waitForText(formatUah(90_000))
        waitForText("Food")
    }
}
