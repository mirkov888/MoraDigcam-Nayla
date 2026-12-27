package com.ridecomp.feature.settings.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ridecomp.core.model.DriveBackupInfo
import com.ridecomp.core.model.DriveBackupState
import com.ridecomp.core.model.DriveError
import com.ridecomp.core.source.DriveConsent
import com.ridecomp.core.usecase.DriveBackupStatus
import com.ridecomp.core.usecase.DriveRunResult
import com.ridecomp.core.usecase.DriveSkip
import com.ridecomp.feature.settings.R
import com.ridecomp.feature.settings.viewmodel.DriveBackupDialog
import com.ridecomp.feature.settings.viewmodel.DriveBackupEffect
import com.ridecomp.feature.settings.viewmodel.DriveBackupPage
import com.ridecomp.feature.settings.viewmodel.DriveBackupUiEvent
import com.ridecomp.feature.settings.viewmodel.DriveBackupUiState
import com.ridecomp.feature.settings.viewmodel.DriveBackupViewModel
import com.ridecomp.ui.component.AlertBanner
import com.ridecomp.ui.component.AlertSeverity
import com.ridecomp.ui.component.BannerAction
import com.ridecomp.ui.component.BigButton
import com.ridecomp.ui.component.BigButtonSize
import com.ridecomp.ui.component.BigButtonStyle
import com.ridecomp.ui.component.CardTone
import com.ridecomp.ui.component.ConfirmDialog
import com.ridecomp.ui.component.ListCard
import com.ridecomp.ui.component.ListCardRow
import com.ridecomp.ui.component.RideCompCard
import com.ridecomp.ui.component.RideCompDialog
import com.ridecomp.ui.component.ScreenScaffold
import com.ridecomp.ui.component.SectionHeader
import com.ridecomp.ui.component.SwitchRow
import com.ridecomp.ui.component.WarningCard
import com.ridecomp.ui.preview.RideCompPreview
import com.ridecomp.ui.preview.ThemePreviews
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import com.ridecomp.ui.udf.ObserveEffects
import java.text.DateFormat
import java.util.Date
import org.koin.androidx.compose.koinViewModel

/**
 * Backup & restore (Phase 30, DESIGN mockup): Google Drive first, the manual file below it. [rememberConsent] comes
 * from the app module, which knows Google's screen: it returns the launcher and reports whether the rider accepted.
 */
@Composable
fun DriveBackupRoute(
    rememberConsent: @Composable (onClosed: (Boolean) -> Unit) -> (DriveConsent) -> Unit,
    onOpenFile: () -> Unit,
    onRestore: (uri: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    tipContent: (@Composable () -> Unit)? = null,
    viewModel: DriveBackupViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val showConsent = rememberConsent { viewModel.onEvent(DriveBackupUiEvent.ConsentClosed(it)) }
    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            is DriveBackupEffect.ShowConsent -> showConsent(effect.consent)
            is DriveBackupEffect.OpenRestore -> onRestore(effect.uri)
        }
    }
    val isHome = state.page == DriveBackupPage.HOME
    BackHandler(enabled = !isHome) { viewModel.onEvent(DriveBackupUiEvent.Back) }
    DriveBackupScreen(
        state = state,
        onEvent = viewModel::onEvent,
        onOpenFile = onOpenFile,
        onBack = { if (isHome) onBack() else viewModel.onEvent(DriveBackupUiEvent.Back) },
        modifier = modifier,
        tipContent = tipContent,
    )
}

@Composable
fun DriveBackupScreen(
    state: DriveBackupUiState,
    onEvent: (DriveBackupUiEvent) -> Unit,
    onOpenFile: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    tipContent: (@Composable () -> Unit)? = null,
) {
    val title = when (state.page) {
        DriveBackupPage.HOME -> R.string.backup_title
        DriveBackupPage.PASSWORD -> R.string.drive_password_title
        DriveBackupPage.PICK -> R.string.drive_pick_title
    }
    ScreenScaffold(
        modifier = modifier,
        title = stringResource(title),
        onBack = onBack,
        backLabel = stringResource(R.string.onboarding_back_label),
        banner = { state.error?.let { ErrorBanner(it, onEvent) } },
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(
                    start = RideCompDimens.screenPaddingHorizontal,
                    end = RideCompDimens.screenPaddingHorizontal,
                    bottom = RideCompDimens.screenPaddingBottom,
                ),
            verticalArrangement = Arrangement.spacedBy(RideCompDimens.blockGap),
        ) {
            when (state.page) {
                DriveBackupPage.HOME -> {
                    tipContent?.invoke()
                    HomePage(state, onEvent, onOpenFile)
                }
                DriveBackupPage.PASSWORD -> PasswordPage(state, onEvent)
                DriveBackupPage.PICK -> PickPage(state, onEvent)
            }
        }
    }
    Dialogs(state.dialog, onEvent)
}

