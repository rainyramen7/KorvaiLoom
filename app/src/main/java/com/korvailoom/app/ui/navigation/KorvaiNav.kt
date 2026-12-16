package com.korvailoom.app.ui.navigation

sealed interface KorvaiRoute {
    data object Home : KorvaiRoute
    data class SareeDetail(val sareeId: String) : KorvaiRoute
    data class Loom(val levelId: String) : KorvaiRoute
    data object PattuPetti : KorvaiRoute
}
