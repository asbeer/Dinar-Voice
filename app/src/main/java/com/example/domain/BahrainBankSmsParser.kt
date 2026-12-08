package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode

enum class SpeechFormat(val label: String, val example: String) {
    DINARS_AND_FILS("Dinars & Fils", "25 Dinars and 500 Fils received"),
    DECIMAL_BHD("Decimal BHD", "25.500 Bahraini Dinars received"),
    ARABIC("Arabic", "تم استلام 25 دينار و 500 فلس")
}

enum class VoiceLanguage(val label: String) {
    AUTO("Auto (Match SMS)"),
    ENGLISH("English"),
    ARABIC("Arabic (العربية)")
}

sealed class SmsParseResult {
    data class CreditDetected(
        val bank: BahrainBank,
        val sender: String,
        val amountBhd: BigDecimal,
        val formattedAmount: String,
        val isArabicSms: Boolean,
        val rawSnippet: String
    ) : SmsParseResult()

    data class Ignored(val reason: String) : SmsParseResult()
}

object BahrainBankSmsParser {

    private val nonTransactionKeywords = listOf(
        "otp",
        "one time password",
        "one-time password",
        "verification code",
        "security code",
        "passcode",
        "activation code",
        "cvv",
        "declined",
        "unsuccessful",
        "failed",
        "insufficient funds",
        "insufficient balance",
        "payment due",
        "minimum payment",
        "statement is ready",
        "e-statement",
        "special offer",
        "apply now",
        "do not share",
        "never share",
        "رمز التحقق",
        "كلمة المرور المؤقتة",
        "الرمز السري",
        "رمز التفعيل",
        "لا تشارك",
        "مرفوض",
        "فشل العملية",
        "رصيد غير كاف"
    )

    private val debitKeywords = listOf(
        "debited",
        "debit ",
        "dr.",
        "withdrawn",
        "withdrawal",
        "atm withdrawal",
        "pos purchase",
        "purchase of",
        "purchase at",
        "purchased",
        "spent",
        "paid at",
        "paid to",
        "payment to",
        "transferred from",
        "transfer from",
        "sent to",
        "you sent",
        "you paid",
        "outgoing",
        "deducted",
        "charged",
        "card transaction at",
        "debit alert",
        "تم خصم",
        "خصم مبلغ",
        "مبلغ مخصوم",
        "تم سحب",
        "سحب نقدي",
        "عملية شراء",
        "شراء من",
        "شراء عبر",
        "تم دفع",
        "دفع مبلغ",
        "مشتريات",
        "حوالة صادرة"
    )

    private val creditKeywords = listOf(
        "credited",
        "credit alert",
        "cr. to",
        "cr to",
        "cr:",
        "has been credited",
        "was credited",
        "is credited",
        "amount credited",
        "received",
        "you have received",
        "you received",
        "deposited",
        "cash deposit",
        "cheque deposit",
        "inward transfer",
        "inward remittance",
        "fawri+ received",
        "fawri received",
        "refund of",
        "refunded",
        "cashback",
        "salary",
        "تم إيداع",
        "تم ايداع",
        "إيداع مبلغ",
        "ايداع مبلغ",
        "إيداع نقدي",
        "ايداع نقدي",
        "تم استلام",
        "استلام مبلغ",
        "استلمت",
        "قيد لحسابك",
        "تم قيد",
        "أضيف إلى حسابك",
        "اضيف الى حسابك",
        "تحويل وارد",
        "حوالة واردة",
        "مبلغ مستلم"
    )

    // Removes available/current balance segments so we never accidentally read account balance
    private val balanceClauseRegex = Regex(
        pattern = """(?i)(?:avl\.?\s*bal(?:ance)?|avail(?:able)?\s*bal(?:ance)?|current\s*bal(?:ance)?|new\s*bal(?:ance)?|closing\s*bal(?:ance)?|bal(?:ance)?|الرصيد(?:\s*(?:المتاح|الحالي|المتبقي))?)\s*[:=\-]?\s*(?:bhd|bd|د\.ب\.?|دينار)?\s*[0-9,]+(?:\.[0-9]{1,3})?\s*(?:bhd|bd|د\.ب\.?|دينار)?"""
    )

