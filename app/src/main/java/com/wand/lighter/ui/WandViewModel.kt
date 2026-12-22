package com.wand.lighter.ui

import android.app.Application
import android.nfc.Tag
import android.nfc.tech.NfcA
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wand.lighter.AppLanguages
import com.wand.lighter.BuildConfig
import com.wand.lighter.Hex
import com.wand.lighter.R
import com.wand.lighter.WandPassword
import com.wand.lighter.cast.RecordingTransceiver
import com.wand.lighter.cast.WandSession
import com.wand.lighter.community.Community
import com.wand.lighter.community.CommunityCatalog
import com.wand.lighter.community.CommunityCatalogJson
import com.wand.lighter.community.EffectKey
import com.wand.lighter.community.Observation
import com.wand.lighter.community.fromSpell
import com.wand.lighter.nfc.NfcATransceiver
import com.wand.lighter.spells.SpellBook
import com.wand.lighter.spells.SpellBookJson
import com.wand.lighter.update.DownloadResult
import com.wand.lighter.update.downloadRelease
import com.wand.lighter.update.signedLikeMe
import com.wand.lighter.update.updateApkFile
import com.wand.lighter.update.updateDir
import java.io.File
import java.net.HttpURLConnection
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.isActive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CastGate {
    private val entered = AtomicBoolean(false)
    fun tryEnter(riskAccepted: Boolean): Boolean = riskAccepted && entered.compareAndSet(false, true)
    fun exit() { entered.set(false) }
}

class WandViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("wand", Application.MODE_PRIVATE)
    private val gate = CastGate()
    // Declared before _state: loadState() reads it.
    private val bundled: CommunityCatalog? = runCatching {
        app.assets.open("catalog.json").bufferedReader().use { CommunityCatalogJson.parse(it.readText()) }
    }.getOrNull()
    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<WandUiState> = _state.asStateFlow()
    private val community = Community.get(app)

    init {
        viewModelScope.launch {
            community.store.statuses.collect { statuses -> _state.update { it.copy(shareStatuses = statuses) } }
        }
        val now = System.currentTimeMillis()
        if (community.catalog.isDue(now)) {
            viewModelScope.launch {
                val fresh = withContext(Dispatchers.IO) { community.catalog.refresh(community.api, now) }
                if (fresh != null) _state.update { it.copy(communityCatalog = fresh.plus(bundled)) }
            }
        }
        _state.update { it.copy(update = currentUpdateUi(it.update)) }
        if (_state.value.update.offer == null) {
            // Nothing to install: an APK left from an earlier upgrade only takes space.
            viewModelScope.launch(Dispatchers.IO) { updateDir(app).listFiles()?.forEach { it.delete() } }
        }
        val s = _state.value
        if (s.sharing && community.store.next() != null) Community.scheduleSend(app)
    }

    fun onTag(tag: Tag) {
        if (!gate.tryEnter(_state.value.riskAccepted)) return
        try {
            val before = _state.value
            val source = before.passwordSource()
            if (source == null) {
                _state.update { it.copy(status = CastStatus.InvalidPassword(auto = it.passwordAuto)) }
                return
            }
            val nfca = NfcA.get(tag) ?: run {
                _state.update { it.copy(status = CastStatus.Moved, diagnoseNext = false) }
                persist(_state.value)
                return
            }
            val uid = tag.id
            val nfcTransceiver = NfcATransceiver(nfca)
            val recorder = RecordingTransceiver(nfcTransceiver, System::currentTimeMillis)
            try {
                nfca.connect()
                nfca.timeout = 600
                val nowState = _state.value
                if (nowState.diagnoseNext) {
                    val result = WandSession.diagnose(recorder, uid, source)
                    (result as? com.wand.lighter.cast.DiagnosticOutcome.Done)?.epc?.let(recorder::recordEpc)
                    _state.update {
                        if (nfcTransceiver.tagLost) {
                            it.copy(status = CastStatus.Moved, diagnoseNext = false, log = (it.log + recorder.entries).takeLast(WandUiState.MAX_LOG_ENTRIES))
                        } else it.afterDiagnostic(result, recorder.entries)
                    }
                    persist(_state.value)
                } else {
                    _state.update { it.copy(status = CastStatus.Casting) }
                    val code = if (nowState.surprise) nowState.selectedCode else nowState.selectedCode
                    val result = WandSession.cast(recorder, uid, source, code, nowState.selectedLo)
                    // Only a tag that took the cast is a wand; other NfcA tags get no id.
                    val wandId = if (result is com.wand.lighter.cast.CastOutcome.Sent) community.ids.wandIdFor(uid) else null
                    (result as? com.wand.lighter.cast.CastOutcome.Sent)?.epc?.let(recorder::recordEpc)
                    _state.update { it.afterCast(result, code, recorder.entries, tagLost = nfcTransceiver.tagLost, wandId = wandId) }
                    persist(_state.value)
                }
            } catch (_: android.nfc.TagLostException) {
                _state.update { it.copy(status = CastStatus.Moved, diagnoseNext = false, log = (it.log + recorder.entries).takeLast(WandUiState.MAX_LOG_ENTRIES)) }
                persist(_state.value)
            } catch (_: Exception) {
                _state.update { it.copy(status = CastStatus.Moved, diagnoseNext = false, log = (it.log + recorder.entries).takeLast(WandUiState.MAX_LOG_ENTRIES)) }
                persist(_state.value)
            } finally {
                try { nfca.close() } catch (_: Exception) { }
            }
        } finally {
            gate.exit()
        }
    }

    fun selectCode(code: Int, lo: Int) { update { it.select(code, lo) } }
    fun armSurprise() { update { it.copy(selectedCode = kotlin.random.Random.nextInt(256), selectedLo = 0x10, surprise = true, status = CastStatus.Ready) } }
    /** [select] is false from Detalle: annotating there must not change what Lanzar casts. */
    fun describe(code: Int, lo: Int, name: String?, note: String?, observedColor: String?, observedPattern: String?, vibrates: Boolean?, select: Boolean = true) {
        update {
            it.copy(
                book = it.book.describe(
                    code = code,
                    lo = lo,
                    name = name?.trim()?.ifEmpty { null },
                    note = note?.trim()?.ifEmpty { null },
                    observedColor = observedColor,
                    observedPattern = observedPattern,
                    vibrates = vibrates,
                    atMillis = System.currentTimeMillis(),
                ),
            ).let { s -> if (select) s.select(code, lo) else s }
        }
        val s = _state.value
        val spell = s.book[code, lo] ?: return
        val observation = if (s.sharing) {
            Observation.fromSpell(
                spell = spell,
                installId = community.ids.installId(),
                today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
                appVersion = BuildConfig.VERSION_NAME.take(20),
                locale = AppLanguages.current(getApplication()).languageOr(Locale.getDefault().language).take(10),
                id = UUID.randomUUID().toString(),
            )
        } else null
        if (observation != null) {
            community.store.enqueue(observation)
            Community.scheduleSend(getApplication())
        } else {
            // Kept on the phone only: an older save's «Enviado» no longer describes this one.
            community.store.forget(EffectKey(code, lo))
        }
    }
    fun setPasswordAuto(value: Boolean) { update { it.copy(passwordAuto = value) } }
    fun setKey(value: String) { update { it.copy(keyText = value) } }
    fun resetKey() { setKey(Hex.format(WandPassword.DEFAULT_KEY)) }
    fun setManualPwd(value: String) { update { it.copy(pwdText = value) } }
    fun setAdvanced(value: Boolean) { update { it.copy(advanced = value) } }
    fun armDiagnostic() { update { it.copy(diagnoseNext = true, status = CastStatus.Ready) } }
    fun toggleFavorite(code: Int, lo: Int) { update { it.copy(book = it.book.toggleFavorite(code, lo)) } }
    /** Debug builds only (MainActivity): shows a cast state without NFC, for screenshots. */
    fun setNfcOn(on: Boolean) { _state.update { it.copy(nfcOn = on) } }

    fun previewStatus(status: CastStatus) { update { it.copy(status = status) } }
    fun acceptRisk(share: Boolean) {
        update { it.copy(riskAccepted = true, shareNoticeSeen = true, shareEnabled = share) }
    }

    fun answerCommunityNotice(share: Boolean) = setShare(share)

    fun setShare(enabled: Boolean) {
        update { it.withShare(enabled) }
        if (enabled) {
            Community.scheduleSend(getApplication())
        } else {
            community.store.clearQueue()
            Community.cancelSend(getApplication())
        }
    }

    fun eraseMyContributions() {
        update { it.copy(erase = EraseState.Working) }
        viewModelScope.launch {
            val ok = try {
                val forgotten = withContext(Dispatchers.IO) { community.api.forget(community.ids.installId()) }
                if (forgotten) {
                    community.store.forgetAll()
                    Community.cancelSend(getApplication())
                }
                forgotten
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            _state.update { it.copy(erase = if (ok) EraseState.Done else EraseState.Failed) }
        }
    }

    private fun currentUpdateUi(previous: UpdateUi): UpdateUi {
        val offer = community.update.offer(BuildConfig.VERSION_CODE)
        return previous.copy(
            offer = offer,
            noticeHidden = offer != null && community.update.hiddenCode() == offer.versionCode,
            checkedOk = community.update.checkedOk(),
        )
    }

    private var checkJob: Job? = null

    /** Looks for a newer release: when due each time the app comes to the front, or right away if the user asks. */
    fun checkForUpdate(byHand: Boolean = false) {
        val now = System.currentTimeMillis()
        if (byHand) _state.update { it.copy(update = it.update.copy(checking = true)) }
        // A check already running answers for this one too.
        if (checkJob?.isActive == true || (!byHand && !community.update.isDue(now))) return
        checkJob = viewModelScope.launch {
            withContext(Dispatchers.IO) { community.update.refresh(community.api, now) }
            _state.update { s ->
                val busy = s.update.phase.let { it is UpdatePhase.Downloading || it == UpdatePhase.Verifying || it is UpdatePhase.Ready }
                // A download in flight belongs to the offer it started with; keep both.
                val next = if (busy) s.update.copy(checkedOk = community.update.checkedOk()) else currentUpdateUi(s.update)
                s.copy(update = next.copy(checking = false, checkedByHand = s.update.checking))
            }
        }
    }

    private var updateJob: Job? = null
    @Volatile private var connection: HttpURLConnection? = null

    private fun setPhase(phase: UpdatePhase) {
        _state.update { it.copy(update = it.update.copy(phase = phase)) }
    }

    fun startUpdate() {
        val offer = _state.value.update.offer ?: return
        val previous = updateJob
        // Still downloading: a second tap changes nothing. A cancelled job counts as gone (it is unwinding).
        if (previous?.isActive == true) return
        val app = getApplication<Application>()
        setPhase(UpdatePhase.Downloading(0))
        updateJob = viewModelScope.launch {
            // Never two downloads at once: wait for the cancelled one to finish cleaning up.
            try {
                previous?.join()
            } catch (e: CancellationException) {
                // Cancelled while waiting: still outlast every earlier job, so the chain never overlaps.
                withContext(NonCancellable) { previous?.join() }
                throw e
            }
            setPhase(UpdatePhase.Downloading(0))
            var last = 0
            val result = try {
                withContext(Dispatchers.IO) {
                    val r = try {
                        downloadRelease(offer, updateDir(app), { pct ->
                            if (pct != last && isActive) {
                                last = pct
                                setPhase(UpdatePhase.Downloading(pct))
                            }
                        }, isCancelled = { !isActive }, onConnection = { connection = it })
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        DownloadResult.NetError
                    } finally {
                        connection = null
                    }
                    if (r is DownloadResult.Ok) {
                        if (!isActive) throw CancellationException()
                        setPhase(UpdatePhase.Verifying)
                        val signed = try {
                            signedLikeMe(app, r.file, offer.versionCode)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            false
                        }
                        if (signed) r else { r.file.delete(); DownloadResult.Mismatch }
                    } else r
                }
            } catch (e: CancellationException) {
                // Whatever is left of a cancelled download goes away.
                withContext(NonCancellable + Dispatchers.IO) {
                    updateApkFile(updateDir(app), offer.versionCode).delete()
                }
                // Last write of a cancelled job, so no late progress can leave the UI on a dead download.
                setPhase(UpdatePhase.Idle)
                throw e
            }
            if (!isActive) {
                setPhase(UpdatePhase.Idle)
                return@launch
            }
            setPhase(
                when (result) {
                    is DownloadResult.Ok -> UpdatePhase.Ready(result.file)
                    DownloadResult.NetError -> UpdatePhase.NetError
                    DownloadResult.Mismatch -> UpdatePhase.Mismatch
                },
            )
        }
    }

    fun cancelUpdate() {
        updateJob?.cancel()
        // A blocked read only ends when the socket closes; disconnect off the main thread.
        connection?.let { c -> viewModelScope.launch(Dispatchers.IO) { runCatching { c.disconnect() } } }
        setPhase(UpdatePhase.Idle)
    }

    fun hideUpdateNotice() {
        val offer = _state.value.update.offer ?: return
        community.update.hide(offer.versionCode)
        _state.update { it.copy(update = it.update.copy(noticeHidden = true)) }
    }

    /** The verified APK to install. The phase stays Ready so «Instalar» can be tapped again. */
    fun consumeReady(): File? {
        val phase = _state.value.update.phase as? UpdatePhase.Ready ?: return null
        if (phase.file.exists()) return phase.file
        setPhase(UpdatePhase.Idle)
        return null
    }

    fun dismissEraseResult() { _state.update { it.copy(erase = EraseState.Idle) } }

    private inline fun update(transform: (WandUiState) -> WandUiState) {
        _state.update { transform(it) }
        persist(_state.value)
    }

    private fun loadState(): WandUiState {
        val book = SpellBookJson.decode(prefs.getString("spells", null), SpellBook.EMPTY).withoutUntouchedSeed()
        val state = WandUiState.initial(book).copy(
            selectedCode = prefs.getInt("selectedCode", 0x10).coerceIn(0, 255),
            selectedLo = prefs.getInt("selectedLo", 0x10).coerceIn(0, 255),
            surprise = prefs.getBoolean("surprise", false),
            advanced = prefs.getBoolean("advanced", false),
            riskAccepted = prefs.getBoolean("riskAccepted", false),
            passwordAuto = prefs.getBoolean("pwdMode", true),
            keyText = prefs.getString("key", Hex.format(WandPassword.DEFAULT_KEY)) ?: Hex.format(WandPassword.DEFAULT_KEY),
            pwdText = prefs.getString("pwd", "") ?: "",
            shareEnabled = prefs.getBoolean("community_share", true),
            shareNoticeSeen = prefs.getBoolean("community_notice_seen", false),
            communityCatalog = Community.get(getApplication()).catalog.load()?.plus(bundled) ?: bundled,
        )
        return state
    }

    private fun persist(s: WandUiState) {
        prefs.edit()
            .putBoolean("pwdMode", s.passwordAuto)
            .putString("key", s.keyText)
            .putString("pwd", s.pwdText)
            .putString("spells", SpellBookJson.encode(s.book))
            .putInt("selectedCode", s.selectedCode)
            .putInt("selectedLo", s.selectedLo)
            .putBoolean("surprise", s.surprise)
            .putBoolean("advanced", s.advanced)
            .putBoolean("riskAccepted", s.riskAccepted)
            .putBoolean("community_share", s.shareEnabled)
            .putBoolean("community_notice_seen", s.shareNoticeSeen)
            .apply()
    }
}
