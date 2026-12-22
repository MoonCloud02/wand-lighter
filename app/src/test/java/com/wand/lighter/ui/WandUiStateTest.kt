package com.wand.lighter.ui

import com.wand.lighter.spells.seededBook
import com.wand.lighter.BlockReason
import com.wand.lighter.cast.CastOutcome
import com.wand.lighter.cast.DiagnosticOutcome
import com.wand.lighter.cast.DiagnosticSnapshot
import com.wand.lighter.cast.LogEntry
import com.wand.lighter.spells.SpellBook
import org.junit.Assert.*
import com.wand.lighter.spells.key
import org.junit.Test

class WandUiStateTest {
    private fun state() = WandUiState.initial(seededBook("Patrón con vibración", "Patrón de luz y vibración"))
    private fun sent(confirmed: Boolean = true, code: Int = 0x3D) = CastOutcome.Sent("04 B0", code, 0x10, "3F A5", confirmed)

    @Test fun epcTagLossAfterAckKeepsAcknowledgedCastAndHistory() {
        val outcome = sent().copy(epc = com.wand.lighter.EpcResult.ReadFailed(14))
        val result = state().afterCast(outcome, 0x3D, listOf(LogEntry(1234, "write", "A2 06", "0A")), tagLost = true)
        assertEquals(CastStatus.Launched(0x3D, 1234), result.status)
        assertEquals(listOf(0x3D), result.book.porDescribir().map { it.code })
    }

    @Test fun tagLossWithoutWriteAckStillShowsMovedWithoutRecordingCast() {
        val initial = state()
        val result = initial.afterCast(sent(confirmed = false), 0x3D, emptyList(), tagLost = true)
        assertEquals(CastStatus.Moved, result.status)
        assertEquals(initial.book, result.book)
    }

    @Test fun launchedConfirmedRecordsCastAndStamps() {
        val result = state().afterCast(sent(), 0x3D, listOf(LogEntry(1234, "write", "A2 06", "0A")))
        assertEquals(CastStatus.Launched(0x3D, 1234), result.status)
        assertEquals(listOf(0x3D), result.book.porDescribir().map { it.code })
    }

    @Test fun unconfirmedDoesNotStamp() {
        val result = state().afterCast(sent(confirmed = false), 0x3D, emptyList())
        assertEquals(CastStatus.Unconfirmed(0x3D), result.status)
        assertEquals(listOf(0x3D), result.book.porDescribir().map { it.code })
    }

    @Test fun blockedLeavesBookUntouched() {
        val initial = state()
        val result = initial.afterCast(CastOutcome.Blocked("UID", BlockReason.UNKNOWN_CHIP, "version"), 0x3D, emptyList())
        assertEquals(initial.book, result.book)
        assertTrue(result.status is CastStatus.Blocked)
    }

    @Test fun surpriseRevealsCodeAfterCast() {
        val result = state().copy(surprise = true).afterCast(sent(), 0x3D, emptyList())
        assertEquals(0x3D, result.selectedCode)
        assertTrue(result.surprise)
    }

    @Test fun invalidKeySendsNothing() {
        assertNull(state().copy(keyText = "62 6A").passwordSource())
    }

    @Test fun castGateRejectsReentry() {
        val gate = CastGate()
        assertFalse(gate.tryEnter(riskAccepted = false))
        assertTrue(gate.tryEnter(riskAccepted = true))
        assertFalse(gate.tryEnter(riskAccepted = true))
        gate.exit()
        assertTrue(gate.tryEnter(riskAccepted = true))
    }

    @Test fun logIsCappedAt500() {
        val entries = (0 until 600).map { LogEntry(it.toLong(), "read", "30 0A", null) }
        val result = state().afterCast(sent(), 0x3D, entries)
        assertEquals(500, result.log.size)
        assertEquals(100L, result.log.first().atMillis)
        assertEquals(599L, result.log.last().atMillis)
    }

    @Test fun diagnosticAlwaysDisarmsAndMapsPartial() {
        val result = state().copy(diagnoseNext = true)
            .afterDiagnostic(DiagnosticOutcome.Partial("UID", 0x0C), emptyList())
        assertEquals(CastStatus.DiagnosticPartial(0x0C), result.status)
        assertFalse(result.diagnoseNext)
    }

    @Test fun selectingAnotherEffectClearsItsAck() {
        val acked = state().copy(selectedCode = 0x3D, status = CastStatus.Launched(0x3D, 1234))
        assertEquals(CastStatus.Ready, acked.select(0x2A, 0x10).status)
        assertEquals(CastStatus.Ready, acked.select(0x3D, 0x90).status)
        assertEquals(acked.status, acked.select(0x3D, 0x10).status)
    }