    // Anchored pattern: credit verb followed closely by optional currency and amount
    private val verbBeforeAmountRegex = Regex(
        pattern = """(?i)(?:credited|received|deposited|deposit|credit|refunded|refund|cashback|إيداع|ايداع|استلام|استلمت|قيد|وارد(?:ة)?)\s+(?:with|of|amount|by|to\s+your\s+account(?:\s+with)?|مبلغ)?\s*(?:bhd|bd|د\.ب\.?|دينار)?\s*([0-9][0-9,]*(?:\.[0-9]{1,3})?)\s*(?:bhd|bd|د\.ب\.?|دينار)?"""
    )

    // Anchored pattern: currency + amount followed closely by credit verb
    private val amountBeforeVerbRegex = Regex(
        pattern = """(?i)(?:bhd|bd|د\.ب\.?|دينار)?\s*([0-9][0-9,]*(?:\.[0-9]{1,3})?)\s*(?:bhd|bd|د\.ب\.?|دينار)\s+(?:has\s+been\s+|was\s+|is\s+|تم\s+)?(?:credited|received|deposited|refunded|إيداع|ايداع|قيد)"""
    )

    // Currency-tagged amount anywhere in cleaned body (without balance segment)
    private val currencyTaggedAmountRegex = Regex(
        pattern = """(?i)(?:(?:bhd|bd|د\.ب\.?|دينار)\s*([0-9][0-9,]*(?:\.[0-9]{1,3})?)|([0-9][0-9,]*(?:\.[0-9]{1,3})?)\s*(?:bhd|bd|د\.ب\.?|دينار))"""
    )

    private val arabicCharRegex = Regex("""[\u0600-\u06FF]""")

    fun parse(
        sender: String,
        body: String,
        enabledBankIds: Set<String> = BahrainBank.defaultEnabledIds
    ): SmsParseResult {
        val cleanSender = sender.trim()
        val normalizedBody = normalizeNumerals(body.trim())
        if (normalizedBody.isBlank()) {
            return SmsParseResult.Ignored("Empty SMS body")
        }

        val lowerBody = normalizedBody.lowercase()

        // 1. Immediately ignore OTPs, declined transactions, statements, promos
        if (nonTransactionKeywords.any { lowerBody.contains(it) }) {
            return SmsParseResult.Ignored("Filtered OTP / non-credit alert")
        }

        // 2. Match Bahrain bank or payment network
        val matchedBank = detectBahrainBank(cleanSender, lowerBody)
            ?: return SmsParseResult.Ignored("Not a recognized Bahrain bank")

        if (enabledBankIds.isNotEmpty() && matchedBank.id !in enabledBankIds) {
            return SmsParseResult.Ignored("${matchedBank.shortCode} is disabled in settings")
        }

        // 3. Reject debit / purchase / withdrawal / outgoing transfer messages
        val hasDebit = debitKeywords.any { lowerBody.contains(it) }
        val isRefundOrReversal = lowerBody.contains("refund") || lowerBody.contains("reversed back") || lowerBody.contains("استرداد")
        if (hasDebit && !isRefundOrReversal) {
            return SmsParseResult.Ignored("Debit or purchase transaction ignored")
        }

        // 4. Require explicit credit / received indicator
        val hasCredit = creditKeywords.any { lowerBody.contains(it) } ||
            hasDirectionalCredit(lowerBody)
        if (!hasCredit) {
            return SmsParseResult.Ignored("No received/credit confirmation found")
        }

        // 5. Extract only the transaction amount (strip balance clause first)
        val amount = extractReceivedAmount(normalizedBody)
            ?: return SmsParseResult.Ignored("Could not extract BHD received amount")

        if (amount <= BigDecimal.ZERO) {
            return SmsParseResult.Ignored("Amount must be greater than zero")
        }

        val scaled = amount.setScale(3, RoundingMode.HALF_UP)
        val isArabic = arabicCharRegex.containsMatchIn(body)

        return SmsParseResult.CreditDetected(
            bank = matchedBank,
            sender = cleanSender.ifBlank { matchedBank.shortCode },
            amountBhd = scaled,
            formattedAmount = formatBhdDisplay(scaled),
            isArabicSms = isArabic,
            rawSnippet = body.trim().take(160)
        )
    }

    private fun hasDirectionalCredit(lowerBody: String): Boolean {
        val hasBhdCurrency = lowerBody.contains("bhd") ||
            lowerBody.contains("bd ") ||
            lowerBody.contains(" bd") ||
            lowerBody.contains("د.ب") ||
            lowerBody.contains("دينار")
        val hasToYourAccount = lowerBody.contains("to your account") ||
            lowerBody.contains("to a/c") ||
            lowerBody.contains("إلى حسابك") ||
            lowerBody.contains("لحسابك")
        return hasBhdCurrency && hasToYourAccount
    }

