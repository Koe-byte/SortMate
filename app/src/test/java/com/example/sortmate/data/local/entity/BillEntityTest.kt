package com.example.sortmate.data.local.entity

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BillEntityTest {

    private fun bill(createdByMemberId: String? = "creator") = BillEntity(
        id = "bill",
        householdId = "household",
        title = "Groceries",
        totalCents = 10_000,
        paidByMemberId = "payer",
        splitAmongMemberIds = listOf("payer", "creator"),
        createdByMemberId = createdByMemberId,
    )

    @Test
    fun onlyCreatorCanSettleOrReopen() {
        val bill = bill()

        assertTrue(bill.canBeSettledBy("creator"))
        assertFalse(bill.canBeSettledBy("payer"))
        assertFalse(bill.canBeSettledBy(null))
    }

    @Test
    fun legacyBillFallsBackToPayer() {
        val bill = bill(createdByMemberId = null)

        assertTrue(bill.canBeSettledBy("payer"))
        assertFalse(bill.canBeSettledBy("creator"))
    }
}
