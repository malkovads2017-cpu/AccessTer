package ru.college.propusk.ui.passes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.college.propusk.domain.access.AccessPolicy
import ru.college.propusk.domain.model.Pass
import ru.college.propusk.domain.model.PassStatus
import ru.college.propusk.ui.components.EmptyState
import ru.college.propusk.ui.components.StatusChip
import ru.college.propusk.ui.maskDocument
import ru.college.propusk.ui.periodText
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassListScreen(
    viewModel: PassListViewModel,
    onOpen: (Long) -> Unit,
    onCreate: () -> Unit,
    onCheck: () -> Unit,
    onJournal: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val user = state.user
    val isGuard = user != null && AccessPolicy.canCheck(user)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(if (isGuard) "Все пропуска" else "Мои заявки")
                        if (user != null) {
                            Text(
                                "${user.role.title}: ${user.fullName}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    if (user != null && AccessPolicy.canViewJournal(user)) {
                        IconButton(onClick = onJournal) {
                            Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Журнал проходов")
                        }
                    }
                    IconButton(onClick = viewModel::logout) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Выйти")
                    }
                }
            )
        },
        floatingActionButton = {
            when {
                user != null && AccessPolicy.canCreate(user) -> ExtendedFloatingActionButton(
                    onClick = onCreate,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Новая заявка") },
                    modifier = Modifier.testTag("createPass")
                )
                isGuard -> ExtendedFloatingActionButton(
                    onClick = onCheck,
                    icon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
                    text = { Text("Проверить пропуск") },
                    modifier = Modifier.testTag("checkPass")
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text("Фамилия, номер, организация, авто") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Очистить")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("search")
            )
            StatusFilterRow(selected = filter, onSelect = viewModel::onFilterChange)
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    state.error != null -> EmptyState("Ошибка", state.error ?: "")
                    state.items.isEmpty() && state.totalCount == 0 && query.isBlank() -> EmptyState(
                        "Заявок пока нет",
                        if (isGuard) "Здесь появятся пропуска, оформленные сотрудниками"
                        else "Нажмите \"Новая заявка\", чтобы заказать пропуск посетителю"
                    )
                    state.items.isEmpty() -> EmptyState(
                        "Ничего не найдено",
                        "Измените строку поиска или фильтр по статусу"
                    )
                    else -> LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("passList")
                    ) {
                        items(state.items, key = { it.id }) { pass ->
                            PassCard(pass = pass, today = state.today, onClick = { onOpen(pass.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusFilterRow(selected: PassStatus?, onSelect: (PassStatus?) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 8.dp)
    ) {
        item {
            FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text("Все") })
        }
        items(PassStatus.entries.toList()) { status ->
            FilterChip(
                selected = selected == status,
                onClick = { onSelect(if (selected == status) null else status) },
                label = { Text(status.title) }
            )
        }
    }
}

@Composable
private fun PassCard(pass: Pass, today: LocalDate, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    pass.number,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(pass.statusOn(today))
            }
            Text(
                pass.visitorName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(pass.organization, style = MaterialTheme.typography.bodyMedium)
            Text(
                "${pass.periodText()}  •  ${pass.documentType.title} ${maskDocument(pass.documentNumber)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
