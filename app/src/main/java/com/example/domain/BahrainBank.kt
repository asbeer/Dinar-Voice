package com.example.domain

enum class BahrainBank(
    val id: String,
    val shortCode: String,
    val displayName: String,
    val arabicName: String,
    val senderTokens: List<String>,
    val bodyTokens: List<String>,
    val accentHex: Long
) {
    NBB(
        id = "NBB",
        shortCode = "NBB",
        displayName = "National Bank of Bahrain",
        arabicName = "بنك البحرين الوطني",
        senderTokens = listOf("NBB", "NBBSMS", "NBBALERT", "NBBBH", "NATBANKBH"),
        bodyTokens = listOf("national bank of bahrain", "nbb", "بنك البحرين الوطني"),
        accentHex = 0xFF8D0F24
    ),
    BBK(
        id = "BBK",
        shortCode = "BBK",
        displayName = "Bank of Bahrain and Kuwait",
        arabicName = "بنك البحرين والكويت",
        senderTokens = listOf("BBK", "BBKSMS", "BBKALERT", "BBKBH", "CREDIMAX"),
        bodyTokens = listOf("bank of bahrain and kuwait", "bbk", "بنك البحرين والكويت"),
        accentHex = 0xFF005596
    ),
    KFH_AUB(
        id = "KFH_AUB",
        shortCode = "KFH / AUB",
        displayName = "KFH Bahrain (AUB)",
        arabicName = "بيت التمويل الكويتي (الأهلي المتحد)",
        senderTokens = listOf("KFH", "KFHBH", "AUB", "AUBBH", "AUBSMS", "AHLIUNITED"),
        bodyTokens = listOf("kuwait finance house", "kfh", "ahli united", "aub", "بيت التمويل الكويتي", "بيتك", "الأهلي المتحد"),
        accentHex = 0xFF006B3F
    ),
    BISB(
        id = "BISB",
        shortCode = "BisB",
        displayName = "Bahrain Islamic Bank",
        arabicName = "بنك البحرين الإسلامي",
        senderTokens = listOf("BISB", "BISBSMS", "BISBBH"),
        bodyTokens = listOf("bahrain islamic bank", "bisb", "بنك البحرين الإسلامي"),
        accentHex = 0xFF1F4E79
    ),
    AL_SALAM(
        id = "AL_SALAM",
        shortCode = "Al Salam",
        displayName = "Al Salam Bank",
        arabicName = "مصرف السلام",
        senderTokens = listOf("ALSALAM", "ALSALAMBANK", "ASB", "ASBBH"),
        bodyTokens = listOf("al salam bank", "alsalam", "مصرف السلام"),
        accentHex = 0xFF7B5B2A
    ),
    ILA(
        id = "ILA",
        shortCode = "ila",
        displayName = "ila Bank",
        arabicName = "بنك إلى",
        senderTokens = listOf("ILA", "ILABANK", "ILABH"),
        bodyTokens = listOf("ila bank", "ilabank", "بنك إلى"),
        accentHex = 0xFF2B6CB0
    ),
    BENEFIT(
        id = "BENEFIT",
        shortCode = "BENEFIT",
        displayName = "BenefitPay / Fawri+",
        arabicName = "بنفت / فوري+",
        senderTokens = listOf("BENEFIT", "BENEFITPAY", "FAWRI", "FAWRIPLUS"),
        bodyTokens = listOf("benefitpay", "benefit pay", "fawri+", "fawri", "بنفت", "فوري+"),
        accentHex = 0xFFB91C1C
    ),
    ITHMAAR(
        id = "ITHMAAR",
        shortCode = "Ithmaar",
        displayName = "Ithmaar Bank",
        arabicName = "بنك الإثمار",
        senderTokens = listOf("ITHMAAR", "ITHMAARBK", "ITHMAARBH"),
        bodyTokens = listOf("ithmaar", "بنك الإثمار"),
        accentHex = 0xFF5B3A70
    ),
    KHALEEJI(
        id = "KHALEEJI",
        shortCode = "Khaleeji",
        displayName = "Khaleeji Bank",
        arabicName = "المصرف الخليجي",
        senderTokens = listOf("KHALEEJI", "KHCB", "KHALEEJIBANK"),
        bodyTokens = listOf("khaleeji", "khcb", "المصرف الخليجي"),
        accentHex = 0xFF285E61
    ),
    SCB(
        id = "SCB",
        shortCode = "SCB",
        displayName = "Standard Chartered BH",
        arabicName = "ستاندرد تشارترد",
        senderTokens = listOf("SCB", "SCBBH", "SCBALERT", "STANCHART"),
        bodyTokens = listOf("standard chartered", "scb", "ستاندرد تشارترد"),
        accentHex = 0xFF0072AA
    ),
    HSBC(
        id = "HSBC",
        shortCode = "HSBC",
        displayName = "HSBC Bahrain",
        arabicName = "HSBC البحرين",
        senderTokens = listOf("HSBC", "HSBCBH", "HSBCALERT"),
        bodyTokens = listOf("hsbc"),
        accentHex = 0xFFDB0011
    ),
    ARAB_BANK(
        id = "ARAB_BANK",
        shortCode = "Arab Bank",
        displayName = "Arab Bank Bahrain",
        arabicName = "البنك العربي",
        senderTokens = listOf("ARABBANK", "ARABBK", "ABBH"),
        bodyTokens = listOf("arab bank", "البنك العربي"),
        accentHex = 0xFF004B87
    ),
    CITI(
        id = "CITI",
        shortCode = "Citi",
        displayName = "Citibank Bahrain",
        arabicName = "سيتي بنك",
        senderTokens = listOf("CITI", "CITIBANK", "CITIBH", "CITIALERT"),
        bodyTokens = listOf("citibank", "citi ", "سيتي بنك"),
        accentHex = 0xFF003B70
    ),
    BDB(
        id = "BDB",
        shortCode = "BDB",
        displayName = "Bahrain Development Bank",
        arabicName = "بنك البحرين للتنمية",
        senderTokens = listOf("BDB", "BDBBH"),
        bodyTokens = listOf("bahrain development bank", "بنك البحرين للتنمية"),
        accentHex = 0xFF0F766E
    ),
    BEYON_STC(
        id = "BEYON_STC",
        shortCode = "Beyon / stc",
        displayName = "Beyon Money & stc pay",
        arabicName = "بيون موني و stc pay",
        senderTokens = listOf("BEYON", "BEYONMONEY", "STCPAY", "STCPAYBH"),
        bodyTokens = listOf("beyon money", "stc pay", "stcpay"),
        accentHex = 0xFF4F2D7F
    );

    companion object {
        val defaultEnabledIds: Set<String> = entries.map { it.id }.toSet()

        fun fromId(id: String): BahrainBank? = entries.firstOrNull { it.id == id }
    }
}
