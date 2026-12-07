package ru.practice.passcontrol

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.practice.passcontrol.domain.PassStatus

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                var screen by remember { mutableStateOf("home") }
                Scaffold { padding ->
                    Column(Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Пропуск на территорию", style = MaterialTheme.typography.headlineSmall)
                        Text("Учебный прототип · Android / Kotlin")
                        Button(onClick = { screen = "employee" }, modifier = Modifier.fillMaxWidth()) { Text("Режим сотрудника") }
                        Button(onClick = { screen = "guard" }, modifier = Modifier.fillMaxWidth()) { Text("Режим охраны") }
                        when (screen) {
                            "employee" -> Text("Раздел сотрудника: создание заявки, список и QR-код.")
                            "guard" -> Text("Раздел охраны: сканирование и проверка пропуска.")
                            else -> Text("Выберите режим работы.")
                        }
                        Text("Статусы: ${PassStatus.values().joinToString()}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
