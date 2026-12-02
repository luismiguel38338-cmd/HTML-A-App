package com.example.engine

import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

/**
 * Escritor binario en orden Little-Endian para construir formatos nativos de Android
 * (AXML, resources.arsc y alineación ZIP).
 */
internal class LittleEndianWriter {
    private val buffer = ByteArrayOutputStream()

    val size: Int
        get() = buffer.size()

    fun writeByte(value: Int) {
        buffer.write(value and 0xFF)
    }

    fun writeBytes(bytes: ByteArray) {
        buffer.write(bytes)
    }

    fun writeUInt16(value: Int) {
        buffer.write(value and 0xFF)
        buffer.write((value ushr 8) and 0xFF)
    }

    fun writeInt32(value: Int) {
        buffer.write(value and 0xFF)
        buffer.write((value ushr 8) and 0xFF)
        buffer.write((value ushr 16) and 0xFF)
        buffer.write((value ushr 24) and 0xFF)
    }

    fun writeZeroes(count: Int) {
        repeat(count) { buffer.write(0) }
    }

    fun align4() {
        val rem = size % 4
        if (rem != 0) {
            writeZeroes(4 - rem)
        }
    }

    fun writeFixedUtf16(text: String, charCount: Int) {
        val chars = text.toCharArray()
        for (i in 0 until charCount) {
            val ch = if (i < chars.size) chars[i].code else 0
            writeUInt16(ch)
        }
    }

    fun toByteArray(): ByteArray = buffer.toByteArray()

    companion object {
        fun patchInt32(target: ByteArray, offset: Int, value: Int) {
            target[offset] = (value and 0xFF).toByte()
            target[offset + 1] = ((value ushr 8) and 0xFF).toByte()
            target[offset + 2] = ((value ushr 16) and 0xFF).toByte()
            target[offset + 3] = ((value ushr 24) and 0xFF).toByte()
        }

        /**
         * Construye un bloque ResStringPool (tipo 0x0001) en UTF-16LE para máxima
         * compatibilidad con todas las versiones de Android.
         */
        fun encodeStringPoolUtf16(strings: List<String>): ByteArray {
            val writer = LittleEndianWriter()
            val headerSize = 28
            writer.writeUInt16(0x0001) // RES_STRING_POOL_TYPE
            writer.writeUInt16(headerSize)
            val sizePos = writer.size
            writer.writeInt32(0) // tamaño total (se parchea al final)
            writer.writeInt32(strings.size) // stringCount
            writer.writeInt32(0) // styleCount
            writer.writeInt32(0) // flags (UTF-16LE)
            val stringsStartPos = writer.size
            writer.writeInt32(0) // stringsStart
            writer.writeInt32(0) // stylesStart

            val encodedList = ArrayList<ByteArray>(strings.size)
            val offsets = IntArray(strings.size)
            var currentOffset = 0

            for (i in strings.indices) {
                offsets[i] = currentOffset
                val s = strings[i]
                val utf16Bytes = s.toByteArray(StandardCharsets.UTF_16LE)
                val entryWriter = LittleEndianWriter()
                val len = s.length
                if (len > 0x7FFF) {
                    entryWriter.writeUInt16(0x8000 or ((len ushr 16) and 0x7FFF))
                    entryWriter.writeUInt16(len and 0xFFFF)
                } else {
                    entryWriter.writeUInt16(len)
                }
                entryWriter.writeBytes(utf16Bytes)
                entryWriter.writeUInt16(0) // terminador nulo UTF-16
                val entryBytes = entryWriter.toByteArray()
                encodedList.add(entryBytes)
                currentOffset += entryBytes.size
            }

            for (offset in offsets) {
                writer.writeInt32(offset)
            }

            val stringsStart = writer.size
            for (entry in encodedList) {
                writer.writeBytes(entry)
            }
            writer.align4()

            val result = writer.toByteArray()
            patchInt32(result, sizePos, result.size)
            patchInt32(result, stringsStartPos, stringsStart)
            return result
        }
    }
}
