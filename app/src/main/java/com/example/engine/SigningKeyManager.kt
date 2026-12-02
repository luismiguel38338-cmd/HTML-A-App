package com.example.engine

import android.content.Context
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.math.BigInteger
import java.nio.charset.StandardCharsets
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Gestiona la clave privada de firma almacenada de forma privada en el dispositivo.
 * La genera la primera vez (RSA 2048 + certificado X.509 v3 autofirmado) y la reutiliza
 * siempre para que las futuras versiones de una misma app creada puedan actualizarse.
 */
object SigningKeyManager {

    private const val KEYSTORE_FILENAME = "lmproduce_signing.p12"
    private const val KEY_ALIAS = "lmproduce_htmlaapp"
    private val KEYSTORE_PASSWORD = charArrayOf('l', 'm', 'p', 'r', 'o', 'd', 'u', 'c', 'e', '_', '2', '0', '2', '6')

    data class SigningMaterial(
        val privateKey: PrivateKey,
        val certificate: X509Certificate
    )

    @Synchronized
    fun getOrCreateSigningMaterial(context: Context): SigningMaterial {
        val dir = File(context.filesDir, "keystore").apply { mkdirs() }
        val keystoreFile = File(dir, KEYSTORE_FILENAME)

        if (keystoreFile.exists()) {
            try {
                val ks = KeyStore.getInstance("PKCS12")
                FileInputStream(keystoreFile).use { fis ->
                    ks.load(fis, KEYSTORE_PASSWORD)
                }
                val key = ks.getKey(KEY_ALIAS, KEYSTORE_PASSWORD) as? PrivateKey
                val cert = ks.getCertificate(KEY_ALIAS) as? X509Certificate
                if (key != null && cert != null) {
                    return SigningMaterial(key, cert)
                }
            } catch (_: Exception) {
                // Si el keystore se corrompió, regenerarlo debajo
            }
        }

        val keyPairGenerator = KeyPairGenerator.getInstance("RSA")
        keyPairGenerator.initialize(2048, SecureRandom())
        val keyPair = keyPairGenerator.generateKeyPair()
        val cert = generateSelfSignedX509Certificate(keyPair)

        val ks = KeyStore.getInstance("PKCS12")
        ks.load(null, KEYSTORE_PASSWORD)
        ks.setKeyEntry(KEY_ALIAS, keyPair.private, KEYSTORE_PASSWORD, arrayOf(cert))
        FileOutputStream(keystoreFile).use { fos ->
            ks.store(fos, KEYSTORE_PASSWORD)
        }
        return SigningMaterial(keyPair.private, cert)
    }

    /**
     * Genera un certificado X.509 v3 DER firmado con SHA256withRSA usando solo APIs estándar de Java.
     */
    internal fun generateSelfSignedX509Certificate(keyPair: KeyPair): X509Certificate {
        val now = System.currentTimeMillis()
        val notBefore = Date(now - 24L * 60L * 60L * 1000L)
        val notAfter = Date(now + 25L * 365L * 24L * 60L * 60L * 1000L)
        val serial = BigInteger(64, SecureRandom()).abs().add(BigInteger.ONE)

        // OIDs DER
        val oidSha256WithRsa = derOid(intArrayOf(1, 2, 840, 113549, 1, 1, 11))
        val sigAlgId = derSequence(oidSha256WithRsa + derNull())

        val dn = derSequence(
            derSet(derSequence(derOid(intArrayOf(2, 5, 4, 3)) + derUtf8String("LM Produce"))),
            derSet(derSequence(derOid(intArrayOf(2, 5, 4, 10)) + derUtf8String("HTML A APP RD"))),
            derSet(derSequence(derOid(intArrayOf(2, 5, 4, 6)) + derPrintableString("DO")))
        )

        val validity = derSequence(derTime(notBefore), derTime(notAfter))
        val subjectPublicKeyInfo = keyPair.public.encoded
        val versionTag = derContextTag(0, derInteger(BigInteger.valueOf(2))) // v3

        val tbsCert = derSequence(
            versionTag,
            derInteger(serial),
            sigAlgId,
            dn,
            validity,
            dn,
            subjectPublicKeyInfo
        )

        val sig = Signature.getInstance("SHA256withRSA")
        sig.initSign(keyPair.private)
        sig.update(tbsCert)
        val signatureBytes = sig.sign()

        val fullCertDer = derSequence(
            tbsCert,
            sigAlgId,
            derBitString(signatureBytes)
        )

        val cf = CertificateFactory.getInstance("X.509")
        return cf.generateCertificate(ByteArrayInputStream(fullCertDer)) as X509Certificate
    }

    private fun derTag(tag: Int, content: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(tag)
        val len = content.size
        when {
            len < 128 -> out.write(len)
            len < 256 -> {
                out.write(0x81)
                out.write(len)
            }
            len < 65536 -> {
                out.write(0x82)
                out.write((len ushr 8) and 0xFF)
                out.write(len and 0xFF)
            }
            else -> {
                out.write(0x83)
                out.write((len ushr 16) and 0xFF)
                out.write((len ushr 8) and 0xFF)
                out.write(len and 0xFF)
            }
        }
        out.write(content)
        return out.toByteArray()
    }

    private fun derSequence(vararg parts: ByteArray): ByteArray {
        val combined = ByteArrayOutputStream()
        for (p in parts) combined.write(p)
        return derTag(0x30, combined.toByteArray())
    }

    private fun derSet(vararg parts: ByteArray): ByteArray {
        val combined = ByteArrayOutputStream()
        for (p in parts) combined.write(p)
        return derTag(0x31, combined.toByteArray())
    }

    private fun derContextTag(tagNum: Int, content: ByteArray): ByteArray =
        derTag(0xA0 or tagNum, content)

    private fun derNull(): ByteArray = byteArrayOf(0x05, 0x00)

    private fun derInteger(value: BigInteger): ByteArray = derTag(0x02, value.toByteArray())

    private fun derBitString(bytes: ByteArray): ByteArray {
        val content = ByteArray(bytes.size + 1)
        content[0] = 0 // 0 unused bits
        System.arraycopy(bytes, 0, content, 1, bytes.size)
        return derTag(0x03, content)
    }

    private fun derUtf8String(text: String): ByteArray =
        derTag(0x0C, text.toByteArray(StandardCharsets.UTF_8))

    private fun derPrintableString(text: String): ByteArray =
        derTag(0x13, text.toByteArray(StandardCharsets.US_ASCII))

    private fun derTime(date: Date): ByteArray {
        val fmt = SimpleDateFormat("yyyyMMddHHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return derTag(0x18, fmt.format(date).toByteArray(StandardCharsets.US_ASCII)) // GeneralizedTime
    }

    private fun derOid(arcs: IntArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(arcs[0] * 40 + arcs[1])
        for (i in 2 until arcs.size) {
            var v = arcs[i]
            val stack = IntArray(6)
            var len = 0
            do {
                stack[len++] = v and 0x7F
                v = v ushr 7
            } while (v > 0)
            for (j in len - 1 downTo 0) {
                val b = stack[j] or if (j > 0) 0x80 else 0
                out.write(b)
            }
        }
        return derTag(0x06, out.toByteArray())
    }
}
