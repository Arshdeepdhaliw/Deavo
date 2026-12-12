package com.example

import com.example.domain.service.ContactPrivacyGuard
import com.example.domain.service.EscrowCalculator
import com.example.domain.service.GeoDistanceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MadadgarBusinessLogicTest {

    @Test
    fun `calculates default 15 percent commission and 18 percent GST on commission accurately`() {
        // Gross = Rs 1,000 (100,000 paise)
        // Commission 15% = Rs 150 (15,000 paise)
        // GST 18% on Rs 150 = Rs 27 (2,700 paise)
        // Worker net = Rs 823 (82,300 paise)
        val split = EscrowCalculator.calculateSplit(
            grossAmountPaise = 100_000L,
            commissionRateBps = 1500,
            gstOnCommissionBps = 1800
        )
        assertEquals(15_000L, split.commissionPaise)
        assertEquals(2_700L, split.gstOnCommissionPaise)
        assertEquals(82_300L, split.workerNetPaise)
        assertEquals(
            split.grossAmountPaise,
            split.commissionPaise + split.gstOnCommissionPaise + split.workerNetPaise
        )
    }

    @Test
    fun `calculates custom admin commission rate accurately`() {
        // Gross = Rs 2,000 (200,000 paise), Commission = 10% (1000 bps) -> Rs 200, GST 18% -> Rs 36
        val split = EscrowCalculator.calculateSplit(
            grossAmountPaise = 200_000L,
            commissionRateBps = 1000,
            gstOnCommissionBps = 1800
        )
        assertEquals(20_000L, split.commissionPaise)
        assertEquals(3_600L, split.gstOnCommissionPaise)
        assertEquals(176_400L, split.workerNetPaise)
    }

    @Test
    fun `cancellation refund applies capped Rs 150 visit fee for customer cancel after hire`() {
        // Rs 2,500 job -> 10% = Rs 250, capped at Rs 150 (15,000 paise)
        val refund = EscrowCalculator.calculateCancellationRefund(
            grossAmountPaise = 250_000L,
            cancelledByCustomerAfterHire = true
        )
        assertEquals(15_000L, refund.visitFeeToWorkerPaise)
        assertEquals(235_000L, refund.refundToCustomerPaise)

        // Worker cancel -> 100% refund to customer
        val fullRefund = EscrowCalculator.calculateCancellationRefund(
            grossAmountPaise = 250_000L,
            cancelledByCustomerAfterHire = false
        )
        assertEquals(0L, fullRefund.visitFeeToWorkerPaise)
        assertEquals(250_000L, fullRefund.refundToCustomerPaise)
    }

    @Test
    fun `auto release window triggers only after 48 hours`() {
        val doneAt = 1_700_000_000_000L
        val at47Hours = doneAt + (47L * 3_600_000L)
        val at48Hours = doneAt + (48L * 3_600_000L)
        assertFalse(EscrowCalculator.isAutoReleaseDue(doneAt, at47Hours, 48))
        assertTrue(EscrowCalculator.isAutoReleaseDue(doneAt, at48Hours, 48))
    }

    @Test
    fun `chat privacy guard redacts phone numbers and UPI before hire and allows after hire`() {
        val beforeHire = ContactPrivacyGuard.sanitizeChatMessage(
            raw = "Call me on 9876543210 or pay test@okicici",
            isJobHiredOrLater = false
        )
        assertTrue(beforeHire.wasRedacted)
        assertFalse(beforeHire.sanitizedBody.contains("9876543210"))
        assertFalse(beforeHire.sanitizedBody.contains("test@okicici"))

        val afterHire = ContactPrivacyGuard.sanitizeChatMessage(
            raw = "Call me on 9876543210",
            isJobHiredOrLater = true
        )
        assertFalse(afterHire.wasRedacted)
        assertTrue(afterHire.sanitizedBody.contains("9876543210"))
    }

    @Test
    fun `haversine distance computes realistic Bengaluru locality distance`() {
        // Indiranagar to HSR Layout ~ 7-8 km
        val km = GeoDistanceCalculator.haversineKm(12.9784, 77.6408, 12.9121, 77.6446)
        assertTrue(km in 5.0..10.0)
    }
}
