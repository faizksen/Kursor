package dev.faizksen.kursor.database.entities

import androidx.room3.Entity
import androidx.room3.Index
import dev.faizksen.kursor.database.consts.SourceIdColumn

@Entity(
    tableName = "rate",
    primaryKeys = [ "base", "quote", "date", "sourceId", "provider" ],
    indices = [
        Index(
            value = ["base", "quote", "provider", "date"],
            orders = [
                Index.Order.ASC,
                Index.Order.ASC,
                Index.Order.ASC,
                Index.Order.ASC,
            ],
        )
    ]
)
data class RateEntity(
    val base: String,
    val quote: String,
    val date: String,
    val sourceId: SourceIdColumn,
    val provider: String,
    val value: String,
    val fetchedAt: Long
)
