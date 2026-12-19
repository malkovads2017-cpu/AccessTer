package ru.college.propusk.ui.edit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.college.propusk.domain.model.DocumentType
import ru.college.propusk.domain.validation.Field
import ru.college.propusk.domain.validation.PassForm
import ru.college.propusk.domain.validation.PassValidator
import ru.college.propusk.ui.components.EmptyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassEditScreen(
    viewModel: PassEditViewModel,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.savedId) {
        state.savedId?.let(onSaved)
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
                title = { Text(if (state.isNew) "Новая заявка" else "Изменение заявки") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        when {
            state.loading -> Column(
                modifier = Modifier.padding(padding).fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) { CircularProgressIndicator(modifier = Modifier.padding(32.dp)) }
            state.blocked != null -> EmptyState(
                "Изменение недоступно",
                state.blocked ?: "",
                modifier = Modifier.padding(padding)
            )
            else -> PassFormContent(
                form = state.form,
                errors = state.errors,
                saving = state.saving,
                isNew = state.isNew,
                onEdit = viewModel::edit,
                onSave = viewModel::save,
                modifier = Modifier.padding(padding)
            )
        }
    }
}

@Composable
private fun PassFormContent(
    form: PassForm,
    errors: Map<Field, String>,
    saving: Boolean,
    isNew: Boolean,
    onEdit: (Field?, (PassForm) -> PassForm) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        SectionTitle("Посетитель")
        FormField("Фамилия *", form.lastName, errors[Field.LAST_NAME], "lastName", words = true) { v ->
            onEdit(Field.LAST_NAME) { it.copy(lastName = v) }
        }
        FormField("Имя *", form.firstName, errors[Field.FIRST_NAME], "firstName", words = true) { v ->
            onEdit(Field.FIRST_NAME) { it.copy(firstName = v) }
        }
        FormField("Отчество", form.middleName, errors[Field.MIDDLE_NAME], "middleName", words = true) { v ->
            onEdit(Field.MIDDLE_NAME) { it.copy(middleName = v) }
        }
        FormField("Организация *", form.organization, errors[Field.ORGANIZATION], "organization") { v ->
            onEdit(Field.ORGANIZATION) { it.copy(organization = v) }
        }

        SectionTitle("Документ, удостоверяющий личность")
        DocumentType.entries.forEach { type ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = form.documentType == type,
                        onClick = { onEdit(Field.DOCUMENT_NUMBER) { it.copy(documentType = type) } }
                    )
            ) {
                RadioButton(selected = form.documentType == type, onClick = null)
                Spacer(Modifier.width(8.dp))
                Text(type.title, style = MaterialTheme.typography.bodyMedium)
            }
        }
        FormField(
            "Серия и номер *", form.documentNumber, errors[Field.DOCUMENT_NUMBER], "documentNumber",
            keyboard = if (form.documentType == DocumentType.PASSPORT_RF) KeyboardType.Number else KeyboardType.Text
        ) { v -> onEdit(Field.DOCUMENT_NUMBER) { it.copy(documentNumber = v) } }

        SectionTitle("Визит")
        FormField("Цель визита *", form.purpose, errors[Field.PURPOSE], "purpose", singleLine = false) { v ->
            onEdit(Field.PURPOSE) { it.copy(purpose = v) }
        }
        Row {
            Column(modifier = Modifier.weight(1f)) {
                FormField(
                    "Действует с *", form.validFrom, errors[Field.VALID_FROM], "validFrom",
                    keyboard = KeyboardType.Number, hint = "ДД.ММ.ГГГГ"
                ) { v -> onEdit(Field.VALID_FROM) { it.copy(validFrom = v) } }
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                FormField(
                    "по *", form.validTo, errors[Field.VALID_TO], "validTo",
                    keyboard = KeyboardType.Number, hint = "ДД.ММ.ГГГГ"
                ) { v -> onEdit(Field.VALID_TO) { it.copy(validTo = v) } }
            }
        }
        FormField(
            "Госномер автомобиля", form.vehicleNumber, errors[Field.VEHICLE_NUMBER], "vehicleNumber",
            hint = "А123ВС77, если посетитель на машине"
        ) { v -> onEdit(Field.VEHICLE_NUMBER) { it.copy(vehicleNumber = v) } }

        Text(
            "* обязательные поля. Срок пропуска до ${PassValidator.MAX_PERIOD_DAYS} дней.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
        Button(
            onClick = onSave,
            enabled = !saving,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
                .height(48.dp)
                .testTag("savePass")
        ) {
            Text(if (isNew) "Оформить пропуск" else "Сохранить изменения")
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
    )
}

@Composable
private fun FormField(
    label: String,
    value: String,
    error: String?,
    tag: String,
    singleLine: Boolean = true,
    words: Boolean = false,
    keyboard: KeyboardType = KeyboardType.Text,
    hint: String? = null,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = {
            when {
                error != null -> Text(error)
                hint != null -> Text(hint)
            }
        },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        keyboardOptions = KeyboardOptions(
            capitalization = if (words) KeyboardCapitalization.Words else KeyboardCapitalization.Sentences,
            keyboardType = keyboard
        ),
        modifier = Modifier.fillMaxWidth().testTag(tag)
    )
}
