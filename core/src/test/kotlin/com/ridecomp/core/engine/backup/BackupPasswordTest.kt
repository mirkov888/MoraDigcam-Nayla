package com.ridecomp.core.engine.backup

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BackupPasswordTest {
    @Test
    fun `short passwords are refused`() {
        assertEquals(PasswordProblem.TOO_SHORT, BackupPassword.problem("x7 kaki!"))
    }

    @Test
    fun `easy passwords are refused`() {
        listOf(
            "aaaaaaaaaa",
            "1234567890",
            "0812555777",
            "abcdefghij",
            "password123",
            "RideComp2026!",
            "123sepeda123",
        ).forEach { assertEquals(PasswordProblem.TOO_EASY, BackupPassword.problem(it), it) }
    }

    @Test
    fun `other passwords are fine`() {
        listOf("sepeda biru 7", "kopi tanpa gula", "Tr3mbesi-jalan").forEach {
            assertNull(BackupPassword.problem(it), it)
        }
    }
}
