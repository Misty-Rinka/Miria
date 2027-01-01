package io.github.mistyrinka.miria.data

import io.github.mistyrinka.miria.core.model.NotificationCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class NotificationRedactorTest {

    @Test
    fun rejectsOtpVerificationAndBankingNotifications() {
        assertTrue(NotificationRedactor.isOtpOrVerification("登入驗證碼", "您的驗證碼是 482910，請於 5 分鐘內輸入"))
        assertTrue(NotificationRedactor.isOtpOrVerification("Security Alert", "Your one-time passcode is 993102"))
        assertTrue(NotificationRedactor.isOtpOrVerification("인증", "본인확인 인증번호 [123456]"))
        assertTrue(NotificationRedactor.isOtpOrVerification("Balance update", "You spent $20", "com.cathaybk.mobile"))
        assertTrue(NotificationRedactor.isBankingOrOtpPackage("com.google.android.apps.authenticator2"))
        assertFalse(NotificationRedactor.isOtpOrVerification("Shopee", "您的包裹已送達超商門市，請於 1月5日前取貨", "com.shopee.tw"))
    }

    @Test
    fun redactsCardNumbersCvvAndStrayCodes() {
        val raw = "Card 4532-1234-5678-9012 charged, CVV: 123, pickup code: 8821"
        val cleaned = NotificationRedactor.redactSensitive(raw)
        assertFalse(cleaned.contains("4532"))
        assertFalse(cleaned.contains("9012"))
        assertFalse(cleaned.contains("123"))
        assertFalse(cleaned.contains("8821"))
        assertTrue(cleaned.contains("[REDACTED_CARD]"))
        assertTrue(cleaned.contains("[REDACTED]"))
    }

    @Test
    fun extractsPackagesDeadlinesAndAppointments() {
        val zone = ZoneId.of("Asia/Taipei")
        val nowMs = ZonedDateTime.of(2027, 1, 2, 11, 0, 0, 0, zone).toInstant().toEpochMilli()

        val pkg = NotificationRedactor.extractActionable("包裹已送達", "您的包裹已送達 7-11 中山門市，請於 1月5日前取貨", "Shopee", nowMs, zone)
        assertNotNull(pkg)
        assertEquals("package", pkg!!.kind)
        assertTrue(pkg.title.contains("Shopee"))

        val bill = NotificationRedactor.extractActionable("電費帳單到期提醒", "本期帳單繳費截止日為 2027-01-08", "Gmail", nowMs, zone)
        assertNotNull(bill)
        assertEquals("deadline", bill!!.kind)
        assertNotNull(bill.dueAtMs)

        val casual = NotificationRedactor.extractActionable("Alex", "晚點要不要吃拉麵？", "LINE", nowMs, zone)
        assertNull(casual)
        assertEquals(NotificationCategory.MESSAGING, NotificationRedactor.classifyPackage("jp.naver.line.android"))
    }
}
