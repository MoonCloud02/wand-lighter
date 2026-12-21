package com.wand.lighter.community

enum class SendRun { DONE, RETRY }

/** Drains the share queue one observation per request. Blocking; run off the main thread. */
class ShareSender(
    private val store: CommunityStore,
    private val api: CommunityApi,
    private val shareEnabled: () -> Boolean,
    private val noticeSeen: () -> Boolean,
) {
    fun run(): SendRun {
        while (true) {
            // Checked before every submit, so turning sharing off mid-run stops the next one.
            if (!shareEnabled()) {
                store.clearQueue()
                return SendRun.DONE
            }
            if (!noticeSeen()) return SendRun.DONE
            val o = store.next() ?: return SendRun.DONE
            when (api.submit(o)) {
                SubmitResult.Accepted -> store.markSent(listOf(o.id))
                SubmitResult.Rejected -> store.markFailed(listOf(o.id))
                SubmitResult.RetryLater -> return SendRun.RETRY
            }
        }
    }
}
