package app.obliko

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun EntryDialog(model: AccountsViewModel, form: EntryForm, accountNames: Map<String, String>) {
    val entry = form as? EntryForm.ExpenseEntry
    val original = entry?.original
    val expense = entry != null
    val title = when {
        original != null -> R.string.edit_expense
        expense -> R.string.add_expense
        else -> R.string.add_account
    }
    var accountId by rememberSaveable { mutableStateOf(entry?.accountId) }
    var name by rememberSaveable { mutableStateOf(original?.categoryName.orEmpty()) }
    var amount by rememberSaveable {
        mutableStateOf(original?.let { BigDecimal.valueOf(it.amountMinor, 2).toPlainString() }.orEmpty())
    }
    var date by rememberSaveable {
        mutableStateOf(original?.let { LocalDate.parse(it.occurredOn) } ?: LocalDate.now())
    }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    val kopecks = parseKopecks(amount)
    val validAmount = kopecks != null && (!expense || kopecks > 0)
    val valid = name.isNotBlank() && validAmount && (!expense || accountId in accountNames)

    AlertDialog(
        onDismissRequest = model::closeForm,
        title = { Text(stringResource(title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (expense) {
                    if (accountNames.size > 1 && !model.saving) {
                        SelectionMenu(accountNames, accountId, allLabel = null) { accountId = it }
                    } else {
                        Text(accountNames[accountId].orEmpty())
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(if (expense) R.string.category else R.string.account_name)) },
                    singleLine = true,
                    enabled = !model.saving,
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(stringResource(if (expense) R.string.amount else R.string.opening)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    enabled = !model.saving,
                    isError = amount.isNotEmpty() && !validAmount,
                )
                if (expense) {
                    TextButton(onClick = { pickingDate = true }, enabled = !model.saving) {
                        Text(date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)))
                    }
                }
                if (model.failed) {
                    Text(stringResource(R.string.save_failed), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid && !model.saving,
                onClick = { kopecks?.let { model.save(name, it, accountId, date) } },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = model::closeForm, enabled = !model.saving) {
                Text(stringResource(R.string.cancel))
            }
        },
    )

    if (pickingDate) {
        ExpenseDatePicker(date, onDismiss = { pickingDate = false }) {
            date = it
            pickingDate = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseDatePicker(date: LocalDate, onDismiss: () -> Unit, onSelect: (LocalDate) -> Unit) {
    // Material date pickers encode calendar dates as midnight UTC in every device time zone.
    val state = rememberDatePickerState(
        initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = state.selectedDateMillis != null,
                onClick = {
                    state.selectedDateMillis?.let { onSelect(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                },
            ) { Text(stringResource(android.R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    ) { DatePicker(state = state) }
}
