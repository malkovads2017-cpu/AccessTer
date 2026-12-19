package ru.college.propusk.ui.check

import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import ru.college.propusk.domain.check.CheckResult
import ru.college.propusk.domain.model.GateAction
import ru.college.propusk.ui.components.InfoRow
import ru.college.propusk.ui.periodText
import ru.college.propusk.ui.theme.StatusGreen
import ru.college.propusk.ui.theme.StatusRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckScreen(viewModel: CheckViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val hasCamera = remember {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }
    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val contents = result.contents
        if (contents == null) viewModel.showMessage("Сканирование отменено")
        else viewModel.checkScanned(contents)
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Проверка пропуска") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    if (!hasCamera) {
                        viewModel.showMessage("Камера недоступна. Введите номер пропуска вручную")
                    } else {
                        scanLauncher.launch(
                            ScanOptions()
                                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                .setPrompt("Наведите камеру на QR-код пропуска")
                                .setBeepEnabled(false)
                                .setOrientationLocked(false)
                        )
                    }
                },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) { Text("Сканировать QR-код") }

            Text("или введите номер пропуска", style = MaterialTheme.typography.bodyMedium)
            Row {
                OutlinedTextField(
                    value = state.input,
                    onValueChange = viewModel::onInputChange,
                    placeholder = { Text("П-2026-00001 или 1") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { viewModel.checkManual() }),
                    modifier = Modifier.weight(1f).testTag("manualInput")
                )
            }
            OutlinedButton(
                onClick = viewModel::checkManual,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().testTag("manualCheck")
            ) { Text("Проверить") }

            state.done?.let { ResultCard(ok = true, title = it, details = null) }
            when (val result = state.result) {
                is CheckResult.Allowed -> {
                    ResultCard(
                        ok = true,
                        title = if (result.action == GateAction.ENTRY) "Проход разрешён" else "Посетитель на территории",
                        details = result
                    )
                    Button(
                        onClick = viewModel::confirm,
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth().testTag("confirmGate")
                    ) { Text(if (result.action == GateAction.ENTRY) "Отметить вход" else "Отметить выход") }
                    OutlinedButton(onClick = viewModel::reset, modifier = Modifier.fillMaxWidth()) {
                        Text("Отмена")
                    }
                }
                is CheckResult.Denied -> {
                    ResultCard(ok = false, title = "Отказ: ${result.reason.message}", details = result)
                    OutlinedButton(onClick = viewModel::reset, modifier = Modifier.fillMaxWidth()) {
                        Text("Новая проверка")
                    }
                }
                null -> Unit
            }
        }
    }
}

@Composable
private fun ResultCard(ok: Boolean, title: String, details: CheckResult?) {
    val color: Color = if (ok) StatusGreen else StatusRed
    val pass = when (details) {
        is CheckResult.Allowed -> details.pass
        is CheckResult.Denied -> details.pass
        null -> null
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.10f)),
        modifier = Modifier.fillMaxWidth().testTag("checkResult")
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = color, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (pass != null) {
                InfoRow("Пропуск", pass.number)
                InfoRow("Посетитель", pass.visitorName)
                InfoRow("Документ", "${pass.documentType.title}, ${pass.documentNumber}")
                InfoRow("Организация", pass.organization)
                InfoRow("Срок", pass.periodText())
                if (pass.vehicleNumber.isNotBlank()) InfoRow("Автомобиль", pass.vehicleNumber)
                InfoRow("Пригласил", pass.ownerName)
            }
        }
    }
}
