package com.ridecomp.core.engine.backup

import com.ridecomp.core.model.DriveBackupFile
import kotlin.test.Test
import kotlin.test.assertEquals

class DriveRetentionTest {
    private fun file(day: Int, rides: Int, phone: String = "me") =
        DriveBackupFile("$phone$day", phone, "Phone", rides, 1L, null, day.toLong())

    private fun deleted(files: List<DriveBackupFile>) = DriveRetention.toDelete(files, "me").map { it.id }.sorted()

    @Test
    fun `the last five stay`() {
        assertEquals(emptyList(), deleted((1..5).map { file(it, it) }))
        assertEquals(listOf("me1", "me2"), deleted((1..7).map { file(it, it) }))
    }

    @Test
    fun `the backup with the most rides stays`() {
        assertEquals(listOf("me2"), deleted(listOf(file(1, 90)) + (2..7).map { file(it, 3) }))
    }

    @Test
    fun `files of another phone are left alone`() {
        assertEquals(emptyList(), deleted((1..9).map { file(it, it, phone = "other") } + (10..12).map { file(it, 1) }))
    }
}
