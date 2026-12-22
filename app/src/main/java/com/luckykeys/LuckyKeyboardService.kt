package com.luckykeys

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.Gravity
import android.view.KeyEvent
import android.widget.Button
import android.widget.LinearLayout
import android.graphics.Color

class LuckyKeyboardService : InputMethodService() {
    private var shifted = false
    private var symbols = false

    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(7), dp(4), dp(7))
            setBackgroundColor(Color.rgb(17, 13, 28))
        }
        val rows = if (symbols) listOf(
            listOf("1","2","3","4","5","6","7","8","9","0"),
            listOf("@","#","$","%","&","-","+","(",")","/"),
            listOf("*","\"", "'", ":", ";", "!", "?"),
            listOf("ABC", ",", "SPACE", ".", "⌫", "↵")
        ) else listOf(
            listOf("q","w","e","r","t","y","u","i","o","p"),
            listOf("a","s","d","f","g","h","j","k","l"),
            listOf("⇧","z","x","c","v","b","n","m","⌫"),
            listOf("?123", ",", "🌐", "SPACE", ".", "↵")
        )
        rows.forEach { row ->
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            row.forEach { key ->
                val label = when (key) {
                    "SPACE" -> "English (US)"
                    "🌐" -> "🌐"
                    "⇧" -> "⇧"
                    else -> if (key.length == 1 && key[0].isLetter()) if (shifted) key.uppercase() else key else key
                }
                val b = Button(this).apply {
                    text = label
                    isAllCaps = false
                    textSize = if (key == "SPACE") 12f else 17f
                    setTextColor(Color.WHITE)
                    setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                        if (key in listOf("SPACE", "↵", "⇧", "⌫", "?123", "ABC", "🌐")) Color.rgb(83, 49, 130) else Color.rgb(48, 40, 62)))
                    minWidth = 0; minimumWidth = 0
                    setPadding(0, 0, 0, 0)
                    layoutParams = LinearLayout.LayoutParams(0, dp(49), when (key) {
                        "SPACE" -> 4f
                        "?123", "ABC", "🌐", "⇧", "⌫", "↵" -> 1.25f
                        else -> 1f
                    }).apply { setMargins(dp(2), dp(3), dp(2), dp(3)) }
                    setOnClickListener { handleKey(key) }
                }
                line.addView(b)
            }
            root.addView(line)
        }
        return root
    }

    private fun handleKey(key: String) {
        val ic = currentInputConnection ?: return
        when (key) {
            "⇧" -> { shifted = !shifted; setInputView(onCreateInputView()) }
            "?123" -> { symbols = true; shifted = false; setInputView(onCreateInputView()) }
            "ABC" -> { symbols = false; setInputView(onCreateInputView()) }
            "🌐" -> (getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).showInputMethodPicker()
            "⌫" -> {
                if (!ic.deleteSurroundingText(1, 0)) ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
            }
            "SPACE" -> { ic.commitText(" ", 1); shifted = false; if (!symbols) setInputView(onCreateInputView()) }
            "↵" -> {
                val action = currentInputEditorInfo?.imeOptions?.and(android.view.inputmethod.EditorInfo.IME_MASK_ACTION)
                if (action != null && action != android.view.inputmethod.EditorInfo.IME_ACTION_NONE && action != android.view.inputmethod.EditorInfo.IME_ACTION_UNSPECIFIED) ic.performEditorAction(action)
                else ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            }
            else -> {
                val out = if (key.length == 1 && key[0].isLetter() && shifted) key.uppercase() else key
                ic.commitText(out, 1)
                if (shifted) { shifted = false; if (!symbols) setInputView(onCreateInputView()) }
            }
        }
    }
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
