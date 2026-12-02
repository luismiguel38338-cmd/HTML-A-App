package com.example.engine

/**
 * Codificador puro en Kotlin de la tabla de recursos binaria `resources.arsc`
 * (formato ResTable de Android).
 *
 * Define:
 *  - 0x7f010000: @string/app_name
 *  - 0x7f020000: @mipmap/ic_launcher (5 densidades + anydpi-v26)
 *  - 0x7f020001: @mipmap/ic_launcher_round (5 densidades + anydpi-v26)
 *  - 0x7f030000: @drawable/ic_launcher_bg
 *  - 0x7f030001: @drawable/ic_launcher_fg
 */
object ArscEncoder {

    const val RES_STRING_APP_NAME = 0x7f010000
    const val RES_MIPMAP_IC_LAUNCHER = 0x7f020000
    const val RES_MIPMAP_IC_LAUNCHER_ROUND = 0x7f020001
    const val RES_DRAWABLE_BG = 0x7f030000
    const val RES_DRAWABLE_FG = 0x7f030001

    private const val RES_TABLE_TYPE = 0x0002
    private const val RES_TABLE_PACKAGE_TYPE = 0x0200
    private const val RES_TABLE_TYPE_TYPE = 0x0201
    private const val RES_TABLE_TYPE_SPEC_TYPE = 0x0202

    private const val TYPE_STRING = 0x03
    private const val CONFIG_SIZE = 64

    private data class DensitySpec(val folder: String, val density: Int, val sdkVersion: Int = 0)

    private val DENSITY_CONFIGS = listOf(
        DensitySpec("mipmap-mdpi", 160),
        DensitySpec("mipmap-hdpi", 240),
        DensitySpec("mipmap-xhdpi", 320),
        DensitySpec("mipmap-xxhdpi", 480),
        DensitySpec("mipmap-xxxhdpi", 640),
        DensitySpec("mipmap-anydpi-v26", 0xFFFE, sdkVersion = 26)
    )

    fun encode(packageName: String, appName: String): ByteArray {
        val globalStrings = mutableListOf<String>()
        val appNameIdx = globalStrings.addAndIndex(appName)

        // Rutas para mipmap-*/ic_launcher y ic_launcher_round
        val mipmapLauncherIndices = IntArray(DENSITY_CONFIGS.size)
        val mipmapRoundIndices = IntArray(DENSITY_CONFIGS.size)
        for ((i, spec) in DENSITY_CONFIGS.withIndex()) {
            val ext = if (spec.sdkVersion >= 26) "xml" else "png"
            mipmapLauncherIndices[i] = globalStrings.addAndIndex("res/${spec.folder}/ic_launcher.$ext")
            mipmapRoundIndices[i] = globalStrings.addAndIndex("res/${spec.folder}/ic_launcher_round.$ext")
        }

        val bgDrawableIdx = globalStrings.addAndIndex("res/drawable/ic_launcher_bg.png")
        val fgDrawableIdx = globalStrings.addAndIndex("res/drawable/ic_launcher_fg.png")

        val globalPoolBytes = LittleEndianWriter.encodeStringPoolUtf16(globalStrings)
        val typePoolBytes = LittleEndianWriter.encodeStringPoolUtf16(listOf("string", "mipmap", "drawable"))
        val keyPoolBytes = LittleEndianWriter.encodeStringPoolUtf16(
            listOf("app_name", "ic_launcher", "ic_launcher_round", "ic_launcher_bg", "ic_launcher_fg")
        )

        val pkgWriter = LittleEndianWriter()
        val pkgHeaderSize = 288
        pkgWriter.writeUInt16(RES_TABLE_PACKAGE_TYPE)
        pkgWriter.writeUInt16(pkgHeaderSize)
        val pkgSizePos = pkgWriter.size
        pkgWriter.writeInt32(0) // tamaño del paquete (parcheado al final)
        pkgWriter.writeInt32(0x7F) // id = 0x7f
        pkgWriter.writeFixedUtf16(packageName, 128) // char16_t name[128]
        val typeStringsPos = pkgWriter.size
        pkgWriter.writeInt32(0) // typeStrings offset relativo al inicio del paquete
        pkgWriter.writeInt32(3) // lastPublicType
        val keyStringsPos = pkgWriter.size
        pkgWriter.writeInt32(0) // keyStrings offset relativo al inicio del paquete
        pkgWriter.writeInt32(5) // lastPublicKey
        pkgWriter.writeInt32(0) // typeIdOffset

        val typeStringsOffset = pkgWriter.size
        pkgWriter.writeBytes(typePoolBytes)

        val keyStringsOffset = pkgWriter.size
        pkgWriter.writeBytes(keyPoolBytes)

        // Tipo 1: string (app_name -> key index 0)
        pkgWriter.writeBytes(encodeTypeSpec(typeId = 1, entryFlags = intArrayOf(0)))
        pkgWriter.writeBytes(
            encodeTypeChunk(
                typeId = 1,
                density = 0,
                sdkVersion = 0,
                entries = listOf(0 to appNameIdx)
            )
        )

        // Tipo 2: mipmap (ic_launcher -> key 1, ic_launcher_round -> key 2)
        // 0x0100 = ACONFIGURATION_DENSITY, 0x1000 = ACONFIGURATION_VERSION
        pkgWriter.writeBytes(encodeTypeSpec(typeId = 2, entryFlags = intArrayOf(0x1100, 0x1100)))
        for ((i, spec) in DENSITY_CONFIGS.withIndex()) {
            pkgWriter.writeBytes(
                encodeTypeChunk(
                    typeId = 2,
                    density = spec.density,
                    sdkVersion = spec.sdkVersion,
                    entries = listOf(
                        1 to mipmapLauncherIndices[i],
                        2 to mipmapRoundIndices[i]
                    )
                )
            )
        }

        // Tipo 3: drawable (ic_launcher_bg -> key 3, ic_launcher_fg -> key 4)
        pkgWriter.writeBytes(encodeTypeSpec(typeId = 3, entryFlags = intArrayOf(0, 0)))
        pkgWriter.writeBytes(
            encodeTypeChunk(
                typeId = 3,
                density = 0,
                sdkVersion = 0,
                entries = listOf(
                    3 to bgDrawableIdx,
                    4 to fgDrawableIdx
                )
            )
        )

        val pkgBytes = pkgWriter.toByteArray()
        LittleEndianWriter.patchInt32(pkgBytes, pkgSizePos, pkgBytes.size)
        LittleEndianWriter.patchInt32(pkgBytes, typeStringsPos, typeStringsOffset)
        LittleEndianWriter.patchInt32(pkgBytes, keyStringsPos, keyStringsOffset)

        // Ensamblar ResTable raíz
        val tableWriter = LittleEndianWriter()
        tableWriter.writeUInt16(RES_TABLE_TYPE)
        tableWriter.writeUInt16(12) // headerSize
        val totalSizePos = tableWriter.size
        tableWriter.writeInt32(0)
        tableWriter.writeInt32(1) // packageCount
        tableWriter.writeBytes(globalPoolBytes)
        tableWriter.writeBytes(pkgBytes)

        val tableBytes = tableWriter.toByteArray()
        LittleEndianWriter.patchInt32(tableBytes, totalSizePos, tableBytes.size)
        return tableBytes
    }

