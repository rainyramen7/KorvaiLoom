package com.korvailoom.app.domain.model

enum class SilkColor(
    val code: Char,
    val displayName: String,
    val baseHex: Long,
    val highlightHex: Long,
    val shadowHex: Long,
    val isMetallic: Boolean = false
) {
    C(
        code = 'C',
        displayName = "Kumkum Crimson",
        baseHex = 0xFF96172E,
        highlightHex = 0xFFDC4C64,
        shadowHex = 0xFF520816
    ),
    P(
        code = 'P',
        displayName = "Mayil Peacock",
        baseHex = 0xFF0B5E66,
        highlightHex = 0xFF28A0AB,
        shadowHex = 0xFF043237
    ),
    T(
        code = 'T',
        displayName = "Haldi Turmeric",
        baseHex = 0xFFD69014,
        highlightHex = 0xFFFAD060,
        shadowHex = 0xFF7F5004
    ),
    Z(
        code = 'Z',
        displayName = "Pure Zari Gold",
        baseHex = 0xFFD6A332,
        highlightHex = 0xFFFFF5C4,
        shadowHex = 0xFF7C560B,
        isMetallic = true
    ),
    K(
        code = 'K',
        displayName = "Kanakambaram Coral",
        baseHex = 0xFFC4532D,
        highlightHex = 0xFFEE8A66,
        shadowHex = 0xFF6E2810
    ),
    I(
        code = 'I',
        displayName = "Neelam Indigo",
        baseHex = 0xFF253A6E,
        highlightHex = 0xFF5674B8,
        shadowHex = 0xFF111C3B
    ),
    E(
        code = 'E',
        displayName = "Pachai Emerald",
        baseHex = 0xFF1B6B46,
        highlightHex = 0xFF3DAA75,
        shadowHex = 0xFF0D3B25
    ),
    A(
        code = 'A',
        displayName = "Arakku Maroon",
        baseHex = 0xFF6E1423,
        highlightHex = 0xFFA83246,
        shadowHex = 0xFF3D0811
    ),
    V(
        code = 'V',
        displayName = "Vadamalli Magenta",
        baseHex = 0xFF8F1D5E,
        highlightHex = 0xFFCC4B93,
        shadowHex = 0xFF4E0B32
    ),
    B(
        code = 'B',
        displayName = "Kathiripoo Aubergine",
        baseHex = 0xFF4E2A63,
        highlightHex = 0xFF8554A1,
        shadowHex = 0xFF291336
    );

    companion object {
        fun fromCode(code: Char): SilkColor? = when (code) {
            'C' -> C
            'P' -> P
            'T' -> T
            'Z' -> Z
            'K' -> K
            'I' -> I
            'E' -> E
            'A' -> A
            'V' -> V
            'B' -> B
            else -> null
        }
    }
}
