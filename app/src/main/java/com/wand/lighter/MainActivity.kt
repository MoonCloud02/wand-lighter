package com.wand.lighter

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import android.content.pm.ApplicationInfo
import com.wand.lighter.ui.CastStatus
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.wand.lighter.ui.WandApp
import com.wand.lighter.ui.WandViewModel

class MainActivity : ComponentActivity(), NfcAdapter.ReaderCallback {
    private val viewModel: WandViewModel by viewModels()
    private val nfcAdapter: NfcAdapter? by lazy { NfcAdapter.getDefaultAdapter(this) }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguages.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent { WandApp(viewModel) }
        if (savedInstanceState == null && applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            debugStatus(intent.getStringExtra("preview_status"))?.let(viewModel::previewStatus)
        }
    }

    // NFC can be switched from the quick settings shade without pausing the activity.
    private val nfcState = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val on = intent.getIntExtra(NfcAdapter.EXTRA_ADAPTER_STATE, NfcAdapter.STATE_OFF) == NfcAdapter.STATE_ON
            viewModel.setNfcOn(on)
            if (on && lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) enableReader()
        }
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(this, nfcState, IntentFilter(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        viewModel.checkForUpdate()
    }

    override fun onStop() {
        unregisterReceiver(nfcState)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        // No adapter at all is out of scope here: the manifest requires NFC.
        viewModel.setNfcOn(nfcAdapter?.isEnabled ?: true)
        enableReader()
    }

    private fun enableReader() {
        nfcAdapter?.enableReaderMode(
            this,
            this,
            NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK or NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS,
            Bundle().apply { putInt(NfcAdapter.EXTRA_READER_PRESENCE_CHECK_DELAY, 250) },
        )
    }

    override fun onPause() {
        nfcAdapter?.disableReaderMode(this)
        super.onPause()
    }

    private fun debugStatus(name: String?): CastStatus? = when (name) {
        "ready" -> CastStatus.Ready
        "casting" -> CastStatus.Casting
        "launched" -> CastStatus.Launched(viewModel.state.value.selectedCode, System.currentTimeMillis())
        "unconfirmed" -> CastStatus.Unconfirmed(viewModel.state.value.selectedCode)
        "moved" -> CastStatus.Moved
        "blocked" -> CastStatus.Blocked(BlockReason.UNKNOWN_CHIP, "")
        "locked" -> CastStatus.Blocked(BlockReason.AUTH_LIMITED, "")
        "rejected" -> CastStatus.Rejected("00000000", true)
        else -> null
    }

    override fun onTagDiscovered(tag: Tag) {
        viewModel.onTag(tag)
    }
}
