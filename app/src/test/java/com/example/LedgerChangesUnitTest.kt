package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.ArchiveLedgerResult
import com.example.data.CustomerEntity
import com.example.data.LedgerArchiveHelper
import com.example.data.LedgerDao
import com.example.data.LedgerDatabase
import com.example.data.LedgerRepository
import com.example.data.RatePricingHelper
import com.example.data.TransactionEntity
import com.example.data.TransactionMergeHelper
import com.example.data.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LedgerChangesUnitTest {

    private lateinit var db: LedgerDatabase
    private lateinit var dao: LedgerDao
    private lateinit var repository: LedgerRepository
    private val customer = CustomerEntity(id = "cust_archive_1", name = "Sharma Traders", phone = "9876543210")

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.ledgerDao()
        repository = LedgerRepository(dao, syncManager = null)
        runBlocking {
            dao.insertCustomer(customer)
        }
    }

    @After
    fun teardown() {
        db.close()
    }

    private fun ts(year: Int, monthOneBased: Int, day: Int, hour: Int = 10, minute: Int = 0): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthOneBased - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    // -------------------------------------------------------------------------
    // 1. Per-unit buy price (including quantity 0, missing, negative, fallback)
    // -------------------------------------------------------------------------

    @Test
    fun perUnitBuyPriceDividesByQuantityAndHandlesZeroSafely() {
        // Normal division
        assertEquals(200.0, RatePricingHelper.computePerUnitBuyPrice(2400.0, 12.0), 0.0001)
        assertEquals(185.5, RatePricingHelper.computePerUnitBuyPrice(371.0, 2.0), 0.0001)
        assertEquals(200.0, RatePricingHelper.computePerUnitBuyPrice(500.0, 2.5), 0.0001)

        // Quantity 0 -> must never divide by zero, returns stored buyRate
        val zeroResult = RatePricingHelper.computePerUnitBuyPrice(1500.0, 0.0)
        assertTrue(zeroResult.isFinite())
        assertEquals(1500.0, zeroResult, 0.0001)

        // Negative / null / NaN / Infinite quantity -> returns stored buyRate safely
        assertEquals(1500.0, RatePricingHelper.computePerUnitBuyPrice(1500.0, -4.0), 0.0001)
        assertEquals(1500.0, RatePricingHelper.computePerUnitBuyPrice(1500.0, null), 0.0001)
        assertEquals(1500.0, RatePricingHelper.computePerUnitBuyPrice(1500.0, Double.NaN), 0.0001)
        assertEquals(1500.0, RatePricingHelper.computePerUnitBuyPrice(1500.0, Double.POSITIVE_INFINITY), 0.0001)

        // History entry with its own quantity overrides item fallback quantity
        assertEquals(100.0, RatePricingHelper.computeEntryPerUnitBuyPrice(buyRate = 1000.0, entryQty = 10.0, fallbackQty = 5.0), 0.0001)

        // History entry missing quantity (or 0) falls back to item/variant quantity
        assertEquals(200.0, RatePricingHelper.computeEntryPerUnitBuyPrice(buyRate = 1000.0, entryQty = null, fallbackQty = 5.0), 0.0001)
        assertEquals(200.0, RatePricingHelper.computeEntryPerUnitBuyPrice(buyRate = 1000.0, entryQty = 0.0, fallbackQty = 5.0), 0.0001)

        // Both entry and fallback quantity 0 or missing -> returns stored buyRate safely
        assertEquals(1000.0, RatePricingHelper.computeEntryPerUnitBuyPrice(buyRate = 1000.0, entryQty = 0.0, fallbackQty = 0.0), 0.0001)
        assertEquals(1000.0, RatePricingHelper.computeEntryPerUnitBuyPrice(buyRate = 1000.0, entryQty = null, fallbackQty = null), 0.0001)
    }

    // -------------------------------------------------------------------------
    // 2. Per-date grouping totals
    // -------------------------------------------------------------------------

    @Test
    fun perDateGroupingComputesAccurateDailyNetTotalsAndOrdering() {
        val entries = listOf(
            // Day 1 (Nov 10): 2 debits (3000 + 2000) and 1 credit (1500) -> net = 1500 - 5000 = -3500 (net debit)
            TransactionEntity(
                id = "g1", customerId = customer.id, amount = 3000.0,
                type = TransactionType.GAVE_CREDIT.name, description = "Bags A",
                date = ts(2026, 11, 10, 9, 0)
            ),
            TransactionEntity(
                id = "g2", customerId = customer.id, amount = 2000.0,
                type = TransactionType.GAVE_CREDIT.name, description = "Bags B",
                date = ts(2026, 11, 10, 14, 0)
            ),
            TransactionEntity(
                id = "g3", customerId = customer.id, amount = 1500.0,
                type = TransactionType.GOT_PAYMENT.name, description = "Cash part",
                date = ts(2026, 11, 10, 18, 0)
            ),
            // Day 2 (Nov 12): debit 1000 + credit 1000 -> settled ₹0
            TransactionEntity(
                id = "g4", customerId = customer.id, amount = 1000.0,
                type = TransactionType.GAVE_CREDIT.name, description = "Quick order",
                date = ts(2026, 11, 12, 11, 0)
            ),
            TransactionEntity(
                id = "g5", customerId = customer.id, amount = 1000.0,
                type = TransactionType.GOT_PAYMENT.name, description = "Paid same day",
                date = ts(2026, 11, 12, 16, 0)
            ),
            // Day 3 (Nov 15): credit 4000 -> net = +4000 (net credit)
            TransactionEntity(
                id = "g6", customerId = customer.id, amount = 4000.0,
                type = TransactionType.GOT_PAYMENT.name, description = "UPI Payment",
                date = ts(2026, 11, 15, 12, 30)
            )
        )

        val groups = LedgerArchiveHelper.groupTransactionsByDate(entries)
        assertEquals(3, groups.size)

        // Sorted newest date first: Nov 15, Nov 12, Nov 10
        assertEquals("2026-11-15", groups[0].dateKey)
        assertEquals(1, groups[0].entryCount)
        assertEquals(4000.0, groups[0].netCreditsMinusDebits, 0.001)
        assertTrue(groups[0].isNetCredit)
        assertFalse(groups[0].isNetDebit)

        assertEquals("2026-11-12", groups[1].dateKey)
        assertEquals(2, groups[1].entryCount)
        assertEquals(0.0, groups[1].netCreditsMinusDebits, 0.001)
        assertTrue(groups[1].isSettled)
        assertEquals(0.0, groups[1].absNetAmount, 0.001)

        assertEquals("2026-11-10", groups[2].dateKey)
        assertEquals(3, groups[2].entryCount)
        assertEquals(5000.0, groups[2].debitSum, 0.001)
        assertEquals(1500.0, groups[2].creditSum, 0.001)
        assertEquals(-3500.0, groups[2].netCreditsMinusDebits, 0.001)
        assertTrue(groups[2].isNetDebit)
        assertEquals(3500.0, groups[2].absNetAmount, 0.001)
        // Inside day group, entries are newest first
        assertEquals(listOf("g3", "g2", "g1"), groups[2].entries.map { it.id })
    }

    // -------------------------------------------------------------------------
    // 3. Balance unchanged after compact view (strictly non-destructive)
    // -------------------------------------------------------------------------

    @Test
    fun compactViewGroupingNeverMutatesEntriesOrChangesBalance() = runBlocking {
        val nowMs = ts(2026, 11, 30, 12, 0)
        val oldDebit1 = TransactionEntity(
            id = "c1", customerId = customer.id, amount = 4500.0,
            type = TransactionType.GAVE_CREDIT.name, description = "Old sale 1",
            date = ts(2026, 10, 1, 10, 0)
        )
        val oldCredit1 = TransactionEntity(
            id = "c2", customerId = customer.id, amount = 1200.0,
            type = TransactionType.GOT_PAYMENT.name, description = "Old payment",
            date = ts(2026, 10, 1, 15, 0)
        )
        val oldDebit2 = TransactionEntity(
            id = "c3", customerId = customer.id, amount = 2700.0,
            type = TransactionType.GAVE_CREDIT.name, description = "Old sale 2",
            date = ts(2026, 10, 15, 11, 0)
        )
        val recentCredit = TransactionEntity(
            id = "c4", customerId = customer.id, amount = 1000.0,
            type = TransactionType.GOT_PAYMENT.name, description = "Recent UPI",
            date = ts(2026, 11, 25, 18, 0)
        )
        dao.insertTransactions(listOf(oldDebit1, oldCredit1, oldDebit2, recentCredit))

        val beforeActive = dao.getTransactionsForCustomer(customer.id).first()
        val beforeBalance = TransactionMergeHelper.computeReceivableBalance(beforeActive)
        assertEquals(5000.0, beforeBalance, 0.001) // 4500 - 1200 + 2700 - 1000

        // Simulate opening Compact View: filter 30+ day entries and group by date
        val oldOnly = LedgerArchiveHelper.filterOldTransactions(beforeActive, nowMs = nowMs)
        assertEquals(3, oldOnly.size)
        val oldGroups = LedgerArchiveHelper.groupTransactionsByDate(oldOnly)
        assertEquals(2, oldGroups.size)

        // Sum across all grouped rows must match full receivable balance exactly
        val allGroups = LedgerArchiveHelper.groupTransactionsByDate(beforeActive)
        assertEquals(beforeBalance, LedgerArchiveHelper.computeReceivableBalanceFromGroups(allGroups), 0.001)

        // Verify DB rows & count & balance are completely untouched
        val afterActive = dao.getTransactionsForCustomer(customer.id).first()
        assertEquals(4, afterActive.size)
        assertEquals(beforeActive.map { it.id }.toSet(), afterActive.map { it.id }.toSet())
        assertEquals(beforeBalance, TransactionMergeHelper.computeReceivableBalance(afterActive), 0.001)
    }

    // -------------------------------------------------------------------------
    // 4. Clear & start fresh archives atomically and keeps active balance at ₹0
    // -------------------------------------------------------------------------

    @Test
    fun clearAndStartFreshRequiresZeroBalanceArchivesAtomicallyAndSupportsUndo() = runBlocking {
        val sale = TransactionEntity(
            id = "a1", customerId = customer.id, amount = 7500.0,
            type = TransactionType.GAVE_CREDIT.name, description = "Wholesale order",
            date = ts(2026, 10, 5, 10, 0)
        )
        val partPay = TransactionEntity(
            id = "a2", customerId = customer.id, amount = 5000.0,
            type = TransactionType.GOT_PAYMENT.name, description = "Part payment",
            date = ts(2026, 10, 20, 14, 0)
        )
        dao.insertTransactions(listOf(sale, partPay))

        // Attempt Clear & Start Fresh while net balance is ₹2,500 != ₹0 -> must be rejected
        val rejected = repository.archiveCustomerLedger(customer.id)
        assertTrue(rejected is ArchiveLedgerResult.NonZeroBalance)
        assertEquals(2, dao.getTransactionsForCustomer(customer.id).first().size)
        assertTrue(dao.getArchivedTransactionsForCustomer(customer.id).first().isEmpty())

        // Record final settling payment of ₹2,500 so net balance becomes ₹0
        val finalPay = TransactionEntity(
            id = "a3", customerId = customer.id, amount = 2500.0,
            type = TransactionType.GOT_PAYMENT.name, description = "Final settlement",
            date = ts(2026, 11, 1, 17, 0)
        )
        dao.insertTransaction(finalPay)
        val settledActive = dao.getTransactionsForCustomer(customer.id).first()
        assertEquals(0.0, TransactionMergeHelper.computeReceivableBalance(settledActive), 0.001)
        assertTrue(LedgerArchiveHelper.canClearAndStartFresh(settledActive))

        // Execute Clear & Start Fresh
        val result = repository.archiveCustomerLedger(customer.id)
        assertTrue(result is ArchiveLedgerResult.Success)
        val success = result as ArchiveLedgerResult.Success
        val archivedIds = success.archivedTransactions.map { it.id }
        assertEquals(3, success.archivedTransactions.size)
        assertEquals(setOf("a1", "a2", "a3"), archivedIds.toSet())
        val expectedArchivedAt = success.archivedTransactions.first().archivedAt
        assertTrue(expectedArchivedAt > 0L)

        // Active ledger is empty and active balance is ₹0
        val activeAfter = dao.getTransactionsForCustomer(customer.id).first()
        assertTrue(activeAfter.isEmpty())
        assertEquals(0.0, TransactionMergeHelper.computeReceivableBalance(activeAfter), 0.001)
        assertTrue(dao.getAllTransactions().first().isEmpty())

        // Archived history holds all 3 entries intact (never deleted)
        val archivedAfter = dao.getArchivedTransactionsForCustomer(customer.id).first()
        assertEquals(3, archivedAfter.size)
        assertTrue(archivedAfter.all { it.isArchived && it.archivedAt == expectedArchivedAt })

        // Undo restores archived entries cleanly back to active ledger
        val restored = repository.undoArchiveCustomerLedger(archivedIds)
        assertEquals(3, restored.size)
        val activeAfterUndo = dao.getTransactionsForCustomer(customer.id).first()
        assertEquals(3, activeAfterUndo.size)
        assertTrue(activeAfterUndo.all { !it.isArchived && it.archivedAt == 0L })
        assertTrue(dao.getArchivedTransactionsForCustomer(customer.id).first().isEmpty())
    }

    // -------------------------------------------------------------------------
    // 5. Room migration v12 -> v13 loads existing rows cleanly as not archived
    // -------------------------------------------------------------------------

    @Test
    fun migration12To13PreservesOldTransactionsWithSafeDefaultsAndLoadsInRoom() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_12_13_test.db"
        context.deleteDatabase(dbName)

        // Build an exact v12 SQLite schema matching Models.kt before v13 (no isArchived / archivedAt)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(12) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `customers` (
                                `id` TEXT NOT NULL,
                                `name` TEXT NOT NULL,
                                `phone` TEXT NOT NULL,
                                `businessName` TEXT NOT NULL,
                                `partyType` TEXT NOT NULL,
                                `notes` TEXT NOT NULL,
                                `createdAt` INTEGER NOT NULL,
                                `lastUpdated` INTEGER NOT NULL,
                                `area` TEXT NOT NULL,
                                PRIMARY KEY(`id`)
                            )
                            """.trimIndent()
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_customers_name` ON `customers` (`name`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_customers_phone` ON `customers` (`phone`)")
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `transactions` (
                                `id` TEXT NOT NULL,
                                `customerId` TEXT NOT NULL,
                                `amount` REAL NOT NULL,
                                `type` TEXT NOT NULL,
                                `description` TEXT NOT NULL,
                                `date` INTEGER NOT NULL,
                                `invoiceRef` TEXT NOT NULL,
                                `paymentMethod` TEXT NOT NULL,
                                `status` TEXT NOT NULL,
                                `lastUpdated` INTEGER NOT NULL,
                                `quantity` REAL NOT NULL,
                                `rate` REAL NOT NULL,
                                `subtotal` REAL NOT NULL,
                                `dueDate` INTEGER NOT NULL,
                                `isMerged` INTEGER NOT NULL,
                                `mergedChildrenJson` TEXT NOT NULL,
                                PRIMARY KEY(`id`)
                            )
                            """.trimIndent()
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_customerId` ON `transactions` (`customerId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_date` ON `transactions` (`date`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_type` ON `transactions` (`type`)")
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `invoices` (
                                `id` TEXT NOT NULL,
                                `invoiceNumber` TEXT NOT NULL,
                                `customerId` TEXT NOT NULL,
                                `customerName` TEXT NOT NULL,
                                `issueDate` INTEGER NOT NULL,
                                `dueDate` INTEGER NOT NULL,
                                `itemsJson` TEXT NOT NULL,
                                `subtotal` REAL NOT NULL,
                                `taxAmount` REAL NOT NULL,
                                `discountAmount` REAL NOT NULL,
                                `totalAmount` REAL NOT NULL,
                                `paidAmount` REAL NOT NULL,
                                `status` TEXT NOT NULL,
                                `notes` TEXT NOT NULL,
                                `imagePath` TEXT NOT NULL,
                                `lastUpdated` INTEGER NOT NULL,
                                PRIMARY KEY(`id`)
                            )
                            """.trimIndent()
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_invoices_customerId` ON `invoices` (`customerId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_invoices_issueDate` ON `invoices` (`issueDate`)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_invoices_invoiceNumber` ON `invoices` (`invoiceNumber`)")
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `audit_logs` (
                                `id` TEXT NOT NULL,
                                `timestamp` INTEGER NOT NULL,
                                `actionType` TEXT NOT NULL,
                                `title` TEXT NOT NULL,
                                `description` TEXT NOT NULL,
                                `detailsJson` TEXT NOT NULL,
                                `isRestored` INTEGER NOT NULL,
                                PRIMARY KEY(`id`)
                            )
                            """.trimIndent()
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_audit_logs_timestamp` ON `audit_logs` (`timestamp`)")
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `rate_items` (
                                `id` TEXT NOT NULL,
                                `name` TEXT NOT NULL,
                                `category` TEXT NOT NULL,
                                `unit` TEXT NOT NULL,
                                `qty` REAL NOT NULL,
                                `buyRate` REAL NOT NULL,
                                `sellPrice` REAL NOT NULL,
                                `sellPriceStr` TEXT NOT NULL,
                                `minSellPrice` REAL NOT NULL,
                                `maxSellPrice` REAL NOT NULL,
                                `priceHistoryJson` TEXT NOT NULL,
                                `hasMultipleVariants` INTEGER NOT NULL,
                                `variantsJson` TEXT NOT NULL,
                                `lastUpdated` INTEGER NOT NULL,
                                PRIMARY KEY(`id`)
                            )
                            """.trimIndent()
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_rate_items_category` ON `rate_items` (`category`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_rate_items_name` ON `rate_items` (`name`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_rate_items_minSellPrice` ON `rate_items` (`minSellPrice`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_rate_items_maxSellPrice` ON `rate_items` (`maxSellPrice`)")
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `price_history` (
                                `id` TEXT NOT NULL,
                                `itemId` TEXT NOT NULL,
                                `buyRate` REAL NOT NULL,
                                `sellPrice` REAL NOT NULL,
                                `sellPriceStr` TEXT NOT NULL,
                                `timestamp` INTEGER NOT NULL,
                                PRIMARY KEY(`id`)
                            )
                            """.trimIndent()
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_price_history_itemId` ON `price_history` (`itemId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_price_history_timestamp` ON `price_history` (`timestamp`)")
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `notes` (
                                `id` TEXT NOT NULL,
                                `text` TEXT NOT NULL,
                                `label` TEXT NOT NULL,
                                `isChecklist` INTEGER NOT NULL,
                                `checklistJson` TEXT NOT NULL,
                                `isPinned` INTEGER NOT NULL,
                                `isDone` INTEGER NOT NULL,
                                `linkedCustomerId` TEXT NOT NULL,
                                `linkedCustomerName` TEXT NOT NULL,
                                `reminderTime` INTEGER NOT NULL,
                                `createdAt` INTEGER NOT NULL,
                                `updatedAt` INTEGER NOT NULL,
                                PRIMARY KEY(`id`)
                            )
                            """.trimIndent()
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_updatedAt` ON `notes` (`updatedAt`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_label` ON `notes` (`label`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_isPinned` ON `notes` (`isPinned`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_isDone` ON `notes` (`isDone`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_linkedCustomerId` ON `notes` (`linkedCustomerId`)")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )

        val sqlite = helper.writableDatabase
        sqlite.execSQL(
            """
            INSERT INTO customers (id, name, phone, businessName, partyType, notes, createdAt, lastUpdated, area)
            VALUES ('c_v12', 'Legacy Customer', '9999988888', '', 'CUSTOMER', '', 1700000000000, 1700000000000, 'Market')
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            INSERT INTO transactions (id, customerId, amount, type, description, date, invoiceRef, paymentMethod, status, lastUpdated, quantity, rate, subtotal, dueDate, isMerged, mergedChildrenJson)
            VALUES ('tx_v12_1', 'c_v12', 3200.0, 'GAVE_CREDIT', 'Legacy Credit', 1700000000000, '', 'CREDIT', 'DUE', 1700000000000, 1.0, 3200.0, 3200.0, 0, 0, '[]')
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            INSERT INTO transactions (id, customerId, amount, type, description, date, invoiceRef, paymentMethod, status, lastUpdated, quantity, rate, subtotal, dueDate, isMerged, mergedChildrenJson)
            VALUES ('tx_v12_2', 'c_v12', 1200.0, 'GOT_PAYMENT', 'Legacy Payment', 1700050000000, '', 'CASH', 'COMPLETED', 1700050000000, 1.0, 1200.0, 1200.0, 0, 0, '[]')
            """.trimIndent()
        )
        helper.close()

        // Open with Room v13 + MIGRATION_12_13 — verifies full schema validation and safe default loading
        val migratedDb = Room.databaseBuilder(context, LedgerDatabase::class.java, dbName)
            .addMigrations(LedgerDatabase.MIGRATION_12_13)
            .allowMainThreadQueries()
            .build()

        try {
            val activeRows = migratedDb.ledgerDao().getTransactionsForCustomer("c_v12").first()
            val archivedRows = migratedDb.ledgerDao().getArchivedTransactionsForCustomer("c_v12").first()

            assertEquals(2, activeRows.size)
            assertTrue(archivedRows.isEmpty())
            assertTrue(activeRows.all { !it.isArchived && it.archivedAt == 0L })
            assertEquals(2000.0, TransactionMergeHelper.computeReceivableBalance(activeRows), 0.001)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
