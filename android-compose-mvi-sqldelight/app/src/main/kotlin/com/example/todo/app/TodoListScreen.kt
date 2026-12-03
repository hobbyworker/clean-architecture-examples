package com.example.todo.app

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo.presentation.TodoListIntent
import com.example.todo.presentation.TodoListState
import com.example.todo.presentation.TodoListViewModel
import kotlinx.coroutines.Dispatchers
import java.util.UUID

/** The to-do list. It draws the one state it is given and sends the user's taps on as intents; it decides nothing. */
@Composable
fun TodoListScreen(viewModel: TodoListViewModel) {
    // Immediate, so the text field gets each character back before the next one arrives.
    val state by viewModel.state.collectAsStateWithLifecycle(context = Dispatchers.Main.immediate)
    val send = viewModel::onIntent
    var renaming by rememberSaveable { mutableStateOf<UUID?>(null) }
    var newName by rememberSaveable { mutableStateOf("") }

    // The view model syncs while the screen is in front: when it shows, when the app comes back, and every minute.
    LifecycleStartEffect(viewModel) {
        send(TodoListIntent.Shown)
        onStopOrDispose { send(TodoListIntent.Hidden) }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.title)) }) }) { padding ->
        // Pulling the list down syncs; the same indicator shows any sync that is running.
        PullToRefreshBox(
            isRefreshing = state.isSyncing,
            onRefresh = { send(TodoListIntent.Refresh) },
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) {
            LazyColumn(Modifier.fillMaxSize()) {
                item {
                    NewTodoField(
                        title = state.newTitle,
                        onTitleChange = { send(TodoListIntent.EditNewTitle(it)) },
                        onAdd = { send(TodoListIntent.Add) },
                    )
                }
                items(state.rows, key = { it.id }) { row ->
                    TodoRow(
                        row = row,
                        onToggle = { send(TodoListIntent.ToggleDone(row)) },
                        onRename = {
                            newName = row.title
                            renaming = row.id
                        },
                        onDelete = { send(TodoListIntent.Delete(row.id)) },
                    )
                }
                if (state.isOffline) {
                    item {
                        Text(
                            stringResource(R.string.offline),
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    renaming?.let { id ->
        RenameDialog(
            name = newName,
            onNameChange = { newName = it },
            onSave = {
                send(TodoListIntent.Rename(id, newName))
                renaming = null
            },
            onCancel = { renaming = null },
        )
    }
    state.problem?.let { ProblemDialog(it, onDismiss = { send(TodoListIntent.DismissProblem) }) }
}

@Composable
private fun NewTodoField(title: String, onTitleChange: (String) -> Unit, onAdd: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = onTitleChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text(stringResource(R.string.new_todo)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onAdd() }),
        )
        Button(onClick = onAdd) { Text(stringResource(R.string.add)) }
    }
}

@Composable
private fun TodoRow(row: TodoListState.Row, onToggle: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) {
    val toggleLabel = stringResource(if (row.isDone) R.string.mark_not_done else R.string.mark_done)
    ListItem(
        leadingContent = {
            Checkbox(
                checked = row.isDone,
                onCheckedChange = { onToggle() },
                modifier = Modifier.semantics { contentDescription = toggleLabel },
            )
        },
        trailingContent = {
            Row {
                TextButton(onClick = onRename) { Text(stringResource(R.string.rename)) }
                TextButton(onClick = onDelete) { Text(stringResource(R.string.delete)) }
            }
        },
    ) {
        Text(
            row.title,
            textDecoration = if (row.isDone) TextDecoration.LineThrough else null,
            color = if (row.isDone) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
        )
    }
}

@Composable
private fun RenameDialog(name: String, onNameChange: (String) -> Unit, onSave: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.rename)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                placeholder = { Text(stringResource(R.string.new_todo)) },
                singleLine = true,
            )
        },
        confirmButton = { TextButton(onClick = onSave) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun ProblemDialog(problem: TodoListState.Problem, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(stringResource(problem.message)) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) } },
    )
}

/** The words for each problem live here, with the screen: the state only says what happened. */
@get:StringRes
private val TodoListState.Problem.message: Int
    get() = when (this) {
        TodoListState.Problem.InvalidTitle -> R.string.problem_invalid_title
        TodoListState.Problem.NotFound -> R.string.problem_not_found
        TodoListState.Problem.Failed -> R.string.problem_failed
    }
