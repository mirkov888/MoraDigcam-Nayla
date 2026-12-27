package com.ridecomp.feature.settings.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.viewModelScope
import com.ridecomp.core.config.DriveConfig
import com.ridecomp.core.engine.backup.BackupPassword
import com.ridecomp.core.engine.backup.PasswordProblem
import com.ridecomp.core.model.DriveBackupFile
import com.ridecomp.core.model.DriveError
import com.ridecomp.core.source.DriveConsent
import com.ridecomp.core.usecase.CheckDrivePasswordUseCase
import com.ridecomp.core.usecase.ConnectDriveUseCase
import com.ridecomp.core.usecase.DisconnectDriveUseCase
import com.ridecomp.core.usecase.DownloadDriveBackupUseCase
import com.ridecomp.core.usecase.DriveBackupRequests
import com.ridecomp.core.usecase.DriveBackupStatus
import com.ridecomp.core.usecase.DriveConnectResult
import com.ridecomp.core.usecase.DriveRunResult
import com.ridecomp.core.usecase.DriveSkip
import com.ridecomp.core.usecase.DriveTrigger
import com.ridecomp.core.usecase.ListDriveBackupsUseCase
import com.ridecomp.core.usecase.ObserveDriveBackupUseCase
import com.ridecomp.core.usecase.SetDriveOptionsUseCase
import com.ridecomp.core.usecase.SetDrivePasswordUseCase
import com.ridecomp.core.util.Outcome
import com.ridecomp.ui.udf.UdfViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch

/** Use cases of the Drive backup screen, grouped to keep the constructor short (KT-05). */
data class DriveBackupUseCases(
    val observe: ObserveDriveBackupUseCase,
    val requests: DriveBackupRequests,
    val connect: ConnectDriveUseCase,
    val disconnect: DisconnectDriveUseCase,
    val setPassword: SetDrivePasswordUseCase,
    val checkPassword: CheckDrivePasswordUseCase,
    val setOptions: SetDriveOptionsUseCase,
    val list: ListDriveBackupsUseCase,
    val download: DownloadDriveBackupUseCase,
)

enum class DriveBackupPage { HOME, PASSWORD, PICK }

enum class DriveBackupDialog { MOBILE_DATA, DISCONNECT }

@Immutable
data class DriveBackupUiState(
    /** Null while unknown. False: no Google Play services on this phone. */
    val isAvailable: Boolean? = null,
    val status: DriveBackupStatus? = null,
    val page: DriveBackupPage = DriveBackupPage.HOME,
    val dialog: DriveBackupDialog? = null,
    val password: String = "",
    val passwordConfirm: String = "",
    val isPasswordNoted: Boolean = false,
    val passwordProblem: PasswordProblem? = null,
    val knownPassword: String = "",
    val isKnownPasswordWrong: Boolean = false,
    val backups: ImmutableList<DriveBackupFile> = persistentListOf(),
    val isWorking: Boolean = false,
    val error: DriveError? = null,
) {
    val canSavePassword: Boolean
        get() = !isWorking &&
            isPasswordNoted &&
            password.length >= BackupPassword.MIN_LENGTH &&
            password == passwordConfirm

    /** Just connected: the list also offers to start without the old backups. */
    val canStartFresh: Boolean get() = status?.state?.isReady == false
}

sealed interface DriveBackupUiEvent {
    data object Connect : DriveBackupUiEvent

    /** Google's screen closed. */
    data class ConsentClosed(val isAccepted: Boolean) : DriveBackupUiEvent

    data object BackUpNow : DriveBackupUiEvent

    data object UseMobileDataOnce : DriveBackupUiEvent

    data class Automatic(val isOn: Boolean) : DriveBackupUiEvent

    data class MobileData(val isOn: Boolean) : DriveBackupUiEvent

    data object OpenPassword : DriveBackupUiEvent

    data class Password(val value: String) : DriveBackupUiEvent

    data class PasswordConfirm(val value: String) : DriveBackupUiEvent

    data class PasswordNoted(val isNoted: Boolean) : DriveBackupUiEvent

    data object SavePassword : DriveBackupUiEvent

