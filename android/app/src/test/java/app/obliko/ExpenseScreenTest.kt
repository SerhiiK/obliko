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
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35, 37], qualifiers = "en-rUS-w411dp-h891dp")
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
        compose.onNodeWithText("Save").performClick()
    }

    @Test
    fun editFromHistoryRefreshesTheAccountBalance() {
        compose.onNodeWithText("Add account").performClick()
        saveEntry("Wallet", "1000")
        waitForText("Add expense")
        compose.onNodeWithText("Add expense").performClick()
        saveEntry("Fuel", "250,01")
        waitForText(formatUah(74_999))
        compose.onNodeWithText("Fuel").performScrollTo().performClick()
        saveEntry("Food", "100")
        waitForText(formatUah(90_000))
        waitForText("Food")
    }
}
