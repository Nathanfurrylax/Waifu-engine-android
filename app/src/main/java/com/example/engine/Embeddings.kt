package com.example.engine

import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.CRC32
import kotlin.math.sqrt

const val DEFAULT_EMBEDDING_DIM = 384

class HashingEmbedder(val dim: Int = DEFAULT_EMBEDDING_DIM) {
    val name: String = "hashing-v1"

    private fun tokens(text: String): Sequence<String> = sequence {
        val cleaned = stripAccents(text.lowercase(Locale.ROOT))
        val words = Regex("[a-z0-9]+").findAll(cleaned).map { it.value }.toList()
        for (w in words) yield(w)
        for (w in words) {
            val padded = "#$w#"
            for (i in 0..(padded.length - 3)) {
                yield(padded.substring(i, i + 3))
            }
        }
    }

    private fun crc32(bytes: ByteArray): Long {
        val crc = CRC32()
        crc.update(bytes)
        return crc.value
    }

    fun encode(text: String): DoubleArray {
        val vec = DoubleArray(dim)
        val signPrefix = byteArrayOf('s'.code.toByte())
        for (tok in tokens(text)) {
            val bytes = tok.toByteArray(StandardCharsets.UTF_8)
            val h = crc32(bytes)
            val signedBytes = signPrefix + bytes
            val sign = if ((crc32(signedBytes) and 1L) != 0L) 1.0 else -1.0
            val idx = (h % dim).toInt()
            vec[idx] += sign
        }
        var sumSq = 0.0
        for (v in vec) sumSq += v * v
        val norm = sqrt(sumSq)
        if (norm > 0.0) {
            for (i in vec.indices) vec[i] /= norm
        }
        return vec
    }
}
