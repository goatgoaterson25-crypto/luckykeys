package com.mechphone

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.ViewGroup
import android.view.LayoutInflater
import android.view.KeyEvent
import android.widget.Button
import android.os.Vibrator
import android.os.VibrationEffect
import android.content.Context
import java.util.ArrayDeque

class MechKeyboardService : InputMethodService() {
    private var caps = false
    private var langIndex = 0
    private val composing = StringBuilder()
    private val translator = WordTranslator()
    private var translating = false

    private data class PendingChunk(
        val word: String?,
        val language: String,
        val suffix: String
    )

    private val pending = ArrayDeque<PendingChunk>()

    private fun lang() = Transliterator.langs[langIndex]

    override fun onCreateInputView(): View {
        val view = LayoutInflater.from(this).inflate(R.layout.keyboard_layout, null)
        wire(view)
        return view
    }

    private fun queueCurrentWord(suffix: String) {
        val word = composing.toString()
        composing.clear()
        currentInputConnection?.setComposingText("", 1)

        if (word.isNotEmpty() || suffix.isNotEmpty()) {
            pending.addLast(PendingChunk(word.ifEmpty { null }, lang(), suffix))
            processQueue()
        }
    }

    private fun queueRaw(text: String) {
        pending.addLast(PendingChunk(null, lang(), text))
        processQueue()
    }

    private fun commitChunk(
        connection: android.view.inputmethod.InputConnection,
        text: String
    ) {
        val liveWord = composing.toString()
        connection.setComposingText("", 1)
        connection.commitText(text, 1)
        if (liveWord.isNotEmpty()) {
            connection.setComposingText(liveWord, 1)
        }
    }

    private fun processQueue() {
        if (translating) return
        val chunk = pending.pollFirst() ?: return
        val connection = currentInputConnection ?: return

        if (chunk.word == null) {
            val liveWord = composing.toString()
            connection.setComposingText("", 1)
            connection.commitText(chunk.suffix, 1)
            if (liveWord.isNotEmpty()) connection.setComposingText(liveWord, 1)
            processQueue()
            return
        }

        translating = true
        translator.translate(chunk.word, chunk.language) { translated ->
            commitChunk(connection, translated + chunk.suffix)
            translating = false
            processQueue()
        }
    }

    private fun wire(root: View) {
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) wire(root.getChildAt(i))
        }

        if (root is Button) {
            root.setOnClickListener {
                val ic = currentInputConnection ?: return@setOnClickListener

                try {
                    val vibration = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    vibration.vibrate(
                        VibrationEffect.createOneShot(
                            10,
                            VibrationEffect.DEFAULT_AMPLITUDE
                        )
                    )
                } catch (_: Exception) { }

                val key = root.tag?.toString() ?: root.text.toString()

                when (key) {
                    "BACK" -> {
                        if (composing.isNotEmpty()) {
                            composing.deleteCharAt(composing.length - 1)
                            ic.setComposingText(composing.toString(), 1)
                        } else {
                            ic.deleteSurroundingText(1, 0)
                        }
                    }

                    "SHIFT" -> caps = !caps

                    "LANG" -> {
                        queueCurrentWord("")
                        langIndex = (langIndex + 1) % Transliterator.langs.size
                        root.text = "🌐 " + lang()
                    }

                    "SPACE" -> {
                        if (lang() == "EN") {
                            ic.commitText(" ", 1)
                        } else {
                            queueCurrentWord(" ")
                        }
                    }

                    "ENTER" -> {
                        if (lang() == "EN") {
                            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
                        } else {
                            queueCurrentWord("\n")
                        }
                    }

                    "MACRO_CTRL_C" -> sendCtrl(KeyEvent.KEYCODE_C)
                    "MACRO_CTRL_C_ENTER" -> {
                        sendCtrl(KeyEvent.KEYCODE_C)
                        ic.commitText("\n", 1)
                    }
                    "MACRO_CTRL_Z" -> sendCtrl(KeyEvent.KEYCODE_Z)
                    "MACRO_ESC" -> {
                        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ESCAPE))
                        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ESCAPE))
                    }
                    "MACRO_TAB" -> ic.commitText("\t", 1)
                    "MACRO_CLEAR" -> ic.commitText("clear\n", 1)
                    "MACRO_START_ENGINE" ->
                        ic.commitText("cd ~/myhub-pro && node scripts/myhub-local-engine.mjs\n", 1)
                    "MACRO_RESTART" ->
                        ic.commitText("pkill -f '[m]yhub-local-engine.mjs' || true; sleep 2; cd ~/myhub-pro && node scripts/myhub-local-engine.mjs\n", 1)
                    "MACRO_TOKEN" ->
                        ic.commitText("cat \"\$HOME/.config/myhub/engine.token\"\n", 1)

                    ",", "." -> {
                        if (lang() == "EN") {
                            ic.commitText(key, 1)
                        } else {
                            queueCurrentWord(key)
                        }
                    }

                    else -> {
                        val character = if (caps) key.uppercase() else key
                        if (lang() != "EN" &&
                            character.length == 1 &&
                            character[0].isLetter()
                        ) {
                            composing.append(character)
                            ic.setComposingText(composing.toString(), 1)
                        } else if (lang() == "EN") {
                            ic.commitText(character, 1)
                        } else {
                            queueCurrentWord("")
                            queueRaw(character)
                        }
                    }
                }
            }
        }
    }

    private fun sendCtrl(code: Int) {
        val ic = currentInputConnection ?: return
        val now = System.currentTimeMillis()
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, 0, KeyEvent.META_CTRL_ON))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, code, 0, KeyEvent.META_CTRL_ON))
    }

    override fun onDestroy() {
        translator.close()
        super.onDestroy()
    }
}
