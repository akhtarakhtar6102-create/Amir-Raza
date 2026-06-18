package com.example.data.dao

import androidx.room.*
import com.example.data.model.Routine
import com.example.data.model.RoutineCompletion
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routines ORDER BY orderIndex ASC, id ASC")
    fun getAllRoutines(): Flow<List<Routine>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: Routine): Long

    @Update
    suspend fun updateRoutine(routine: Routine)

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun deleteRoutineById(id: Long)

    @Query("SELECT * FROM routine_completions")
    fun getAllCompletions(): Flow<List<RoutineCompletion>>

    @Query("SELECT * FROM routine_completions WHERE dateString = :date")
    fun getCompletionsByDate(date: String): Flow<List<RoutineCompletion>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletion(completion: RoutineCompletion): Long

    @Query("DELETE FROM routine_completions WHERE routineId = :routineId AND dateString = :dateString")
    suspend fun deleteCompletion(routineId: Long, dateString: String)

    @Query("DELETE FROM routine_completions WHERE routineId = :routineId")
    suspend fun deleteCompletionsByRoutineId(routineId: Long)
}
