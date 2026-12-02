package com.example.engine

/**
 * Codificador puro en Kotlin de XML binario de Android (AXML / ResXMLTree).
 * Genera `AndroidManifest.xml` y los archivos `<adaptive-icon>` en `res/mipmap-anydpi-v26/`.
 */
object AxmlEncoder {

    private const val RES_XML_TYPE = 0x0003
    private const val RES_XML_RESOURCE_MAP_TYPE = 0x0180
    private const val RES_XML_START_NAMESPACE_TYPE = 0x0100
    private const val RES_XML_END_NAMESPACE_TYPE = 0x0101
    private const val RES_XML_START_ELEMENT_TYPE = 0x0102
    private const val RES_XML_END_ELEMENT_TYPE = 0x0103

    private const val ANDROID_NS_URI = "http://schemas.android.com/apk/res/android"
    private const val ANDROID_PREFIX = "android"

    // IDs oficiales de atributos del framework Android (android.R.attr.*)
    private const val ATTR_THEME = 0x01010000
    private const val ATTR_LABEL = 0x01010001
    private const val ATTR_ICON = 0x01010002
    private const val ATTR_NAME = 0x01010003
    private const val ATTR_EXPORTED = 0x01010010
    private const val ATTR_CONFIG_CHANGES = 0x0101001f
    private const val ATTR_DRAWABLE = 0x01010199
    private const val ATTR_MIN_SDK = 0x0101020c
    private const val ATTR_VERSION_CODE = 0x0101021b
    private const val ATTR_VERSION_NAME = 0x0101021c
    private const val ATTR_TARGET_SDK = 0x01010270
    private const val ATTR_HARDWARE_ACCEL = 0x010102d3
    private const val ATTR_USES_CLEARTEXT = 0x010104ec
    private const val ATTR_ROUND_ICON = 0x0101052c

    private const val TYPE_REFERENCE = 0x01
    private const val TYPE_STRING = 0x03
    private const val TYPE_INT_DEC = 0x10
    private const val TYPE_INT_HEX = 0x11
    private const val TYPE_INT_BOOLEAN = 0x12

    private const val THEME_NO_TITLE_BAR = 0x01030006
    private const val THEME_NO_TITLE_BAR_FULLSCREEN = 0x01030007
    // orientation(0x0080) | keyboardHidden(0x0020) | screenSize(0x0400) | smallestScreenSize(0x0800)
    private const val CONFIG_CHANGES_MASK = 0x0CA0

    /**
     * Codifica el AndroidManifest.xml binario para la aplicación generada.
     */
    fun encodeManifest(
        packageName: String,
        fullscreen: Boolean,
        offlineOnly: Boolean,
        versionCode: Int = 1,
        versionName: String = "1.0"
    ): ByteArray {
        val builder = XmlDocumentBuilder()

        val manifestAttrs = listOf(
            XmlAttr(resId = ATTR_VERSION_CODE, name = "versionCode", ns = ANDROID_NS_URI, type = TYPE_INT_DEC, intData = versionCode.coerceAtLeast(1)),
            XmlAttr(resId = ATTR_VERSION_NAME, name = "versionName", ns = ANDROID_NS_URI, type = TYPE_STRING, strData = versionName),
            XmlAttr(resId = 0, name = "package", ns = null, type = TYPE_STRING, strData = packageName)
        )

        val usesSdkAttrs = listOf(
            XmlAttr(resId = ATTR_MIN_SDK, name = "minSdkVersion", ns = ANDROID_NS_URI, type = TYPE_INT_DEC, intData = 24),
            XmlAttr(resId = ATTR_TARGET_SDK, name = "targetSdkVersion", ns = ANDROID_NS_URI, type = TYPE_INT_DEC, intData = 34)
        )

        val appAttrs = listOf(
            XmlAttr(resId = ATTR_LABEL, name = "label", ns = ANDROID_NS_URI, type = TYPE_REFERENCE, intData = ArscEncoder.RES_STRING_APP_NAME),
            XmlAttr(resId = ATTR_ICON, name = "icon", ns = ANDROID_NS_URI, type = TYPE_REFERENCE, intData = ArscEncoder.RES_MIPMAP_IC_LAUNCHER),
            XmlAttr(resId = ATTR_HARDWARE_ACCEL, name = "hardwareAccelerated", ns = ANDROID_NS_URI, type = TYPE_INT_BOOLEAN, intData = -1),
            XmlAttr(resId = ATTR_USES_CLEARTEXT, name = "usesCleartextTraffic", ns = ANDROID_NS_URI, type = TYPE_INT_BOOLEAN, intData = -1),
            XmlAttr(resId = ATTR_ROUND_ICON, name = "roundIcon", ns = ANDROID_NS_URI, type = TYPE_REFERENCE, intData = ArscEncoder.RES_MIPMAP_IC_LAUNCHER_ROUND)
        )

        val activityTheme = if (fullscreen) THEME_NO_TITLE_BAR_FULLSCREEN else THEME_NO_TITLE_BAR
        val activityAttrs = listOf(
            XmlAttr(resId = ATTR_THEME, name = "theme", ns = ANDROID_NS_URI, type = TYPE_REFERENCE, intData = activityTheme),
            XmlAttr(resId = ATTR_LABEL, name = "label", ns = ANDROID_NS_URI, type = TYPE_REFERENCE, intData = ArscEncoder.RES_STRING_APP_NAME),
            XmlAttr(resId = ATTR_NAME, name = "name", ns = ANDROID_NS_URI, type = TYPE_STRING, strData = "com.lmproduce.shell.WebAppActivity"),
            XmlAttr(resId = ATTR_EXPORTED, name = "exported", ns = ANDROID_NS_URI, type = TYPE_INT_BOOLEAN, intData = -1),
            XmlAttr(resId = ATTR_CONFIG_CHANGES, name = "configChanges", ns = ANDROID_NS_URI, type = TYPE_INT_HEX, intData = CONFIG_CHANGES_MASK)
        )

        builder.startNamespace(ANDROID_PREFIX, ANDROID_NS_URI)
        builder.startElement("manifest", manifestAttrs)
        builder.startElement("uses-sdk", usesSdkAttrs)
        builder.endElement("uses-sdk")

        if (!offlineOnly) {
            builder.startElement(
                "uses-permission",
                listOf(
                    XmlAttr(
                        resId = ATTR_NAME,
                        name = "name",
                        ns = ANDROID_NS_URI,
                        type = TYPE_STRING,
                        strData = "android.permission.INTERNET"
                    )
                )
            )
            builder.endElement("uses-permission")
        }

        builder.startElement("application", appAttrs)
        builder.startElement("activity", activityAttrs)
        builder.startElement("intent-filter", emptyList())
        builder.startElement(
            "action",
            listOf(
                XmlAttr(
                    resId = ATTR_NAME,
                    name = "name",
                    ns = ANDROID_NS_URI,
                    type = TYPE_STRING,
                    strData = "android.intent.action.MAIN"
                )
            )
        )
        builder.endElement("action")
        builder.startElement(
            "category",
            listOf(
                XmlAttr(
                    resId = ATTR_NAME,
                    name = "name",
                    ns = ANDROID_NS_URI,
                    type = TYPE_STRING,
                    strData = "android.intent.category.LAUNCHER"
                )
            )
        )
        builder.endElement("category")
        builder.endElement("intent-filter")
        builder.endElement("activity")
        builder.endElement("application")
        builder.endElement("manifest")
        builder.endNamespace(ANDROID_PREFIX, ANDROID_NS_URI)

        return builder.build()
    }

