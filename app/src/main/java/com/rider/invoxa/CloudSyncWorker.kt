package com.rider.invoxa

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.ExistingWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.rider.invoxa.data.AppDatabase
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

class CloudSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val user = FirebaseAuth.getInstance().currentUser ?: return Result.success()
        return try {
            val uid = user.uid
            val db = AppDatabase.getInstance(applicationContext)
            val payload = createBackup(applicationContext, db)
            val hash = sha256(payload)
            val prefs = applicationContext.getSharedPreferences("cloud_sync", Context.MODE_PRIVATE)
            val baseline = prefs.getString("last_hash_$uid", "").orEmpty()
            val docRef = FirebaseFirestore.getInstance()
                .collection("users").document(uid).collection("backups").document("latest")
            val doc = docRef.get().await()
            val remotePayload = doc.getString("payload")
            if (remotePayload.isNullOrBlank()) {
                if (uploadIfUnchanged(docRef, payload, hash, null)) {
                    prefs.edit().putString("last_hash_$uid", hash).putBoolean("conflict_$uid", false).apply()
                } else {
                    prefs.edit().putBoolean("conflict_$uid", true).apply()
                }
                return Result.success()
            }
            val remoteHash = doc.getString("sha256") ?: sha256(remotePayload)
            when {
                localMatchesRemote(hash, remoteHash) -> {
                    prefs.edit().putString("last_hash_$uid", hash).putBoolean("conflict_$uid", false).apply()
                }
                baseline.isNotBlank() && hash == baseline -> {
                    restoreBackup(applicationContext, db, remotePayload)
                    prefs.edit().putString("last_hash_$uid", remoteHash).putBoolean("conflict_$uid", false).apply()
                }
                baseline.isNotBlank() && remoteHash == baseline -> {
                    if (uploadIfUnchanged(docRef, payload, hash, baseline)) {
                        prefs.edit().putString("last_hash_$uid", hash).putBoolean("conflict_$uid", false).apply()
                    } else {
                        prefs.edit().putBoolean("conflict_$uid", true).apply()
                    }
                }
                else -> {
                    prefs.edit().putBoolean("conflict_$uid", true).apply()
                    // Never overwrite either side when both have diverged.
                }
            }
            Result.success()
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private suspend fun uploadIfUnchanged(
        ref: com.google.firebase.firestore.DocumentReference,
        payload: String,
        hash: String,
        expectedRemoteHash: String?
    ): Boolean {
        require(payload.toByteArray(Charsets.UTF_8).size <= 850_000) {
            "Cloud snapshot exceeds Firestore document limit."
        }
        return FirebaseFirestore.getInstance().runTransaction { transaction ->
            val current = transaction.get(ref)
            val currentPayload = current.getString("payload")
            val currentHash = current.getString("sha256")
                ?: currentPayload?.let { sha256(it) }
            val unchanged = if (expectedRemoteHash == null) {
                currentPayload.isNullOrBlank()
            } else {
                currentHash == expectedRemoteHash
            }
            if (!unchanged) return@runTransaction false
            transaction.set(
                ref,
                mapOf(
                    "format" to "r-billing-cloud-v1",
                    "payload" to payload,
                    "sha256" to hash,
                    "revision" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            true
        }.await()
    }

    private fun localMatchesRemote(local: String, remote: String) = local == remote

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}

object SyncScheduler {
    private const val UNIQUE_SYNC = "r-billing-periodic-cloud-sync"

    fun requestNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<CloudSyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork("r-billing-cloud-sync-now", ExistingWorkPolicy.REPLACE, request)
    }

    fun schedule(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<CloudSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        val manager = WorkManager.getInstance(context.applicationContext)
        manager.enqueueUniquePeriodicWork(
            UNIQUE_SYNC,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
        val immediate = OneTimeWorkRequestBuilder<CloudSyncWorker>()
            .setConstraints(constraints)
            .build()
        manager.enqueueUniqueWork("r-billing-cloud-sync-on-launch", ExistingWorkPolicy.KEEP, immediate)
    }
}
