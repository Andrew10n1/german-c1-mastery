package com.example.data.backup

import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.text.Normalizer
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * javax.crypto only. AES-256-GCM with a key derived by PBKDF2-HMAC-SHA256.
 *
 * PBKDF2 is implemented here on top of [Mac] instead of SecretKeyFactory: the factory name
 * "PBKDF2WithHmacSHA256" exists only from API 26 (minSdk is 24), and providers disagree on how the
 * passphrase characters become bytes. This version always uses NFC-normalised UTF-8, so a file
 * written on one phone opens on any other.
 */
object BackupCrypto {

    const val ITERATIONS_DEFAULT = 200_000
    const val ITERATIONS_MAX = 5_000_000
    const val SALT_BYTES = 16
    const val IV_BYTES = 12
    private const val KEY_BYTES = 32
    private const val TAG_BITS = 128

    fun passphraseBytes(passphrase: String): ByteArray =
        Normalizer.normalize(passphrase, Normalizer.Form.NFC).toByteArray(Charsets.UTF_8)

    fun pbkdf2HmacSha256(password: ByteArray, salt: ByteArray, iterations: Int, keyBytes: Int): ByteArray {
        require(password.isNotEmpty()) { "empty passphrase" }
        require(iterations >= 1) { "iterations" }
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(password, "HmacSHA256"))
        val hashLen = mac.macLength
        val blocks = (keyBytes + hashLen - 1) / hashLen
        val out = ByteArray(keyBytes)
        for (block in 1..blocks) {
            mac.update(salt)
            mac.update(byteArrayOf((block ushr 24).toByte(), (block ushr 16).toByte(), (block ushr 8).toByte(), block.toByte()))
            var u = mac.doFinal()
            val t = u.copyOf()
            for (i in 2..iterations) {
                u = mac.doFinal(u)
                for (k in t.indices) t[k] = (t[k].toInt() xor u[k].toInt()).toByte()
            }
            val offset = (block - 1) * hashLen
            System.arraycopy(t, 0, out, offset, minOf(hashLen, keyBytes - offset))
        }
        return out
    }

    private fun key(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec =
        SecretKeySpec(pbkdf2HmacSha256(passphraseBytes(passphrase), salt, iterations, KEY_BYTES), "AES")

    fun encrypt(plain: ByteArray, passphrase: String, salt: ByteArray, iv: ByteArray, iterations: Int, aad: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key(passphrase, salt, iterations), GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(aad)
        return cipher.doFinal(plain)
    }

    /** Throws [GeneralSecurityException] when the passphrase is wrong or the data/header was altered. */
    fun decrypt(sealed: ByteArray, passphrase: String, salt: ByteArray, iv: ByteArray, iterations: Int, aad: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(passphrase, salt, iterations), GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(aad)
        return cipher.doFinal(sealed)
    }

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 0xff) }
}

/**
 * Standard Base64 (RFC 4648, with padding). java.util.Base64 needs API 26 and android.util.Base64
 * does not exist in plain JVM unit tests, so the codec lives here.
 */
object BackupBase64 {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    private val REVERSE = IntArray(128) { -1 }.also { table -> ALPHABET.forEachIndexed { i, c -> table[c.code] = i } }

    fun encode(data: ByteArray): String {
        val sb = StringBuilder((data.size + 2) / 3 * 4)
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xff
            val b1 = if (i + 1 < data.size) data[i + 1].toInt() and 0xff else 0
            val b2 = if (i + 2 < data.size) data[i + 2].toInt() and 0xff else 0
            sb.append(ALPHABET[b0 ushr 2])
            sb.append(ALPHABET[((b0 and 3) shl 4) or (b1 ushr 4)])
            sb.append(if (i + 1 < data.size) ALPHABET[((b1 and 15) shl 2) or (b2 ushr 6)] else '=')
            sb.append(if (i + 2 < data.size) ALPHABET[b2 and 63] else '=')
            i += 3
        }
        return sb.toString()
    }

    /** @throws IllegalArgumentException on anything that is not canonical padded Base64. */
    fun decode(text: String): ByteArray {
        require(text.length % 4 == 0) { "length" }
        if (text.isEmpty()) return ByteArray(0)
        val pad = when {
            text.endsWith("==") -> 2
            text.endsWith("=") -> 1
            else -> 0
        }
        val out = ByteArray(text.length / 4 * 3 - pad)
        var o = 0
        var i = 0
        while (i < text.length) {
            var acc = 0
            for (k in 0 until 4) {
                val c = text[i + k]
                val v = if (c == '=') {
                    require(i + k >= text.length - pad) { "padding" }
                    0
                } else {
                    require(c.code < 128 && REVERSE[c.code] >= 0) { "character" }
                    REVERSE[c.code]
                }
                acc = (acc shl 6) or v
            }
            if (o < out.size) out[o++] = (acc ushr 16).toByte()
            if (o < out.size) out[o++] = (acc ushr 8).toByte()
            if (o < out.size) out[o++] = acc.toByte()
            i += 4
        }
        return out
    }
}
