package com.korvailoom.app.ui.navigation

import androidx.compose.runtime.Immutable

@Immutable
sealed interface KorvaiRoute {
    data object Home : KorvaiRoute
    data class SareeDetail(
        val sareeId: String,
        val startInFullSaree: Boolean = false
    ) : KorvaiRoute
    data class Loom(val levelId: String) : KorvaiRoute
    data object PattuPetti : KorvaiRoute
    data class FreeWeave(
        val editWeaveId: String? = null,
        val returnToPattuPetti: Boolean = false
    ) : KorvaiRoute
}
