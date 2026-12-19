package ru.college.propusk.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.college.propusk.domain.model.PassStatus
import ru.college.propusk.ui.asDateTime
import ru.college.propusk.ui.components.EmptyState
import ru.college.propusk.ui.components.InfoRow
import ru.college.propusk.ui.components.QrImage
import ru.college.propusk.ui.components.StatusChip
import ru.college.propusk.ui.periodText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassDetailScreen(
    viewModel: PassDetailViewModel,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val deleted by viewModel.deleted.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirm by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(deleted) { if (deleted) onBack() }
    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.pass?.number ?: "Пропуск") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        val pass = state.pass
        when {
            state.loading -> Column(
                Modifier.padding(padding).fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) { CircularProgressIndicator(Modifier.padding(32.dp)) }
            pass == null -> EmptyState("Пропуск недоступен", state.error ?: "", Modifier.padding(padding))
            else -> Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val status = pass.statusOn(state.today)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        StatusChip(status, Modifier.testTag("status"))
                        Text(
                            pass.visitorName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        Text(pass.periodText(), style = MaterialTheme.typography.bodyMedium)
                        val qr = state.qrContent
                        if (qr != null) {
                            QrImage(qr)
                            Text(
                                "Покажите код на посту охраны. Номер для ручной проверки: ${pass.number}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                "QR-код не показывается: пропуск ${status.title.lowercase()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        InfoRow("Организация", pass.organization)
                        InfoRow("Документ", "${pass.documentType.title}, ${pass.documentNumber}")
                        InfoRow("Цель визита", pass.purpose)
                        if (pass.vehicleNumber.isNotBlank()) InfoRow("Автомобиль", pass.vehicleNumber)
                        InfoRow("Пригласил", pass.ownerName)
                        InfoRow("Оформлен", pass.createdAt.asDateTime())
                    }
                }

                if (state.canCheck && (status == PassStatus.ACTIVE || status == PassStatus.INSIDE)) {
                    Button(
                        onClick = viewModel::registerGate,
                        modifier = Modifier.fillMaxWidth().testTag("gateButton")
                    ) { Text(if (status == PassStatus.INSIDE) "Отметить выход" else "Отметить вход") }
                }
                if (state.canEdit || state.canCancel || state.canDelete) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (state.canEdit) {
                            OutlinedButton(onClick = { onEdit(pass.id) }, modifier = Modifier.weight(1f)) {
                                Text("Изменить")
                            }
                        }
                        if (state.canCancel) {
                            OutlinedButton(onClick = { confirm = "cancel" }, modifier = Modifier.weight(1f)) {
                                Text("Аннулировать")
                            }
                        }
                        if (state.canDelete) {
                            OutlinedButton(onClick = { confirm = "delete" }, modifier = Modifier.weight(1f)) {
                                Text("Удалить")
                            }
                        }
                    }
                }

                Text("История", style = MaterialTheme.typography.titleMedium)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        if (state.events.isEmpty()) {
                            Text("Событий пока нет", style = MaterialTheme.typography.bodyMedium)
                        }
                        state.events.forEachIndexed { index, event ->
                            if (index > 0) HorizontalDivider()
                            Column(Modifier.padding(vertical = 6.dp)) {
                                Text(event.type.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "${event.timestamp.asDateTime()}, ${event.userName}" +
                                        if (event.comment.isNotBlank()) ". ${event.comment}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    when (confirm) {
        "cancel" -> ConfirmDialog(
            title = "Аннулировать пропуск?",
            text = "Посетитель не сможет пройти по этому QR-коду. Действие нельзя отменить.",
            onConfirm = { confirm = null; viewModel.cancelPass() },
            onDismiss = { confirm = null }
        )
        "delete" -> ConfirmDialog(
            title = "Удалить заявку?",
            text = "Заявка исчезнет из списка, запись об удалении останется в журнале.",
            onConfirm = { confirm = null; viewModel.deletePass() },
            onDismiss = { confirm = null }
        )
    }
}

@Composable
private fun ConfirmDialog(title: String, text: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Да") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}
