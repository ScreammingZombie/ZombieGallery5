package com.pvm.zombiegallery

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.graphics.Bitmap
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.FloatBuffer
import java.nio.LongBuffer
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

// ---------------------------------------------------------------------------------
// Modelo grande de búsqueda: CLIP ViT-B/32 (OpenAI), versión cuantizada en ONNX, corre en el
// teléfono con ONNX Runtime. Entiende cualquier palabra: la foto y el texto se convierten en
// "huellas" de 512 números y se comparan. El texto se traduce del español al inglés con el
// traductor de ML Kit (el CLIP original solo entiende inglés).
//
// Archivos del modelo (Xenova/clip-vit-base-patch32 en Hugging Face, ~155 MB): se bajan una vez
// a filesDir/clip/. Las huellas de las fotos se guardan en filesDir/clip_index.bin.
// ---------------------------------------------------------------------------------
object Clip {

    private const val BASE = "https://huggingface.co/Xenova/clip-vit-base-patch32/resolve/main/"

    private class Dl(val name: String, val url: String)

    private val FILES = listOf(
        Dl("vision_model_quantized.onnx", BASE + "onnx/vision_model_quantized.onnx"),
        Dl("text_model_quantized.onnx", BASE + "onnx/text_model_quantized.onnx"),
        Dl("vocab.json", BASE + "vocab.json"),
        Dl("merges.txt", BASE + "merges.txt")
    )

    // Ajustes de qué tan parecido tiene que ser para mostrarlo (si trae de más o de menos, tocar acá).
    const val ABS_MIN = 0.21f   // por debajo de esto nunca se muestra
    const val REL_BAND = 0.05f  // se muestran las que están a menos de esto de la mejor

    private const val DIM = 512
    private const val SIDE = 224
    private val MEAN = floatArrayOf(0.48145466f, 0.4578275f, 0.40821073f)
    private val STD = floatArrayOf(0.26862954f, 0.26130258f, 0.27577711f)

    private fun dir(): File = File(App.inst.filesDir, "clip").also { it.mkdirs() }

    fun modelsPresent(): Boolean = FILES.all { File(dir(), it.name).let { f -> f.exists() && f.length() > 0 } }

    // Borra el modelo (por si quedó roto) para que se vuelva a bajar.
    @Synchronized
    fun reset() {
        vision?.close()
        text?.close()
        vision = null
        text = null
        tokenizer = null
        for (f in FILES) File(dir(), f.name).delete()
    }

