package ru.college.propusk.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

@Composable
inline fun <reified VM : ViewModel> appViewModel(
    key: String? = null,
    crossinline create: () -> VM
): VM = viewModel(key = key, factory = viewModelFactory { initializer { create() } })

/** Понятный текст ошибки для пользователя. */
fun Throwable.userMessage(prefix: String): String {
    val details = message?.takeIf { it.isNotBlank() }
    return if (details == null) prefix else "$prefix: $details"
}
