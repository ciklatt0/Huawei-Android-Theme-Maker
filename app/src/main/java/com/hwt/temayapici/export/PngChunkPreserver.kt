package com.hwt.temayapici.export

import java.io.ByteArrayOutputStream
import java.util.zip.CRC32

/**
 * Android's Bitmap encoder drops vendor chunks from .9.png files. EMUI reads
 * `npTc` (layout/optical bounds) and draw9patch reads guide chunks, so copying
 * them into the re-encoded PNG keeps nine-patch resources valid.
 */
internal object PngChunkPreserver {
    private val SIGNATURE = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

    fun preserve(source: ByteArray, encoded: ByteArray): ByteArray {
        if (!startsWithSignature(source) || !startsWithSignature(encoded)) return encoded
        val encodedTypes = readChunks(encoded).map { it.type }.toSet()
        // npTc/npOl ve draw9patch'in özel guide blokları ancillary chunk'lardır.
        // tRNS/gAMA gibi görüntü yorumunu etkileyen blokları kopyalamıyoruz;
        // sadece satıcıya özel 9-patch metadata'sını taşıyoruz.
        val extraChunks = readChunks(source).filter { chunk ->
            chunk.type.length == 4 &&
                (chunk.type.startsWith("np", ignoreCase = true) ||
                    chunk.type.startsWith("gu", ignoreCase = true)) &&
                chunk.type !in encodedTypes
        }
        if (extraChunks.isEmpty()) return encoded
        val insertAt = findIendOffset(encoded) ?: return encoded
        return ByteArrayOutputStream().use { output ->
            output.write(encoded, 0, insertAt)
            extraChunks.forEach { output.writeChunk(it) }
            output.write(encoded, insertAt, encoded.size - insertAt)
            output.toByteArray()
        }
    }

    private data class Chunk(val type: String, val data: ByteArray)

    private fun startsWithSignature(bytes: ByteArray): Boolean =
        bytes.size >= SIGNATURE.size && SIGNATURE.indices.all { bytes[it] == SIGNATURE[it] }

    private fun readChunks(bytes: ByteArray): List<Chunk> = buildList {
        var offset = SIGNATURE.size
        while (offset + 12 <= bytes.size) {
            val length = readInt(bytes, offset)
            val typeEnd = offset + 8
            if (typeEnd + length + 4 > bytes.size || length < 0) break
            val type = String(bytes, offset + 4, 4, Charsets.US_ASCII)
            add(Chunk(type, bytes.copyOfRange(typeEnd, typeEnd + length)))
            offset = typeEnd + length + 4
            if (type == "IEND") break
        }
    }

    private fun findIendOffset(bytes: ByteArray): Int? {
        var offset = SIGNATURE.size
        while (offset + 12 <= bytes.size) {
            val length = readInt(bytes, offset)
            val type = String(bytes, offset + 4, 4, Charsets.US_ASCII)
            if (type == "IEND") return offset
            val next = offset + 12 + length
            if (next <= offset || next > bytes.size) return null
            offset = next
        }
        return null
    }

    private fun ByteArrayOutputStream.writeChunk(chunk: Chunk) {
        val typeBytes = chunk.type.toByteArray(Charsets.US_ASCII)
        write(chunk.data.size.toBigEndianBytes())
        write(typeBytes)
        write(chunk.data)
        val crc = CRC32().apply {
            update(typeBytes)
            update(chunk.data)
        }
        write(crc.value.toInt().toBigEndianBytes())
    }

    private fun readInt(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)

    private fun Int.toBigEndianBytes(): ByteArray = byteArrayOf(
        (this ushr 24).toByte(),
        (this ushr 16).toByte(),
        (this ushr 8).toByte(),
        this.toByte(),
    )
}