    data class KnownPassword(val value: String) : DriveBackupUiEvent

    data object CheckKnownPassword : DriveBackupUiEvent

    data object SkipPasswordCheck : DriveBackupUiEvent

    data object OpenBackups : DriveBackupUiEvent

    data class Pick(val file: DriveBackupFile) : DriveBackupUiEvent

    data object AskDisconnect : DriveBackupUiEvent

    data object Disconnect : DriveBackupUiEvent

    data object DialogDismissed : DriveBackupUiEvent

    data object ErrorShown : DriveBackupUiEvent

    data object Back : DriveBackupUiEvent
}

sealed interface DriveBackupEffect {
    data class ShowConsent(val consent: DriveConsent) : DriveBackupEffect

    /** The backup is on the phone; the normal restore opens [uri]. */
    data class OpenRestore(val uri: String) : DriveBackupEffect
}

/**
 * Backup to Google Drive (Phase 30). The backup itself runs in the app, not here, so leaving the screen does not
 * stop it. Passwords live only in this state while typed and are wiped by the use cases (D-280).
 */
class DriveBackupViewModel(private val useCases: DriveBackupUseCases) :
    UdfViewModel<DriveBackupUiState, DriveBackupUiEvent, DriveBackupEffect>(DriveBackupUiState()) {
    /** The run number at the moment "back up now" was pressed: a later one is the answer to it. */
    private var askedAfterRun: Int? = null

    init {
        viewModelScope.launch {
            val isAvailable = useCases.observe.isAvailable()
            updateState { copy(isAvailable = isAvailable) }
        }
        viewModelScope.launch {
            useCases.observe().collect { status ->
                updateState { copy(status = status) }
                offerMobileData(status)
            }
        }
    }

    @Suppress("CyclomaticComplexMethod") // One branch per event.
    override fun onEvent(event: DriveBackupUiEvent) {
        when (event) {
            DriveBackupUiEvent.Connect -> work { connect(isAfterConsent = false) }
            is DriveBackupUiEvent.ConsentClosed -> if (event.isAccepted) work { connect(isAfterConsent = true) }
            DriveBackupUiEvent.BackUpNow -> backUpNow()
            DriveBackupUiEvent.UseMobileDataOnce -> {
                updateState { copy(dialog = null) }
                useCases.requests.request(DriveTrigger.MANUAL_MOBILE_DATA)
            }
            DriveBackupUiEvent.OpenBackups -> work { openBackups() }
            is DriveBackupUiEvent.Pick -> work { download(event.file) }
            DriveBackupUiEvent.AskDisconnect -> updateState { copy(dialog = DriveBackupDialog.DISCONNECT) }
            DriveBackupUiEvent.Disconnect -> {
                updateState { copy(dialog = null) }
                work { useCases.disconnect() }
            }
            DriveBackupUiEvent.DialogDismissed -> updateState { copy(dialog = null) }
            DriveBackupUiEvent.ErrorShown -> updateState { copy(error = null) }
            DriveBackupUiEvent.Back -> show(DriveBackupPage.HOME)
            is DriveBackupUiEvent.Automatic, is DriveBackupUiEvent.MobileData -> setOption(event)
            else -> onPasswordEvent(event)
        }
    }

    private fun setOption(event: DriveBackupUiEvent) {
        viewModelScope.launch {
            val isOn = when (event) {
                is DriveBackupUiEvent.Automatic -> event.isOn.also { useCases.setOptions.setAutomatic(it) }
                is DriveBackupUiEvent.MobileData -> event.isOn.also { useCases.setOptions.setMobileData(it) }
                else -> false
            }
            if (isOn) useCases.requests.request(DriveTrigger.AUTOMATIC)
        }
    }

    private fun onPasswordEvent(event: DriveBackupUiEvent) {
        when (event) {
            DriveBackupUiEvent.OpenPassword -> show(DriveBackupPage.PASSWORD)
            is DriveBackupUiEvent.Password -> updateState { copy(password = event.value, passwordProblem = null) }
            is DriveBackupUiEvent.PasswordConfirm -> updateState { copy(passwordConfirm = event.value) }
            is DriveBackupUiEvent.PasswordNoted -> updateState { copy(isPasswordNoted = event.isNoted) }
            DriveBackupUiEvent.SavePassword -> if (currentState.canSavePassword) work { savePassword() }
            is DriveBackupUiEvent.KnownPassword ->
                updateState { copy(knownPassword = event.value, isKnownPasswordWrong = false) }
            DriveBackupUiEvent.CheckKnownPassword -> work {
                val isRight = useCases.checkPassword(currentState.knownPassword.toCharArray())
                updateState { copy(knownPassword = "", isKnownPasswordWrong = !isRight) }
            }
            DriveBackupUiEvent.SkipPasswordCheck -> viewModelScope.launch { useCases.checkPassword.skip() }
            else -> Unit
        }
    }

    private suspend fun connect(isAfterConsent: Boolean) {
        when (val result = useCases.connect()) {
            is DriveConnectResult.Connected -> onConnected(result.backups)
            is DriveConnectResult.Failed -> updateState { copy(error = result.error) }
            // Asked again right after the rider accepted: the Drive box was not ticked. No endless loop.
            is DriveConnectResult.NeedsConsent -> if (isAfterConsent) {
                updateState { copy(error = DriveError.ACCESS_LOST) }
            } else {
                sendEffect(DriveBackupEffect.ShowConsent(result.consent))
            }
        }
    }

    private fun onConnected(backups: List<DriveBackupFile>) {
        when {
            // Connected again: the password is still known, so go on at once.
            currentState.status?.state?.key != null -> {
                show(DriveBackupPage.HOME)
                backUpNow()
            }
            backups.isNotEmpty() -> {
                show(DriveBackupPage.PICK)
                updateState { copy(backups = backups.toImmutableList()) }
            }
            else -> show(DriveBackupPage.PASSWORD)
        }
    }

    private suspend fun savePassword() {
        val problem = useCases.setPassword(currentState.password.toCharArray())
        if (problem == null) {
            show(DriveBackupPage.HOME)
            backUpNow()
        } else {
            updateState { copy(passwordProblem = problem) }
        }
    }

    private suspend fun openBackups() {
        when (val reply = useCases.list()) {
            is Outcome.Failure -> updateState { copy(error = reply.error) }
            is Outcome.Success -> {
                show(DriveBackupPage.PICK)
                updateState { copy(backups = reply.value.toImmutableList()) }
            }
        }
    }

    private suspend fun download(file: DriveBackupFile) {
        when (val reply = useCases.download(file)) {
            is Outcome.Failure -> updateState { copy(error = reply.error) }
            is Outcome.Success -> sendEffect(DriveBackupEffect.OpenRestore(reply.value))
        }
    }

    private fun backUpNow() {
        askedAfterRun = currentState.status?.lastRun?.number ?: 0
        useCases.requests.request(DriveTrigger.MANUAL)
    }

    /** Only after the rider's own request: an automatic run never asks. */
    private fun offerMobileData(status: DriveBackupStatus) {
        val asked = askedAfterRun
        val run = status.lastRun?.takeIf { it.trigger == DriveTrigger.MANUAL }
        if (asked == null || run == null || run.number <= asked) return
        askedAfterRun = null
        if (run.result == DriveRunResult.Skipped(DriveSkip.WAITING_WIFI)) {
            updateState { copy(dialog = DriveBackupDialog.MOBILE_DATA) }
        }
    }

    /** Typed passwords never stay behind on another page. */
    private fun show(page: DriveBackupPage) {
        updateState {
            copy(
                page = page,
                password = "",
                passwordConfirm = "",
                isPasswordNoted = false,
                passwordProblem = null,
                knownPassword = "",
                isKnownPasswordWrong = false,
            )
        }
    }

    private fun work(block: suspend () -> Unit) {
        if (currentState.isWorking) return
        updateState { copy(isWorking = true, error = null) }
        viewModelScope.launch {
            try {
                block()
            } finally {
                updateState { copy(isWorking = false) }
            }
        }
    }

    companion object {
        const val KEPT_BACKUPS: Int = DriveConfig.KEEP_LATEST
    }
}
