package com.ridecomp.core.usecase

import com.ridecomp.core.engine.backup.BackupCrypto
import com.ridecomp.core.engine.backup.BackupPassword
import com.ridecomp.core.engine.backup.PasswordProblem
import com.ridecomp.core.model.DriveBackupFile
import com.ridecomp.core.model.DriveBackupState
import com.ridecomp.core.model.DriveError
import com.ridecomp.core.source.Clock
import com.ridecomp.core.source.DispatcherProvider
import com.ridecomp.core.source.DriveAccess
import com.ridecomp.core.source.DriveApi
import com.ridecomp.core.source.DriveAuthorizer
import com.ridecomp.core.source.DriveBackupStore
import com.ridecomp.core.source.DriveConsent
import com.ridecomp.core.source.IdGenerator
import com.ridecomp.core.util.Outcome
import com.ridecomp.core.util.asFailure
import kotlinx.coroutines.withContext

/** Runs Drive calls with a valid token. */
public class DriveCalls(private val authorizer: DriveAuthorizer, public val api: DriveApi) {
    /**
     * Google refuses a token after the rider withdrew access, but the phone keeps handing it out (T30.0): drop
     * it and try once more. Still refused means the rider has to connect again.
     */
    public suspend fun <T> run(block: suspend DriveApi.(String) -> Outcome<T, DriveError>): Outcome<T, DriveError> {
        val first = attempt(block)
        return if (first.isRefused) attempt(block).outcome else first.outcome
    }

    private suspend fun <T> attempt(block: suspend DriveApi.(String) -> Outcome<T, DriveError>): Attempt<T> =
        when (val access = authorizer.access()) {
            is DriveAccess.Failed -> Attempt(access.error.asFailure(), isRefused = false)
            is DriveAccess.NeedsConsent -> Attempt(DriveError.ACCESS_LOST.asFailure(), isRefused = false)
            is DriveAccess.Granted -> {
                val outcome = api.block(access.token)
                val isRefused = outcome == Outcome.Failure(DriveError.ACCESS_LOST)
                if (isRefused) authorizer.forget(access.token)
                Attempt(outcome, isRefused)
            }
        }

    private class Attempt<T>(val outcome: Outcome<T, DriveError>, val isRefused: Boolean)
}

public sealed interface DriveConnectResult {
    /** Google's screen has to be shown first; call connect again when it was accepted. */
    public class NeedsConsent(public val consent: DriveConsent) : DriveConnectResult

    /** [backups] were on Drive already, newest first. */
    public data class Connected(val account: String, val backups: List<DriveBackupFile>) : DriveConnectResult

    public data class Failed(val error: DriveError) : DriveConnectResult
}

public class ConnectDriveUseCase(
    private val authorizer: DriveAuthorizer,
    private val calls: DriveCalls,
    private val store: DriveBackupStore,
    private val ids: IdGenerator,
) {
    @Suppress("ReturnCount") // No account, no list, or connected.
    public suspend operator fun invoke(): DriveConnectResult {
        val account = when (val reply = calls.run { account(it) }) {
            is Outcome.Failure -> return refused(reply.error)
            is Outcome.Success -> reply.value.email
        }
        val backups = when (val reply = calls.run { list(it) }) {
            is Outcome.Failure -> return DriveConnectResult.Failed(reply.error)
            is Outcome.Success -> reply.value.sortedByDescending { it.createdAtMs }
        }
        store.update { state ->
            // What is on another account says nothing about this one.
            val kept = if (state.account == null || state.account == account) state else state.forNewAccount()
            kept.copy(account = account, phoneId = kept.phoneId ?: ids.newId(), problem = null)
        }
        return DriveConnectResult.Connected(account, backups)
    }

    /** Refused also when the phone still held a token of a withdrawn permission: then ask Google's screen. */
    private suspend fun refused(error: DriveError): DriveConnectResult {
        val access = if (error == DriveError.ACCESS_LOST) authorizer.access() else null
        return if (access is DriveAccess.NeedsConsent) {
            DriveConnectResult.NeedsConsent(access.consent)
        } else {
            DriveConnectResult.Failed(error)
        }
    }

    private fun DriveBackupState.forNewAccount() = copy(last = null, lastFileId = null, stamps = null, pending = null)
}

/** Chooses or changes the backup password: only the key made from it is kept (D-280). */
public class SetDrivePasswordUseCase(
    private val store: DriveBackupStore,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) {
    /** Null when done. [password] is wiped. The next run makes a new backup, as nothing has this key yet. */
    public suspend operator fun invoke(password: CharArray): PasswordProblem? = try {
        val problem = BackupPassword.problem(String(password))
        if (problem == null) {
            val key = withContext(dispatchers.default) { BackupCrypto.newKey(password) }
            store.update {
                it.copy(
                    key = key,
                    stamps = null,
                    pending = null,
                    problem = null,
                    // What is on Drive needs the old password.
                    unsafeSinceMs = it.unsafeSinceMs ?: it.last?.let { clock.nowMs() },
                    passwordSetAtMs = clock.nowMs(),
                    isPasswordChecked = false,
                )
            }
        }
        problem
    } finally {
        password.fill(WIPED)
    }
}

/** "Do you still know your backup password?", asked once (DESIGN "Kata sandi"). */
public class CheckDrivePasswordUseCase(
    private val store: DriveBackupStore,
    private val dispatchers: DispatcherProvider,
) {
    /** True when [password] is right; the question does not come back then. [password] is wiped. */
    public suspend operator fun invoke(password: CharArray): Boolean = try {
        val key = store.get().key
        val isRight = key != null && withContext(dispatchers.default) { BackupCrypto.matches(password, key) }
        if (isRight) skip()
        isRight
    } finally {
        password.fill(WIPED)
    }

    public suspend fun skip() {
        store.update { it.copy(isPasswordChecked = true) }
    }
}

/** Forgets key and state on this phone and gives the permission back. Files on Drive stay. */
public class DisconnectDriveUseCase(private val authorizer: DriveAuthorizer, private val store: DriveBackupStore) {
    public suspend operator fun invoke() {
        val account = store.get().account
        store.update { DriveBackupState() }
        account?.let { authorizer.giveBack(it) }
    }
}

public class SetDriveOptionsUseCase(private val store: DriveBackupStore) {
    public suspend fun setAutomatic(isOn: Boolean) {
        store.update { it.copy(isAutomatic = isOn) }
    }

    public suspend fun setMobileData(isOn: Boolean) {
        store.update { it.copy(usesMobileData = isOn) }
    }
}

private const val WIPED = '\u0000'
