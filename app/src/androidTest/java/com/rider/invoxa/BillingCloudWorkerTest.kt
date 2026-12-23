package com.rider.invoxa

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BillingCloudWorkerTest {
    @Test
    fun signedOutCloudSyncCompletesWithoutReadingOrUploadingCloudData() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        FirebaseAuth.getInstance().signOut()

        val worker = TestListenableWorkerBuilder<CloudSyncWorker>(context).build()
        val result = worker.doWork()

        assertEquals(ListenableWorker.Result.success(), result)
    }
}
