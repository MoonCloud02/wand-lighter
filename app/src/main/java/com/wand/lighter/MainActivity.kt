package com.wand.lighter

import android.app.Activity
import android.content.Context
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.NfcA
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * WandLighter — enciende / diagnostica una varita interactiva Gen 2 (NTAG I2C Plus) por NFC.
 *
 * La contraseña se calcula del UID de cada varita (ver [WandPassword]); tambien se puede fijar a mano.
 * Toda la conversacion con el chip pasa por [WandProtocol], que aplica el modo seguro:
 *   1) GET_VERSION y READ E3 (solo lectura) -> si el chip no es el conocido o AUTHLIM != 0, se detiene.
 *   2) 1B PWD               -> PWD_AUTH (la varita responde el PACK, p.ej. 3F A5)
 *   3) A2 06 6E 00 00 11    -> write base a la pagina 6
 *   4) A2 06 6E HI LO 11    -> write del efecto (HI, LO) a la pagina 6
 *   5) 30 0A x15            -> lecturas de la pagina 0A (igual que el batch que funciona en NFC Tools)
 *
 * Modo DIAGNOSTICO (solo lectura, no escribe nada): READ de paginas 0x00..0x2C, el mismo
 * PWD_AUTH protegido y lectura de algunas paginas protegidas. Todo queda en el log en hex.
 */
class MainActivity : Activity(), NfcAdapter.ReaderCallback {

    private var nfcAdapter: NfcAdapter? = null

    private lateinit var keyField: EditText
    private lateinit var pwdField: EditText
    private lateinit var autoBox: View
    private lateinit var manualBox: View
    private lateinit var wandInfo: TextView
    private lateinit var hiBar: SeekBar
    private lateinit var loBar: SeekBar
    private lateinit var hiLabel: TextView
    private lateinit var loLabel: TextView
    private lateinit var status: TextView
    private lateinit var favName: EditText
    private lateinit var favContainer: LinearLayout
    private lateinit var logView: TextView

    // Copia de los ajustes para leerlos desde el hilo NFC (onTagDiscovered no corre en el hilo de UI).
    @Volatile private var hi = 0x10
    @Volatile private var lo = 0x10
    @Volatile private var diag = false
    @Volatile private var pwdAuto = true
    @Volatile private var keyText = DEFAULT_KEY_TEXT
    @Volatile private var pwdText = ""

    private val logBuf = StringBuilder()
    private val ts = SimpleDateFormat("HH:mm:ss", Locale.US)

    private val prefs by lazy { getSharedPreferences("wand", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        nfcAdapter = NfcAdapter.getDefaultAdapter(this)

        keyField = findViewById(R.id.keyField)
        pwdField = findViewById(R.id.pwdField)
        autoBox = findViewById(R.id.autoBox)
        manualBox = findViewById(R.id.manualBox)
        wandInfo = findViewById(R.id.wandInfo)
        hiBar = findViewById(R.id.hiBar)
        loBar = findViewById(R.id.loBar)
        hiLabel = findViewById(R.id.hiLabel)
        loLabel = findViewById(R.id.loLabel)
        status = findViewById(R.id.status)
        favName = findViewById(R.id.favName)
        favContainer = findViewById(R.id.favContainer)
        logView = findViewById(R.id.logView)

        setupPasswordUi()

        findViewById<CheckBox>(R.id.diagMode).setOnCheckedChangeListener { _, checked -> diag = checked }

        hiBar.max = 255
        loBar.max = 255
        hiBar.progress = hi
        loBar.progress = lo
        updateLabels()

        hiBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) { hi = p; updateLabels() }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        loBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) { lo = p; updateLabels() }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        findViewById<Button>(R.id.saveFav).setOnClickListener { saveFavorite() }
        findViewById<Button>(R.id.copyLog).setOnClickListener { copyLog() }
        findViewById<Button>(R.id.clearLog).setOnClickListener {
            synchronized(logBuf) { logBuf.setLength(0) }; logView.text = ""
        }

        renderFavorites()