    // ---- Descarga (con reanudación si se corta) ----
    fun download(progress: (String) -> Unit, cancel: AtomicBoolean): Boolean {
        val d = dir()
        var idx = 0
        for (f in FILES) {
            idx++
            val dest = File(d, f.name)
            if (dest.exists() && dest.length() > 0) continue
            val part = File(d, f.name + ".part")
            var existing = if (part.exists()) part.length() else 0L
            var conn: HttpURLConnection? = null
            try {
                conn = URL(f.url).openConnection() as HttpURLConnection
                conn.connectTimeout = 20000
                conn.readTimeout = 30000
                conn.instanceFollowRedirects = true
                if (existing > 0) conn.setRequestProperty("Range", "bytes=$existing-")
                conn.connect()
                val code = conn.responseCode
                val append = code == 206
                if (code != 200 && code != 206) return false
                if (!append) existing = 0L
                val total = conn.contentLengthLong.let { if (it > 0) it + existing else -1L }
                var done = existing
                var lastUi = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(part, append).use { fos ->
                        val out = BufferedOutputStream(fos, 1 shl 16)
                        val buf = ByteArray(1 shl 16)
                        while (true) {
                            if (cancel.get()) return false
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            done += n
                            val now = System.currentTimeMillis()
                            if (now - lastUi > 300) {
                                lastUi = now
                                val a = done / 1048576
                                val t = if (total > 0) " / ${total / 1048576}" else ""
                                progress("Bajando el modelo ($idx de ${FILES.size}): $a$t MB")
                            }
                        }
                        out.flush()
                    }
                }
                if (total > 0 && part.length() != total) return false
                if (!part.renameTo(dest)) return false
            } catch (e: Exception) {
                return false
            } finally {
                conn?.disconnect()
            }
        }
        return true
    }

    // ---- Motor ONNX ----
    private val env: OrtEnvironment by lazy { OrtEnvironment.getEnvironment() }
    private var vision: OrtSession? = null
    private var text: OrtSession? = null
    private var tokenizer: ClipTokenizer? = null

    private fun options(): OrtSession.SessionOptions {
        val o = OrtSession.SessionOptions()
        o.setIntraOpNumThreads(4)
        return o
    }

    @Synchronized
    private fun visionSession(): OrtSession {
        vision?.let { return it }
        val s = env.createSession(File(dir(), "vision_model_quantized.onnx").absolutePath, options())
        vision = s
        return s
    }

    @Synchronized
    private fun textSession(): OrtSession {
        text?.let { return it }
        val s = env.createSession(File(dir(), "text_model_quantized.onnx").absolutePath, options())
        text = s
        return s
    }

    @Synchronized
    private fun tok(): ClipTokenizer {
        tokenizer?.let { return it }
        val t = ClipTokenizer(File(dir(), "vocab.json"), File(dir(), "merges.txt"))
        tokenizer = t
        return t
    }

    // Busca en la salida del modelo la que es de 2 dimensiones con 512 números (la huella).
    private fun extract(res: OrtSession.Result): FloatArray? {
        for (i in 0 until res.size()) {
            val v = res.get(i)
            if (v is OnnxTensor) {
                val sh = v.info.shape
                if (sh.size == 2 && sh[1] == DIM.toLong()) {
                    val a = FloatArray(DIM)
                    v.floatBuffer.get(a)
                    return normalize(a)
                }
            }
        }
        return null
    }

    private fun normalize(a: FloatArray): FloatArray {
        var s = 0.0
        for (x in a) s += x * x
        val n = sqrt(s).toFloat()
        if (n > 0f) for (i in a.indices) a[i] = a[i] / n
        return a
    }

    // Huella de un texto en inglés.
    fun embedText(english: String): FloatArray? {
        return try {
            val ids = tok().encode(english)
            val session = textSession()
            val inputs = HashMap<String, OnnxTensor>()
            try {
                val n = ids.size.toLong()
                for (name in session.inputNames) {
                    when (name) {
                        "input_ids" -> inputs[name] = OnnxTensor.createTensor(env, LongBuffer.wrap(ids), longArrayOf(1, n))
                        "attention_mask" -> inputs[name] = OnnxTensor.createTensor(
                            env, LongBuffer.wrap(LongArray(ids.size) { 1L }), longArrayOf(1, n)
                        )
                    }
                }
                session.run(inputs).use { res -> extract(res) }
            } finally {
                for (t in inputs.values) t.close()
            }
        } catch (e: Throwable) {
            null
        }
    }

    // Huella de una foto.
    fun embedImage(path: String): FloatArray? {
        return try {
            val data = preprocess(path) ?: return null
            val session = visionSession()
            val name = session.inputNames.firstOrNull { it == "pixel_values" } ?: session.inputNames.first()
            OnnxTensor.createTensor(env, FloatBuffer.wrap(data), longArrayOf(1, 3, SIDE.toLong(), SIDE.toLong())).use { t ->
                session.run(mapOf(name to t)).use { res -> extract(res) }
            }
        } catch (e: Throwable) {
            null
        }
    }

    // Igual que el CLIP original: lado corto a 224, recorte al centro, normalizado.
    private fun preprocess(path: String): FloatArray? {
        val bmp = Img.decodeBitmap(path, 448) ?: return null
        var scaled: Bitmap? = null
        var crop: Bitmap? = null
        try {
            val w = bmp.width
            val h = bmp.height
            val s = SIDE.toFloat() / min(w, h)
            val nw = max(SIDE, (w * s).roundToInt())
            val nh = max(SIDE, (h * s).roundToInt())
            scaled = Bitmap.createScaledBitmap(bmp, nw, nh, true)
            crop = Bitmap.createBitmap(scaled, (nw - SIDE) / 2, (nh - SIDE) / 2, SIDE, SIDE)
            val px = IntArray(SIDE * SIDE)
            crop.getPixels(px, 0, SIDE, 0, 0, SIDE, SIDE)
            val plane = SIDE * SIDE
            val out = FloatArray(3 * plane)
            for (i in 0 until plane) {
                val c = px[i]
                out[i] = (((c shr 16) and 255) / 255f - MEAN[0]) / STD[0]
                out[plane + i] = (((c shr 8) and 255) / 255f - MEAN[1]) / STD[1]
                out[2 * plane + i] = ((c and 255) / 255f - MEAN[2]) / STD[2]
            }
            return out
        } finally {
            if (crop != null && crop !== scaled && crop !== bmp) crop.recycle()
            if (scaled != null && scaled !== bmp) scaled.recycle()
            bmp.recycle()
        }
    }

    // ---- Traductor español -> inglés (ML Kit; baja su modelo chico la primera vez) ----
    fun translate(spanish: String): String? {
        return try {
            val opts = TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.SPANISH)
                .setTargetLanguage(TranslateLanguage.ENGLISH)
                .build()
            val tr = Translation.getClient(opts)
            try {
                Tasks.await(tr.downloadModelIfNeeded(DownloadConditions.Builder().build()))
                Tasks.await(tr.translate(spanish)).trim().lowercase()
            } finally {
                tr.close()
            }
        } catch (e: Throwable) {
            null
        }
    }

    fun dot(a: FloatArray, b: FloatArray): Float {
        var s = 0f
        for (i in a.indices) s += a[i] * b[i]
        return s
    }
}

// Archivo con las huellas de las fotos ya analizadas.
object ClipIndex {

    private class E(val size: Long, val mtime: Long, val v: FloatArray)

    private val map = HashMap<String, E>()
    private var loaded = false
    private var dirty = false

    private const val MAGIC = 0x5A474331

    private fun file(): File = File(App.inst.filesDir, "clip_index.bin")