    /**
     * Codifica el XML binario de icono adaptativo `<adaptive-icon>` para API 26+.
     */
    fun encodeAdaptiveIconXml(): ByteArray {
        val builder = XmlDocumentBuilder()
        builder.startNamespace(ANDROID_PREFIX, ANDROID_NS_URI)
        builder.startElement("adaptive-icon", emptyList())
        builder.startElement(
            "background",
            listOf(
                XmlAttr(
                    resId = ATTR_DRAWABLE,
                    name = "drawable",
                    ns = ANDROID_NS_URI,
                    type = TYPE_REFERENCE,
                    intData = ArscEncoder.RES_DRAWABLE_BG
                )
            )
        )
        builder.endElement("background")
        builder.startElement(
            "foreground",
            listOf(
                XmlAttr(
                    resId = ATTR_DRAWABLE,
                    name = "drawable",
                    ns = ANDROID_NS_URI,
                    type = TYPE_REFERENCE,
                    intData = ArscEncoder.RES_DRAWABLE_FG
                )
            )
        )
        builder.endElement("foreground")
        builder.endElement("adaptive-icon")
        builder.endNamespace(ANDROID_PREFIX, ANDROID_NS_URI)
        return builder.build()
    }

    private data class XmlAttr(
        val resId: Int,
        val name: String,
        val ns: String?,
        val type: Int,
        val intData: Int = 0,
        val strData: String? = null
    )

    private sealed interface XmlNode {
        data class StartNs(val prefix: String, val uri: String) : XmlNode
        data class EndNs(val prefix: String, val uri: String) : XmlNode
        data class StartTag(val tag: String, val attrs: List<XmlAttr>) : XmlNode
        data class EndTag(val tag: String) : XmlNode
    }

    private class XmlDocumentBuilder {
        private val nodes = mutableListOf<XmlNode>()
        private val resAttrMap = linkedMapOf<String, Int>()
        private val otherStrings = linkedSetOf<String>()

        fun startNamespace(prefix: String, uri: String) {
            otherStrings.add(prefix)
            otherStrings.add(uri)
            nodes.add(XmlNode.StartNs(prefix, uri))
        }

        fun endNamespace(prefix: String, uri: String) {
            nodes.add(XmlNode.EndNs(prefix, uri))
        }

        fun startElement(tag: String, attrs: List<XmlAttr>) {
            otherStrings.add(tag)
            for (attr in attrs) {
                if (attr.resId != 0) {
                    resAttrMap[attr.name] = attr.resId
                } else {
                    otherStrings.add(attr.name)
                }
                if (attr.ns != null) otherStrings.add(attr.ns)
                if (attr.strData != null) otherStrings.add(attr.strData)
            }
            nodes.add(XmlNode.StartTag(tag, attrs))
        }