    private fun encodeTypeSpec(typeId: Int, entryFlags: IntArray): ByteArray {
        val w = LittleEndianWriter()
        w.writeUInt16(RES_TABLE_TYPE_SPEC_TYPE)
        w.writeUInt16(16) // headerSize
        w.writeInt32(16 + entryFlags.size * 4)
        w.writeByte(typeId)
        w.writeByte(0) // res0
        w.writeUInt16(0) // res1
        w.writeInt32(entryFlags.size)
        for (flag in entryFlags) {
            w.writeInt32(flag)
        }
        return w.toByteArray()
    }

    private fun encodeTypeChunk(
        typeId: Int,
        density: Int,
        sdkVersion: Int,
        entries: List<Pair<Int, Int>>
    ): ByteArray {
        val headerSize = 20 + CONFIG_SIZE // 84 bytes
        val entriesStart = headerSize + entries.size * 4

        val w = LittleEndianWriter()
        w.writeUInt16(RES_TABLE_TYPE_TYPE)
        w.writeUInt16(headerSize)
        val sizePos = w.size
        w.writeInt32(0)
        w.writeByte(typeId)
        w.writeByte(0) // res0
        w.writeUInt16(0) // res1
        w.writeInt32(entries.size)
        w.writeInt32(entriesStart)

        // ResTable_config (64 bytes)
        w.writeInt32(CONFIG_SIZE) // offset 0..3: size
        w.writeInt32(0) // offset 4..7: imsi
        w.writeInt32(0) // offset 8..11: locale
        w.writeByte(0) // offset 12: orientation
        w.writeByte(0) // offset 13: touchscreen
        w.writeUInt16(density) // offset 14..15: density
        w.writeInt32(0) // offset 16..19: input
        w.writeInt32(0) // offset 20..23: screenSize
        w.writeUInt16(sdkVersion) // offset 24..25: sdkVersion
        w.writeUInt16(0) // offset 26..27: minorVersion
        w.writeZeroes(CONFIG_SIZE - 28)

        // Tabla de offsets de entradas (16 bytes cada entrada)
        for (i in entries.indices) {
            w.writeInt32(i * 16)
        }

        for ((keyIdx, stringPoolIdx) in entries) {
            // ResTable_entry (8 bytes)
            w.writeUInt16(8) // size
            w.writeUInt16(0) // flags
            w.writeInt32(keyIdx) // key string index
            // Res_value (8 bytes)
            w.writeUInt16(8) // size
            w.writeByte(0) // res0
            w.writeByte(TYPE_STRING)
            w.writeInt32(stringPoolIdx)
        }

        val bytes = w.toByteArray()
        LittleEndianWriter.patchInt32(bytes, sizePos, bytes.size)
        return bytes
    }

    private fun MutableList<String>.addAndIndex(value: String): Int {
        add(value)
        return size - 1
    }
}
