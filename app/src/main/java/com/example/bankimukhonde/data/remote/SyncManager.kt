package com.example.bankimukhonde.data.remote

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.bankimukhonde.data.AppDatabase
import com.example.bankimukhonde.model.AdminAccount
import com.example.bankimukhonde.model.Loan
import com.example.bankimukhonde.model.Member
import com.example.bankimukhonde.model.Repayment
import com.example.bankimukhonde.model.SavingsEntry
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.util.Date

class SyncManager(
    private val context: Context,
    private val db: AppDatabase = AppDatabase.getInstance(context),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
) {

    companion object {
        private const val PREFS_NAME = "sync_prefs"
        private const val KEY_LAST_PULLED = "last_pulled_timestamp"
        private const val BATCH_LIMIT = 500
    }

    suspend fun sync() {
        push()
        pull()
    }

    private fun getDocRef(collectionName: String, docId: String, groupId: String): DocumentReference {
        return if (groupId.isNotBlank()) {
            firestore.collection("groups").document(groupId).collection(collectionName).document(docId)
        } else {
            firestore.collection(collectionName).document(docId)
        }
    }

    suspend fun push() {
        pushAdminAccounts()
        pushMembers()
        pushLoans()
        pushSavings()
        pushRepayments()
    }

    private suspend fun pushAdminAccounts() {
        try {
            var items = db.adminDao().getDirty()
            if (items.isEmpty()) {
                items = db.adminDao().getAllList()
            }
            if (items.isEmpty()) return

            items.chunked(BATCH_LIMIT).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { item ->
                    val docRef = getDocRef("AdminAccount", item.id.toString(), item.groupId)
                    if (item.isDeleted) {
                        batch.delete(docRef)
                    } else {
                        val data = mapOf(
                            "id" to item.id,
                            "username" to item.username,
                            "password" to item.password,
                            "email" to item.email,
                            "role" to item.role,
                            "groupName" to item.groupName,
                            "inviteCode" to item.inviteCode,
                            "groupId" to item.groupId,
                            "updatedAt" to item.updatedAt,
                            "isDeleted" to item.isDeleted,
                            "dirty" to false,
                            "serverUpdatedAt" to FieldValue.serverTimestamp()
                        )
                        batch.set(docRef, data, SetOptions.merge())
                    }
                }
                batch.commit().await()
                chunk.forEach { item ->
                    if (!item.isDeleted) {
                        db.adminDao().upsert(item.copy(dirty = false))
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("SyncManager", "Error pushing AdminAccount", e)
        }
    }

    private suspend fun pushMembers() {
        try {
            var items = db.memberDao().getDirty()
            if (items.isEmpty()) {
                items = db.memberDao().getAllList()
            }
            if (items.isEmpty()) return

            items.chunked(BATCH_LIMIT).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { item ->
                    val docRef = getDocRef("Member", item.id, item.groupId)
                    if (item.isDeleted) {
                        batch.delete(docRef)
                    } else {
                        val data = mapOf(
                            "id" to item.id,
                            "name" to item.name,
                            "phone" to item.phone,
                            "dateJoined" to item.dateJoined,
                            "groupId" to item.groupId,
                            "updatedAt" to item.updatedAt,
                            "isDeleted" to item.isDeleted,
                            "dirty" to false,
                            "serverUpdatedAt" to FieldValue.serverTimestamp()
                        )
                        batch.set(docRef, data, SetOptions.merge())
                    }
                }
                batch.commit().await()
                chunk.forEach { item ->
                    if (item.isDeleted) {
                        db.memberDao().delete(item)
                    } else {
                        db.memberDao().upsert(item.copy(dirty = false))
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("SyncManager", "Error pushing Member", e)
        }
    }

    private suspend fun pushLoans() {
        try {
            var items = db.loanDao().getDirty()
            if (items.isEmpty()) {
                items = db.loanDao().getAllList()
            }
            if (items.isEmpty()) return

            items.chunked(BATCH_LIMIT).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { item ->
                    val docRef = getDocRef("Loan", item.id, item.groupId)
                    if (item.isDeleted) {
                        batch.delete(docRef)
                    } else {
                        val data = mapOf(
                            "id" to item.id,
                            "memberId" to item.memberId,
                            "amount" to item.amount,
                            "interestRatePercent" to item.interestRatePercent,
                            "dateIssued" to item.dateIssued,
                            "termMonths" to item.termMonths,
                            "groupId" to item.groupId,
                            "updatedAt" to item.updatedAt,
                            "isDeleted" to item.isDeleted,
                            "dirty" to false,
                            "serverUpdatedAt" to FieldValue.serverTimestamp()
                        )
                        batch.set(docRef, data, SetOptions.merge())
                    }
                }
                batch.commit().await()
                chunk.forEach { item ->
                    if (item.isDeleted) {
                        db.loanDao().delete(item)
                    } else {
                        db.loanDao().upsert(item.copy(dirty = false))
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("SyncManager", "Error pushing Loan", e)
        }
    }

    private suspend fun pushSavings() {
        try {
            var items = db.savingsDao().getDirty()
            if (items.isEmpty()) {
                items = db.savingsDao().getAllList()
            }
            if (items.isEmpty()) return

            items.chunked(BATCH_LIMIT).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { item ->
                    val docRef = getDocRef("SavingsEntry", item.id, item.groupId)
                    if (item.isDeleted) {
                        batch.delete(docRef)
                    } else {
                        val data = mapOf(
                            "id" to item.id,
                            "memberId" to item.memberId,
                            "amount" to item.amount,
                            "date" to item.date,
                            "groupId" to item.groupId,
                            "updatedAt" to item.updatedAt,
                            "isDeleted" to item.isDeleted,
                            "dirty" to false,
                            "serverUpdatedAt" to FieldValue.serverTimestamp()
                        )
                        batch.set(docRef, data, SetOptions.merge())
                    }
                }
                batch.commit().await()
                chunk.forEach { item ->
                    if (item.isDeleted) {
                        db.savingsDao().delete(item)
                    } else {
                        db.savingsDao().upsert(item.copy(dirty = false))
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("SyncManager", "Error pushing SavingsEntry", e)
        }
    }

    private suspend fun pushRepayments() {
        try {
            var items = db.repaymentDao().getDirty()
            if (items.isEmpty()) {
                items = db.repaymentDao().getAllList()
            }
            if (items.isEmpty()) return

            items.chunked(BATCH_LIMIT).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { item ->
                    val docRef = getDocRef("Repayment", item.id, item.groupId)
                    if (item.isDeleted) {
                        batch.delete(docRef)
                    } else {
                        val data = mapOf(
                            "id" to item.id,
                            "loanId" to item.loanId,
                            "amount" to item.amount,
                            "date" to item.date,
                            "groupId" to item.groupId,
                            "updatedAt" to item.updatedAt,
                            "isDeleted" to item.isDeleted,
                            "dirty" to false,
                            "serverUpdatedAt" to FieldValue.serverTimestamp()
                        )
                        batch.set(docRef, data, SetOptions.merge())
                    }
                }
                batch.commit().await()
                chunk.forEach { item ->
                    if (item.isDeleted) {
                        db.repaymentDao().delete(item)
                    } else {
                        db.repaymentDao().upsert(item.copy(dirty = false))
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("SyncManager", "Error pushing Repayment", e)
        }
    }

    suspend fun pull() {
        val lastPulledMillis = prefs.getLong(KEY_LAST_PULLED, 0L)
        val pullStartTime = Timestamp.now()

        pullAdminAccounts(lastPulledMillis)
        pullMembers(lastPulledMillis)
        pullLoans(lastPulledMillis)
        pullSavings(lastPulledMillis)
        pullRepayments(lastPulledMillis)

        prefs.edit().putLong(KEY_LAST_PULLED, pullStartTime.toDate().time).apply()
    }

    private suspend fun pullAdminAccounts(lastPulledMillis: Long) {
        try {
            val snapshot = if (lastPulledMillis > 0L) {
                firestore.collectionGroup("AdminAccount")
                    .whereGreaterThan("serverUpdatedAt", Timestamp(Date(lastPulledMillis))).get().await()
            } else {
                firestore.collectionGroup("AdminAccount").get().await()
            }

            for (doc in snapshot.documents) {
                val remoteUpdatedAt = doc.getLong("updatedAt") ?: 0L
                val local = db.adminDao().getAccount()
                if (local == null || remoteUpdatedAt > local.updatedAt) {
                    val remote = AdminAccount(
                        id = doc.getLong("id")?.toInt() ?: doc.id.toIntOrNull() ?: 0,
                        username = doc.getString("username") ?: "",
                        password = doc.getString("password") ?: "",
                        email = doc.getString("email") ?: "",
                        role = doc.getString("role") ?: "Chairperson",
                        groupName = doc.getString("groupName") ?: "",
                        inviteCode = doc.getString("inviteCode") ?: "",
                        groupId = doc.getString("groupId") ?: "",
                        updatedAt = remoteUpdatedAt,
                        isDeleted = doc.getBoolean("isDeleted") ?: false,
                        dirty = false
                    )
                    db.adminDao().upsert(remote)
                }
            }
        } catch (e: Exception) {
            Log.e("SyncManager", "Error pulling AdminAccount", e)
        }
    }

    private suspend fun pullMembers(lastPulledMillis: Long) {
        try {
            val snapshot = if (lastPulledMillis > 0L) {
                firestore.collectionGroup("Member")
                    .whereGreaterThan("serverUpdatedAt", Timestamp(Date(lastPulledMillis))).get().await()
            } else {
                firestore.collectionGroup("Member").get().await()
            }

            for (doc in snapshot.documents) {
                val remoteUpdatedAt = doc.getLong("updatedAt") ?: 0L
                val id = doc.getString("id") ?: doc.id
                val local = db.memberDao().getById(id)
                if (local == null || remoteUpdatedAt > local.updatedAt) {
                    val remote = Member(
                        id = id,
                        name = doc.getString("name") ?: "",
                        phone = doc.getString("phone") ?: "",
                        dateJoined = doc.getString("dateJoined") ?: "",
                        groupId = doc.getString("groupId") ?: "",
                        updatedAt = remoteUpdatedAt,
                        isDeleted = doc.getBoolean("isDeleted") ?: false,
                        dirty = false
                    )
                    db.memberDao().upsert(remote)
                }
            }
        } catch (e: Exception) {
            Log.e("SyncManager", "Error pulling Member", e)
        }
    }

    private suspend fun pullLoans(lastPulledMillis: Long) {
        try {
            val snapshot = if (lastPulledMillis > 0L) {
                firestore.collectionGroup("Loan")
                    .whereGreaterThan("serverUpdatedAt", Timestamp(Date(lastPulledMillis))).get().await()
            } else {
                firestore.collectionGroup("Loan").get().await()
            }

            for (doc in snapshot.documents) {
                val remoteUpdatedAt = doc.getLong("updatedAt") ?: 0L
                val id = doc.getString("id") ?: doc.id
                val local = db.loanDao().getById(id)
                if (local == null || remoteUpdatedAt > local.updatedAt) {
                    val remote = Loan(
                        id = id,
                        memberId = doc.getString("memberId") ?: "",
                        amount = doc.getDouble("amount") ?: 0.0,
                        interestRatePercent = doc.getDouble("interestRatePercent") ?: 0.0,
                        dateIssued = doc.getString("dateIssued") ?: "",
                        termMonths = doc.getLong("termMonths")?.toInt() ?: 0,
                        groupId = doc.getString("groupId") ?: "",
                        updatedAt = remoteUpdatedAt,
                        isDeleted = doc.getBoolean("isDeleted") ?: false,
                        dirty = false
                    )
                    db.loanDao().upsert(remote)
                }
            }
        } catch (e: Exception) {
            Log.e("SyncManager", "Error pulling Loan", e)
        }
    }

    private suspend fun pullSavings(lastPulledMillis: Long) {
        try {
            val snapshot = if (lastPulledMillis > 0L) {
                firestore.collectionGroup("SavingsEntry")
                    .whereGreaterThan("serverUpdatedAt", Timestamp(Date(lastPulledMillis))).get().await()
            } else {
                firestore.collectionGroup("SavingsEntry").get().await()
            }

            for (doc in snapshot.documents) {
                val remoteUpdatedAt = doc.getLong("updatedAt") ?: 0L
                val id = doc.getString("id") ?: doc.id
                val local = db.savingsDao().getById(id)
                if (local == null || remoteUpdatedAt > local.updatedAt) {
                    val remote = SavingsEntry(
                        id = id,
                        memberId = doc.getString("memberId") ?: "",
                        amount = doc.getDouble("amount") ?: 0.0,
                        date = doc.getString("date") ?: "",
                        groupId = doc.getString("groupId") ?: "",
                        updatedAt = remoteUpdatedAt,
                        isDeleted = doc.getBoolean("isDeleted") ?: false,
                        dirty = false
                    )
                    db.savingsDao().upsert(remote)
                }
            }
        } catch (e: Exception) {
            Log.e("SyncManager", "Error pulling SavingsEntry", e)
        }
    }

    private suspend fun pullRepayments(lastPulledMillis: Long) {
        try {
            val snapshot = if (lastPulledMillis > 0L) {
                firestore.collectionGroup("Repayment")
                    .whereGreaterThan("serverUpdatedAt", Timestamp(Date(lastPulledMillis))).get().await()
            } else {
                firestore.collectionGroup("Repayment").get().await()
            }

            for (doc in snapshot.documents) {
                val remoteUpdatedAt = doc.getLong("updatedAt") ?: 0L
                val id = doc.getString("id") ?: doc.id
                val local = db.repaymentDao().getById(id)
                if (local == null || remoteUpdatedAt > local.updatedAt) {
                    val remote = Repayment(
                        id = id,
                        loanId = doc.getString("loanId") ?: "",
                        amount = doc.getDouble("amount") ?: 0.0,
                        date = doc.getString("date") ?: "",
                        groupId = doc.getString("groupId") ?: "",
                        updatedAt = remoteUpdatedAt,
                        isDeleted = doc.getBoolean("isDeleted") ?: false,
                        dirty = false
                    )
                    db.repaymentDao().upsert(remote)
                }
            }
        } catch (e: Exception) {
            Log.e("SyncManager", "Error pulling Repayment", e)
        }
    }
}
