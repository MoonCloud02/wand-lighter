package com.wand.lighter.ui.grimorio

import androidx.annotation.StringRes
import com.wand.lighter.BlockReason
import com.wand.lighter.Hex
import com.wand.lighter.R
import com.wand.lighter.ui.CastStatus

enum class CastKind { READY, READING, ACK, ERROR }

enum class Recovery { DESCRIBE, SETTINGS, PASSWORD }

data class CastPresentation(
    val kind: CastKind,
    @StringRes val title: Int,
    @StringRes val body: Int,
    val recovery: Recovery? = null,
    val ackAtMillis: Long? = null,
    val titleArg: String? = null,
)

private val ready = CastPresentation(CastKind.READY, R.string.cast_ready_title, R.string.cast_ready_body)

/** The ACK belongs to one code: after picking another effect the screen is back to ready. */
fun castPresentation(status: CastStatus, shownCode: Int): CastPresentation = when (status) {
    CastStatus.Ready -> ready
    CastStatus.Casting -> CastPresentation(CastKind.READING, R.string.cast_reading_title, R.string.cast_reading_body)
    is CastStatus.Launched ->
        if (status.code != shownCode) ready
        else CastPresentation(CastKind.ACK, R.string.cast_ack_title, R.string.cast_ack_body, ackAtMillis = status.atMillis)
    is CastStatus.Unconfirmed ->
        if (status.code != shownCode) ready
        else CastPresentation(CastKind.ERROR, R.string.cast_noack_title, R.string.cast_noack_body, Recovery.DESCRIBE)
    CastStatus.Moved -> CastPresentation(CastKind.ERROR, R.string.cast_lost_title, R.string.cast_lost_body)
    is CastStatus.Blocked ->
        if (status.reason == BlockReason.AUTH_LIMITED) CastPresentation(CastKind.ERROR, R.string.cast_locked_title, R.string.cast_locked_body, Recovery.SETTINGS)
        else CastPresentation(CastKind.ERROR, R.string.cast_unknown_title, R.string.cast_unknown_body, Recovery.SETTINGS)
    is CastStatus.Rejected -> CastPresentation(CastKind.ERROR, R.string.cast_rejected_title, R.string.cast_rejected_body, Recovery.PASSWORD)
    is CastStatus.InvalidPassword -> CastPresentation(CastKind.ERROR, R.string.cast_invalid_title, R.string.status_invalid_password, Recovery.PASSWORD)
    is CastStatus.DiagnosticDone -> CastPresentation(CastKind.READY, R.string.status_diag_done, R.string.cast_ready_body)
    is CastStatus.DiagnosticPartial ->
        CastPresentation(CastKind.READY, R.string.status_diag_partial, R.string.cast_ready_body, titleArg = Hex.byte(status.page))
}
