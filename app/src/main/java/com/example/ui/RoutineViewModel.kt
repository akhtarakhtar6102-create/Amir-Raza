package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.Routine
import com.example.data.model.RoutineCompletion
import com.example.data.repository.RoutineRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class RoutineViewModel(private val repository: RoutineRepository) : ViewModel() {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFormat = SimpleDateFormat("EEEE, MMM d", Locale.US)

    private val _selectedCalendar = MutableStateFlow(Calendar.getInstance())
    val selectedDateString: StateFlow<String> = _selectedCalendar
        .map { dateFormat.format(it.time) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, dateFormat.format(Calendar.getInstance().time))

    val selectedDateDisplay: StateFlow<String> = _selectedCalendar
        .map { 
            val today = Calendar.getInstance()
            val arg = it
            if (isSameDay(today, arg)) {
                "Today"
            } else {
                val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
                if (isSameDay(yesterday, arg)) {
                    "Yesterday"
                } else {
                    displayFormat.format(arg.time)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "Today")

    // All routines from database
    val routines: StateFlow<List<Routine>> = repository.allRoutines
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // All completions
    private val completions: StateFlow<List<RoutineCompletion>> = repository.allCompletions
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Initialize defaults if database is empty
    init {
        viewModelScope.launch {
            // Wait for database routines
            val currentRoutines = routines.first { true }
            if (currentRoutines.isEmpty()) {
                repository.prePopulateDefaultRoutines()
            }
        }
    }

    // Combine routines and completions for the selected date
    val dayRoutinesState: StateFlow<List<RoutineItemState>> = combine(
        routines,
        completions,
        selectedDateString
    ) { allRoutines, allCompletions, dateStr ->
        val activeCompletedIds = allCompletions
            .filter { it.dateString == dateStr }
            .map { it.routineId }
            .toSet()

        allRoutines.map { routine ->
            RoutineItemState(
                routine = routine,
                isCompleted = activeCompletedIds.contains(routine.id)
            )
        }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Calculate overall stats for the current date representing active enabled routines
    val completionProgress: StateFlow<Float> = dayRoutinesState
        .map { items ->
            val activeItems = items.filter { it.routine.isEnabled }
            if (activeItems.isEmpty()) 0f
            else {
                val completed = activeItems.count { it.isCompleted }
                completed.toFloat() / activeItems.size
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0f)

    // Calculate streak from ALL completions
    val currentStreak: StateFlow<Int> = completions
        .map { allCompletions ->
            calculateStreak(allCompletions)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun navigateDateBy(days: Int) {
        val newCal = Calendar.getInstance().apply {
            time = _selectedCalendar.value.time
            add(Calendar.DAY_OF_YEAR, days)
        }
        _selectedCalendar.value = newCal
    }

    fun toggleRoutineCompletion(routineId: Long) {
        val dateStr = selectedDateString.value
        val isCompleted = dayRoutinesState.value.find { it.routine.id == routineId }?.isCompleted ?: false
        viewModelScope.launch {
            if (isCompleted) {
                repository.removeCompletion(routineId, dateStr)
            } else {
                repository.insertCompletion(routineId, dateStr)
            }
        }
    }

    fun addRoutine(name: String, iconEmoji: String, category: String, scheduledTime: String) {
        viewModelScope.launch {
            val order = routines.value.size
            val newRoutine = Routine(
                name = name,
                iconEmoji = iconEmoji,
                category = category,
                scheduledTime = scheduledTime,
                orderIndex = order
            )
            repository.insertRoutine(newRoutine)
        }
    }

    fun updateRoutine(routine: Routine) {
        viewModelScope.launch {
            repository.updateRoutine(routine)
        }
    }

    fun deleteRoutine(routineId: Long) {
        viewModelScope.launch {
            repository.deleteRoutine(routineId)
        }
    }

    private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    private fun calculateStreak(allCompletions: List<RoutineCompletion>): Int {
        if (allCompletions.isEmpty()) return 0

        val activeDates = allCompletions
            .map { it.dateString }
            .distinct()
            .mapNotNull { parseDate(it) }
            .sorted()

        if (activeDates.isEmpty()) return 0

        val cleanToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val cleanYesterday = Calendar.getInstance().apply {
            time = cleanToday.time
            add(Calendar.DAY_OF_YEAR, -1)
        }

        val activeDateStrings = activeDates.map { dateFormat.format(it) }.toSet()

        var streak = 0
        val tempCal = Calendar.getInstance()
        tempCal.time = cleanToday.time

        val todayStr = dateFormat.format(tempCal.time)
        tempCal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterdayStr = dateFormat.format(tempCal.time)

        val currentCheckDate = when {
            activeDateStrings.contains(todayStr) -> cleanToday
            activeDateStrings.contains(yesterdayStr) -> cleanYesterday
            else -> return 0
        }

        tempCal.time = currentCheckDate.time
        while (true) {
            val checkStr = dateFormat.format(tempCal.time)
            if (activeDateStrings.contains(checkStr)) {
                streak++
                tempCal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        return streak
    }

    private fun parseDate(dateStr: String): Date? {
        return try {
            dateFormat.parse(dateStr)
        } catch (e: Exception) {
            null
        }
    }
}

data class RoutineItemState(
    val routine: Routine,
    val isCompleted: Boolean
)

class RoutineViewModelFactory(private val repository: RoutineRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RoutineViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return RoutineViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
