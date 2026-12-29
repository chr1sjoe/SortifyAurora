package com.sortify.aurora.convert

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import java.io.File
import java.io.InputStream
import kotlin.math.min
import com.sortify.aurora.util.AppStrings
import com.sortify.aurora.R

object WavToM4a {
    private const val TIMEOUT_US = 10_000L
    private const val BITRATE = 128_000
    private const val CHUNK_BYTES = 8192
    private val SUPPORTED_RATES = setOf(8000, 11025, 12000, 16000, 22050, 24000, 32000, 44100, 48000, 96000)

    fun convert(context: Context, source: Uri, out: File) {
        val input = context.contentResolver.openInputStream(source) ?: error(AppStrings.get(R.string.eng_wav_unopenable))
        input.use { encode(it, out) }
    }

    private fun encode(input: InputStream, out: File) {
        val riff = ByteArray(12)
        readFully(input, riff)
        require(ascii(riff, 0) == "RIFF" && ascii(riff, 8) == "WAVE") { AppStrings.get(R.string.eng_not_wav) }

        var format = 0
        var channels = 0
        var sampleRate = 0
        var bits = 0
        var dataSize = -1L
        while (true) {
            val header = ByteArray(8)
            readFully(input, header)
            val id = ascii(header, 0)
            val size = le32(header, 4).toLong() and 0xFFFFFFFFL
            if (id == "fmt ") {
                require(size in 16..64) { AppStrings.get(R.string.eng_fmt_invalid) }
                val fmt = ByteArray(size.toInt())
                readFully(input, fmt)
                format = le16(fmt, 0)
                channels = le16(fmt, 2)
                sampleRate = le32(fmt, 4)
                bits = le16(fmt, 14)
            } else if (id == "data") {
                dataSize = size
                break
            } else {
                skipFully(input, size + (size and 1L))
            }
        }
        require(format == 1) { AppStrings.get(R.string.eng_only_pcm) }
        require(bits == 16) { AppStrings.get(R.string.eng_only_16bit) }
        require(channels in 1..2) { AppStrings.get(R.string.eng_only_mono_stereo) }
        require(sampleRate in SUPPORTED_RATES) { AppStrings.get(R.string.eng_sample_rate, sampleRate) }

        val frameBytes = channels * 2
        val aacFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, BITRATE)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        val muxer = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var track = -1
        var muxerStarted = false
        try {
            codec.configure(aacFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            val info = MediaCodec.BufferInfo()
            val chunk = ByteArray(CHUNK_BYTES / frameBytes * frameBytes)
            var remaining = dataSize
            var presentationUs = 0L
            var inputDone = false
            var outputDone = false

            while (!outputDone) {
                if (!inputDone) {
                    val index = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (index >= 0) {
                        val buffer = codec.getInputBuffer(index) ?: error(AppStrings.get(R.string.eng_input_buffer_empty))
                        val want = min(chunk.size.toLong(), remaining).toInt()
                        val read = if (remaining > 0) input.read(chunk, 0, want) else -1
                        if (read <= 0) {
                            codec.queueInputBuffer(index, 0, 0, presentationUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val usable = read - read % frameBytes
                            buffer.clear()
                            buffer.put(chunk, 0, usable)
                            codec.queueInputBuffer(index, 0, usable, presentationUs, 0)
                            presentationUs += usable.toLong() * 1_000_000L / (frameBytes.toLong() * sampleRate)
                            remaining -= read
                        }
                    }
                }

                val outIndex = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                when {
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        track = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                    outIndex >= 0 -> {
                        val buffer = codec.getOutputBuffer(outIndex)
                        if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                        if (info.size > 0 && muxerStarted && buffer != null) {
                            buffer.position(info.offset)
                            buffer.limit(info.offset + info.size)
                            muxer.writeSampleData(track, buffer, info)
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                    }
                }
            }
        } finally {
            runCatching { codec.stop() }
            codec.release()
            if (muxerStarted) runCatching { muxer.stop() }
            muxer.release()
        }
    }

    private fun readFully(input: InputStream, buf: ByteArray) {
        var off = 0
        while (off < buf.size) {
            val n = input.read(buf, off, buf.size - off)
            if (n < 0) error(AppStrings.get(R.string.eng_wav_truncated))
            off += n
        }
    }

    private fun skipFully(input: InputStream, count: Long) {
        var left = count
        val tmp = ByteArray(4096)
        while (left > 0) {
            val n = input.read(tmp, 0, min(tmp.size.toLong(), left).toInt())
            if (n < 0) error(AppStrings.get(R.string.eng_wav_truncated))
            left -= n
        }
    }

    private fun ascii(b: ByteArray, offset: Int): String = String(b, offset, 4, Charsets.US_ASCII)

    private fun le16(b: ByteArray, o: Int): Int = (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8)

    private fun le32(b: ByteArray, o: Int): Int = le16(b, o) or (le16(b, o + 2) shl 16)
}