@Composable
private fun HomePage(state: DriveBackupUiState, onEvent: (DriveBackupUiEvent) -> Unit, onOpenFile: () -> Unit) {
    val status = state.status ?: return
    if (status.state.isConnected) {
        if (status.isPasswordDue) PasswordCheckCard(state, onEvent)
        StatusCard(status, state.isWorking, onEvent)
        if (status.state.isReady) OptionsCard(status.state, onEvent)
        ListCard {
            ListCardRow(
                title = stringResource(R.string.drive_restore),
                subtitle = pluralStringResource(
                    R.plurals.drive_restore_hint,
                    DriveBackupViewModel.KEPT_BACKUPS,
                    DriveBackupViewModel.KEPT_BACKUPS,
                ),
                onClick = { onEvent(DriveBackupUiEvent.OpenBackups) },
                hasDivider = false,
            )
        }
        if (!status.state.isReady) DisconnectButton(onEvent)
    } else {
        WarningCard(
            title = stringResource(R.string.drive_only_here_title),
            message = stringResource(R.string.drive_only_here_text),
        )
        ConnectCard(state, onEvent)
    }
    SectionHeader(stringResource(R.string.drive_file_header), horizontalPadding = RideCompDimens.none)
    ListCard {
        ListCardRow(
            title = stringResource(R.string.drive_file_title),
            subtitle = stringResource(R.string.drive_file_hint),
            onClick = onOpenFile,
            hasDivider = false,
        )
    }
}

@Composable
private fun ConnectCard(state: DriveBackupUiState, onEvent: (DriveBackupUiEvent) -> Unit) {
    RideCompCard {
        BackupTitle(stringResource(R.string.drive_connect_title))
        if (state.isAvailable == false) {
            BackupText(stringResource(R.string.drive_unavailable))
            return@RideCompCard
        }
        BackupText(stringResource(R.string.drive_connect_text))
        BackupText(stringResource(R.string.drive_connect_points))
        BigButton(
            text = stringResource(R.string.drive_connect),
            onClick = { onEvent(DriveBackupUiEvent.Connect) },
            isEnabled = state.isAvailable == true && !state.isWorking,
            size = BigButtonSize.SECONDARY,
        )
    }
}

/** One card, one message: what the rider has to know now. */
@Composable
private fun StatusCard(status: DriveBackupStatus, isWorking: Boolean, onEvent: (DriveBackupUiEvent) -> Unit) {
    val drive = status.state
    val problem = drive.problem
    when {
        status.isRunning -> RideCompCard {
            BackupTitle(stringResource(R.string.drive_running))
            BackupText(stringResource(R.string.drive_running_text))
        }
        !drive.isReady -> ActionCard(
            title = stringResource(R.string.drive_password_missing),
            text = stringResource(
                // A key was set before: the phone cannot read it any more.
                if (drive.passwordSetAtMs == null) R.string.drive_password_new else R.string.drive_password_lost,
            ),
            status = status,
            action = stringResource(R.string.drive_password_make),
            isEnabled = !isWorking,
        ) { onEvent(DriveBackupUiEvent.OpenPassword) }
        problem == DriveError.ACCESS_LOST -> ActionCard(
            title = stringResource(R.string.drive_failed),
            text = stringResource(problem.textRes()),
            status = status,
            action = stringResource(R.string.drive_reconnect),
            isEnabled = !isWorking,
        ) { onEvent(DriveBackupUiEvent.Connect) }
        problem != null -> ActionCard(
            title = stringResource(R.string.drive_failed),
            text = stringResource(problem.textRes()),
            status = status,
            action = stringResource(R.string.drive_retry),
            isEnabled = !isWorking,
        ) { onEvent(DriveBackupUiEvent.BackUpNow) }
        status.isSafe -> SafeCard(status, onEvent)
        status.rideCount == 0 -> RideCompCard {
            BackupTitle(stringResource(R.string.drive_no_rides))
            BackupText(stringResource(R.string.drive_no_rides_text))
            drive.account?.let { BackupText(it) }
        }
        else -> ActionCard(
            title = stringResource(R.string.drive_waiting),
            text = stringResource(status.waitingRes()),
            status = status,
            action = stringResource(R.string.drive_now),
            isEnabled = !isWorking,
        ) { onEvent(DriveBackupUiEvent.BackUpNow) }
    }
}

