package ru.college.propusk.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.college.propusk.domain.model.PassStatus
import ru.college.propusk.domain.qr.QrMatrixFactory
import ru.college.propusk.ui.theme.StatusBlue
import ru.college.propusk.ui.theme.StatusGray
import ru.college.propusk.ui.theme.StatusGreen
import ru.college.propusk.ui.theme.StatusOrange
import ru.college.propusk.ui.theme.StatusRed

fun statusColor(status: PassStatus): Color = when (status) {
    PassStatus.ACTIVE -> StatusGreen
    PassStatus.INSIDE -> StatusBlue
    PassStatus.COMPLETED -> StatusGray
    PassStatus.CANCELLED -> StatusRed
    PassStatus.EXPIRED -> StatusOrange
}

@Composable
fun StatusChip(status: PassStatus, modifier: Modifier = Modifier) {
    val color = statusColor(status)
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.12f),
        contentColor = color,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = status.title,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun EmptyState(title: String, hint: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(
            hint,
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            label,
            modifier = Modifier.weight(0.42f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(value, modifier = Modifier.weight(0.58f), style = MaterialTheme.typography.bodyMedium)
    }
}

private fun qrBitmap(content: String, sizePx: Int): Bitmap? = try {
    val matrix = QrMatrixFactory.create(content, sizePx)
    val pixels = IntArray(matrix.width * matrix.height) { i ->
        val x = i % matrix.width
        val y = i / matrix.width
        if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
    }
    Bitmap.createBitmap(pixels, matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
} catch (e: Exception) {
    null
}

@Composable
fun QrImage(content: String, size: Dp = 220.dp) {
    val bitmap = remember(content) { qrBitmap(content, 512) }
    if (bitmap == null) {
        Text(
            "Не удалось построить QR-код. Назовите охране номер пропуска.",
            color = MaterialTheme.colorScheme.error
        )
    } else {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "QR-код пропуска",
            filterQuality = FilterQuality.None,
            modifier = Modifier.size(size).testTag("qr")
        )
    }
}
