package com.ridecomp.feature.settings.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.ridecomp.core.engine.backup.BackupPassword
import com.ridecomp.core.engine.backup.PasswordProblem
import com.ridecomp.core.model.DriveBackupFile
import com.ridecomp.feature.settings.R
import com.ridecomp.feature.settings.viewmodel.DriveBackupUiEvent
import com.ridecomp.feature.settings.viewmodel.DriveBackupUiState
import com.ridecomp.ui.component.BigButton
import com.ridecomp.ui.component.BigButtonSize
import com.ridecomp.ui.component.BigButtonStyle
import com.ridecomp.ui.component.ListCard
import com.ridecomp.ui.component.ListCardRow
import com.ridecomp.ui.component.RideCompTextField
import com.ridecomp.ui.component.SwitchRow
import com.ridecomp.ui.component.WarningCard

/** Choosing or changing the backup password (DESIGN mockup 2). */
@Composable
internal fun PasswordPage(state: DriveBackupUiState, onEvent: (DriveBackupUiEvent) -> Unit) {
    BackupText(stringResource(R.string.drive_password_text))
    if (state.status?.state?.last != null) BackupText(stringResource(R.string.drive_password_old_backups))
    BackupPasswordField(state.password, R.string.backup_password, error = state.problemText()) {
        onEvent(DriveBackupUiEvent.Password(it))
    }
    BackupPasswordField(state.passwordConfirm, R.string.backup_password_confirm, error = state.confirmText()) {
        onEvent(DriveBackupUiEvent.PasswordConfirm(it))
    }
    BackupText(
        pluralStringResource(R.plurals.drive_password_rule, BackupPassword.MIN_LENGTH, BackupPassword.MIN_LENGTH),
    )
    WarningCard(
        title = stringResource(R.string.drive_password_note_title),
        message = stringResource(R.string.drive_password_note_text),
    )
    ListCard {
        SwitchRow(
            label = stringResource(R.string.drive_password_noted),
            isChecked = state.isPasswordNoted,
            onCheckedChange = { onEvent(DriveBackupUiEvent.PasswordNoted(it)) },
        )
    }
    BigButton(
        text = stringResource(R.string.drive_password_save),
        onClick = { onEvent(DriveBackupUiEvent.SavePassword) },
        isEnabled = state.canSavePassword,
        size = BigButtonSize.SECONDARY,
    )
    BigButton(
        text = stringResource(R.string.backup_cancel),
        onClick = { onEvent(DriveBackupUiEvent.Back) },
        style = BigButtonStyle.SECONDARY,
        size = BigButtonSize.TERTIARY,
    )
}

/** Backups on the account, of every phone (DESIGN mockup 5). */
@Composable
internal fun PickPage(state: DriveBackupUiState, onEvent: (DriveBackupUiEvent) -> Unit) {
    val drive = state.status?.state
    if (state.backups.isEmpty()) {
        BackupText(stringResource(R.string.drive_pick_empty))
    } else {
        BackupText(stringResource(R.string.drive_pick_text, drive?.account.orEmpty()))
        ListCard {
            state.backups.forEachIndexed { index, file ->
                BackupRow(file, isThisPhone = file.phoneId == drive?.phoneId, index < state.backups.lastIndex) {
                    onEvent(DriveBackupUiEvent.Pick(file))
                }
            }
        }
        BackupText(stringResource(if (state.isWorking) R.string.drive_downloading else R.string.drive_pick_hint))
    }
    if (state.canStartFresh) {
        BigButton(
            text = stringResource(R.string.drive_start_fresh),
            onClick = { onEvent(DriveBackupUiEvent.OpenPassword) },
            style = BigButtonStyle.SECONDARY,
            size = BigButtonSize.TERTIARY,
            isEnabled = !state.isWorking,
        )
    }
}

@Composable
private fun BackupRow(file: DriveBackupFile, isThisPhone: Boolean, hasDivider: Boolean, onClick: () -> Unit) {
    val phone = if (isThisPhone) stringResource(R.string.drive_this_phone) else file.phoneName
    ListCardRow(
        title = backupTime(file.createdAtMs),
        subtitle = listOf(ridesAndSize(file.rideCount, file.sizeBytes), phone)
            .filter { it.isNotBlank() }
            .joinToString(SEPARATOR),
        onClick = onClick,
        hasDivider = hasDivider,
    )
}

@Composable
internal fun BackupPasswordField(
    value: String,
    @StringRes label: Int,
    error: String? = null,
    onChange: (String) -> Unit,
) {
    RideCompTextField(
        label = stringResource(label),
        value = value,
        onValueChange = onChange,
        error = error,
        keyboardType = KeyboardType.Password,
        isPassword = true,
    )
}

@Composable
private fun DriveBackupUiState.problemText(): String? = when (passwordProblem) {
    null -> null
    PasswordProblem.TOO_SHORT ->
        pluralStringResource(R.plurals.drive_password_rule, BackupPassword.MIN_LENGTH, BackupPassword.MIN_LENGTH)
    PasswordProblem.TOO_EASY -> stringResource(R.string.drive_password_easy)
}

/** Only once the second field is as long as the first: no error while typing. */
@Composable
private fun DriveBackupUiState.confirmText(): String? =
    if (passwordConfirm.length >= password.length && passwordConfirm != password) {
        stringResource(R.string.drive_password_differs)
    } else {
        null
    }
