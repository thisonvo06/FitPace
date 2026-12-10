package com.fitness.agent.ui.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fitness.agent.AppContainer
import com.fitness.agent.FitPaceApp
import com.fitness.agent.data.BodyPart
import com.fitness.agent.data.Equipment
import com.fitness.agent.data.ExerciseGuideCatalog
import com.fitness.agent.data.Source
import com.fitness.agent.data.entity.ExerciseLibrary
import com.fitness.agent.domain.TrainingCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class LibraryTab(val label: String) { FEATURED("精选"), ALL("全部动作"), COMMON("常用") }

data class ExerciseSection(val title: String, val items: List<ExerciseLibrary>)

data class LibraryUiState(
    val query: String = "",
    val groupIndex: Int = 0,
    /** null = 全部器械 */
    val equipment: String? = null,
    val favoritesOnly: Boolean = false,
    val tab: LibraryTab = LibraryTab.FEATURED,
    val groups: List<BodyPart.Group> = BodyPart.groups,
    val featured: List<ExerciseLibrary> = emptyList(),
    val sections: List<ExerciseSection> = emptyList(),
    val total: Int = 0,
    val allCount: Int = 0,
    val usage: Map<String, Int> = emptyMap(),
    val favorites: Set<String> = emptySet(),
    val searching: Boolean = false,
    val loading: Boolean = true,
) {
    val group: BodyPart.Group get() = groups.getOrElse(groupIndex) { groups.first() }
}

class ExerciseLibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val container: AppContainer = getApplication<FitPaceApp>().container

    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    private var raw: List<ExerciseLibrary> = emptyList()
    private var usage: Map<String, Int> = emptyMap()
    private var favorites: Set<String> = emptySet()

    init {
        reload()
    }

    fun reload() {
        viewModelScope.launch {
            raw = container.trainingRepository.exercises()
            usage = container.trainingRepository.exerciseUsage()
            favorites = FavoritesStore.names(getApplication())
            recompute()
        }
    }

    fun setQuery(value: String) {
        _uiState.value = _uiState.value.copy(query = value)
        recompute()
    }

    fun selectGroup(index: Int) {
        _uiState.value = _uiState.value.copy(groupIndex = index)
        recompute()
    }

    fun selectEquipment(equipment: String?) {
        _uiState.value = _uiState.value.copy(equipment = equipment, favoritesOnly = false)
        recompute()
    }

    fun selectFavorites() {
        _uiState.value = _uiState.value.copy(equipment = null, favoritesOnly = true)
        recompute()
    }

    fun selectTab(tab: LibraryTab) {
        _uiState.value = _uiState.value.copy(tab = tab)
        recompute()
    }

    fun toggleFavorite(name: String) {
        favorites = if (FavoritesStore.toggle(getApplication(), name)) {
            favorites + name
        } else {
            favorites - name
        }
        recompute()
    }

    fun randomExercise(): String? = raw.randomOrNull()?.name

    fun addExercise(name: String, bodyPart: String, equipment: String, restSecondsText: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val rest = restSecondsText.toIntOrNull()?.takeIf { it in 10..600 } ?: 90
        viewModelScope.launch {
            container.trainingRepository.addExercise(
                ExerciseLibrary(
                    name = trimmed,
                    category = TrainingCalculator.CATEGORY_COMPOUND,
                    defaultBodyweightKg = 60.0,
                    targetRestSeconds = rest,
                    kcalCoefficient = TrainingCalculator.DEFAULT_COMPOUND_COEFFICIENT,
                    source = Source.MANUAL,
                    bodyPart = bodyPart,
                    equipment = equipment,
                ),
            )
            reload()
        }
    }

    private fun recompute() {
        val state = _uiState.value
        val group = state.group
        val query = state.query.trim()
        val searching = query.isNotEmpty()

        var items = raw.toList()
        if (searching) {
            // 搜索是全局的：跨部位匹配中文名 / 英文名 / 别名 / 肌群 / 器械 / 动作模式
            items = items.filter { ExerciseGuideCatalog.matches(it.name, query) }
        } else if (group.part != BodyPart.ALL) {
            items = items.filter { it.bodyPart == group.part }
            if (group.subPart != null) items = items.filter { it.subBodyPart == group.subPart }
        }
        if (state.favoritesOnly) items = items.filter { favorites.contains(it.name) }
        state.equipment?.let { eq -> items = items.filter { it.equipment == eq } }

        val sections = when {
            state.tab == LibraryTab.COMMON ->
                listOf(ExerciseSection("按使用次数排序", items.sortedByDescending { usage[it.name] ?: 0 }))

            searching || group.part == BodyPart.ALL -> {
                val order = BodyPart.primaryParts
                items.groupBy { it.bodyPart }
                    .toList()
                    .sortedBy { (part, _) -> order.indexOf(part).let { i -> if (i < 0) 999 else i } }
                    .map { (part, list) -> ExerciseSection(part, list) }
            }

            else -> Equipment.ordered.mapNotNull { eq ->
                val groupItems = items.filter { it.equipment == eq }
                if (groupItems.isEmpty()) null else ExerciseSection(eq, groupItems)
            }
        }

        _uiState.value = state.copy(
            featured = if (state.tab == LibraryTab.FEATURED) items.filter { it.isFeatured }.take(8) else emptyList(),
            sections = sections,
            total = items.size,
            allCount = raw.size,
            usage = usage,
            favorites = favorites,
            searching = searching,
            loading = false,
        )
    }
}
