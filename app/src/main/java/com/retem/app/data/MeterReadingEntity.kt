package com.retem.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "meter_readings",
    foreignKeys = [
        ForeignKey(
            entity = BillingCycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cycleId")]
)
data class MeterReadingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val cycleId: Long,
    val utilityType: String,
    val readingValue: Double,
    val recordedAtMillis: Long,
    val weekNumber: Int,
    val photoPath: String? = null,
    val note: String = "",
    val ocrRawText: String? = null
)
