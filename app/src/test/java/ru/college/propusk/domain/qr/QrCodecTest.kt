package ru.college.propusk.domain.qr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QrCodecTest {

    private val codec = QrCodec("unit-test-key")
    private val token = "0123456789abcdef0123456789abcdef"

    @Test
    fun encodeThenDecode_returnsSameData() {
        val text = codec.encode(42, token)
        assertTrue(text.startsWith(QrCodec.PREFIX))
        assertEquals(QrDecodeResult.Valid(42, token), codec.decode(text))
    }

    @Test
    fun changedId_breaksSignature() {
        val text = codec.encode(42, token).replace("PRP1:42:", "PRP1:43:")
        assertEquals(QrDecodeResult.BadSignature, codec.decode(text))
    }

    @Test
    fun codeFromAnotherKey_isRejected() {
        val foreign = QrCodec("other-key").encode(42, token)
        assertEquals(QrDecodeResult.BadSignature, codec.decode(foreign))
    }

    @Test
    fun randomText_isMalformed() {
        assertEquals(QrDecodeResult.Malformed, codec.decode("https://example.com"))
        assertEquals(QrDecodeResult.Malformed, codec.decode("PRP1:42:short:abcd"))
        assertEquals(QrDecodeResult.Malformed, codec.decode("PRP1:0:$token:abcd"))
        assertEquals(QrDecodeResult.Malformed, codec.decode(""))
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptySecret_isNotAllowed() {
        QrCodec("")
    }
}
