package com.example.domain.service

import com.example.BuildConfig
import com.example.domain.model.EscrowPayment
import com.example.domain.model.PaymentMode
import com.example.domain.model.PaymentStatus
import com.example.domain.model.PayoutStatus
import com.example.domain.model.WorkerPayout
import java.util.UUID

data class CheckoutSession(
    val orderId: String,
    val amountPaise: Long,
    val currency: String = "INR",
    val razorpayKeyId: String,
    val paymentMode: PaymentMode
)

interface PaymentService {
    val supportedMode: PaymentMode

    suspend fun createCheckoutOrder(
        jobId: String,
        amountPaise: Long
    ): CheckoutSession

    suspend fun confirmAndHoldEscrow(
        jobId: String,
        customerId: String,
        workerId: String,
        amountPaise: Long,
        commissionRateBps: Int,
        gstRateBps: Int,
        orderId: String?,
        paymentId: String?
    ): EscrowPayment

    suspend fun createRoutePayout(
        workerId: String,
        amountPaise: Long,
        destinationType: String,
        destinationMasked: String
    ): WorkerPayout
}

class RazorpayEscrowPaymentService : PaymentService {
    override val supportedMode: PaymentMode = PaymentMode.RAZORPAY_ESCROW

    override suspend fun createCheckoutOrder(
        jobId: String,
        amountPaise: Long
    ): CheckoutSession {
        val keyId = BuildConfig.RAZORPAY_KEY_ID.ifBlank { "rzp_test_PLACEHOLDER" }
        return CheckoutSession(
            orderId = "order_rzp_${jobId.take(8)}_${System.currentTimeMillis() % 100000}",
            amountPaise = amountPaise,
            razorpayKeyId = keyId,
            paymentMode = PaymentMode.RAZORPAY_ESCROW
        )
    }

    override suspend fun confirmAndHoldEscrow(
        jobId: String,
        customerId: String,
        workerId: String,
        amountPaise: Long,
        commissionRateBps: Int,
        gstRateBps: Int,
        orderId: String?,
        paymentId: String?
    ): EscrowPayment {
        val split = EscrowCalculator.calculateSplit(
            grossAmountPaise = amountPaise,
            commissionRateBps = commissionRateBps,
            gstOnCommissionBps = gstRateBps
        )
        return EscrowPayment(
            id = UUID.randomUUID().toString(),
            jobId = jobId,
            customerId = customerId,
            workerId = workerId,
            paymentMode = PaymentMode.RAZORPAY_ESCROW,
            razorpayOrderId = orderId ?: "order_rzp_${UUID.randomUUID().toString().take(8)}",
            razorpayPaymentId = paymentId ?: "pay_rzp_${UUID.randomUUID().toString().take(8)}",
            grossAmountPaise = split.grossAmountPaise,
            commissionRateBps = split.commissionRateBps,
            commissionPaise = split.commissionPaise,
            gstRateBps = split.gstRateBps,
            gstOnCommissionPaise = split.gstOnCommissionPaise,
            workerNetPaise = split.workerNetPaise,
            status = PaymentStatus.HELD_IN_ESCROW,
            createdAtMillis = System.currentTimeMillis()
        )
    }

    override suspend fun createRoutePayout(
        workerId: String,
        amountPaise: Long,
        destinationType: String,
        destinationMasked: String
    ): WorkerPayout {
        return WorkerPayout(
            id = UUID.randomUUID().toString(),
            workerId = workerId,
            amountPaise = amountPaise,
            destinationType = destinationType,
            destinationMasked = destinationMasked,
            razorpayPayoutId = "pout_rzp_${UUID.randomUUID().toString().take(8)}",
            status = PayoutStatus.PROCESSED,
            createdAtMillis = System.currentTimeMillis()
        )
    }
}

class CashOnJobPaymentService : PaymentService {
    override val supportedMode: PaymentMode = PaymentMode.CASH_ON_JOB

    override suspend fun createCheckoutOrder(
        jobId: String,
        amountPaise: Long
    ): CheckoutSession {
        return CheckoutSession(
            orderId = "cash_${jobId.take(8)}",
            amountPaise = amountPaise,
            razorpayKeyId = "",
            paymentMode = PaymentMode.CASH_ON_JOB
        )
    }

    override suspend fun confirmAndHoldEscrow(
        jobId: String,
        customerId: String,
        workerId: String,
        amountPaise: Long,
        commissionRateBps: Int,
        gstRateBps: Int,
        orderId: String?,
        paymentId: String?
    ): EscrowPayment {
        val split = EscrowCalculator.calculateSplit(
            grossAmountPaise = amountPaise,
            commissionRateBps = commissionRateBps,
            gstOnCommissionBps = gstRateBps
        )
        return EscrowPayment(
            id = UUID.randomUUID().toString(),
            jobId = jobId,
            customerId = customerId,
            workerId = workerId,
            paymentMode = PaymentMode.CASH_ON_JOB,
            razorpayOrderId = null,
            razorpayPaymentId = null,
            grossAmountPaise = split.grossAmountPaise,
            commissionRateBps = split.commissionRateBps,
            commissionPaise = split.commissionPaise,
            gstRateBps = split.gstRateBps,
            gstOnCommissionPaise = split.gstOnCommissionPaise,
            workerNetPaise = split.workerNetPaise,
            status = PaymentStatus.CASH_PENDING,
            createdAtMillis = System.currentTimeMillis()
        )
    }

    override suspend fun createRoutePayout(
        workerId: String,
        amountPaise: Long,
        destinationType: String,
        destinationMasked: String
    ): WorkerPayout {
        throw UnsupportedOperationException("Cash on Job does not trigger Razorpay Route payouts")
    }
}
