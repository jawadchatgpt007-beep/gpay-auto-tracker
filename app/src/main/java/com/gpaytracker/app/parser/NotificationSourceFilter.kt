package com.gpaytracker.app.parser

import java.util.Locale

/**
 * Strict allowlist for notification sources so chat apps (WhatsApp, Telegram, Instagram,
 * Messenger, Signal, etc.) can never trigger false expense entries like "I sent ₹500".
 */
object NotificationSourceFilter {

    val PAYMENT_PACKAGES: Map<String, String> = mapOf(
        "com.google.android.apps.nbu.paisa.user" to "GPay",
        "com.phonepe.app" to "PhonePe",
        "net.one97.paytm" to "Paytm",
        "in.org.npci.upiapp" to "BHIM",
        "in.amazon.mShop.android.shopping" to "Amazon Pay",
        "com.dreamplug.androidapp" to "CRED",
        "com.fampay.in" to "FamPay",
        "com.mobikwik_new" to "MobiKwik",
        "com.freecharge.android" to "Freecharge",
        "com.naviapp" to "Navi",
        "com.super.money" to "super.money",
        "com.slice" to "Slice",
        "in.indwealth" to "INDmoney",
        "com.bajajfinserv.bajajpay" to "Bajaj Pay"
    )

    val BANK_PACKAGES: Map<String, String> = mapOf(
        "com.snapwork.hdfc" to "HDFC",
        "com.csam.icici.bank.imobile" to "ICICI",
        "com.sbi.lotusintouch" to "SBI",
        "com.sbi.SBIFreedomPlus" to "SBI",
        "com.axis.mobile" to "Axis",
        "com.msf.kbank.mobile" to "Kotak",
        "com.kotak.bank.mobile" to "Kotak",
        "com.pnb.one" to "PNB",
        "com.Version1" to "PNB",
        "com.bob.mconnectplus" to "BOB",
        "com.canarabank.mobility" to "Canara",
        "com.idfcfirstbank.optimus" to "IDFC First",
        "com.fss.indus" to "IndusInd",
        "com.yesbank" to "Yes Bank",
        "com.unionbank.ecommerce.mobile.android" to "Union Bank",
        "com.fedmobile" to "Federal",
        "com.aubank.aumobile" to "AU Bank",
        "com.rblbank.mobank" to "RBL",
        "money.jupiter" to "Jupiter",
        "com.epifi.paisa" to "Fi",
        "com.onecardapp" to "OneCard"
    )

    val SMS_PACKAGES: Map<String, String> = mapOf(
        "com.google.android.apps.messaging" to "SMS",
        "com.samsung.android.messaging" to "SMS",
        "com.android.mms" to "SMS",
        "com.oneplus.mms" to "SMS",
        "com.miui.sms" to "SMS",
        "com.coloros.mms" to "SMS",
        "com.microsoft.android.smsorganizer" to "SMS",
        "com.truecaller" to "SMS"
    )

    private val BLOCKED_CHAT_PACKAGES: Set<String> = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "org.telegram.plus",
        "com.instagram.android",
        "com.facebook.orca",
        "com.facebook.katana",
        "org.thoughtcrime.securesms",
        "com.discord",
        "com.slack",
        "com.snapchat.android",
        "com.twitter.android",
        "com.google.android.apps.dynamite",
        "com.microsoft.teams",
        "com.linkedin.android"
    )

    enum class SourceKind {
        PAYMENT,
        BANK,
        SMS
    }

    data class AllowedSource(
        val label: String,
        val kind: SourceKind
    )

    /**
     * Returns an [AllowedSource] if [packageName] is an allowed payment, bank, or SMS app.
     * Returns null for chat apps, browsers, social apps, and unknown apps.
     */
    fun classify(packageName: String, includeBankAndSms: Boolean): AllowedSource? {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return null
        if (pkg in BLOCKED_CHAT_PACKAGES) return null

        PAYMENT_PACKAGES[pkg]?.let { return AllowedSource(it, SourceKind.PAYMENT) }
        if (!includeBankAndSms) return null

        BANK_PACKAGES[pkg]?.let { return AllowedSource(it, SourceKind.BANK) }
        SMS_PACKAGES[pkg]?.let { return AllowedSource(it, SourceKind.SMS) }

        return null
    }

    private val currencyRegex = Regex("""(?:₹|rs\.?|inr)\s*\d""", RegexOption.IGNORE_CASE)

    /**
     * Extra content guard for SMS messages (since SMS can contain personal texts too):
     * requires currency + bank/UPI wording.
     */
    fun looksLikeBankOrUpiAlert(text: String): Boolean {
        val lower = text.lowercase(Locale.ROOT)
        val hasCurrency = currencyRegex.containsMatchIn(text)
        val hasBankWord = lower.contains("debited") || lower.contains("credited") ||
            lower.contains("a/c") || lower.contains("acct") || lower.contains("upi") ||
            lower.contains("vpa") || lower.contains("avl bal") || lower.contains("ref no") ||
            lower.contains("utr")
        return hasCurrency && hasBankWord
    }
}
