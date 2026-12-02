package com.example.data

import com.example.ui.Formatters
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Immutable per-date summary group used by the read-only Compact Ledger modal
 * and the read-only Archived history section.
 */
data class DateGroupedTransactions(
    val dateKey: String, // YYYY-MM-DD (local calendar day)
    val representativeTimestamp: Long,
    val entries: List<TransactionEntity>,
    val debitSum: Double,
    val creditSum: Double,
    val netCreditsMinusDebits: Double
) {
    val entryCount: Int get() = entries.size
    val isNetDebit: Boolean get() = netCreditsMinusDebits < -0.005
    val isNetCredit: Boolean get() = netCreditsMinusDebits > 0.005
    val isSettled: Boolean get() = kotlin.math.abs(netCreditsMinusDebits) <= 0.005
    val absNetAmount: Double
        get() = if (isSettled) 0.0 else kotlin.math.abs(netCreditsMinusDebits)
}

/**
 * Pure helper for non-destructive Compact Ledger grouping and Clear & Start Fresh checks.
 */
object LedgerArchiveHelper {

    const val DEFAULT_OLD_AGE_DAYS: Int = 30

    /**
     * Returns entries that are at least [ageDays] old relative to [nowMs].
     * Never mutates or deletes any transaction.
     */
    fun filterOldTransactions(
        transactions: List<TransactionEntity>,
        nowMs: Long = System.currentTimeMillis(),
        ageDays: Int = DEFAULT_OLD_AGE_DAYS
    ): List<TransactionEntity> {
        val cutoffMs = nowMs - (ageDays.toLong() * 24L * 3600L * 1000L)
        return transactions.filter { it.date <= cutoffMs }
    }

    /**
     * Groups [transactions] by local calendar day (YYYY-MM-DD) without modifying or deleting entries.
     * Each group computes exact BigDecimal debit sum, credit sum, and net (credits - debits).
     * Groups are sorted newest date first; entries inside each group are sorted newest first.
     */
    fun groupTransactionsByDate(
        transactions: List<TransactionEntity>
    ): List<DateGroupedTransactions> {
        if (transactions.isEmpty()) return emptyList()

        val grouped = LinkedHashMap<String, MutableList<TransactionEntity>>()
        for (txn in transactions) {
            val key = Formatters.toLocalDateString(txn.date)
            grouped.getOrPut(key) { ArrayList() }.add(txn)
        }

        return grouped.entries
            .sortedByDescending { it.key }
            .map { (dateKey, dayTxns) ->
                val sortedEntries = dayTxns.sortedByDescending { it.date }
                var debitBd = BigDecimal.ZERO
                var creditBd = BigDecimal.ZERO

                for (entry in sortedEntries) {
                    val amt = BigDecimal.valueOf(if (entry.amount.isFinite()) entry.amount else 0.0)
                    if (entry.isDebitEntry()) {
                        debitBd = debitBd.add(amt)
                    } else {
                        creditBd = creditBd.add(amt)
                    }
                }

                val netBd = creditBd.subtract(debitBd).setScale(2, RoundingMode.HALF_UP)
                DateGroupedTransactions(
                    dateKey = dateKey,
                    representativeTimestamp = sortedEntries.first().date,
                    entries = sortedEntries,
                    debitSum = debitBd.setScale(2, RoundingMode.HALF_UP).toDouble(),
                    creditSum = creditBd.setScale(2, RoundingMode.HALF_UP).toDouble(),
                    netCreditsMinusDebits = netBd.toDouble()
                )
            }
    }

    /**
     * Computes receivable balance (debits - credits) across grouped date rows,
     * which always equals the receivable balance of the ungrouped input transactions.
     */
    fun computeReceivableBalanceFromGroups(groups: List<DateGroupedTransactions>): Double {
        var totalNetCreditsMinusDebits = BigDecimal.ZERO
        for (group in groups) {
            totalNetCreditsMinusDebits = totalNetCreditsMinusDebits.add(
                BigDecimal.valueOf(group.netCreditsMinusDebits)
            )
        }
        return totalNetCreditsMinusDebits.negate().setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    /**
     * Returns true iff [activeTransactions] is non-empty and the customer's net balance is ₹0.
     */
    fun canClearAndStartFresh(activeTransactions: List<TransactionEntity>): Boolean {
        if (activeTransactions.isEmpty()) return false
        val activeOnly = activeTransactions.filter { !it.isArchived }
        if (activeOnly.isEmpty()) return false
        val balance = TransactionMergeHelper.computeReceivableBalance(activeOnly)
        return kotlin.math.abs(balance) <= 0.005
    }
}
