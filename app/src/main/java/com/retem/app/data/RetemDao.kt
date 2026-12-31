package com.retem.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RetemDao {

    @Query("SELECT * FROM billing_cycles WHERE isActive = 1 ORDER BY id DESC LIMIT 1")
    fun observeActiveCycle(): Flow<BillingCycleEntity?>

    @Query("SELECT * FROM billing_cycles WHERE isActive = 1 ORDER BY id DESC LIMIT 1")
    suspend fun getActiveCycle(): BillingCycleEntity?

    @Query("SELECT * FROM billing_cycles WHERE id = :id LIMIT 1")
    suspend fun getCycleById(id: Long): BillingCycleEntity?

    @Query("SELECT * FROM billing_cycles ORDER BY startDateMillis DESC")
    fun observeAllCycles(): Flow<List<BillingCycleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCycle(cycle: BillingCycleEntity): Long

    @Update
    suspend fun updateCycle(cycle: BillingCycleEntity)

    @Query("UPDATE billing_cycles SET isActive = 0 WHERE isActive = 1")
    suspend fun deactivateAllCycles()

    @Query("SELECT * FROM meter_readings WHERE cycleId = :cycleId ORDER BY recordedAtMillis ASC")
    fun observeReadingsForCycle(cycleId: Long): Flow<List<MeterReadingEntity>>

    @Query("SELECT * FROM meter_readings WHERE cycleId = :cycleId ORDER BY recordedAtMillis ASC")
    suspend fun getReadingsForCycle(cycleId: Long): List<MeterReadingEntity>

    @Query("SELECT * FROM meter_readings ORDER BY recordedAtMillis DESC")
    fun observeAllReadings(): Flow<List<MeterReadingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReading(reading: MeterReadingEntity): Long

    @Update
    suspend fun updateReading(reading: MeterReadingEntity)

    @Delete
    suspend fun deleteReading(reading: MeterReadingEntity)
}
