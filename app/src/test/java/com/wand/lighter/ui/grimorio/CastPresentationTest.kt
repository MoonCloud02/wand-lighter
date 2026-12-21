package com.wand.lighter.ui.grimorio

import com.wand.lighter.BlockReason
import com.wand.lighter.R
import com.wand.lighter.ui.CastStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CastPresentationTest {
    @Test fun ackOnlyForShownEffect() {
        val other = castPresentation(CastStatus.Launched(0x2A, 1234), shownCode = 0x21)
        assertEquals(CastKind.READY, other.kind)
        assertNull(other.ackAtMillis)
        val same = castPresentation(CastStatus.Launched(0x2A, 1234), shownCode = 0x2A)
        assertEquals(CastKind.ACK, same.kind)
        assertEquals(1234L, same.ackAtMillis)
    }

    @Test fun authLimitedIsLockedNotUnknown() {
        val p = castPresentation(CastStatus.Blocked(BlockReason.AUTH_LIMITED, ""), 0x10)
        assertEquals(R.string.cast_locked_title, p.title)
    }

    @Test fun everyBlockReasonIsError() {
        BlockReason.entries.forEach { reason ->
            val p = castPresentation(CastStatus.Blocked(reason, ""), 0x10)
            assertEquals(reason.name, CastKind.ERROR, p.kind)
            assertEquals(reason.name, Recovery.SETTINGS, p.recovery)
        }
    }

    @Test fun unconfirmedOffersDescribe() {
        assertEquals(Recovery.DESCRIBE, castPresentation(CastStatus.Unconfirmed(0x10), 0x10).recovery)
    }

    @Test fun rejectedAndInvalidOfferPassword() {
        assertEquals(Recovery.PASSWORD, castPresentation(CastStatus.Rejected("00000000", true), 0x10).recovery)
        assertEquals(Recovery.PASSWORD, castPresentation(CastStatus.InvalidPassword(false), 0x10).recovery)
    }

    @Test fun movedHasNoRecovery() {
        val p = castPresentation(CastStatus.Moved, 0x10)
        assertEquals(CastKind.ERROR, p.kind)
        assertNull(p.recovery)
    }

    @Test fun unconfirmedForOtherCodeIsReady() {
        assertEquals(CastKind.READY, castPresentation(CastStatus.Unconfirmed(0x2A), shownCode = 0x21).kind)
        assertEquals(CastKind.ERROR, castPresentation(CastStatus.Unconfirmed(0x2A), shownCode = 0x2A).kind)
    }

    @Test fun invalidPasswordHasOwnMessage() {
        val p = castPresentation(CastStatus.InvalidPassword(true), 0x10)
        assertEquals(R.string.cast_invalid_title, p.title)
        assertEquals(R.string.status_invalid_password, p.body)
    }

    @Test fun blockedShowsItsReasonAndDetail() {
        val p = castPresentation(CastStatus.Blocked(BlockReason.UNKNOWN_CHIP, "00 04 04"), 0x10)
        assertEquals(R.string.block_unknown_chip, p.body)
        assertEquals("00 04 04", p.bodyArg)
    }

    @Test fun diagnosticSaysWhetherPagesChanged() {
        assertEquals(R.string.status_diag_first, castPresentation(CastStatus.DiagnosticDone("3F A5"), 0x10).body)
        assertEquals(R.string.status_diag_none, castPresentation(CastStatus.DiagnosticDone("3F A5", emptySet()), 0x10).body)
        val changed = castPresentation(CastStatus.DiagnosticDone("3F A5", setOf(0x31, 0x28, 0x06)), 0x10)
        assertEquals(R.string.status_diag_changed, changed.body)
        assertEquals("p06, p28, p31", changed.bodyArg)
    }
}
