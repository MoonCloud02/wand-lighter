package com.wand.lighter.community

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.wand.lighter.update.UpdateCheck
import java.util.concurrent.TimeUnit

/** Process-wide community objects, built lazily from the application context. */
class Community private constructor(context: Context) {
    private val kv = PrefsKeyValue(context.getSharedPreferences("community", Context.MODE_PRIVATE))
    val ids = CommunityIds(kv)
    val store = CommunityStore(kv)
    val api: CommunityApi = HttpCommunityApi()
    val catalog = CatalogCache(kv)
    val update = UpdateCheck(kv)

    companion object {
        private const val WORK_NAME = "community-send"

        @Volatile private var instance: Community? = null

        fun get(context: Context): Community = instance ?: synchronized(this) {
            instance ?: Community(context.applicationContext).also { instance = it }
        }

        fun scheduleSend(context: Context) {
            val request = OneTimeWorkRequestBuilder<ShareWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
        }

        fun cancelSend(context: Context) {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(WORK_NAME)
        }
    }
}