    @Test fun selectingKeepsWandLevelStatus() {
        val blocked = state().copy(status = CastStatus.Blocked(BlockReason.NO_CONFIG, ""))
        assertEquals(blocked.status, blocked.select(0x2A, 0x10).status)
    }

    @Test fun afterCastSentPassesWandIdToBook() {
        val result = state().afterCast(sent(), 0x3D, listOf(LogEntry(1, "write", "A2 06", "0A")), wandId = "w1")
        assertEquals("w1", result.book[0x3D, 0x10]!!.lastWandId)
    }

    private fun eff(hi: Int, lo: Int, wands: Int) = com.wand.lighter.community.CommunityEffect(hi, lo, "e$hi-$lo", null, null, null, null, wands)

    @Test fun showCommunityNoticeOnlyForAcceptedRiskAndUnseenNotice() {
        assertFalse(state().showCommunityNotice)
        assertTrue(state().copy(riskAccepted = true).showCommunityNotice)
        assertFalse(state().copy(riskAccepted = true, shareNoticeSeen = true).showCommunityNotice)
    }

    @Test fun badgeMatchesOnlyExactHiAndLo() {
        val s = state().copy(communityCatalog = com.wand.lighter.community.CommunityCatalog(1, listOf(eff(0x89, 0x91, 7))))
        assertEquals(7, s.communityBadgeFor(0x89, 0x91))
        assertNull(s.communityBadgeFor(0x89, 0x90))
    }

    @Test fun shareStatusMatchesOnlyExactHiAndLo() {
        val s = state().copy(shareStatuses = mapOf(com.wand.lighter.community.EffectKey(0x89, 0x90) to com.wand.lighter.community.ShareStatus.SENT))
        assertEquals(com.wand.lighter.community.ShareStatus.SENT, s.shareStatusFor(0x89, 0x90))
        assertNull(s.shareStatusFor(0x89, 0x91))
    }

    @Test fun communityOnlyEffectsExcludesOwnNamedAndSortsByWands() {
        val book = SpellBook(listOf(com.wand.lighter.spells.Spell(0x89, 0x90, name = "mine")).associateBy { it.key })
        val s = state().copy(
            book = book,
            communityCatalog = com.wand.lighter.community.CommunityCatalog(1, listOf(eff(0x89, 0x90, 9), eff(0x20, 0x10, 3), eff(0x10, 0x10, 3), eff(0x89, 0x91, 5))),
        )
        assertEquals(listOf(0x89 to 0x91, 0x10 to 0x10, 0x20 to 0x10), s.communityOnlyEffects().map { it.hi to it.lo })
    }

    @Test fun noCatalogMeansNoBadgesAndNoCommunityEffects() {
        assertNull(state().communityBadgeFor(0x10, 0x10))
        assertTrue(state().communityOnlyEffects().isEmpty())
    }

    @Test fun badgeHiddenForBundledEntries() {
        val s = state().copy(communityCatalog = com.wand.lighter.community.CommunityCatalog(1, listOf(eff(0x2A, 0x10, 0), eff(0x21, 0x10, 2))))
        assertNull(s.communityBadgeFor(0x2A, 0x10))
        assertEquals(2, s.communityBadgeFor(0x21, 0x10))
    }

    @Test fun selectedMatchesHiAndLo() {
        val s = state().select(0x88, 0x90)
        assertTrue(s.isSelected(0x88, 0x90))
        assertFalse(s.isSelected(0x88, 0x10))
        assertFalse(s.copy(surprise = true).isSelected(0x88, 0x90))
    }

    @Test fun freshInstallHasNoNamedSeed() = assertNull(WandUiState.initial().book[0x10, 0x10]?.name)

    @Test fun switchingShareOffBeforeTheNoticeCountsAsAnswered() {
        val s = WandUiState.initial().copy(riskAccepted = true, shareNoticeSeen = false, shareEnabled = true).withShare(false)
        assertFalse(s.shareEnabled)
        assertTrue(s.shareNoticeSeen)
        assertFalse(s.showCommunityNotice)
    }

    @Test fun switchingShareOnMarksNoticeSeen() {
        val s = WandUiState.initial().copy(riskAccepted = true, shareNoticeSeen = false, shareEnabled = false).withShare(true)
        assertTrue(s.shareEnabled)
        assertTrue(s.shareNoticeSeen)
    }

    @Test fun sharingNeedsTheNoticeAnswered() {
        val unanswered = WandUiState.initial().copy(riskAccepted = true, shareNoticeSeen = false, shareEnabled = true)
        assertFalse(unanswered.sharing)
        assertTrue(unanswered.copy(shareNoticeSeen = true).sharing)
        assertFalse(unanswered.copy(shareNoticeSeen = true, shareEnabled = false).sharing)
    }

