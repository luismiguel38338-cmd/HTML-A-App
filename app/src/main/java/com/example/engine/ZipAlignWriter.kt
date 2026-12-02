package com.example.engine

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.CRC32
import java.util.zip.Deflater

/**
 * Escritor ZIP con alineación de 4 bytes (zipalign integrado en Kotlin).
 * Garantiza que `resources.arsc` y los recursos PNG queden almacenados sin compresión
 * y alineados exactamente a múltiplos de 4 bytes, requisito obligatorio en Android 11+.
 */
object ZipAlignWriter {

    data class Entry(
        val name: String,
        val data: ByteArray,
        val storedUncompressed: Boolean
    )

    private data class CentralRecord(
        val nameBytes: ByteArray,
        val method: Int,
        val crc32: Long,
        val compressedSize: Int,
        val uncompressedSize: Int,
        val localHeaderOffset: Int
    )

    fun writeAlignedApk(
        outputFile: File,
        entries: List<Entry>,
        fastCompression: Boolean = true
    ) {
        val records = ArrayList<CentralRecord>(entries.size)
        FileOutputStream(outputFile).buffered().use { out ->
            var offset = 0

            for (entry in entries) {
                if (Thread.currentThread().isInterrupted) {
                    throw InterruptedException("Compilación cancelada por el usuario.")
                }
                val nameBytes = entry.name.toByteArray(StandardCharsets.UTF_8)
                val crc = CRC32().apply { update(entry.data) }.value

                val method: Int
                val payload: ByteArray
                if (entry.storedUncompressed) {
                    method = 0 // STORED
                    payload = entry.data
                } else {
                    method = 8 // DEFLATED
                    payload = deflateRaw(entry.data, fastCompression)
                }

                // Calcular relleno en extra field para alinear el inicio del payload STORED a 4 bytes
                val baseHeaderLen = 30 + nameBytes.size
                val extraLen = if (entry.storedUncompressed) {
                    val dataPos = offset + baseHeaderLen
                    (4 - (dataPos % 4)) % 4
                } else {
                    0
                }

                val localHeaderOffset = offset
                val lfh = LittleEndianWriter().apply {
                    writeInt32(0x04034B50) // Firma Local File Header
                    writeUInt16(20) // Versión necesaria
                    writeUInt16(0x0800) // Flag UTF-8
                    writeUInt16(method)
                    writeUInt16(0) // Hora DOS
                    writeUInt16(0x5421) // Fecha DOS
                    writeInt32(crc.toInt())
                    writeInt32(payload.size)
                    writeInt32(entry.data.size)
                    writeUInt16(nameBytes.size)
                    writeUInt16(extraLen)
                    writeBytes(nameBytes)
                    if (extraLen > 0) writeZeroes(extraLen)
                }.toByteArray()

                out.write(lfh)
                out.write(payload)
                offset += lfh.size + payload.size

                records.add(
                    CentralRecord(
                        nameBytes = nameBytes,
                        method = method,
                        crc32 = crc,
                        compressedSize = payload.size,
                        uncompressedSize = entry.data.size,
                        localHeaderOffset = localHeaderOffset
                    )
                )
            }

            val cdStartOffset = offset
            val cdWriter = LittleEndianWriter()
            for (rec in records) {
                cdWriter.writeInt32(0x02014B50) // Firma Central Directory
                cdWriter.writeUInt16(20) // Versión creada por
                cdWriter.writeUInt16(20) // Versión necesaria
                cdWriter.writeUInt16(0x0800) // Flag UTF-8
                cdWriter.writeUInt16(rec.method)
                cdWriter.writeUInt16(0)
                cdWriter.writeUInt16(0x5421)
                cdWriter.writeInt32(rec.crc32.toInt())
                cdWriter.writeInt32(rec.compressedSize)
                cdWriter.writeInt32(rec.uncompressedSize)
                cdWriter.writeUInt16(rec.nameBytes.size)
                cdWriter.writeUInt16(0) // extraLen
                cdWriter.writeUInt16(0) // commentLen
                cdWriter.writeUInt16(0) // diskStart
                cdWriter.writeUInt16(0) // internalAttrs
                cdWriter.writeInt32(0) // externalAttrs
                cdWriter.writeInt32(rec.localHeaderOffset)
                cdWriter.writeBytes(rec.nameBytes)
            }
            val cdBytes = cdWriter.toByteArray()
            out.write(cdBytes)

            val eocd = LittleEndianWriter().apply {
                writeInt32(0x06054B50) // End of Central Directory
                writeUInt16(0) // diskNumber
                writeUInt16(0) // startDisk
                writeUInt16(records.size)
                writeUInt16(records.size)
                writeInt32(cdBytes.size)
                writeInt32(cdStartOffset)
                writeUInt16(0) // commentLen
            }.toByteArray()
            out.write(eocd)
        }
    }

    private fun deflateRaw(input: ByteArray, fastCompression: Boolean): ByteArray {
        val level = if (fastCompression) Deflater.BEST_SPEED else Deflater.DEFAULT_COMPRESSION
        val deflater = Deflater(level, true)
        deflater.setInput(input)
        deflater.finish()
        val out = ByteArrayOutputStream(input.size)
        val buf = ByteArray(8192)
        while (!deflater.finished()) {
            val count = deflater.deflate(buf)
            if (count > 0) out.write(buf, 0, count)
        }
        deflater.end()
        return out.toByteArray()
    }
}
