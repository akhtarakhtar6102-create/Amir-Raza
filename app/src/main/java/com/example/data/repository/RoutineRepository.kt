package com.example.data.repository

import com.example.data.dao.RoutineDao
import com.example.data.model.Routine
import com.example.data.model.RoutineCompletion
import kotlinx.coroutines.flow.Flow

class RoutineRepository(private val routineDao: RoutineDao) {
    val allRoutines: Flow<List<Routine>> = routineDao.getAllRoutines()
    val allCompletions: Flow<List<RoutineCompletion>> = routineDao.getAllCompletions()

    suspend fun insertRoutine(routine: Routine): Long {
        return routineDao.insertRoutine(routine)
    }

    suspend fun updateRoutine(routine: Routine) {
        routineDao.updateRoutine(routine)
    }

    suspend fun deleteRoutine(id: Long) {
        routineDao.deleteRoutineById(id)
        routineDao.deleteCompletionsByRoutineId(id)
    }

    suspend fun insertCompletion(routineId: Long, dateString: String) {
        routineDao.insertCompletion(RoutineCompletion(routineId = routineId, dateString = dateString))
    }

    suspend fun removeCompletion(routineId: Long, dateString: String) {
        routineDao.deleteCompletion(routineId, dateString)
    }

    suspend fun prePopulateDefaultRoutines() {
        val defaults = listOf(
            Routine(name = "Morning Stretch & Breathing", iconEmoji = "🧘", category = "MORNING", scheduledTime = "07:00 AM", orderIndex = 0),
            Routine(name = "Hydrate (500ml Water)", iconEmoji = "💧", category = "MORNING", scheduledTime = "07:15 AM", orderIndex = 1),
            Routine(name = "Plan Daily Goals", iconEmoji = "✍️", category = "MORNING", scheduledTime = "08:00 AM", orderIndex = 2),
            Routine(name = "Healthy Balanced Lunch", iconEmoji = "🥗", category = "AFTERNOON", scheduledTime = "01:00 PM", orderIndex = 3),
            Routine(name = "Mid-Day Walk & Refresh", iconEmoji = "🚶", category = "AFTERNOON", scheduledTime = "03:00 PM", orderIndex = 4),
            Routine(name = "Read 10 Pages of a Book", iconEmoji = "📚", category = "EVENING", scheduledTime = "08:30 PM", orderIndex = 5),
            Routine(name = "Unwind & Digital Detox", iconEmoji = "📵", category = "EVENING", scheduledTime = "10:00 PM", orderIndex = 6)
        )
        for (routine in defaults) {
            routineDao.insertRoutine(routine)
        }
    }
}