    private fun release() = com.wand.lighter.update.AppRelease(5, "1.5", "u", "h", 1, "n")

    @Test fun updateNoticeShowsWithOfferNotHidden() {
        assertTrue(state().copy(update = UpdateUi(offer = release())).showUpdateNotice)
    }

    @Test fun updateNoticeHiddenWhenDismissed() {
        assertFalse(state().copy(update = UpdateUi(offer = release(), noticeHidden = true)).showUpdateNotice)
    }

    @Test fun versionLineFollowsTheCheck() {
        assertEquals(VersionLine.UNKNOWN, UpdateUi().versionLine)
        assertEquals(VersionLine.CURRENT, UpdateUi(checkedOk = true).versionLine)
        assertEquals(VersionLine.JUST_CHECKED, UpdateUi(checkedOk = true, checkedByHand = true).versionLine)
        assertEquals(VersionLine.FAILED, UpdateUi(checkedByHand = true).versionLine)
        assertEquals(VersionLine.NEW, UpdateUi(offer = release(), checkedByHand = true).versionLine)
        assertEquals(VersionLine.CHECKING, UpdateUi(offer = release(), checking = true).versionLine)
    }

    @Test fun updateNoticeFalseWithoutOffer() {
        assertFalse(state().showUpdateNotice)
    }

    @Test fun completeDiagnosticStoresThenReplacesBaseline() {
        val first = state().afterDiagnostic(DiagnosticOutcome.Done("UID", "PACK"), diagnosticEntries(0x10))
        assertNotNull(first.diagnosticBaseline)
        assertNull((first.status as CastStatus.DiagnosticDone).changedPages)

        val second = first.afterDiagnostic(DiagnosticOutcome.Done("UID", "PACK"), diagnosticEntries(0x20))
        assertEquals(setOf(0x06, 0x30, 0x31, 0x32, 0x33, 0x80, 0x81, 0x82, 0x83), (second.status as CastStatus.DiagnosticDone).changedPages)
        assertEquals(DiagnosticSnapshot.fromEntries(diagnosticEntries(0x20)), second.diagnosticBaseline)
    }

    @Test fun diagnosticComparisonFindsPage28Change() {
        val baseline = state().afterDiagnostic(DiagnosticOutcome.Done("UID", "PACK"), diagnosticEntries(0x10))
        val afterTenTen = baseline.afterDiagnostic(DiagnosticOutcome.Done("UID", "PACK"), diagnosticEntries(0x10, p28FourthByte = 0x00))
        assertEquals(setOf(0x28), (afterTenTen.status as CastStatus.DiagnosticDone).changedPages)
    }

    @Test fun incompleteOrRejectedDiagnosticKeepsBaseline() {
        val baseline = state().afterDiagnostic(DiagnosticOutcome.Done("UID", "PACK"), diagnosticEntries(0x10))
        val partial = baseline.afterDiagnostic(DiagnosticOutcome.Partial("UID", 0x30), emptyList())
        val rejected = baseline.afterDiagnostic(DiagnosticOutcome.Rejected("UID", "PWD"), emptyList())
        val incompleteLog = baseline.afterDiagnostic(DiagnosticOutcome.Done("UID", "PACK"), listOf(LogEntry(4, "READ p04", "30 04", "00")))

        assertEquals(baseline.diagnosticBaseline, partial.diagnosticBaseline)
        assertEquals(baseline.diagnosticBaseline, rejected.diagnosticBaseline)
        assertEquals(baseline.diagnosticBaseline, incompleteLog.diagnosticBaseline)
        assertNull((incompleteLog.status as CastStatus.DiagnosticDone).changedPages)
    }

    private fun diagnosticEntries(start: Int, p28FourthByte: Int = 0x12): List<LogEntry> =
        listOf(0x00, 0x04, 0x08, 0x0C, 0x10, 0x14, 0x18, 0x1C, 0x20, 0x24, 0x28, 0x2C, 0x30, 0x80, 0xE3, 0xE8).map { page ->
            val bytes = when (page) {
                0x04 -> List(16) { if (it in 8..11) start else 0 }
                0x28 -> List(16) { if (it == 3) p28FourthByte else 0 }
                0x30, 0x80 -> (start until start + 16).toList()
                else -> List(16) { 0 }
            }
            LogEntry(page.toLong(), "READ p${"%02X".format(page)}", "30 ${"%02X".format(page)}", bytes.joinToString(" ") { "%02X".format(it) })
        }
}
