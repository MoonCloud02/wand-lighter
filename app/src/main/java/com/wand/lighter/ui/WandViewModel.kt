package com.wand.lighter.ui

import android.app.Application
import android.nfc.Tag
import android.nfc.tech.NfcA
import androidx.lifecycle.AndroidViewModel
import com.wand.lighter.Hex
import com.wand.lighter.R
import com.wand.lighter.WandPassword
import com.wand.lighter.cast.RecordingTransceiver
import com.wand.lighter.cast.WandSession
import com.wand.lighter.nfc.NfcATransceiver
import com.wand.lighter.spells.SpellBook
import com.wand.lighter.spells.SpellBookJson
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CastGate {
    private val entered = AtomicBoolean(false)
    fun tryEnter(riskAccepted: Boolean): Boolean = riskAccepted && entered.compareAndSet(false, true)
    fun exit() { entered.set(false) }
}

class WandViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("wand", Application.MODE_PRIVATE)
    private val gate = CastGate()
    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<WandUiState> = _state.asStateFlow()

    fun onTag(tag: Tag) {
        if (!gate.tryEnter(_state.value.riskAccepted)) return
        try {
            val before = _state.value
            val source = before.passwordSource()
            if (source == null) {
                _state.value = before.copy(status = CastStatus.InvalidPassword(auto = before.passwordAuto))
                return
            }
            val nfca = NfcA.get(tag) ?: run {
                _state.value = before.copy(status = CastStatus.Moved, diagnoseNext = false)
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
                    _state.value = if (nfcTransceiver.tagLost) {
                        _state.value.copy(status = CastStatus.Moved, diagnoseNext = false, log = (_state.value.log + recorder.entries).takeLast(WandUiState.MAX_LOG_ENTRIES))
                    } else _state.value.afterDiagnostic(result, recorder.entries)
                    persist(_state.value)
                } else {
                    _state.value = _state.value.copy(status = CastStatus.Casting)
                    val code = if (nowState.surprise) nowState.selectedCode else nowState.selectedCode
                    val result = WandSession.cast(recorder, uid, source, code, nowState.selectedLo)
                    (result as? com.wand.lighter.cast.CastOutcome.Sent)?.epc?.let(recorder::recordEpc)
                    _state.value = _state.value.afterCast(result, code, recorder.entries, tagLost = nfcTransceiver.tagLost)
                    persist(_state.value)
                }
            } catch (_: android.nfc.TagLostException) {
                _state.value = _state.value.copy(status = CastStatus.Moved, diagnoseNext = false, log = (_state.value.log + recorder.entries).takeLast(WandUiState.MAX_LOG_ENTRIES))
                persist(_state.value)
            } catch (_: Exception) {
                _state.value = _state.value.copy(status = CastStatus.Moved, diagnoseNext = false, log = (_state.value.log + recorder.entries).takeLast(WandUiState.MAX_LOG_ENTRIES))
                persist(_state.value)
            } finally {
                try { nfca.close() } catch (_: Exception) { }
            }
        } finally {
            gate.exit()
        }
    }

    fun selectCode(code: Int, lo: Int) { update { it.copy(selectedCode = code.coerceIn(0, 255), selectedLo = lo.coerceIn(0, 255), surprise = false) } }
    fun armSurprise() { update { it.copy(selectedCode = kotlin.random.Random.nextInt(256), selectedLo = 0x10, surprise = true, status = CastStatus.Ready) } }
    fun describe(code: Int, name: String, note: String?, observedColor: String?, observedPattern: String?, vibrates: Boolean?) {
        update {
            it.copy(
                book = it.book.describe(
                    code = code,
                    name = name.trim(),
                    note = note?.trim()?.ifEmpty { null },
                    observedColor = observedColor,
                    observedPattern = observedPattern,
                    vibrates = vibrates,
                ),
                selectedCode = code,
            )
        }
    }
    fun setPasswordAuto(value: Boolean) { update { it.copy(passwordAuto = value) } }
    fun setKey(value: String) { update { it.copy(keyText = value) } }
    fun resetKey() { setKey(Hex.format(WandPassword.DEFAULT_KEY)) }
    fun setManualPwd(value: String) { update { it.copy(pwdText = value) } }
    fun setAdvanced(value: Boolean) { update { it.copy(advanced = value) } }
    fun armDiagnostic() { update { it.copy(diagnoseNext = true, status = CastStatus.Ready) } }
    fun clearLog() { update { it.copy(log = emptyList()) } }
    fun toggleFavorite(code: Int, lo: Int) { update { it.copy(book = it.book.toggleFavorite(code, lo)) } }
    /** Debug builds only (MainActivity): shows a cast state without NFC, for screenshots. */
    fun previewStatus(status: CastStatus) { update { it.copy(status = status) } }
    fun acceptRisk() { update { it.copy(riskAccepted = true) } }

    private inline fun update(transform: (WandUiState) -> WandUiState) {
        _state.value = transform(_state.value)
        persist(_state.value)
    }

    private fun loadState(): WandUiState {
        val seed = SpellBook.seed(
            getApplication<Application>().getString(R.string.seed_spell_name),
            getApplication<Application>().getString(R.string.seed_spell_note),
        )
        val book = SpellBookJson.decode(prefs.getString("spells", null), seed)
        val state = WandUiState.initial(book).copy(
            selectedCode = prefs.getInt("selectedCode", 0x10).coerceIn(0, 255),
            selectedLo = prefs.getInt("selectedLo", 0x10).coerceIn(0, 255),
            surprise = prefs.getBoolean("surprise", false),
            advanced = prefs.getBoolean("advanced", false),
            riskAccepted = prefs.getBoolean("riskAccepted", false),
            passwordAuto = prefs.getBoolean("pwdMode", true),
            keyText = prefs.getString("key", Hex.format(WandPassword.DEFAULT_KEY)) ?: Hex.format(WandPassword.DEFAULT_KEY),
            pwdText = prefs.getString("pwd", "") ?: "",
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
            .apply()
    }
}