        if (nfcAdapter == null) {
            status.text = "Este telefono no tiene NFC disponible."
        } else {
            status.text = "Listo. Acerca la varita a la parte de atras del telefono."
        }
    }

    /** Modo de contraseña (automatica/manual), KEY y contraseña fija; todo se guarda al cambiar. */
    private fun setupPasswordUi() {
        // Hasta la v1.1 la contraseña fija se guardaba en "pwd": se conserva para el modo manual.
        pwdText = prefs.getString("pwd", "") ?: ""
        keyText = prefs.getString("key", DEFAULT_KEY_TEXT) ?: DEFAULT_KEY_TEXT
        pwdAuto = prefs.getString("pwdMode", "auto") != "manual"

        keyField.setText(keyText)
        pwdField.setText(pwdText)
        keyField.addTextChangedListener(afterChange { keyText = it; prefs.edit().putString("key", it).apply() })
        pwdField.addTextChangedListener(afterChange { pwdText = it; prefs.edit().putString("pwd", it).apply() })

        val group = findViewById<RadioGroup>(R.id.pwdMode)
        group.check(if (pwdAuto) R.id.pwdAuto else R.id.pwdManual)
        showPasswordBox()
        group.setOnCheckedChangeListener { _, id ->
            pwdAuto = id == R.id.pwdAuto
            prefs.edit().putString("pwdMode", if (pwdAuto) "auto" else "manual").apply()
            showPasswordBox()
        }

        findViewById<Button>(R.id.resetKey).setOnClickListener { keyField.setText(DEFAULT_KEY_TEXT) }
    }

    private fun showPasswordBox() {
        autoBox.visibility = if (pwdAuto) View.VISIBLE else View.GONE
        manualBox.visibility = if (pwdAuto) View.GONE else View.VISIBLE
    }

    override fun onResume() {
        super.onResume()
        val options = Bundle()
        options.putInt(NfcAdapter.EXTRA_READER_PRESENCE_CHECK_DELAY, 250)
        nfcAdapter?.enableReaderMode(
            this,
            this,
            NfcAdapter.FLAG_READER_NFC_A or
                NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK or
                NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS,
            options
        )
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableReaderMode(this)
    }

    override fun onTagDiscovered(tag: Tag) {
        val nfca = NfcA.get(tag) ?: run { showStatus("⚠️ No responde como NfcA. Reintenta."); return }
        val source = passwordSource() ?: return

        try {
            nfca.connect()
            nfca.timeout = 600
            val uid = tag.id
            log("--- varita detectada  UID=${Hex.format(uid)} ---")
            val t = Transceiver { cmd, label -> tx(nfca, cmd, label) }
            if (diag) runDiagnostic(nfca, t, uid, source) else runLight(nfca, t, uid, source)
        } catch (e: Exception) {
            log("ERROR conexion: ${e.message}")
            showStatus("⚠️ No pegó este intento. Mueve la varita y reintenta.")
        } finally {
            try { nfca.close() } catch (_: Exception) {}
            flushLog()
        }
    }

    /** Lee el modo y la KEY / contraseña de los ajustes; si no son validos avisa y devuelve null. */
    private fun passwordSource(): PasswordSource? {
        return if (pwdAuto) {
            val key = Hex.parse(keyText, 4)
            if (key == null) { showStatus("⚠️ La KEY debe ser 4 bytes hex, ej: $DEFAULT_KEY_TEXT"); return null }
            PasswordSource.FromUid(key)
        } else {
            val pwd = Hex.parse(pwdText, 4)
            if (pwd == null) { showStatus("⚠️ La contraseña debe ser 4 bytes hex, ej: F2 7E B9 BB"); return null }
            PasswordSource.Fixed(pwd)
        }
    }

    /** Enciende: comprobaciones de seguridad + auth + write del efecto + reads. */
    private fun runLight(nfca: NfcA, t: Transceiver, uid: ByteArray, source: PasswordSource) {
        val hi = this.hi; val lo = this.lo  // copia fija: el slider puede moverse durante el envio
        val auth = WandProtocol.authenticate(t, uid, source)
        showWandInfo(uid, auth)
        when (auth) {
            is AuthResult.Blocked -> {
                log("BLOQUEADO: ${auth.reason}")
                showStatus("🛑 ${auth.reason}")
            }
            is AuthResult.Rejected -> {
                log("RECHAZADA: PWD ${Hex.format(auth.pwd)}")
                showStatus(rejectedMessage(auth, source))
            }
            is AuthResult.Ok -> {
                val confirmed = WandProtocol.writeEffect(t, auth, hi, lo)
                repeat(15) { tx(nfca, byteArrayOf(0x30, 0x0A), "READ p0A", quiet = true) }
                val effect = "efecto HI=${Hex.byte(hi)} LO=${Hex.byte(lo)}"
                showStatus(
                    if (confirmed) "✅ Enviado. PACK=${Hex.format(auth.pack)}  $effect"
                    else "⚠️ Enviado ($effect) pero la varita no confirmó la escritura. Si no se encendió, " +
                        "mantenla quieta y reintenta; si se encendió, tu teléfono no reporta el ACK (revisa el log)."
                )
            }
        }
    }

    private fun rejectedMessage(auth: AuthResult.Rejected, source: PasswordSource): String {
        val pwd = Hex.format(auth.pwd)
        return when (source) {
            is PasswordSource.FromUid ->
                "❌ La varita rechazó la contraseña $pwd (KEY ${Hex.format(source.key)}). " +
                    "Prueba otra KEY o el modo manual. Esta varita no limita los intentos (AUTHLIM=0), " +
                    "así que reintentar es seguro."
            is PasswordSource.Fixed ->
                "❌ La varita rechazó la contraseña manual $pwd. Prueba el modo automático."
        }
    }

    /** Diagnostico: solo lee. No escribe nada en el chip. */
    private fun runDiagnostic(nfca: NfcA, t: Transceiver, uid: ByteArray, source: PasswordSource) {
        var page = 0x00
        while (page <= 0x2C) {
            val resp = tx(nfca, byteArrayOf(0x30, page.toByte()), "READ p${Hex.byte(page)}")
            if (resp == null || resp.size != 16) {
                // Tras un NAK el chip queda en IDLE y ya no contesta: no tiene sentido seguir ni autenticar.
                log("SIN AUTH: la lectura de p${Hex.byte(page)} fallo y el chip dejo de responder.")
                showStatus("🔎 Diagnóstico parcial: falló la lectura de p${Hex.byte(page)}. " +
                    "No se intentó la contraseña. Revisa el log y vuelve a acercar la varita.")
                return
            }
            page += 4
        }
        val auth = WandProtocol.authenticate(t, uid, source)
        showWandInfo(uid, auth)
        when (auth) {
            is AuthResult.Ok -> {
                for (p in intArrayOf(0x30, 0x80, 0xE3, 0xE8)) {
                    tx(nfca, byteArrayOf(0x30, p.toByte()), "READ p${Hex.byte(p)} (auth)")
                }
                showStatus("🔎 Diagnóstico hecho. PACK=${Hex.format(auth.pack)}. Revisa el log abajo.")
            }
            is AuthResult.Blocked -> {
                log("SIN AUTH: ${auth.reason}")
                showStatus("🔎 Diagnóstico hecho sin autenticar: ${auth.reason}")
            }
            is AuthResult.Rejected -> {
                log("RECHAZADA: PWD ${Hex.format(auth.pwd)}")
                showStatus("🔎 Diagnóstico hecho. La varita rechazó la contraseña ${Hex.format(auth.pwd)}.")
            }
        }
    }

    /** Envia un comando, registra comando -> respuesta en el log, devuelve la respuesta (o null). */
    private fun tx(nfca: NfcA, cmd: ByteArray, label: String, quiet: Boolean = false): ByteArray? {
        return try {
            val resp = nfca.transceive(cmd)
            if (!quiet) log("$label  >> ${Hex.format(cmd)}  <<  ${Hex.format(resp)}")
            resp
        } catch (e: Exception) {
            if (!quiet) log("$label  >> ${Hex.format(cmd)}  <<  ERROR: ${e.message}")
            null
        }
    }

    private fun showWandInfo(uid: ByteArray, auth: AuthResult) {
        val detail = when (auth) {
            is AuthResult.Ok ->
                "PWD ${Hex.format(auth.pwd)} · PACK ${Hex.format(auth.pack)}\n" +
                    "AUTH0=${Hex.byte(auth.config.auth0)} AUTHLIM=${auth.config.authLim}"
            is AuthResult.Rejected ->
                "PWD ${Hex.format(auth.pwd)} RECHAZADA\n" +
                    "AUTH0=${Hex.byte(auth.config.auth0)} AUTHLIM=${auth.config.authLim}"
            is AuthResult.Blocked -> "sin autenticar (bloqueado por seguridad)"
        }
        runOnUiThread { wandInfo.text = "Última varita: UID ${Hex.format(uid)}\n$detail" }
    }

    // ---------- Favoritos ----------

    private fun saveFavorite() {
        val name = favName.text.toString().trim().ifEmpty { "${Hex.byte(hi)}-${Hex.byte(lo)}" }
        val arr = loadFavs()
        arr.put(JSONObject().put("n", name).put("hi", hi).put("lo", lo))
        prefs.edit().putString("favs", arr.toString()).apply()
        favName.setText("")
        renderFavorites()
        Toast.makeText(this, "Guardado: $name", Toast.LENGTH_SHORT).show()
    }

    private fun loadFavs(): JSONArray =
        try { JSONArray(prefs.getString("favs", "[]")) } catch (_: Exception) { JSONArray() }

    private fun renderFavorites() {
        favContainer.removeAllViews()
        val arr = loadFavs()
        if (arr.length() == 0) {
            val t = TextView(this); t.text = "Aun no tienes colores guardados."; favContainer.addView(t); return
        }
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            val use = Button(this)
            use.text = "${o.getString("n")}  (HI=${Hex.byte(o.getInt("hi"))} LO=${Hex.byte(o.getInt("lo"))})"
            use.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            use.setOnClickListener {
                hi = o.getInt("hi"); lo = o.getInt("lo")
                hiBar.progress = hi; loBar.progress = lo; updateLabels()
                Toast.makeText(this, "Color cargado. Acerca la varita.", Toast.LENGTH_SHORT).show()
            }
            val del = Button(this); del.text = "✕"; del.setOnClickListener { deleteFavorite(i) }
            row.addView(use); row.addView(del); favContainer.addView(row)
        }
    }

    private fun deleteFavorite(index: Int) {
        val arr = loadFavs(); val out = JSONArray()
        for (i in 0 until arr.length()) if (i != index) out.put(arr.get(i))
        prefs.edit().putString("favs", out.toString()).apply()
        renderFavorites()
    }

    // ---------- Helpers ----------

    private fun updateLabels() {
        hiLabel.text = "Byte HI:  ${Hex.byte(hi)}  (${hi})"
        loLabel.text = "Byte LO:  ${Hex.byte(lo)}  (${lo})"
    }

    private fun log(line: String) {
        synchronized(logBuf) { logBuf.append(ts.format(Date())).append("  ").append(line).append('\n') }
    }

    private fun flushLog() = runOnUiThread { synchronized(logBuf) { logView.text = logBuf.toString() } }

    private fun copyLog() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val text = synchronized(logBuf) { logBuf.toString() }
        cm.setPrimaryClip(android.content.ClipData.newPlainText("wand-log", text))
        Toast.makeText(this, "Log copiado", Toast.LENGTH_SHORT).show()
    }

    private fun showStatus(msg: String) = runOnUiThread { status.text = msg }

    private fun afterChange(onText: (String) -> Unit) = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: Editable?) { onText(s?.toString() ?: "") }
    }

    private companion object {
        val DEFAULT_KEY_TEXT = Hex.format(WandPassword.DEFAULT_KEY)
    }
}
