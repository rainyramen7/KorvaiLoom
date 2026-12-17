package com.korvailoom.app.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class CustomWeave(
    val id: String,
    val title: String,
    val snapshot: WovenSnapshot,
    val createdAtMillis: Long
)
