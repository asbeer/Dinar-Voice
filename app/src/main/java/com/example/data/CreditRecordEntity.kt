package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "credit_records")
data class CreditRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bankId: String,
    val bankShortName: String,
    val sender: String,
    val amountFils: Long,
    val formattedAmount: String,
    val spokenPhrase: String,
    val rawSnippet: String,
    val timestampMillis: Long,
    val isSimulated: Boolean = false,
    val dedupKey: String = ""
)
