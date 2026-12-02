package com.example.data

/**
 * Pure pricing utilities for computing per-unit buy prices without mutating stored item data.
 */
object RatePricingHelper {

    /**
     * Computes buy price per unit = buyRate / quantity.
     * If [quantity] is null, <= 0, NaN, or infinite, returns the stored [buyRate] safely
     * without dividing by zero.
     */
    fun computePerUnitBuyPrice(buyRate: Double, quantity: Double?): Double {
        val safeBuy = if (buyRate.isFinite()) buyRate else 0.0
        val safeQty = quantity?.takeIf { it.isFinite() && it > 0.0 }
        return if (safeQty != null) safeBuy / safeQty else safeBuy
    }

    /**
     * Resolves the effective quantity for a price history entry:
     * uses [entryQty] if valid (> 0 and finite), otherwise falls back to [fallbackQty].
     */
    fun resolveEffectiveQuantity(entryQty: Double?, fallbackQty: Double?): Double? {
        return entryQty?.takeIf { it.isFinite() && it > 0.0 }
            ?: fallbackQty?.takeIf { it.isFinite() && it > 0.0 }
    }

    /**
     * Computes the per-unit buy price for a price history entry using its saved quantity,
     * falling back to the item/variant quantity if absent, and safely returning [buyRate]
     * if neither quantity is valid (> 0).
     */
    fun computeEntryPerUnitBuyPrice(
        buyRate: Double,
        entryQty: Double?,
        fallbackQty: Double?
    ): Double {
        val qty = resolveEffectiveQuantity(entryQty, fallbackQty)
        return computePerUnitBuyPrice(buyRate, qty)
    }
}