    internal fun detectBahrainBank(sender: String, lowerBody: String): BahrainBank? {
        val alphaSender = sender.uppercase().replace(Regex("[^A-Z0-9]"), "")
        // Exact / prefix sender token match first (strongest signal)
        BahrainBank.entries.firstOrNull { bank ->
            bank.senderTokens.any { token ->
                alphaSender == token || (alphaSender.length >= 3 && alphaSender.contains(token))
            }
        }?.let { return it }

        // Body keyword match
        BahrainBank.entries.firstOrNull { bank ->
            bank.bodyTokens.any { token -> lowerBody.contains(token) }
        }?.let { return it }

        return null
    }

    internal fun extractReceivedAmount(normalizedBody: String): BigDecimal? {
        val withoutBalance = balanceClauseRegex.replace(normalizedBody, " ")

        // Priority 1: anchored right after credit verb ("Credited BHD 25.500", "تم إيداع 75.000 د.ب")
        verbBeforeAmountRegex.find(withoutBalance)?.groupValues?.getOrNull(1)?.let { raw ->
            parseDecimalSafe(raw)?.let { return it }
        }

        // Priority 2: amount right before credit verb ("BHD 25.500 has been credited")
        amountBeforeVerbRegex.find(withoutBalance)?.groupValues?.getOrNull(1)?.let { raw ->
            parseDecimalSafe(raw)?.let { return it }
        }

        // Priority 3: first BHD/BD/د.ب tagged amount after removing balance clauses
        currencyTaggedAmountRegex.find(withoutBalance)?.let { match ->
            val raw = match.groupValues[1].ifBlank { match.groupValues[2] }
            parseDecimalSafe(raw)?.let { return it }
        }

        return null
    }

    private fun parseDecimalSafe(raw: String): BigDecimal? {
        val cleaned = raw.replace(",", "").trim()
        return cleaned.toBigDecimalOrNull()
    }

    fun normalizeNumerals(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                '٫' -> sb.append('.')
                '،' -> sb.append(',')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatBhdDisplay(amount: BigDecimal): String {
        return String.format(java.util.Locale.US, "%,.3f", amount.setScale(3, RoundingMode.HALF_UP))
    }

    /**
     * Builds the spoken phrase containing ONLY the received amount (no bank name, no balance, no card digits).
     */
    fun buildSpokenText(
        amountBhd: BigDecimal,
        format: SpeechFormat,
        voiceLanguage: VoiceLanguage,
        isArabicSms: Boolean
    ): Pair<String, Boolean> {
        val scaled = amountBhd.setScale(3, RoundingMode.HALF_UP)
        val totalFils = scaled.movePointRight(3).toLong()
        val dinars = totalFils / 1000L
        val fils = (totalFils % 1000L).toInt()

        val useArabic = when (voiceLanguage) {
            VoiceLanguage.ARABIC -> true
            VoiceLanguage.ENGLISH -> false
            VoiceLanguage.AUTO -> format == SpeechFormat.ARABIC || isArabicSms
        }

        if (useArabic) {
            val phrase = when {
                dinars > 0 && fils > 0 -> "تم استلام $dinars دينار و $fils فلس"
                dinars > 0 -> "تم استلام $dinars دينار بحريني"
                else -> "تم استلام $fils فلس"
            }
            return phrase to true
        }

        val phrase = when (format) {
            SpeechFormat.DECIMAL_BHD -> {
                val amountStr = if (fils == 0) {
                    dinars.toString()
                } else {
                    String.format(java.util.Locale.US, "%d.%03d", dinars, fils)
                }
                val unit = if (dinars == 1L && fils == 0) "Bahraini Dinar" else "Bahraini Dinars"
                "$amountStr $unit received"
            }
            SpeechFormat.DINARS_AND_FILS, SpeechFormat.ARABIC -> {
                val dinarWord = if (dinars == 1L) "Dinar" else "Dinars"
                when {
                    dinars > 0 && fils > 0 -> "$dinars $dinarWord and $fils Fils received"
                    dinars > 0 -> "$dinars Bahraini $dinarWord received"
                    else -> "$fils Fils received"
                }
            }
        }
        return phrase to false
    }
}
