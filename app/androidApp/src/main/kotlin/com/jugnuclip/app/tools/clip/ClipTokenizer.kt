package com.jugnuclip.app.tools.clip

import java.text.Normalizer

/**
 * CLIP ke text-hisse ka tokenizer: XLM-RoBERTa ka SentencePiece (unigram), Hindi + English + 100 bhasha.
 * `clip-tokenizer.model` (protobuf) seedha padhta hai; python ke open_clip tokenizer jaise hi ids deta hai:
 * [<s>=0, ...tukde (spm id + 1)..., </s>=2, <pad>=1 ...] lambai 77.
 */
class ClipTokenizer(model: ByteArray) {
    private val ids = HashMap<String, Int>()      // tukda -> spm id
    private val scores = ArrayList<Float>()
    private var maxLen = 1
    private var minScore = 0f

    init {
        var p = 0
        fun varint(): Long { var r = 0L; var s = 0; while (true) { val b = model[p++].toInt(); r = r or ((b and 0x7f).toLong() shl s); if (b and 0x80 == 0) return r; s += 7 } }
        var index = 0
        while (p < model.size) {
            val tag = varint(); val field = (tag shr 3).toInt(); val wire = (tag and 7).toInt()
            when (wire) {
                0 -> varint()
                1 -> p += 8
                5 -> p += 4
                2 -> {
                    val len = varint().toInt(); val end = p + len
                    if (field == 1) {   // SentencePiece { piece = 1; score = 2; type = 3 }
                        var piece = ""; var score = 0f; var type = 1
                        while (p < end) {
                            val t = varint(); val f = (t shr 3).toInt(); val w = (t and 7).toInt()
                            when {
                                f == 1 && w == 2 -> { val n = varint().toInt(); piece = String(model, p, n, Charsets.UTF_8); p += n }
                                f == 2 && w == 5 -> { score = java.lang.Float.intBitsToFloat((model[p].toInt() and 0xff) or ((model[p + 1].toInt() and 0xff) shl 8) or ((model[p + 2].toInt() and 0xff) shl 16) or ((model[p + 3].toInt() and 0xff) shl 24)); p += 4 }
                                w == 0 -> { val v = varint(); if (f == 3) type = v.toInt() }
                                w == 2 -> p += varint().toInt()
                                w == 1 -> p += 8
                                else -> p += 4
                            }
                        }
                        scores += score
                        if (type == 1 || type == 4) {   // saamaanya / user-defined; unk, <s>, </s> nahi
                            ids[piece] = index; maxLen = maxOf(maxLen, piece.length); if (score < minScore) minScore = score
                        }
                        index++
                    }
                    p = end
                }
                else -> error("bad model")
            }
        }
    }

    private fun normalise(text: String): String {
        val n = Normalizer.normalize(text, Normalizer.Form.NFKC).filter { it == '\n' || it == '\t' || !it.isISOControl() }
        return "▁" + n.trim().split(Regex("[\\s\\p{Z}]+")).filter { it.isNotEmpty() }.joinToString("▁")
    }

    /** Ek text ke tukde (model ke ids, bina <s> </s>). */
    fun pieces(text: String): List<Int> {
        val s = normalise(text)
        if (s == "▁") return emptyList()
        val n = s.length
        val best = FloatArray(n + 1) { Float.NEGATIVE_INFINITY }; val from = IntArray(n + 1); val id = IntArray(n + 1) { -1 }
        best[0] = 0f
        val unkScore = minScore - 10f
        for (i in 0 until n) {
            if (best[i] == Float.NEGATIVE_INFINITY) continue
            var found = false
            for (l in 1..minOf(maxLen, n - i)) {
                val e = i + l
                if (e < n && Character.isHighSurrogate(s[e - 1]) && Character.isLowSurrogate(s[e])) continue   // jodi beech me na tute
                val k = ids[s.substring(i, e)] ?: continue
                val sc = best[i] + scores[k]
                if (sc > best[e]) { best[e] = sc; from[e] = i; id[e] = k }
                if (l == 1) found = true
            }
            if (!found) {   // anjaana akshar (poora code point): <unk>
                val l = if (Character.isHighSurrogate(s[i]) && i + 1 < n) 2 else 1
                val sc = best[i] + unkScore
                if (sc > best[i + l]) { best[i + l] = sc; from[i + l] = i; id[i + l] = -2 }
            }
        }
        val out = ArrayList<Int>()
        var e = n
        while (e > 0) { out += if (id[e] == -2) UNK else id[e] + 1; e = from[e] }
        out.reverse()
        val merged = ArrayList<Int>()
        for (x in out) if (!(x == UNK && merged.lastOrNull() == UNK)) merged += x   // lagataar <unk> ek
        return merged
    }

    /** Model ke liye: lambai `length`, shuru <s>, ant me </s>, baaki <pad>. */
    fun encode(text: String, length: Int = LENGTH): IntArray {
        val body = pieces(text).take(length - 2)
        val a = IntArray(length) { PAD }
        a[0] = BOS
        body.forEachIndexed { i, x -> a[i + 1] = x }
        a[body.size + 1] = EOS
        return a
    }

    companion object { const val LENGTH = 77; const val BOS = 0; const val PAD = 1; const val EOS = 2; const val UNK = 3 }
}
