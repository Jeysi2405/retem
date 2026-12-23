package com.retem.app.data

enum class UtilityProvider(
    val displayName: String,
    val shortName: String,
    val utilityType: UtilityType,
    val officialSourceLabel: String,
    val officialSourceUrl: String,
    val rateAsOf: String,
    val description: String,
    val isTieredOfficial: Boolean
) {
    MERALCO(
        displayName = "Meralco (Metro Manila)",
        shortName = "Meralco",
        utilityType = UtilityType.ELECTRICITY,
        officialSourceLabel = "Meralco Official Rates Archive",
        officialSourceUrl = "https://www.meralco.com.ph/residential/billing-payment/understanding-your-bill/rates-archives",
        rateAsOf = "Dec 2026 Residential Benchmark",
        description = "Official ERC-approved Meralco residential overall rate (200 kWh benchmark: ₱15.5903/kWh). Editable anytime when Meralco posts monthly rate advisories.",
        isTieredOfficial = false
    ),
    CUSTOM_ELECTRICITY(
        displayName = "Custom / Submeter (Kuryente)",
        shortName = "Custom",
        utilityType = UtilityType.ELECTRICITY,
        officialSourceLabel = "Manual / Landlord Rate",
        officialSourceUrl = "",
        rateAsOf = "User-defined",
        description = "Flat rate per kWh with optional fixed monthly charge (ideal for apartment/condo submeters).",
        isTieredOfficial = false
    ),
    MAYNILAD(
        displayName = "Maynilad Water (West Zone)",
        shortName = "Maynilad",
        utilityType = UtilityType.WATER,
        officialSourceLabel = "Maynilad Official Tariff Schedule",
        officialSourceUrl = "https://www.mayniladwater.com.ph/",
        rateAsOf = "2026 MWSS-RO Approved Tariff",
        description = "Official MWSS residential tiered block tariff + 25% Environmental Charge + ₱1.50 Maintenance Service Charge + FCDA + 12% VAT.",
        isTieredOfficial = true
    ),
    MANILA_WATER(
        displayName = "Manila Water (East Zone)",
        shortName = "Manila Water",
        utilityType = UtilityType.WATER,
        officialSourceLabel = "Manila Water Official Bill Info",
        officialSourceUrl = "https://www.manilawater.com/customer/bill-information",
        rateAsOf = "2026 MWSS-RO Approved Tariff",
        description = "Official MWSS residential tiered block tariff + 30% Environmental Charge + ₱1.50 Maintenance Service Charge + FCDA + 12% VAT.",
        isTieredOfficial = true
    ),
    CUSTOM_WATER(
        displayName = "Custom / Submeter (Tubig)",
        shortName = "Custom",
        utilityType = UtilityType.WATER,
        officialSourceLabel = "Manual / Landlord Rate",
        officialSourceUrl = "",
        rateAsOf = "User-defined",
        description = "Flat rate per m³ with optional fixed monthly charge (ideal for apartment/condo submeters).",
        isTieredOfficial = false
    );

    companion object {
        fun electricityProviders(): List<UtilityProvider> =
            entries.filter { it.utilityType == UtilityType.ELECTRICITY }

        fun waterProviders(): List<UtilityProvider> =
            entries.filter { it.utilityType == UtilityType.WATER }

        fun fromName(name: String, fallback: UtilityProvider): UtilityProvider =
            entries.firstOrNull { it.name == name } ?: fallback
    }
}
