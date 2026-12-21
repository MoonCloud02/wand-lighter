package com.wand.lighter.community

sealed interface SubmitResult {
    data object Accepted : SubmitResult
    data object Rejected : SubmitResult
    data object RetryLater : SubmitResult
}

sealed interface CatalogFetch {
    data object NotModified : CatalogFetch
    data class Updated(val body: String, val etag: String?) : CatalogFetch
    data object Failed : CatalogFetch
}

sealed interface LatestFetch {
    data class Updated(val body: String, val etag: String?) : LatestFetch
    data object NotModified : LatestFetch
    data object None : LatestFetch
    data object Failed : LatestFetch
}

/** All calls block; run them off the main thread. */
interface CommunityApi {
    fun submit(o: Observation): SubmitResult
    fun forget(installId: String): Boolean
    fun fetchCatalog(etag: String?): CatalogFetch
    fun fetchLatest(etag: String?): LatestFetch
}
