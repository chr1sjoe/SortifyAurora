package com.sortify.aurora.ui.screens

import com.sortify.aurora.ui.components.glassDialogColor
import com.sortify.aurora.ui.components.DialogBlurBehind
import com.sortify.aurora.ui.components.PillChip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.sortify.aurora.R
import com.sortify.aurora.convert.ArchiveType

private const val MIN_PASSWORD = 4

private val LEVELS = listOf(
    0 to R.string.archive_lv_none,
    1 to R.string.archive_lv_fastest,
    3 to R.string.archive_lv_fast,
    5 to R.string.archive_lv_normal,
    7 to R.string.archive_lv_max,
    9 to R.string.archive_lv_ultra
)

@Composable
fun ArchiveDialog(
    initialName: String,
    folder: String,
    hasFolders: Boolean,
    onDismiss: () -> Unit,
    onCreate: (ArchiveType, Int, String?, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var type by remember { mutableStateOf(ArchiveType.SEVEN_Z) }
    var level by remember { mutableStateOf(5) }
    var password by remember { mutableStateOf("") }
    var revealPassword by remember { mutableStateOf(false) }
    val passwordTooShort = password.isNotEmpty() && password.length < MIN_PASSWORD
    val passwordEdgeSpace = password.isNotEmpty() && password != password.trim()
    val zipWithFolders = type == ArchiveType.ZIP && hasFolders
    val nameValid = name.trim().isNotEmpty() && !name.contains('/')
    val canCreate = nameValid && !passwordTooShort && !passwordEdgeSpace && !zipWithFolders

    AlertDialog(
        containerColor = glassDialogColor(),
        onDismissRequest = onDismiss,
        title = { DialogBlurBehind(); Text(stringResource(R.string.archive_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.archive_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                MutedText(stringResource(R.string.archive_destination, folder))
                MutedText(stringResource(R.string.archive_format_label))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillChip(
                        label = "7z",
                        selected = type == ArchiveType.SEVEN_Z,
                        onClick = { type = ArchiveType.SEVEN_Z }
                    )
                    PillChip(
                        label = "ZIP",
                        selected = type == ArchiveType.ZIP,
                        onClick = { type = ArchiveType.ZIP }
                    )
                }
                MutedText(stringResource(R.string.archive_level_label))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LEVELS.forEach { (value, textRes) ->
                        PillChip(
                            label = stringResource(textRes),
                            selected = level == value,
                            onClick = { level = value }
                        )
                    }
                }
                MutedText(
                    stringResource(R.string.archive_encryption_label) + ": " +
                        stringResource(R.string.archive_encryption_value)
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.archive_password_label)) },
                    singleLine = true,
                    visualTransformation = if (revealPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        TextButton(onClick = { revealPassword = !revealPassword }) {
                            Text(
                                stringResource(
                                    if (revealPassword) R.string.archive_hide_password else R.string.archive_show_password
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (passwordTooShort) MutedText(stringResource(R.string.archive_password_short))
                if (passwordEdgeSpace) MutedText(stringResource(R.string.archive_password_space))
                if (zipWithFolders) MutedText(stringResource(R.string.archive_zip_folders))
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onCreate(type, level, if (password.isEmpty()) null else password, name.trim())
                },
                enabled = canCreate
            ) { Text(stringResource(R.string.archive_button)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
