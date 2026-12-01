package com.example.sortmate.data.repository

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.sortmate.data.local.dao.BillDao
import com.example.sortmate.data.local.entity.BillEntity
import com.example.sortmate.data.prefs.UserPreferences
import com.example.sortmate.data.remote.RemoteDataSource
import com.example.sortmate.domain.model.SplitType
import com.example.sortmate.ocr.ReceiptImageStore
import com.example.sortmate.util.evaluationMark
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import java.io.File

class BillRepository(
    private val billDao: BillDao,
    private val remote: RemoteDataSource,
    private val preferences: UserPreferences,
    private val filesDir: File,
    private val scope: CoroutineScope,
) {
    private val upload = Mutex()

    fun observeBills(householdId: String): Flow<List<BillEntity>> =
        billDao.observeBills(householdId)

    suspend fun addBill(
        householdId: String,
        title: String,
        merchant: String?,
        totalCents: Long,
        paidByMemberId: String,
        splitAmongMemberIds: List<String>,
        dueAt: Long?,
        receiptUri: String? = null,
        ocrConfidence: Int? = null,
    ): String {
        val id = UUID.randomUUID().toString()
        val session = preferences.session.first()
        check(session.householdId == householdId) { "Your household changed. Reopen the bill and try again." }
        val memberId = checkNotNull(session.memberId) {
            "Your household changed. Reopen the bill and try again."
        }
        val bill = BillEntity(
            id = id,
            householdId = householdId,
            title = title,
            merchant = merchant,
            totalCents = totalCents,
            paidByMemberId = paidByMemberId,
            splitAmongMemberIds = splitAmongMemberIds,
            splitType = SplitType.EQUAL,
            dueAt = dueAt,
            receiptUri = receiptUri,
            receiptUploadPending = session.cloudBacked && receiptUri != null,
            ocrConfidence = ocrConfidence,
            createdByMemberId = memberId,
        )
        billDao.upsert(bill)
        scope.launch { push(id) }
        return id
    }

    suspend fun setSettled(bill: BillEntity, settled: Boolean) {
        val session = preferences.session.first()
        check(session.householdId == bill.householdId) {
            "Your household changed. Reopen Bills and try again."
        }
        check(bill.canBeSettledBy(session.memberId)) {
            "Only the roommate who added this bill can settle or reopen it."
        }
        val now = System.currentTimeMillis()
        billDao.setSettled(bill.id, settled, now)
        push(bill.id)
    }

    suspend fun deleteBill(bill: BillEntity) {
        val now = System.currentTimeMillis()
        billDao.softDelete(bill.id, now)
        push(bill.id)
    }

    suspend fun syncPending() {
        if (!remote.isAvailable) return
        val householdId = preferences.session.first().cloudHouseholdId ?: return
        billDao.getUnsynced(householdId).forEach { push(it.id) }
    }

    private suspend fun push(id: String) = upload.withLock {
        val bill = billDao.get(id) ?: return@withLock
        val session = preferences.session.first()
        if (session.householdId != bill.householdId) return@withLock
        if (!session.cloudBacked) {
            billDao.markSynced(id, bill.updatedAt)
            return@withLock
        }
        if (!bill.isSynced) {
            evaluationMark("bill_send id=$id")
            if (!remote.upsertBill(bill) || billDao.markSynced(id, bill.updatedAt) != 1) return@withLock
            evaluationMark("bill_ack id=$id")
        }
        if (bill.receiptUploadPending && !bill.isDeleted) {
            val jpeg = withContext(Dispatchers.IO) {
                ReceiptImageStore.readForUpload(filesDir, bill.receiptUri)
            } ?: return@withLock
            val path = "${bill.householdId}/${bill.id}.jpg"
            if (remote.shareReceipt(bill, path, jpeg)) billDao.markReceiptShared(id, path)
        }
    }

    suspend fun openReceipt(bill: BillEntity): Bitmap? = withContext(Dispatchers.IO) {
        val session = preferences.session.first()
        if (session.householdId != bill.householdId || bill.isDeleted) return@withContext null
        ReceiptImageStore.findLocalFile(filesDir, bill.receiptUri)?.let { file ->
            ReceiptImageStore.decodePreview { BitmapFactory.decodeFile(file.path, it) }?.let { return@withContext it }
        }
        val path = bill.receiptObjectPath ?: return@withContext null
        if (!session.cloudBacked || path != "${bill.householdId}/${bill.id}.jpg") return@withContext null
        val bytes = remote.downloadReceipt(path) ?: return@withContext null
        ReceiptImageStore.decodePreview { BitmapFactory.decodeByteArray(bytes, 0, bytes.size, it) }
    }
}
