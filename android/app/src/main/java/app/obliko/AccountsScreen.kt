package app.obliko

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun AccountsScreen(model: AccountsViewModel = viewModel()) {
    val balances by model.balances.collectAsStateWithLifecycle(initialValue = null)
    val accounts = balances.orEmpty()
    val month = model.month
    val monthlyRows = key(month) {
        val history = remember(model) { model.expensesFor(month) }
        val rows by history.collectAsStateWithLifecycle(initialValue = null)
        rows
    }
    val filter = model.filter
    val visible = remember(monthlyRows, filter) { monthlyRows?.filter(filter::matches) }
    val total = remember(visible) { visible?.sumOf { it.amountMinor } }
    val accountNames = remember(accounts) { accounts.associate { it.id to it.name } }
    val categories = remember(monthlyRows) { monthlyRows.orEmpty().associate { it.categoryId to it.categoryName } }
    val editLabel = stringResource(R.string.edit_expense)
    val dateFormat = remember { DateTimeFormatter.ofPattern("d MMM") }

    Scaffold { insets ->
        LazyColumn(
            modifier = Modifier.padding(insets),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(R.string.accounts), style = MaterialTheme.typography.headlineSmall)
                    TextButton(onClick = { model.openForm(EntryForm.NewAccount) }) {
                        Text(stringResource(R.string.add_account))
                    }
                }
            }
            if (balances?.isEmpty() == true) {
                item { Text(stringResource(R.string.empty_accounts), Modifier.padding(20.dp)) }
            }
            if (accounts.isNotEmpty()) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(accounts, key = { it.id }) { account ->
                            val size = if (accounts.size == 1) Modifier.fillParentMaxWidth() else Modifier.width(272.dp)
                            AccountCard(account, size) { model.openForm(EntryForm.ExpenseEntry(account.id)) }
                        }
                    }
                }
                item {
                    MonthSelector(month, model::selectMonth)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(stringResource(R.string.expenses), Modifier.weight(1f))
                        total?.let { Text(formatUah(it), style = MaterialTheme.typography.titleLarge) }
                    }
                    Row(
                        Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SelectionMenu(
                            accountNames, filter.accountId, stringResource(R.string.all_accounts),
                            Modifier.weight(1f, fill = false),
                        ) { model.filter = filter.copy(accountId = it) }
                        SelectionMenu(
                            categories, filter.categoryId, stringResource(R.string.all_categories),
                            Modifier.weight(1f, fill = false),
                        ) { model.filter = filter.copy(categoryId = it) }
                    }
                }
                if (visible?.isEmpty() == true) {
                    item {
                        val message = if (monthlyRows.isNullOrEmpty()) R.string.empty_month else R.string.empty_filter
                        Text(stringResource(message), Modifier.padding(20.dp))
                    }
                }
                items(visible.orEmpty(), key = { it.id }) { row ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(onClickLabel = editLabel) {
                                model.openForm(EntryForm.ExpenseEntry(row.accountId, row))
                            }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(row.categoryName, style = MaterialTheme.typography.titleMedium)
                            val date = LocalDate.parse(row.occurredOn).format(dateFormat)
                            Text(
                                stringResource(R.string.date_account, date, row.accountName),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(formatUah(-row.amountMinor), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }

    model.form?.let { form -> EntryDialog(model, form, accountNames) }
}

@Composable
private fun AccountCard(account: AccountBalance, modifier: Modifier, onAdd: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.background(colors.primary, RoundedCornerShape(20.dp)).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(account.name, color = colors.onPrimary, style = MaterialTheme.typography.titleMedium)
        Text(
            formatUah(account.balanceMinor),
            color = colors.onPrimary,
            style = MaterialTheme.typography.headlineMedium,
        )
        Button(
            onClick = onAdd,
            colors = ButtonDefaults.buttonColors(colors.primaryContainer, colors.onPrimaryContainer),
        ) {
            Text(stringResource(R.string.add_expense))
        }
    }
}

@Composable
private fun MonthSelector(month: YearMonth, onChange: (YearMonth) -> Unit) {
    val previous = stringResource(R.string.previous_month)
    val next = stringResource(R.string.next_month)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = { onChange(month.minusMonths(1)) },
            modifier = Modifier.semantics { contentDescription = previous },
        ) { Text("‹", style = MaterialTheme.typography.headlineMedium) }
        Text(month.format(DateTimeFormatter.ofPattern("LLLL yyyy")), style = MaterialTheme.typography.titleMedium)
        IconButton(
            onClick = { onChange(month.plusMonths(1)) },
            modifier = Modifier.semantics { contentDescription = next },
        ) { Text("›", style = MaterialTheme.typography.headlineMedium) }
    }
}

@Composable
fun SelectionMenu(
    choices: Map<String, String>,
    selected: String?,
    allLabel: String?,
    modifier: Modifier = Modifier,
    onSelect: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        FilterChip(
            selected = selected != null,
            onClick = { expanded = true },
            label = {
                Text(choices[selected] ?: allLabel.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            trailingIcon = { Text("▾") },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (allLabel != null) {
                DropdownMenuItem(text = { Text(allLabel) }, onClick = {
                    expanded = false
                    onSelect(null)
                })
            }
            choices.forEach { (id, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = {
                    expanded = false
                    onSelect(id)
                })
            }
        }
    }
}