@Composable
private fun SafeCard(status: DriveBackupStatus, onEvent: (DriveBackupUiEvent) -> Unit) {
    RideCompCard(tone = CardTone.OK) {
        Text(
            text = stringResource(R.string.drive_safe),
            style = RideCompTheme.typography.cardTitle,
            color = RideCompTheme.colors.ok,
        )
        status.state.last?.let { BackupText(lastBackup(it)) }
        status.state.account?.let { BackupText(it) }
        BigButton(
            text = stringResource(R.string.drive_now),
            onClick = { onEvent(DriveBackupUiEvent.BackUpNow) },
            style = BigButtonStyle.SECONDARY,
            size = BigButtonSize.TERTIARY,
        )
    }
}

@Composable
private fun ActionCard(
    title: String,
    text: String,
    status: DriveBackupStatus,
    action: String,
    isEnabled: Boolean,
    onAction: () -> Unit,
) {
    RideCompCard(tone = CardTone.WARNING) {
        Text(text = title, style = RideCompTheme.typography.cardTitle, color = RideCompTheme.colors.warnText)
        BackupText(text)
        val unsafe = status.unsafeRides
        if (unsafe > 0) BackupText(pluralStringResource(R.plurals.drive_unsafe, unsafe, unsafe))
        status.state.last?.let { BackupText(lastBackup(it)) }
        BigButton(text = action, onClick = onAction, isEnabled = isEnabled, size = BigButtonSize.SECONDARY)
    }
}

@Composable
private fun OptionsCard(drive: DriveBackupState, onEvent: (DriveBackupUiEvent) -> Unit) {
    SectionHeader(stringResource(R.string.drive_options), horizontalPadding = RideCompDimens.none)
    ListCard {
        SwitchRow(
            label = stringResource(R.string.drive_automatic),
            description = stringResource(R.string.drive_automatic_hint),
            isChecked = drive.isAutomatic,
            onCheckedChange = { onEvent(DriveBackupUiEvent.Automatic(it)) },
        )
        SwitchRow(
            label = stringResource(R.string.drive_mobile),
            description = stringResource(R.string.drive_mobile_hint),
            isChecked = drive.usesMobileData,
            onCheckedChange = { onEvent(DriveBackupUiEvent.MobileData(it)) },
        )
        ListCardRow(
            title = stringResource(R.string.drive_password_change),
            onClick = { onEvent(DriveBackupUiEvent.OpenPassword) },
        )
        ListCardRow(
            title = stringResource(R.string.drive_disconnect),
            onClick = { onEvent(DriveBackupUiEvent.AskDisconnect) },
            hasDivider = false,
            hasChevron = false,
            isDestructive = true,
        )
    }
}

