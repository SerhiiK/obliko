package app.obliko

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.Room
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MaterialTheme { AccountsScreen() } }
    }
}

class AccountsViewModel(application: Application) : AndroidViewModel(application) {
    private val database = Room.databaseBuilder(application, LedgerDatabase::class.java, "ledger.db").build()
    private val ledger = database.ledger()
    private val profile = "local"
    val balances = ledger.balances(profile)

    var editing by mutableStateOf(false)
        private set
    var account by mutableStateOf<AccountBalance?>(null)
        private set
    var saving by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set

    fun openForm(target: AccountBalance?) {
        account = target
        failed = false
        editing = true
    }

    fun closeForm() {
        if (!saving) editing = false
    }

    fun save(name: String, amount: Long) {
        if (saving) return
        val target = account
        saving = true
        failed = false
        viewModelScope.launch {
            try {
                if (target == null) {
                    ledger.createAccount(profile, name, amount)
                } else {
                    ledger.recordExpense(profile, target.id, name, amount, LocalDate.now())
                }
                editing = false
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

@Composable
private fun AccountsScreen(model: AccountsViewModel = viewModel()) {
    val balances by model.balances.collectAsStateWithLifecycle(initialValue = null)
    Scaffold { insets ->
        LazyColumn(
            modifier = Modifier.padding(insets).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    stringResource(R.string.accounts),
                    modifier = Modifier.padding(top = 24.dp),
                    style = MaterialTheme.typography.headlineLarge,
                )
            }
            if (balances?.isEmpty() == true) {
                item { Text(stringResource(R.string.empty_accounts)) }
            }
            items(balances.orEmpty(), key = { it.id }) { account ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(account.name, style = MaterialTheme.typography.titleMedium)
                        Text(formatUah(account.balanceMinor), style = MaterialTheme.typography.headlineMedium)
                        TextButton(onClick = { model.openForm(account) }) {
                            Text(stringResource(R.string.add_expense))
                        }
                    }
                }
            }
            item {
                Button(onClick = { model.openForm(null) }) {
                    Text(stringResource(R.string.add_account))
                }
            }
        }
    }

    if (model.editing) EntryDialog(model)
}

@Composable
private fun EntryDialog(model: AccountsViewModel) {
    val expense = model.account != null
    var name by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    val kopecks = parseKopecks(amount)
    val valid = name.isNotBlank() && kopecks != null && (!expense || kopecks > 0)

    AlertDialog(
        onDismissRequest = model::closeForm,
        title = { Text(stringResource(if (expense) R.string.add_expense else R.string.add_account)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                model.account?.let { Text(it.name) }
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
                    isError = amount.isNotEmpty() && (kopecks == null || (expense && kopecks == 0L)),
                )
                if (model.failed) {
                    Text(stringResource(R.string.save_failed), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid && !model.saving,
                onClick = { kopecks?.let { model.save(name, it) } },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = model::closeForm, enabled = !model.saving) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
