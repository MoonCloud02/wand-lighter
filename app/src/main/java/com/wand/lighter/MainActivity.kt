package com.wand.lighter

import android.app.Activity
import android.content.Context
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.NfcA
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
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
 * Modo ENCENDER (replica del batch que funciona en NFC Tools):
 *   1) 1B F2 7E B9 BB      -> PWD_AUTH (la varita responde el PACK, p.ej. 3F A5)
 *   2) A2 06 6E 00 00 11   -> write base a la pagina 6
 *   3) A2 06 6E HI LO 11   -> write de los dos bytes de color (HI, LO) a la pagina 6
 *   4) 30 0A x15           -> lecturas de la pagina 0A
 *
 * Modo DIAGNOSTICO (solo lectura, no escribe nada):
 *   - GET_VERSION (60)
 *   - READ (30) de paginas 0x00..0x2C sin auth
 *   - PWD_AUTH y lectura de algunas paginas protegidas
 *   Todo queda en el log con el comando y la respuesta cruda en hex.
 */
class MainActivity : Activity(), NfcAdapter.ReaderCallback {

    private var nfcAdapter: NfcAdapter? = null

    private lateinit var pwdField: EditText
    private lateinit var hiBar: SeekBar
    private lateinit var loBar: SeekBar
    private lateinit var hiLabel: TextView
    private lateinit var loLabel: TextView
    private lateinit var status: TextView
    private lateinit var favName: EditText
    private lateinit var favContainer: LinearLayout
    private lateinit var diagMode: CheckBox
    private lateinit var logView: TextView

    @Volatile private var hi = 0x10
    @Volatile private var lo = 0x10

    private val logBuf = StringBuilder()
    private val ts = SimpleDateFormat("HH:mm:ss", Locale.US)

    private val prefs by lazy { getSharedPreferences("wand", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        nfcAdapter = NfcAdapter.getDefaultAdapter(this)

        pwdField = findViewById(R.id.pwdField)
        hiBar = findViewById(R.id.hiBar)
        loBar = findViewById(R.id.loBar)
        hiLabel = findViewById(R.id.hiLabel)
        loLabel = findViewById(R.id.loLabel)
        status = findViewById(R.id.status)
        favName = findViewById(R.id.favName)
        favContainer = findViewById(R.id.favContainer)
        diagMode = findViewById(R.id.diagMode)
        logView = findViewById(R.id.logView)

        pwdField.setText(prefs.getString("pwd", "F2 7E B9 BB"))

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

    override fun onResume() {
        super.onResume()
        prefs.edit().putString("pwd", pwdField.text.toString()).apply()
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
        val pwd = parsePwd(pwdField.text.toString())
        if (pwd == null) { showStatus("⚠️ La contraseña debe ser 4 bytes hex, ej: F2 7E B9 BB"); return }

        try {
            nfca.connect()
            nfca.timeout = 600
            log("--- varita detectada  UID=${hexOf(tag.id)} ---")
            if (diagMode.isChecked) runDiagnostic(nfca, pwd) else runLight(nfca, pwd)
        } catch (e: Exception) {
            log("ERROR conexion: ${e.message}")
            showStatus("⚠️ No pegó este intento. Mueve la varita y reintenta.")
        } finally {
            try { nfca.close() } catch (_: Exception) {}
            flushLog()
        }
    }

    /** Enciende: auth + write color + reads. */
    private fun runLight(nfca: NfcA, pwd: ByteArray) {
        val pack = tx(nfca, byteArrayOf(0x1B.toByte(), pwd[0], pwd[1], pwd[2], pwd[3]), "PWD_AUTH")
        tx(nfca, byteArrayOf(0xA2.toByte(), 0x06, 0x6E, 0x00, 0x00, 0x11), "WRITE p6 base")
        tx(nfca, byteArrayOf(0xA2.toByte(), 0x06, 0x6E, hi.toByte(), lo.toByte(), 0x11), "WRITE p6 color")
        repeat(15) { tx(nfca, byteArrayOf(0x30.toByte(), 0x0A), "READ p0A", quiet = true) }
        val packHex = pack?.joinToString(" ") { String.format("%02X", it) } ?: "—"
        showStatus("✅ Enviado. PACK=$packHex  color HI=${hex(hi)} LO=${hex(lo)}")
    }

    /** Diagnostico: solo lee. No escribe nada en el chip. */
    private fun runDiagnostic(nfca: NfcA, pwd: ByteArray) {
        tx(nfca, byteArrayOf(0x60.toByte()), "GET_VERSION")
        var page = 0x00
        while (page <= 0x2C) {
            tx(nfca, byteArrayOf(0x30.toByte(), page.toByte()), "READ p${hex(page)}")
            page += 4
        }
        val pack = tx(nfca, byteArrayOf(0x1B.toByte(), pwd[0], pwd[1], pwd[2], pwd[3]), "PWD_AUTH")
        for (p in intArrayOf(0x30, 0x80, 0xE3, 0xE8)) {
            tx(nfca, byteArrayOf(0x30.toByte(), p.toByte()), "READ p${hex(p)} (auth)")
        }
        val packHex = pack?.joinToString(" ") { String.format("%02X", it) } ?: "—"
        showStatus("🔎 Diagnostico hecho. PACK=$packHex. Revisa el log abajo.")
    }

    /** Envia un comando, registra comando -> respuesta en el log, devuelve la respuesta (o null). */
    private fun tx(nfca: NfcA, cmd: ByteArray, label: String, quiet: Boolean = false): ByteArray? {
        return try {
            val resp = nfca.transceive(cmd)
            if (!quiet) log("$label  >> ${hexOf(cmd)}  <<  ${hexOf(resp)}")
            resp
        } catch (e: Exception) {
            if (!quiet) log("$label  >> ${hexOf(cmd)}  <<  ERROR: ${e.message}")
            null
        }
    }

    // ---------- Favoritos ----------

    private fun saveFavorite() {
        val name = favName.text.toString().trim().ifEmpty { "${hex(hi)}-${hex(lo)}" }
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
            use.text = "${o.getString("n")}  (HI=${hex(o.getInt("hi"))} LO=${hex(o.getInt("lo"))})"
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
        hiLabel.text = "Byte HI:  ${hex(hi)}  (${hi})"
        loLabel.text = "Byte LO:  ${hex(lo)}  (${lo})"
    }

    private fun hex(v: Int) = String.format("%02X", v and 0xFF)
    private fun hexOf(b: ByteArray) = b.joinToString(" ") { String.format("%02X", it) }

    private fun log(line: String) {
        synchronized(logBuf) { logBuf.append(ts.format(Date())).append("  ").append(line).append('\n') }
    }

    private fun flushLog() = runOnUiThread { synchronized(logBuf) { logView.text = logBuf.toString() } }

    private fun copyLog() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        cm.setPrimaryClip(android.content.ClipData.newPlainText("wand-log", logBuf.toString()))
        Toast.makeText(this, "Log copiado", Toast.LENGTH_SHORT).show()
    }

    private fun showStatus(msg: String) = runOnUiThread { status.text = msg }

    private fun parsePwd(s: String): ByteArray? {
        val clean = s.replace(" ", "").replace(":", "").trim()
        if (clean.length != 8) return null
        return try { ByteArray(4) { (clean.substring(it * 2, it * 2 + 2).toInt(16)).toByte() } }
        catch (_: Exception) { null }
    }
}
