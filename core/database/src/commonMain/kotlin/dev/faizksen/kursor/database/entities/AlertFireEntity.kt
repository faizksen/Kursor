package dev.faizksen.kursor.database.entities

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "alert_fire",
    indices = [Index(value = ["firedAt"])]
)
data class AlertFireEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ruleId: Long,
    val base: String,
    val quote: String,
    val direction: String,
    val threshold: String,
    val value: String,
    val firedAt: Long,
)
