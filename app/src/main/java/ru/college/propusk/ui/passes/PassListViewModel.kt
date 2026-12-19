package ru.college.propusk.ui.passes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.college.propusk.data.PassRepository
import ru.college.propusk.data.SessionManager
import ru.college.propusk.domain.access.AccessPolicy
import ru.college.propusk.domain.model.Pass
import ru.college.propusk.domain.model.PassStatus
import ru.college.propusk.domain.model.User
import java.time.Clock
import java.time.LocalDate

data class PassListUiState(
    val loading: Boolean = true,
    val user: User? = null,
    val items: List<Pass> = emptyList(),
    val totalCount: Int = 0,
    val today: LocalDate = LocalDate.now(),
    val error: String? = null
)

class PassListViewModel(
    private val repository: PassRepository,
    private val session: SessionManager,
    private val clock: Clock
) : ViewModel() {

    val query = MutableStateFlow("")
    val filter = MutableStateFlow<PassStatus?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<PassListUiState> =
        combine(session.user, query, filter) { user, q, f -> Triple(user, q, f) }
            .flatMapLatest { (user, q, f) ->
                if (user == null) {
                    flowOf(PassListUiState(loading = false))
                } else {
                    val owner = if (AccessPolicy.canViewAll(user)) null else user.id
                    repository.observePasses(owner, q)
                        .map { list ->
                            val today = LocalDate.now(clock)
                            PassListUiState(
                                loading = false,
                                user = user,
                                items = if (f == null) list else list.filter { it.statusOn(today) == f },
                                totalCount = list.size,
                                today = today
                            )
                        }
                        .catch { e ->
                            emit(
                                PassListUiState(
                                    loading = false,
                                    user = user,
                                    error = "Не удалось загрузить список: ${e.message ?: "ошибка базы данных"}"
                                )
                            )
                        }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PassListUiState())

    fun onQueryChange(value: String) {
        query.value = value.take(50)
    }

    fun onFilterChange(status: PassStatus?) {
        filter.value = status
    }

    fun logout() {
        session.end()
    }
}
