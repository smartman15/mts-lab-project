package com.example.concertx.utils

sealed interface QuantityValidationResult {
    data class Valid(val quantity: Int) : QuantityValidationResult
    data class Invalid(val message: String) : QuantityValidationResult
}

object TransactionValidator {

    fun validateQuantity(rawInput: String, maxStock: Int? = null): QuantityValidationResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return QuantityValidationResult.Invalid("Quantity must be filled!")
        }

        val quantity = trimmed.toIntOrNull()
        if (quantity == null || quantity <= 0) {
            return QuantityValidationResult.Invalid("Quantity must be a number greater than 0!")
        }

        if (maxStock != null && quantity > maxStock) {
            return QuantityValidationResult.Invalid(
                "Quantity cannot exceed available stock ($maxStock)!"
            )
        }

        return QuantityValidationResult.Valid(quantity)
    }

    fun isPositiveQuantity(rawInput: String): Boolean =
        rawInput.trim().toIntOrNull()?.let { it > 0 } ?: false
}