        fun endElement(tag: String) {
            otherStrings.add(tag)
            nodes.add(XmlNode.EndTag(tag))
        }

        fun build(): ByteArray {
            // Ordenar atributos de recursos por resId ascendente para formar los primeros N strings del StringPool
            val sortedResAttrs = resAttrMap.entries.sortedBy { it.value }
            val stringList = mutableListOf<String>()
            val stringIndexMap = hashMapOf<String, Int>()
            val resIdList = mutableListOf<Int>()

            for ((attrName, resId) in sortedResAttrs) {
                stringIndexMap[attrName] = stringList.size
                stringList.add(attrName)
                resIdList.add(resId)
            }
            for (s in otherStrings) {
                if (!stringIndexMap.containsKey(s)) {
                    stringIndexMap[s] = stringList.size
                    stringList.add(s)
                }
            }

            fun idx(s: String?): Int = if (s == null) -1 else stringIndexMap.getValue(s)

            val stringPoolBytes = LittleEndianWriter.encodeStringPoolUtf16(stringList)

            // Bloque ResourceMap (0x0180)
            val resMapWriter = LittleEndianWriter()
            resMapWriter.writeUInt16(RES_XML_RESOURCE_MAP_TYPE)
            resMapWriter.writeUInt16(8)
            resMapWriter.writeInt32(8 + resIdList.size * 4)
            for (id in resIdList) {
                resMapWriter.writeInt32(id)
            }
            val resMapBytes = resMapWriter.toByteArray()

            // Cuerpo de nodos XML
            val body = LittleEndianWriter()
            var line = 1
            for (node in nodes) {
                when (node) {
                    is XmlNode.StartNs -> {
                        body.writeUInt16(RES_XML_START_NAMESPACE_TYPE)
                        body.writeUInt16(16)
                        body.writeInt32(24)
                        body.writeInt32(line++)
                        body.writeInt32(-1)
                        body.writeInt32(idx(node.prefix))
                        body.writeInt32(idx(node.uri))
                    }
                    is XmlNode.EndNs -> {
                        body.writeUInt16(RES_XML_END_NAMESPACE_TYPE)
                        body.writeUInt16(16)
                        body.writeInt32(24)
                        body.writeInt32(line++)
                        body.writeInt32(-1)
                        body.writeInt32(idx(node.prefix))
                        body.writeInt32(idx(node.uri))
                    }
                    is XmlNode.StartTag -> {
                        // AOSP ordena atributos con resId > 0 ascendentes primero y luego los sin resId
                        val sortedAttrs = node.attrs.sortedWith(
                            compareBy<XmlAttr> { if (it.resId == 0) Int.MAX_VALUE else it.resId }
                                .thenBy { it.name }
                        )
                        val chunkSize = 36 + sortedAttrs.size * 20
                        body.writeUInt16(RES_XML_START_ELEMENT_TYPE)
                        body.writeUInt16(16)
                        body.writeInt32(chunkSize)
                        body.writeInt32(line++)
                        body.writeInt32(-1) // comment
                        body.writeInt32(-1) // ns
                        body.writeInt32(idx(node.tag))
                        body.writeUInt16(20) // attributeStart
                        body.writeUInt16(20) // attributeSize
                        body.writeUInt16(sortedAttrs.size)
                        body.writeUInt16(0) // idIndex
                        body.writeUInt16(0) // classIndex
                        body.writeUInt16(0) // styleIndex

                        for (attr in sortedAttrs) {
                            body.writeInt32(idx(attr.ns))
                            body.writeInt32(idx(attr.name))
                            val rawIdx = if (attr.type == TYPE_STRING && attr.strData != null) idx(attr.strData) else -1
                            body.writeInt32(rawIdx)
                            body.writeUInt16(8) // Res_value size
                            body.writeByte(0) // res0
                            body.writeByte(attr.type)
                            val dataVal = if (attr.type == TYPE_STRING && attr.strData != null) rawIdx else attr.intData
                            body.writeInt32(dataVal)
                        }
                    }
                    is XmlNode.EndTag -> {
                        body.writeUInt16(RES_XML_END_ELEMENT_TYPE)
                        body.writeUInt16(16)
                        body.writeInt32(24)
                        body.writeInt32(line++)
                        body.writeInt32(-1)
                        body.writeInt32(-1)
                        body.writeInt32(idx(node.tag))
                    }
                }
            }

            val root = LittleEndianWriter()
            root.writeUInt16(RES_XML_TYPE)
            root.writeUInt16(8)
            val totalSizePos = root.size
            root.writeInt32(0)
            root.writeBytes(stringPoolBytes)
            root.writeBytes(resMapBytes)
            root.writeBytes(body.toByteArray())

            val bytes = root.toByteArray()
            LittleEndianWriter.patchInt32(bytes, totalSizePos, bytes.size)
            return bytes
        }
    }
}
