package com.hwt.temayapici.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.CRC32

class PngChunkPreserverTest {
    @Test
    fun vendorNinePatchChunksSurviveReencode() {
        val original = pngWithChunks("npTc".toChunk(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)))
        val encoded = pngWithChunks() // Android encoder output has no vendor chunks
        val preserved = PngChunkPreserver.preserve(original, encoded)
        assertTrue(String(preserved, Charsets.US_ASCII).contains("npTc"))
        assertEquals(chunkCount(preserved), chunkCount(encoded) + 1)
    }

    @Test
    fun guideChunksAreCopiedToo() {
        val original = pngWithChunks("gUid".toChunk(byteArrayOf(9, 9)))
        val preserved = PngChunkPreserver.preserve(original, pngWithChunks())
        assertTrue(String(preserved, Charsets.US_ASCII).contains("gUid"))
    }

    private fun String.toChunk(data: ByteArray): ByteArray {
        val type = toByteArray(Charsets.US_ASCII)
        val out = ByteArrayOutputStream()
        out.write(data.size.toBigEndian())
        out.write(type)
        out.write(data)
        val crc = CRC32().apply {
            update(type)
            update(data)
        }
        out.write(crc.value.toInt().toBigEndian())
        return out.toByteArray()
    }

    private fun pngWithChunks(vararg chunks: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
        chunks.forEach(out::write)
        out.write("IEND".toChunk(ByteArray(0)))
        return out.toByteArray()
    }

    private fun chunkCount(png: ByteArray): Int {
        var offset = 8
        var count = 0
        while (offset + 12 <= png.size) {
            val length = ((png[offset].toInt() and 0xFF) shl 24) or
                ((png[offset + 1].toInt() and 0xFF) shl 16) or
                ((png[offset + 2].toInt() and 0xFF) shl 8) or
                (png[offset + 3].toInt() and 0xFF)
            count++
            offset += 12 + length
            if (String(png, offset - 8, 4, Charsets.US_ASCII) == "IEND") break
        }
        return count
    }

    private fun Int.toBigEndian(): ByteArray = byteArrayOf(
        (this ushr 24).toByte(),
        (this ushr 16).toByte(),
        (this ushr 8).toByte(),
        this.toByte(),
    )
}
