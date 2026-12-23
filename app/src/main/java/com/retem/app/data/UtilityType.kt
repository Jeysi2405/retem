package com.retem.app.data

enum class UtilityType(
    val displayName: String,
    val englishName: String,
    val unit: String
) {
    ELECTRICITY(
        displayName = "Kuryente",
        englishName = "Electricity",
        unit = "kWh"
    ),
    WATER(
        displayName = "Tubig",
        englishName = "Water",
        unit = "m³"
    )
}
