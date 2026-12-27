package com.ridecomp.core.engine.export

import com.ridecomp.core.model.RideMarker
import com.ridecomp.core.model.RideSample
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * KML 2.3 track export (OpenTracks-compatible feature, Apache-2.0 upstream idea):
 * gx:Track with when/coord pairs so Google Earth and OsmAnd show time + altitude.
 * Samples without a position are skipped. KMZ is the same KML zipped as doc.kml.
 */
public class KmlWriter(private val sink: ByteSink) {
    public fun begin(name: String) {
        write(
            "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n" +
                "<kml xmlns=\"http://www.opengis.net/kml/2.2\" " +
                "xmlns:gx=\"http://www.google.com/kml/ext/2.2\">\n" +
                "<Document><name>${escape(name)}</name>" +
                "<Placemark><name>${escape(name)}</name><gx:Track>\n",
        )
    }

    public fun addPoint(sample: RideSample) {
        val lat = sample.latDeg ?: return
        val lon = sample.lonDeg ?: return
        val alt = sample.altitudeM ?: 0.0
        write(
            "<when>${iso(sample.timeMs)}</when>" +
                "<gx:coord>${coord(lon)} ${coord(lat)} ${one(alt)}</gx:coord>\n",
        )
    }

    public fun end(markers: List<RideMarker> = emptyList()) {
        write("</gx:Track></Placemark>\n")
        markers.forEach { marker ->
            val lat = marker.latDeg ?: return@forEach
            val lon = marker.lonDeg ?: return@forEach
            val alt = marker.altitudeM ?: 0.0
            write(
                "<Placemark><name>${escape(marker.label.ifBlank { "Marker" })}</name>" +
                    "<description>${iso(marker.timeMs)} · ${one(marker.distanceM)} m" +
                    (if (marker.photoUri != null) " · photo" else "") + "</description>" +
                    "<Point><coordinates>${coord(lon)},${coord(lat)},${one(alt)}</coordinates></Point>" +
                    "</Placemark>\n",
            )
        }
        write("</Document>\n</kml>\n")
    }

    private fun write(text: String) = sink.write(text.toByteArray(Charsets.UTF_8))
    private fun coord(v: Double): String = String.format(Locale.ROOT, "%.7f", v)
    private fun one(v: Double): String = String.format(Locale.ROOT, "%.1f", v)
    private fun iso(ms: Long): String = java.time.Instant.ofEpochMilli(ms).toString()
    private fun escape(s: String): String = s
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&apos;")
}

/** Wraps KML bytes into a KMZ (zip with doc.kml), the OpenTracks/Google Earth container. */
public object KmzPacker {
    public fun pack(kml: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("doc.kml"))
            zip.write(kml)
            zip.closeEntry()
        }
        return out.toByteArray()
    }
}