    @Synchronized
    fun load() {
        if (loaded) return
        loaded = true
        File(App.inst.filesDir, "labels.tsv").delete() // índice viejo (versión 1.1)
        val f = file()
        if (!f.exists()) return
        try {
            DataInputStream(BufferedInputStream(FileInputStream(f), 1 shl 16)).use { inp ->
                if (inp.readInt() != MAGIC) return
                val n = inp.readInt()
                repeat(n) {
                    val path = inp.readUTF()
                    val size = inp.readLong()
                    val mt = inp.readLong()
                    val v = FloatArray(512) { inp.readFloat() }
                    map[path] = E(size, mt, v)
                }
            }
        } catch (e: Exception) {
            // archivo roto o incompleto: lo que se leyó queda, el resto se vuelve a analizar
        }
    }

    @Synchronized
    fun save() {
        if (!dirty) return
        try {
            val tmp = File(App.inst.filesDir, "clip_index.bin.tmp")
            DataOutputStream(BufferedOutputStream(FileOutputStream(tmp), 1 shl 16)).use { out ->
                out.writeInt(MAGIC)
                out.writeInt(map.size)
                for ((path, e) in map) {
                    out.writeUTF(path)
                    out.writeLong(e.size)
                    out.writeLong(e.mtime)
                    for (x in e.v) out.writeFloat(x)
                }
            }
            if (tmp.renameTo(file())) dirty = false
        } catch (e: Exception) {
            // se vuelve a analizar la próxima vez
        }
    }

    // Se analiza de nuevo si cambió el tamaño o la fecha del archivo.
    @Synchronized
    fun has(path: String): Boolean {
        val e = map[path] ?: return false
        val f = File(path)
        return e.size == f.length() && e.mtime == f.lastModified()
    }

    @Synchronized
    fun get(path: String): FloatArray? = map[path]?.v

    @Synchronized
    fun put(path: String, v: FloatArray) {
        val f = File(path)
        map[path] = E(f.length(), f.lastModified(), v)
        dirty = true
    }
}

// Tokenizador de CLIP (BPE de bytes, como el original de OpenAI).
class ClipTokenizer(vocabFile: File, mergesFile: File) {

    private val vocab = HashMap<String, Int>()
    private val ranks = HashMap<String, Int>()
    private val byteEnc = HashMap<Int, Char>()
    private val cache = HashMap<String, List<String>>()
    private val pat = Regex("<\\|startoftext\\|>|<\\|endoftext\\|>|'s|'t|'re|'ve|'m|'ll|'d|[\\p{L}]+|[\\p{N}]|[^\\s\\p{L}\\p{N}]+")

    private val sot: Int
    private val eot: Int

    init {
        val obj = JSONObject(vocabFile.readText())
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            vocab[k] = obj.getInt(k)
        }
        sot = vocab["<|startoftext|>"] ?: 49406
        eot = vocab["<|endoftext|>"] ?: 49407
        var r = 0
        mergesFile.forEachLine { line ->
            if (line.isNotEmpty() && !line.startsWith("#version")) {
                ranks[line] = r++
            }
        }
        // bytes -> caracteres visibles (como GPT-2/CLIP)
        val bs = ArrayList<Int>()
        for (b in 33..126) bs.add(b)
        for (b in 161..172) bs.add(b)
        for (b in 174..255) bs.add(b)
        var n = 0
        for (b in 0..255) {
            if (b in bs) {
                byteEnc[b] = b.toChar()
            } else {
                byteEnc[b] = (256 + n).toChar()
                n++
            }
        }
    }

    private fun bpe(token: String): List<String> {
        cache[token]?.let { return it }
        val word = ArrayList<String>()
        for (i in token.indices) word.add(if (i == token.length - 1) token[i] + "</w>" else token[i].toString())
        while (word.size > 1) {
            var best = Int.MAX_VALUE
            var bi = -1
            for (i in 0 until word.size - 1) {
                val rk = ranks[word[i] + " " + word[i + 1]]
                if (rk != null && rk < best) {
                    best = rk
                    bi = i
                }
            }
            if (bi < 0) break
            val a = word[bi]
            val b = word[bi + 1]
            var i = 0
            while (i < word.size - 1) {
                if (word[i] == a && word[i + 1] == b) {
                    word[i] = a + b
                    word.removeAt(i + 1)
                }
                i++
            }
        }
        cache[token] = word
        return word
    }

    // Devuelve [inicio, tokens..., fin], máximo 77.
    fun encode(textIn: String): LongArray {
        val clean = textIn.replace(Regex("\\s+"), " ").trim().lowercase()
        val ids = ArrayList<Long>()
        ids.add(sot.toLong())
        for (m in pat.findAll(clean)) {
            val sb = StringBuilder()
            for (b in m.value.toByteArray(Charsets.UTF_8)) sb.append(byteEnc[b.toInt() and 255]!!)
            for (piece in bpe(sb.toString())) {
                val id = vocab[piece] ?: continue
                ids.add(id.toLong())
            }
        }
        while (ids.size > 76) ids.removeAt(ids.size - 1)
        ids.add(eot.toLong())
        return ids.toLongArray()
    }
}
