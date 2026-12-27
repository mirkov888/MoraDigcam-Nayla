package com.ridecomp.core.engine.export

import com.ridecomp.core.model.RideSample
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KmlWriterTest {
    @Test
    fun `kml has gx track and skips samples without position`() {
        val out = StringBuilder()
        val writer = KmlWriter(object : ByteSink { override fun write(bytes: ByteArray) { out.append(String(bytes, Charsets.UTF_8)) } })
        writer.begin("Ride & <test>")
        writer.addPoint(RideSample(timeMs = 0, latDeg = -7.8, lonDeg = 112.0, altitudeM = 500.0))
        writer.addPoint(RideSample(timeMs = 1000))
        writer.end()
        val kml = out.toString()
        assertTrue(kml.contains("<gx:Track>"))
        assertTrue(kml.contains("112.0000000 -7.8000000 500.0"))
        assertTrue(kml.contains("Ride &amp; &lt;test&gt;"))
        assertEquals(1, kml.split("<when>").size - 1)
    }

    @Test
    fun `kmz packs doc kml`() {
        val kmz = KmzPacker.pack("<kml/>".toByteArray())
        ZipInputStream(ByteArrayInputStream(kmz)).use { zip ->
            assertEquals("doc.kml", zip.nextEntry?.name)
            assertEquals("<kml/>", zip.readBytes().decodeToString())
        }
    }
}
