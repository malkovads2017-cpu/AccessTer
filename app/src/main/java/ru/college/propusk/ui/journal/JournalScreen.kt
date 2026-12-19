package ru.college.propusk.ui.journal

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import ru.college.propusk.data.PassRepository
import ru.college.propusk.domain.model.EventType
import ru.college.propusk.domain.model.PassEvent
import ru.college.propusk.ui.asDateTime
import ru.college.propusk.ui.components.EmptyState
import ru.college.propusk.ui.theme.StatusBlue
import ru.college.propusk.ui.theme.StatusGreen
import ru.college.propusk.ui.theme.StatusRed

class JournalViewModel(repository: PassRepository) : ViewModel() {
    val events: StateFlow<List<PassEvent>?> = repository.observeJournal(LIMIT)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    companion object {
        const val LIMIT = 200
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalScreen(viewModel: JournalViewModel, onBack: () -> Unit) {
    val events by viewModel.events.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Журнал событий") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { padding ->
        val list = events
        when {
            list == null -> Unit
            list.isEmpty() -> EmptyState("Журнал пуст", "События появятся после оформления и проверки пропусков", Modifier.padding(padding))
            else -> LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                items(list, key = { it.id }) { event ->
                    JournalRow(event)
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun JournalRow(event: PassEvent) {
    val color = when (event.type) {
        EventType.ENTRY -> StatusGreen
        EventType.EXIT -> StatusBlue
        EventType.DENIED, EventType.CANCELLED, EventType.DELETED -> StatusRed
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row {
            Text(event.type.title, color = color, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(event.timestamp.asDateTime(), style = MaterialTheme.typography.bodySmall)
        }
        Text(
            "${event.passNumber}, ${event.userName}" + if (event.comment.isNotBlank()) ". ${event.comment}" else "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
