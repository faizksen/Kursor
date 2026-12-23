package dev.faizksen.kursor.database.entities

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "alert_rule",
    foreignKeys = [
        ForeignKey(
            entity = WatchedPairEntity::class,
            parentColumns = ["id"],
            childColumns = ["watchedPairId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["watchedPairId"])]
)
data class AlertRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val watchedPairId: Long,
    val direction: String,
    val threshold: String,
    val enabled: Boolean,
    val pauseAfterFire: Boolean,
    val lastFiredAt: Long?,
)