@Composable
private fun DisconnectButton(onEvent: (DriveBackupUiEvent) -> Unit) {
    BigButton(
        text = stringResource(R.string.drive_disconnect),
        onClick = { onEvent(DriveBackupUiEvent.AskDisconnect) },
        style = BigButtonStyle.TEXT_DANGER,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PasswordCheckCard(state: DriveBackupUiState, onEvent: (DriveBackupUiEvent) -> Unit) {
    RideCompCard(tone = CardTone.ACCENT) {
        BackupTitle(stringResource(R.string.drive_check_title))
        BackupText(stringResource(R.string.drive_check_text))
        BackupPasswordField(
            value = state.knownPassword,
            label = R.string.drive_password_title,
            error = if (state.isKnownPasswordWrong) stringResource(R.string.drive_check_wrong) else null,
        ) { onEvent(DriveBackupUiEvent.KnownPassword(it)) }
        BigButton(
            text = stringResource(R.string.drive_check),
            onClick = { onEvent(DriveBackupUiEvent.CheckKnownPassword) },
            isEnabled = state.knownPassword.isNotEmpty() && !state.isWorking,
            size = BigButtonSize.TERTIARY,
        )
        BigButton(
            text = stringResource(R.string.drive_password_change),
            onClick = { onEvent(DriveBackupUiEvent.OpenPassword) },
            style = BigButtonStyle.TEXT,
        )
        BigButton(
            text = stringResource(R.string.onboarding_skip),
            onClick = { onEvent(DriveBackupUiEvent.SkipPasswordCheck) },
            style = BigButtonStyle.TEXT,
        )
    }
}

@Composable
private fun Dialogs(dialog: DriveBackupDialog?, onEvent: (DriveBackupUiEvent) -> Unit) {
    when (dialog) {
        null -> Unit
        DriveBackupDialog.MOBILE_DATA -> RideCompDialog(
            onDismissRequest = { onEvent(DriveBackupUiEvent.DialogDismissed) },
            title = stringResource(R.string.drive_mobile_ask),
            confirmLabel = stringResource(R.string.drive_mobile_yes),
            onConfirm = { onEvent(DriveBackupUiEvent.UseMobileDataOnce) },
            dismissLabel = stringResource(R.string.drive_mobile_no),
            content = { BackupText(stringResource(R.string.drive_mobile_ask_text)) },
        )
        DriveBackupDialog.DISCONNECT -> ConfirmDialog(
            title = stringResource(R.string.drive_disconnect_ask),
            message = stringResource(R.string.drive_disconnect_text),
            confirmLabel = stringResource(R.string.drive_disconnect_yes),
            dismissLabel = stringResource(R.string.backup_cancel),
            onConfirm = { onEvent(DriveBackupUiEvent.Disconnect) },
            onDismiss = { onEvent(DriveBackupUiEvent.DialogDismissed) },
        )
    }
}

@Composable
private fun ErrorBanner(error: DriveError, onEvent: (DriveBackupUiEvent) -> Unit) {
    AlertBanner(
        message = stringResource(
            // The rider asked for this, nothing tries it again later.
            if (error == DriveError.OFFLINE) R.string.drive_error_no_network else error.textRes(),
        ),
        severity = AlertSeverity.WARN,
        actions = listOf(BannerAction(stringResource(R.string.safety_ok)) { onEvent(DriveBackupUiEvent.ErrorShown) }),
    )
}

@Composable
internal fun BackupTitle(text: String) {
    Text(text = text, style = RideCompTheme.typography.cardTitle, color = RideCompTheme.colors.textPrimary)
}

@Composable
internal fun BackupText(text: String) {
    Text(text = text, style = RideCompTheme.typography.body, color = RideCompTheme.colors.textTertiary)
}

@Composable
private fun lastBackup(info: DriveBackupInfo): String =
    stringResource(R.string.backup_last, backupTime(info.atMs)) + SEPARATOR +
        ridesAndSize(info.rideCount, info.sizeBytes)

@Composable
internal fun ridesAndSize(rides: Int, bytes: Long): String =
    pluralStringResource(R.plurals.drive_rides, rides, rides) + SEPARATOR + fileSize(bytes)

internal fun backupTime(atMs: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(atMs))

internal const val SEPARATOR = " · "

@StringRes
private fun DriveBackupStatus.waitingRes(): Int = when ((lastRun?.result as? DriveRunResult.Skipped)?.reason) {
    DriveSkip.WAITING_WIFI -> R.string.drive_wait_wifi
    DriveSkip.NO_NETWORK -> R.string.drive_wait_network
    DriveSkip.AUTOMATIC_OFF -> R.string.drive_wait_off
    DriveSkip.RIDE -> R.string.drive_wait_ride
    DriveSkip.NOT_CONNECTED, DriveSkip.NO_PASSWORD, DriveSkip.NO_RIDES, DriveSkip.NO_CHANGE,
    DriveSkip.JUST_FAILED, DriveSkip.ACCOUNT_CHANGED, null,
    ->
        if (state.isAutomatic) R.string.drive_wait_open else R.string.drive_wait_off
}

@StringRes
private fun DriveError.textRes(): Int = when (this) {
    DriveError.OFFLINE -> R.string.drive_error_offline
    DriveError.ACCESS_LOST -> R.string.drive_error_access
    DriveError.UNAVAILABLE -> R.string.drive_unavailable
    DriveError.DRIVE_FULL -> R.string.drive_error_drive_full
    DriveError.PHONE_FULL -> R.string.drive_error_phone_full
    DriveError.DAMAGED_DATABASE -> R.string.drive_error_damaged
    DriveError.CHECKSUM_MISMATCH -> R.string.drive_error_checksum
    DriveError.NOT_FOUND -> R.string.drive_error_gone
    DriveError.SERVER, DriveError.BAD_RESPONSE -> R.string.drive_error_server
    DriveError.WRITE_FAILED -> R.string.drive_error_write
}

private val PREVIEW_STATE = DriveBackupState(account = "nama@gmail.com", problem = DriveError.DRIVE_FULL)

@ThemePreviews
@Composable
private fun DriveBackupConnectPreview() {
    RideCompPreview {
        DriveBackupScreen(
            DriveBackupUiState(isAvailable = true, status = DriveBackupStatus(DriveBackupState())),
            onEvent = {},
            onOpenFile = {},
            onBack = {},
        )
    }
}

@ThemePreviews
@Composable
private fun DriveBackupPasswordMissingPreview() {
    RideCompPreview {
        DriveBackupScreen(
            DriveBackupUiState(isAvailable = true, status = DriveBackupStatus(PREVIEW_STATE, rideCount = 3)),
            onEvent = {},
            onOpenFile = {},
            onBack = {},
        )
    }
}
