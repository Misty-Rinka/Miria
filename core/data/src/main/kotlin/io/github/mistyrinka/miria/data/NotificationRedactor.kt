package io.github.mistyrinka.miria.data

import io.github.mistyrinka.miria.core.model.NotificationCategory
import java.time.Instant
import java.time.ZoneId

data class ExtractedNotificationAction(
    val title: String,
    val dueAtMs: Long?,
    val notes: String,
    val kind: String
)

object NotificationRedactor {

    private val bankingOrAuthKeywords = listOf(
        "bank", "wallet", "pay", "authenticator", "authy", "totp", "otp",
        "citibank", "hsbc", "chase", "cathaybk", "ctbc", "esunbank", "taishin",
        "fubon", "richart", "alipay", "wechatpay", "kakaopay", "toss"
    )

    private val otpTextRegex = Regex(
        """(?i)(verification\s*code|one[-\s]?time\s*(pass)?code|\botp\b|\b2fa\b|passcode|login\s*code|security\s*code|auth\s*code|驗證碼|验证码|動態密碼|动态密码|一次性密碼|安全碼|交易密碼|인증번호|인증코드|보안코드)"""
    )

    private val cardNumberRegex = Regex("""(?<!\d)(?:\d{4}[-\s]?){3}\d{4}(?!\d)|(?<!\d)\d{13,19}(?!\d)""")
    private val cvvRegex = Regex("""(?i)\b(cvv|cvc|cid)\s*[:#]?\s*\d{3,4}\b""")
    private val inlineCodeRegex = Regex("""(?i)((?:code|pin|碼|码|번호)\s*[:#：]?\s*)\d{4,8}\b""")

    private val packageKeywords = Regex(
        """(?i)(delivered|arrived|out for delivery|ready for pickup|pickup|parcel|package|courier|tracking|到貨|到货|取貨|取货|包裹|快遞|快递|已送達|已送达|超商|택배|배송|도착|수령)"""
    )
    private val appointmentKeywords = Regex(
        """(?i)(appointment|meeting|interview|reservation|check-in|flight|boarding|回診|回诊|預約|预约|面試|面试|會議|会议|訂位|订位|登機|登机|예약|진료|미팅|면접)"""
    )
    private val deadlineKeywords = Regex(
        """(?i)(due|deadline|expires|payment due|bill due|remind|繳費|缴费|截止|到期|期限|帳單|账单|마감|납부|기한)"""
    )

    fun isBankingOrOtpPackage(packageName: String): Boolean {
        val lower = packageName.lowercase()
        return bankingOrAuthKeywords.any { lower.contains(it) }
    }

    /** Returns true if this notification looks like an OTP / verification / banking code and MUST NOT be stored. */
    fun isOtpOrVerification(title: String, body: String, packageName: String = ""): Boolean {
        if (isBankingOrOtpPackage(packageName)) return true
        val combined = "$title $body"
        return otpTextRegex.containsMatchIn(combined)
    }

    /** Redacts card numbers, CVVs, and any stray code-like sequences before local storage. */
    fun redactSensitive(text: String): String {
        if (text.isBlank()) return ""
        var out = cardNumberRegex.replace(text, "[REDACTED_CARD]")
        out = cvvRegex.replace(out, "[REDACTED]")
        out = inlineCodeRegex.replace(out, "$1[REDACTED]")
        return out.trim()
    }

    fun classifyPackage(packageName: String): NotificationCategory {
        val p = packageName.lowercase()
        return when {
            listOf("whatsapp", "telegram", "line", "messenger", "discord", "slack", "signal", "kakao", "wechat", "tencent.mm", "messaging", "mms", "sms")
                .any { p.contains(it) } -> NotificationCategory.MESSAGING
            listOf("gmail", "outlook", "mail", "spark", "proton", "k9", "ymail")
                .any { p.contains(it) } -> NotificationCategory.EMAIL
            listOf("amazon", "shopee", "momo", "pchome", "uber", "foodpanda", "deliveroo", "fedex", "ups", "dhl", "sfexpress", "coupang", "baemin", "parcel", "track")
                .any { p.contains(it) } -> NotificationCategory.DELIVERY
            else -> NotificationCategory.OTHER
        }
    }

    /** Detects actionable packages, appointments, or deadlines in a notification for suggestion cards. */
    fun extractActionable(
        title: String,
        body: String,
        appLabel: String,
        postedAtMs: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): ExtractedNotificationAction? {
        val combined = listOf(title, body).filter { it.isNotBlank() }.joinToString(" · ")
        if (combined.isBlank()) return null

        val kind = when {
            packageKeywords.containsMatchIn(combined) -> "package"
            deadlineKeywords.containsMatchIn(combined) -> "deadline"
            appointmentKeywords.containsMatchIn(combined) -> "appointment"
            else -> return null
        }
        val refDate = Instant.ofEpochMilli(postedAtMs).atZone(zone).toLocalDate()
        val parsedDate = MemoryDateParser.extractDate(combined, refDate)
        val dueAtMs = parsedDate?.atTime(10, 0)?.atZone(zone)?.toInstant()?.toEpochMilli()
            ?: if (kind == "package") refDate.atTime(19, 0).atZone(zone).toInstant().toEpochMilli() else null

        val cleanTitle = (if (title.isNotBlank() && title.length <= 48) title else body.take(48)).trim()
        val prefix = if (appLabel.isNotBlank()) "[$appLabel] " else ""
        return ExtractedNotificationAction(
            title = (prefix + cleanTitle).take(80),
            dueAtMs = dueAtMs,
            notes = body.take(140),
            kind = kind
        )
    }
}
