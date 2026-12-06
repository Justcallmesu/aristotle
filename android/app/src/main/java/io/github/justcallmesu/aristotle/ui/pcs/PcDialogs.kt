package io.github.justcallmesu.aristotle.ui.pcs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.ui.settings.ConnectionRows
import io.github.justcallmesu.aristotle.ui.theme.AristotleTextStyles
import io.github.justcallmesu.aristotle.ui.theme.ButtonShape
import io.github.justcallmesu.aristotle.ui.theme.Spacing

/**
 * Rename PC (design.md §5): the field holds at most [RenameRules.MAX] characters with a "6/32" counter (TalkBack "6 of 32"),
 * the PC's own name as the hint, Save disabled while the text is unchanged. [onSave] gets the cleaned name, or null for "use
 * the PC's own name" (an empty field).
 */
@Composable
fun RenamePcDialog(entry: PcEntry, onSave: (String?) -> Unit, onDismiss: () -> Unit) {
    val initial = RenameRules.initial(entry)
    var text by rememberSaveable(entry.pcId) { mutableStateOf(initial) }
    val canSave = RenameRules.canSave(text, initial)
    val hint = entry.serverName?.let { stringResource(R.string.pc_rename_hint, PcNameRules.display(it)) } ?: stringResource(R.string.pc_rename_hint_address)
    val counter = stringResource(R.string.pc_rename_counter, text.length, RenameRules.MAX)
    val counterSpoken = stringResource(R.string.pc_rename_counter_description, text.length, RenameRules.MAX)
    val save = { if (canSave) onSave(RenameRules.toStore(text)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pc_rename_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = RenameRules.limit(it) },
                singleLine = true,
                label = { Text(stringResource(R.string.pc_rename_field)) },
                supportingText = {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        Text(text = hint, modifier = Modifier.weight(1f))
                        Text(text = counter, modifier = Modifier.semantics { contentDescription = counterSpoken })
                    }
                },
                shape = MaterialTheme.shapes.extraSmall,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { save() }),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { Button(onClick = { save() }, enabled = canSave, shape = ButtonShape) { Text(stringResource(R.string.pc_rename_save)) } },
        dismissButton = { TextButton(onClick = onDismiss, shape = ButtonShape) { Text(stringResource(R.string.settings_cancel)) } },
        shape = MaterialTheme.shapes.extraLarge,
    )
}

/**
 * Unpair one PC (design.md §5, Q152, Q164): this phone forgets only [name]; the PC still knows this phone until the revoke
 * command is run there; then where Aristotle goes next ([next], computed before the dialog shows). The debug log is mentioned
 * only when no PC will be left ([UnpairRules.mentionsLogCleared]): with another PC staying it is kept (P14).
 */
@Composable
fun UnpairPcDialog(name: String, deviceId: String, next: UnpairNext, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pc_unpair_title, name)) },
        text = {
            Column {
                Text(stringResource(R.string.pc_unpair_text, name))
                Spacer(Modifier.height(Spacing.m))
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.fillMaxWidth()) {
                    SelectionContainer {
                        Text(
                            text = ConnectionRows.revokeCommand(deviceId),
                            style = AristotleTextStyles.codeInline,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(Spacing.m),
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.m))
                Text(unpairNextText(next))
                if (UnpairRules.mentionsLogCleared(next)) Text(stringResource(R.string.pc_unpair_log_cleared))
            }
        },
        confirmButton = {
            OutlinedButton(
                onClick = onConfirm,
                shape = ButtonShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(stringResource(R.string.settings_unpair_confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss, shape = ButtonShape) { Text(stringResource(R.string.settings_cancel)) } },
        shape = MaterialTheme.shapes.extraLarge,
    )
}

@Composable
private fun unpairNextText(next: UnpairNext): String = when (next) {
    is UnpairNext.Switches -> stringResource(R.string.pc_unpair_next, next.name)
    is UnpairNext.Stays -> stringResource(R.string.pc_unpair_stays, next.name)
    UnpairNext.Last -> stringResource(R.string.pc_unpair_last)
}
