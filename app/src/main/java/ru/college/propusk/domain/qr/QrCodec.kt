package ru.college.propusk.domain.qr

import ru.college.propusk.util.toHex
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

sealed interface QrDecodeResult {
    data class Valid(val passId: Long, val token: String) : QrDecodeResult
    data object Malformed : QrDecodeResult
    data object BadSignature : QrDecodeResult
}

/**
 * Содержимое QR-кода: PRP1:<id пропуска>:<токен>:<подпись>.
 * Подпись HMAC-SHA256 (первые 8 байт) не даёт подделать код,
 * поменяв в нём номер или токен вручную.
 */
class QrCodec(secret: String) {

    private val key: SecretKeySpec

    init {
        require(secret.isNotEmpty()) { "Ключ подписи QR не задан" }
        key = SecretKeySpec(secret.toByteArray(Charsets.UTF_8), ALGORITHM)
    }

    fun encode(passId: Long, token: String): String {
        val body = "$PREFIX$passId:$token"
        return "$body:${sign(body)}"
    }

    fun decode(text: String): QrDecodeResult {
        val value = text.trim()
        if (!value.startsWith(PREFIX)) return QrDecodeResult.Malformed
        val parts = value.removePrefix(PREFIX).split(':')
        if (parts.size != 3) return QrDecodeResult.Malformed
        val (idText, token, signature) = parts
        val id = idText.toLongOrNull()
        if (id == null || id <= 0 || !TOKEN_RE.matches(token)) return QrDecodeResult.Malformed
        val expected = sign("$PREFIX$idText:$token")
        val same = MessageDigest.isEqual(
            expected.toByteArray(Charsets.UTF_8),
            signature.lowercase().toByteArray(Charsets.UTF_8)
        )
        return if (same) QrDecodeResult.Valid(id, token) else QrDecodeResult.BadSignature
    }

    private fun sign(body: String): String {
        val mac = Mac.getInstance(ALGORITHM)
        mac.init(key)
        return mac.doFinal(body.toByteArray(Charsets.UTF_8)).copyOf(SIGNATURE_BYTES).toHex()
    }

    companion object {
        const val PREFIX = "PRP1:"
        private const val ALGORITHM = "HmacSHA256"
        private const val SIGNATURE_BYTES = 8
        private val TOKEN_RE = Regex("^[0-9a-f]{32}$")
    }
}
