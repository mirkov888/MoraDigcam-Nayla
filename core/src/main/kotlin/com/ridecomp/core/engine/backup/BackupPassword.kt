package com.ridecomp.core.engine.backup

public enum class PasswordProblem { TOO_SHORT, TOO_EASY }

/**
 * Rules for the password of Drive backups. The file lies on someone else's computer and can be guessed at
 * without limit, so easy passwords are refused.
 */
public object BackupPassword {
    public const val MIN_LENGTH: Int = 10
    private const val MIN_DIFFERENT_CHARS = 4

    /** Refused also with digits or signs around them ("Password123!"). */
    private val COMMON = setOf(
        "password", "passw0rd", "katasandi", "katasandiku", "sandi", "rahasia", "rahasiaku", "qwerty", "qwertyuiop",
        "asdfghjkl", "zxcvbnm", "iloveyou", "welcome", "admin", "administrator", "letmein", "indonesia", "jakarta",
        "bismillah", "alhamdulillah", "sayang", "sayangku", "akucintakamu", "cintaku", "ridecomp", "sepeda",
        "sepedaku", "gowes", "goweser", "strava", "google", "googledrive", "gmail", "android", "backup", "samsung",
    )

    public fun problem(password: CharSequence): PasswordProblem? = when {
        password.length < MIN_LENGTH -> PasswordProblem.TOO_SHORT
        isEasy(password.toString().lowercase()) -> PasswordProblem.TOO_EASY
        else -> null
    }

    private fun isEasy(password: String): Boolean {
        val letters = password.filter { it.isLetter() }
        return password.toSet().size < MIN_DIFFERENT_CHARS ||
            // Digits only: a phone number or a date.
            password.none { !it.isDigit() } ||
            isSequence(password) ||
            letters in COMMON ||
            password.trim { !it.isLetter() } in COMMON
    }

    /** "abcdefghij", "0987654321": every step the same small one. */
    private fun isSequence(password: String): Boolean {
        val steps = password.zipWithNext { a, b -> b - a }.toSet()
        return steps.size == 1
    }
}
