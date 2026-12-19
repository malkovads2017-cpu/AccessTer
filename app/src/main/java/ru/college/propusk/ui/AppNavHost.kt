package ru.college.propusk.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ru.college.propusk.di.AppContainer
import ru.college.propusk.domain.access.AccessPolicy
import ru.college.propusk.ui.check.CheckScreen
import ru.college.propusk.ui.check.CheckViewModel
import ru.college.propusk.ui.detail.PassDetailScreen
import ru.college.propusk.ui.detail.PassDetailViewModel
import ru.college.propusk.ui.edit.PassEditScreen
import ru.college.propusk.ui.edit.PassEditViewModel
import ru.college.propusk.ui.journal.JournalScreen
import ru.college.propusk.ui.journal.JournalViewModel
import ru.college.propusk.ui.login.LoginScreen
import ru.college.propusk.ui.login.LoginViewModel
import ru.college.propusk.ui.passes.PassListScreen
import ru.college.propusk.ui.passes.PassListViewModel

object Routes {
    const val LOGIN = "login"
    const val PASSES = "passes"
    const val DETAIL = "pass/{id}"
    const val EDIT = "edit?id={id}"
    const val CHECK = "check"
    const val JOURNAL = "journal"

    fun detail(id: Long) = "pass/$id"
    fun edit(id: Long?) = if (id == null) "edit" else "edit?id=$id"
}

@Composable
fun AppNavHost(container: AppContainer, navController: NavHostController = rememberNavController()) {
    val user by container.session.user.collectAsStateWithLifecycle()

    // Вход и выход переключают весь граф: после выхода назад вернуться нельзя.
    LaunchedEffect(user) {
        val target = if (user == null) Routes.LOGIN else Routes.PASSES
        if (navController.currentDestination?.route != target) {
            navController.navigate(target) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(navController = navController, startDestination = Routes.LOGIN) {
        composable(Routes.LOGIN) {
            val vm = appViewModel { LoginViewModel(container.authRepository, container.session) }
            LoginScreen(vm)
        }
        composable(Routes.PASSES) {
            val vm = appViewModel { PassListViewModel(container.passRepository, container.session, container.clock) }
            PassListScreen(
                viewModel = vm,
                onOpen = { navController.navigate(Routes.detail(it)) },
                onCreate = { navController.navigate(Routes.edit(null)) },
                onCheck = { navController.navigate(Routes.CHECK) },
                onJournal = { navController.navigate(Routes.JOURNAL) }
            )
        }
        composable(
            Routes.DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            val vm = appViewModel(key = "detail-$id") {
                PassDetailViewModel(
                    id, container.passRepository, container.session,
                    container.verifier, container.qrCodec, container.clock
                )
            }
            PassDetailScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate(Routes.edit(it)) }
            )
        }
        composable(
            Routes.EDIT,
            arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L })
        ) { entry ->
            val raw = entry.arguments?.getLong("id") ?: -1L
            val id = raw.takeIf { it > 0 }
            val vm = appViewModel(key = "edit-$raw") {
                PassEditViewModel(id, container.passRepository, container.session, container.clock)
            }
            PassEditScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onSaved = { savedId ->
                    navController.navigate(Routes.detail(savedId)) {
                        popUpTo(Routes.PASSES)
                    }
                }
            )
        }
        composable(Routes.CHECK) {
            val current = user
            if (current != null && AccessPolicy.canCheck(current)) {
                val vm = appViewModel {
                    CheckViewModel(container.verifier, container.passRepository, container.session)
                }
                CheckScreen(vm, onBack = { navController.popBackStack() })
            }
        }
        composable(Routes.JOURNAL) {
            val current = user
            if (current != null && AccessPolicy.canViewJournal(current)) {
                val vm = appViewModel { JournalViewModel(container.passRepository) }
                JournalScreen(vm, onBack = { navController.popBackStack() })
            }
        }
    }
}
