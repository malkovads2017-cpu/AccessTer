package ru.college.propusk.domain.qr

import com.google.zxing.BinaryBitmap
import com.google.zxing.LuminanceSource
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Test

/** QR-код, построенный приложением, читается сканером ZXing. */
class QrMatrixRoundTripTest {

    private class MatrixSource(private val matrix: BitMatrix) :
        LuminanceSource(matrix.width, matrix.height) {

        override fun getRow(y: Int, row: ByteArray?): ByteArray {
            val out = if (row != null && row.size >= width) row else ByteArray(width)
            for (x in 0 until width) out[x] = if (matrix[x, y]) 0 else 255.toByte()
            return out
        }

        override fun getMatrix(): ByteArray {
            val out = ByteArray(width * height)
            for (y in 0 until height) for (x in 0 until width) {
                out[y * width + x] = if (matrix[x, y]) 0 else 255.toByte()
            }
            return out
        }
    }

    @Test
    fun generatedQr_isReadable() {
        val content = QrCodec("unit-test-key").encode(7, "0123456789abcdef0123456789abcdef")
        val matrix = QrMatrixFactory.create(content, 300)
        val bitmap = BinaryBitmap(HybridBinarizer(MatrixSource(matrix)))
        val decoded = QRCodeReader().decode(bitmap)
        assertEquals(content, decoded.text)
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptyContent_isRejected() {
        QrMatrixFactory.create("", 300)
    }
}
