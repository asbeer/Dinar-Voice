package com.example

import com.example.domain.BahrainBank
import com.example.domain.BahrainBankSmsParser
import com.example.domain.SmsParseResult
import com.example.domain.SpeechFormat
import com.example.domain.VoiceLanguage
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BahrainBankSmsParserTest {

    @Test
    fun `parses NBB credit and ignores available balance`() {
        val result = BahrainBankSmsParser.parse(
            sender = "NBB",
            body = "Dear Customer, your A/C *4821 has been credited with BHD 45.250 on 07/12/2026 via Fawri+. Avl Bal: BHD 1,420.750."
        )
        assertTrue(result is SmsParseResult.CreditDetected)
        val credit = result as SmsParseResult.CreditDetected
        assertEquals(BahrainBank.NBB, credit.bank)
        assertEquals(BigDecimal("45.250"), credit.amountBhd)
        assertEquals("45.250", credit.formattedAmount)
    }

    @Test
    fun `parses BenefitPay Fawri plus received amount`() {
        val result = BahrainBankSmsParser.parse(
            sender = "BENEFIT",
            body = "BenefitPay: You have received BHD 12.500 from Fatima Ali via Fawri+ to your BBK account."
        )
        assertTrue(result is SmsParseResult.CreditDetected)
        val credit = result as SmsParseResult.CreditDetected
        assertEquals(BahrainBank.BENEFIT, credit.bank)
        assertEquals(BigDecimal("12.500"), credit.amountBhd)
    }

    @Test
    fun `parses BBK BD deposit`() {
        val result = BahrainBankSmsParser.parse(
            sender = "BBK",
            body = "A/C XXX902 Credited BD 150.000 Salary. Available Balance BD 2,340.000."
        )
        assertTrue(result is SmsParseResult.CreditDetected)
        val credit = result as SmsParseResult.CreditDetected
        assertEquals(BahrainBank.BBK, credit.bank)
        assertEquals(BigDecimal("150.000"), credit.amountBhd)
    }

    @Test
    fun `parses Arabic KFH credit with Arabic numerals`() {
        val result = BahrainBankSmsParser.parse(
            sender = "KFH",
            body = "تم إيداع مبلغ ٧٥٫٥٠٠ د.ب في حسابك رقم *3310. الرصيد المتاح 890.250 د.ب"
        )
        assertTrue(result is SmsParseResult.CreditDetected)
        val credit = result as SmsParseResult.CreditDetected
        assertEquals(BahrainBank.KFH_AUB, credit.bank)
        assertEquals(BigDecimal("75.500"), credit.amountBhd)
        assertTrue(credit.isArabicSms)
    }

    @Test
    fun `ignores debit POS purchase`() {
        val result = BahrainBankSmsParser.parse(
            sender = "BBK",
            body = "POS purchase of BHD 18.400 at Carrefour City Centre using Card *5512. Avl Bal: BHD 410.000."
        )
        assertTrue(result is SmsParseResult.Ignored)
    }

    @Test
    fun `ignores outgoing Fawri transfer debit`() {
        val result = BahrainBankSmsParser.parse(
            sender = "NBB",
            body = "Your account *1234 has been debited with BHD 25.000 for Fawri+ transfer to Ali. Avl Bal BHD 500.000."
        )
        assertTrue(result is SmsParseResult.Ignored)
    }

    @Test
    fun `ignores OTP verification SMS`() {
        val result = BahrainBankSmsParser.parse(
            sender = "NBB",
            body = "Your NBB OTP is 482910 for BHD 25.000 payment. Do not share this code with anyone."
        )
        assertTrue(result is SmsParseResult.Ignored)
    }

    @Test
    fun `ignores Arabic debit SMS`() {
        val result = BahrainBankSmsParser.parse(
            sender = "BISB",
            body = "تم خصم مبلغ 14.000 د.ب من حسابك. الرصيد المتاح 210.000 د.ب"
        )
        assertTrue(result is SmsParseResult.Ignored)
    }

    @Test
    fun `ignores non bank SMS`() {
        val result = BahrainBankSmsParser.parse(
            sender = "BATELCO",
            body = "You received 10GB bonus data on your prepaid line."
        )
        assertTrue(result is SmsParseResult.Ignored)
    }

    @Test
    fun `ignores disabled bank`() {
        val enabledWithoutNbb = BahrainBank.defaultEnabledIds - BahrainBank.NBB.id
        val result = BahrainBankSmsParser.parse(
            sender = "NBB",
            body = "Your A/C has been credited with BHD 10.000.",
            enabledBankIds = enabledWithoutNbb
        )
        assertTrue(result is SmsParseResult.Ignored)
    }

    @Test
    fun `spoken phrase formats only received amount`() {
        val (dinarsAndFils, isArabic1) = BahrainBankSmsParser.buildSpokenText(
            amountBhd = BigDecimal("25.500"),
            format = SpeechFormat.DINARS_AND_FILS,
            voiceLanguage = VoiceLanguage.ENGLISH,
            isArabicSms = false
        )
        assertEquals("25 Dinars and 500 Fils received", dinarsAndFils)
        assertEquals(false, isArabic1)

        val (filsOnly, _) = BahrainBankSmsParser.buildSpokenText(
            amountBhd = BigDecimal("0.750"),
            format = SpeechFormat.DINARS_AND_FILS,
            voiceLanguage = VoiceLanguage.ENGLISH,
            isArabicSms = false
        )
        assertEquals("750 Fils received", filsOnly)

        val (wholeDinars, _) = BahrainBankSmsParser.buildSpokenText(
            amountBhd = BigDecimal("100.000"),
            format = SpeechFormat.DINARS_AND_FILS,
            voiceLanguage = VoiceLanguage.ENGLISH,
            isArabicSms = false
        )
        assertEquals("100 Bahraini Dinars received", wholeDinars)

        val (arabicPhrase, isArabic2) = BahrainBankSmsParser.buildSpokenText(
            amountBhd = BigDecimal("12.250"),
            format = SpeechFormat.DINARS_AND_FILS,
            voiceLanguage = VoiceLanguage.AUTO,
            isArabicSms = true
        )
        assertEquals("تم استلام 12 دينار و 250 فلس", arabicPhrase)
        assertEquals(true, isArabic2)
    }
}
