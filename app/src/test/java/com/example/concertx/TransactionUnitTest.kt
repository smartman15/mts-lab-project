package com.example.concertx

import com.example.concertx.model.Transaction
import com.example.concertx.utils.QuantityValidationResult
import com.example.concertx.utils.TransactionValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionUnitTest {

    @Test
    fun validateQuantity_emptyInput_returnsInvalid() {
        val result = TransactionValidator.validateQuantity("   ", maxStock = 10)
        assertTrue(result is QuantityValidationResult.Invalid)
    }

    @Test
    fun validateQuantity_zeroOrNegative_returnsInvalid() {
        assertTrue(TransactionValidator.validateQuantity("0", maxStock = 10) is QuantityValidationResult.Invalid)
        assertTrue(TransactionValidator.validateQuantity("-3", maxStock = 10) is QuantityValidationResult.Invalid)
        assertTrue(TransactionValidator.validateQuantity("abc", maxStock = 10) is QuantityValidationResult.Invalid)
    }

    @Test
    fun validateQuantity_exceedsStock_returnsInvalid() {
        val result = TransactionValidator.validateQuantity("11", maxStock = 10)
        assertTrue(result is QuantityValidationResult.Invalid)
    }

    @Test
    fun validateQuantity_validInput_returnsValidQuantity() {
        val result = TransactionValidator.validateQuantity("4", maxStock = 10)
        assertEquals(QuantityValidationResult.Valid(4), result)
    }

    @Test
    fun isPositiveQuantity_checksPositiveIntegersOnly() {
        assertFalse(TransactionValidator.isPositiveQuantity(""))
        assertFalse(TransactionValidator.isPositiveQuantity("0"))
        assertFalse(TransactionValidator.isPositiveQuantity("-1"))
        assertTrue(TransactionValidator.isPositiveQuantity("2"))
    }

    @Test
    fun transactionModel_creation_isCorrect() {
        val transaction = Transaction(
            transactionId = 1,
            userId = 2,
            concertId = 3,
            quantity = 4,
            concertTitle = "Lany World Tour",
            concertVenue = "Indonesia Arena",
            concertDate = "2026-10-29",
            concertImage = "lany"
        )
        assertEquals(1, transaction.transactionId)
        assertEquals(2, transaction.userId)
        assertEquals(3, transaction.concertId)
        assertEquals(4, transaction.quantity)
        assertEquals("Lany World Tour", transaction.concertTitle)
    }
}
