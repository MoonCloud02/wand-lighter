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
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

/**
 * WandLighter — enciende una varita interactiva Gen 2 (NTAG I2C Plus) por NFC.
 *
 * Secuencia enviada a la varita (replica exacta de lo que funciona en NFC Tools):
 *   1) 1B F2 7E B9 BB        -> PWD_AUTH (autenticación). La varita responde el PACK (3F A5).
 *   2) A2 06 6E 00 00 11     -> write a la página 6 (base / apagado).
 *   3) A2 06 6E HI LO 11     -> write a la página 6 con los dos bytes de color (HI, LO).
 *   4) 30 0A  x15            -> lecturas de la página 0A (igual que el batch del video).
 *
 * La app SOLO escribe la página 6 cambiando HI y LO. No toca nada más del chip.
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

    // Bytes de color actuales. Arrancan en 10 10 (hex), que es el del video.
    @Volatile private var hi = 0x10
    @Volatile private var lo = 0x10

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

        renderFavorites()

        if (nfcAdapter == null) {
            status.text = "Este teléfono no tiene NFC disponible."
        } else {
            status.text = "Listo. Elige un color y acerca la varita a la parte de atrás del teléfono."
        }
    }

    override fun onResume() {
        super.onResume()
        // Guardamos la contraseña por si la cambiaron.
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

    /** Se ejecuta en un hilo de fondo cuando la varita toca el teléfono. */
    override fun onTagDiscovered(tag: Tag) {
        val nfca = NfcA.get(tag) ?: run {
            showStatus("⚠️ Esta etiqueta no responde como NfcA. Reintenta.")
            return
        }

        val pwd = parsePwd(pwdField.text.toString())
        if (pwd == null) {
            showStatus("⚠️ La contraseña debe ser 4 bytes en hex, ej: F2 7E B9 BB")
            return
        }

        try {
            nfca.connect()
            nfca.timeout = 600

            // 1) Autenticación
            val pack = nfca.transceive(
                byteArrayOf(0x1B.toByte(), pwd[0], pwd[1], pwd[2], pwd[3])
            )

            // 2) Write base (página 6)
            nfca.transceive(byteArrayOf(0xA2.toByte(), 0x06, 0x6E, 0x00, 0x00, 0x11))

            // 3) Write color (página 6, bytes HI LO)
            nfca.transceive(byteArrayOf(0xA2.toByte(), 0x06, 0x6E, hi.toByte(), lo.toByte(), 0x11))

            // 4) 15 lecturas de la página 0A, igual que el batch del video
            repeat(15) {
                try { nfca.transceive(byteArrayOf(0x30.toByte(), 0x0A)) } catch (_: Exception) {}
            }

            val packHex = pack.joinToString(" ") { String.format("%02X", it) }
            showStatus("✅ ¡Enviado!\nPACK recibido: $packHex\nColor  HI=${hex(hi)}  LO=${hex(lo)}")
        } catch (e: Exception) {
            showStatus("⚠️ No pegó este intento (${e.message ?: "error de lectura"}).\nMueve la varita un poco y vuelve a acercarla.")
        } finally {
            try { nfca.close() } catch (_: Exception) {}
        }
    }

    // ---------- Favoritos ----------

    private fun saveFavorite() {
        val name = favName.text.toString().trim().ifEmpty { "${hex(hi)}-${hex(lo)}" }
        val arr = loadFavs()
        val obj = JSONObject().put("n", name).put("hi", hi).put("lo", lo)
        arr.put(obj)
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
            val t = TextView(this)
            t.text = "Aún no tienes colores guardados."
            favContainer.addView(t)
            return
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

            val del = Button(this)
            del.text = "✕"
            del.setOnClickListener { deleteFavorite(i) }

            row.addView(use)
            row.addView(del)
            favContainer.addView(row)
        }
    }

    private fun deleteFavorite(index: Int) {
        val arr = loadFavs()
        val out = JSONArray()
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

    private fun showStatus(msg: String) = runOnUiThread { status.text = msg }

    /** Convierte "F2 7E B9 BB" (con o sin espacios) en 4 bytes. */
    private fun parsePwd(s: String): ByteArray? {
        val clean = s.replace(" ", "").replace(":", "").trim()
        if (clean.length != 8) return null
        return try {
            ByteArray(4) { ((clean.substring(it * 2, it * 2 + 2)).toInt(16)).toByte() }
        } catch (_: Exception) { null }
    }
}
