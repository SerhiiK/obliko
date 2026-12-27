package app.obliko

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency

private val amountPattern = Regex("""[0-9]{1,13}([.,][0-9]{1,2})?""")

fun parseKopecks(input: String): Long? {
    val text = input.trim()
    if (!amountPattern.matches(text)) return null
    return BigDecimal(text.replace(',', '.')).movePointRight(2).longValueExact()
}

fun formatUah(kopecks: Long): String = NumberFormat.getCurrencyInstance().apply {
    currency = Currency.getInstance("UAH")
    minimumFractionDigits = 2
    maximumFractionDigits = 2
}.format(BigDecimal.valueOf(kopecks, 2))
