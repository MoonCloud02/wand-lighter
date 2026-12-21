package com.wand.lighter.community

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ShareWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val prefs = applicationContext.getSharedPreferences("wand", Context.MODE_PRIVATE)
        val community = Community.get(applicationContext)
        val sender = ShareSender(
            store = community.store,
            api = community.api,
            shareEnabled = { prefs.getBoolean("community_share", true) },
            noticeSeen = { prefs.getBoolean("community_notice_seen", false) },
        )
        when (sender.run()) {
            SendRun.RETRY -> Result.retry()
            SendRun.DONE -> Result.success()
        }
    }
}
