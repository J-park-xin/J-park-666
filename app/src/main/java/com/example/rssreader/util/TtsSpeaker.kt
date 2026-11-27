package com.example.rssreader.util

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * 中文朗读封装：长文按句子切段后逐段交给系统 TTS，
 * 状态通过 [onStateChanged] 回到主线程，便于 UI 切换播放/停止图标。
 */
class TtsSpeaker(context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var engine: TextToSpeech? = null

    var isReady: Boolean = false
        private set

    var isSpeaking: Boolean = false
        private set

    /** 播放状态变化（主线程回调） */
    var onStateChanged: ((Boolean) -> Unit)? = null

    init {
        engine = TextToSpeech(context.applicationContext) { status ->
            val tts = engine
            if (status == TextToSpeech.SUCCESS && tts != null) {
                tts.language = Locale.CHINA
                isReady = true
            }
        }.apply {
            setOnUtteranceProgressListener(
                object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = notifyState(true)

                    override fun onDone(utteranceId: String?) {
                        // 只有最后一段读完才恢复成"可朗读"状态
                        if (utteranceId == LAST_UTTERANCE_ID) notifyState(false)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) = notifyState(false)

                    override fun onError(utteranceId: String?, errorCode: Int) = notifyState(false)
                }
            )
        }
    }

    /** 开始朗读，返回是否成功交给引擎 */
    fun speak(text: String): Boolean {
        val tts = engine ?: return false
        if (!isReady) return false
        val parts = split(text)
        if (parts.isEmpty()) return false

        tts.stop()
        parts.forEachIndexed { index, part ->
            val utteranceId =
                if (index == parts.lastIndex) LAST_UTTERANCE_ID else "chunk-$index"
            tts.speak(part, TextToSpeech.QUEUE_ADD, null, utteranceId)
        }
        notifyState(true)
        return true
    }

    fun stop() {
        engine?.stop()
        notifyState(false)
    }

    fun release() {
        engine?.stop()
        engine?.shutdown()
        engine = null
    }

    private fun notifyState(speaking: Boolean) {
        isSpeaking = speaking
        mainHandler.post { onStateChanged?.invoke(speaking) }
    }

    /** 按句子边界切成不超过 3000 字的片段，避免超出 TTS 单次输入上限 */
    private fun split(text: String): List<String> {
        val clean = text.trim()
        if (clean.isEmpty()) return emptyList()
        if (clean.length <= MAX_CHUNK) return listOf(clean)

        val result = mutableListOf<String>()
        var start = 0
        while (start < clean.length) {
            var end = minOf(start + MAX_CHUNK, clean.length)
            if (end < clean.length) {
                val breakAt = clean.lastIndexOfAny(
                    charArrayOf('。', '！', '？', '\n', '；', '.', '!', '?'),
                    end - 1,
                )
                if (breakAt > start + MAX_CHUNK / 2) end = breakAt + 1
            }
            result += clean.substring(start, end).trim()
            start = end
        }
        return result.filter { it.isNotEmpty() }
    }

    private companion object {
        const val MAX_CHUNK = 3000
        const val LAST_UTTERANCE_ID = "reading-last"
    }
}
