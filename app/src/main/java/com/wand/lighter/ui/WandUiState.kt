package com.wand.lighter.ui

import com.wand.lighter.Hex
import com.wand.lighter.PasswordSource
import com.wand.lighter.WandPassword
import com.wand.lighter.BlockReason
import com.wand.lighter.cast.CastOutcome
import com.wand.lighter.cast.DiagnosticOutcome
import com.wand.lighter.cast.DiagnosticSnapshot
import com.wand.lighter.cast.LogEntry
import com.wand.lighter.community.CommunityCatalog
import com.wand.lighter.community.CommunityEffect
import com.wand.lighter.community.ShareStatus
import com.wand.lighter.spells.SpellBook
import com.wand.lighter.update.AppRelease
import java.io.File

sealed interface CastStatus {
    data object Ready : CastStatus
    data object Casting : CastStatus
    data class Launched(val code: Int, val atMillis: Long) : CastStatus
    data class Unconfirmed(val code: Int) : CastStatus
    data class Blocked(val reason: BlockReason, val detail: String) : CastStatus
    data class Rejected(val pwd: String, val auto: Boolean) : CastStatus
    data class InvalidPassword(val auto: Boolean) : CastStatus
    data object Moved : CastStatus
    /** [changedPages] is null on the first complete diagnostic, which only saves the comparison baseline. */
    data class DiagnosticDone(val pack: String?, val changedPages: Set<Int>? = null) : CastStatus
    data class DiagnosticPartial(val page: Int) : CastStatus
}

enum class EraseState { Idle, Working, Done, Failed }

sealed interface UpdatePhase {
    data object Idle : UpdatePhase
    data class Downloading(val pct: Int) : UpdatePhase
    data object Verifying : UpdatePhase
    data class Ready(val file: File) : UpdatePhase
    data object NetError : UpdatePhase
    data object Mismatch : UpdatePhase
}

data class UpdateUi(
    val offer: AppRelease? = null,
    val phase: UpdatePhase = UpdatePhase.Idle,
    val noticeHidden: Boolean = false,
    val checkedOk: Boolean = false,
    /** A check the user asked for is running. */
    val checking: Boolean = false,
    /** The last check was one the user asked for, so its result is worth spelling out. */
    val checkedByHand: Boolean = false,
)

/** What the version row in Settings says. */
enum class VersionLine { CHECKING, NEW, JUST_CHECKED, CURRENT, FAILED, UNKNOWN }

val UpdateUi.versionLine: VersionLine
    get() = when {
        checking -> VersionLine.CHECKING
        offer != null -> VersionLine.NEW
        checkedOk -> if (checkedByHand) VersionLine.JUST_CHECKED else VersionLine.CURRENT
        checkedByHand -> VersionLine.FAILED
        else -> VersionLine.UNKNOWN
    }

data class WandUiState(
    val book: SpellBook,
    val selectedCode: Int = 0x10,
    val selectedLo: Int = 0x10,
    val surprise: Boolean = false,
    val status: CastStatus = CastStatus.Ready,
    val advanced: Boolean = false,
    val diagnoseNext: Boolean = false,
    val nfcOn: Boolean = true,
    val diagnosticBaseline: DiagnosticSnapshot? = null,
    val log: List<LogEntry> = emptyList(),
    val passwordAuto: Boolean = true,
    val keyText: String = Hex.format(WandPassword.DEFAULT_KEY),
    val pwdText: String = "",
    val riskAccepted: Boolean = false,
    val shareEnabled: Boolean = true,
    val shareNoticeSeen: Boolean = false,
    val shareStatuses: Map<com.wand.lighter.community.EffectKey, ShareStatus> = emptyMap(),
    val communityCatalog: CommunityCatalog? = null,
    val erase: EraseState = EraseState.Idle,
    val update: UpdateUi = UpdateUi(),
) {
    fun passwordSource(): PasswordSource? = if (passwordAuto) {
        Hex.parse(keyText, 4)?.let { PasswordSource.FromUid(it) }
    } else {
        Hex.parse(pwdText, 4)?.let { PasswordSource.Fixed(it) }
    }

    fun select(code: Int, lo: Int): WandUiState {
        val c = code.coerceIn(0, 255)
        val l = lo.coerceIn(0, 255)
        // An ACK (or its absence) belongs to the effect that was cast: choosing another one starts ready.
        val effectStatus = status is CastStatus.Launched || status is CastStatus.Unconfirmed
        val changed = c != selectedCode || l != selectedLo
        return copy(selectedCode = c, selectedLo = l, surprise = false, status = if (changed && effectStatus) CastStatus.Ready else status)
    }

    fun afterCast(outcome: CastOutcome, castCode: Int, entries: List<LogEntry>, tagLost: Boolean = false, wandId: String? = null): WandUiState {
        val newLog = (log + entries).takeLast(MAX_LOG_ENTRIES)
        // Un fallo posterior de lectura no revoca el ACK ya recibido de la escritura.
        if (tagLost && !(outcome is CastOutcome.Sent && outcome.confirmed)) {
            return copy(status = CastStatus.Moved, log = newLog, diagnoseNext = false)
        }
        return when (outcome) {
            is CastOutcome.Sent -> {
                val at = entries.lastOrNull()?.atMillis ?: System.currentTimeMillis()
                val updatedBook = book.recordCast(castCode, outcome.lo, at, wandId, outcome.confirmed)
                copy(
                    book = updatedBook,
                    selectedCode = if (surprise) castCode else selectedCode,
                    selectedLo = if (surprise) outcome.lo else selectedLo,
                    status = if (outcome.confirmed) CastStatus.Launched(castCode, at) else CastStatus.Unconfirmed(castCode),
                    log = newLog,
                    diagnoseNext = false,
                )
            }
            is CastOutcome.Blocked -> copy(status = CastStatus.Blocked(outcome.reason, outcome.detail), log = newLog, diagnoseNext = false)
            is CastOutcome.Rejected -> copy(status = CastStatus.Rejected(outcome.pwd, passwordAuto), log = newLog, diagnoseNext = false)
        }
    }

    fun afterDiagnostic(outcome: DiagnosticOutcome, entries: List<LogEntry>): WandUiState {
        val newLog = (log + entries).takeLast(MAX_LOG_ENTRIES)
        val snapshot = if (outcome is DiagnosticOutcome.Done) DiagnosticSnapshot.fromEntries(entries) else null
        val nextStatus = when (outcome) {
            is DiagnosticOutcome.Done -> CastStatus.DiagnosticDone(
                outcome.pack,
                snapshot?.let { current -> diagnosticBaseline?.let(current::changedPages) },
            )
            is DiagnosticOutcome.Partial -> CastStatus.DiagnosticPartial(outcome.failedPage)
            is DiagnosticOutcome.NoAuth -> CastStatus.Blocked(outcome.reason, outcome.detail)
            is DiagnosticOutcome.Rejected -> CastStatus.Rejected(outcome.pwd, passwordAuto)
        }
        return copy(status = nextStatus, log = newLog, diagnoseNext = false, diagnosticBaseline = snapshot ?: diagnosticBaseline)
    }

    companion object {
        const val MAX_LOG_ENTRIES = 500
        fun initial(book: SpellBook = SpellBook.EMPTY): WandUiState = WandUiState(book = book)
    }
}

val WandUiState.showUpdateNotice: Boolean get() = update.offer != null && !update.noticeHidden

val WandUiState.showCommunityNotice: Boolean get() = riskAccepted && !shareNoticeSeen

/** Descriptions leave the phone only once the community notice was answered with sharing on. */
val WandUiState.sharing: Boolean get() = shareEnabled && shareNoticeSeen

/** Any answer to «compartir» (notice or Ajustes switch) also counts as having seen the notice. */
fun WandUiState.withShare(enabled: Boolean): WandUiState = copy(shareEnabled = enabled, shareNoticeSeen = true)

/** Share status of the last save of this (code, lo), or null if it was never shared. */
fun WandUiState.shareStatusFor(code: Int, lo: Int): ShareStatus? = shareStatuses[com.wand.lighter.community.EffectKey(code, lo)]

/** Number of wands that published exactly this (code, lo), or null. */
fun WandUiState.isSelected(code: Int, lo: Int): Boolean = !surprise && code == selectedCode && lo == selectedLo

fun WandUiState.communityBadgeFor(code: Int, lo: Int): Int? = communityCatalog?.find(code, lo)?.wandCount?.takeIf { it > 0 }

/** Published effects the user has not named themselves, most popular first. */
fun WandUiState.communityOnlyEffects(): List<CommunityEffect> {
    val own = book.named().map { it.code to it.lo }.toSet()
    return communityCatalog?.effects.orEmpty()
        .filter { (it.hi to it.lo) !in own }
        .sortedWith(compareByDescending<CommunityEffect> { it.wandCount }.thenBy { it.hi }.thenBy { it.lo })
}
