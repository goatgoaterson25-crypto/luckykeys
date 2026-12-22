package com.luckykeys

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.appcompat.app.AppCompatActivity
import android.content.Context
import android.widget.Button
import android.widget.TextView

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(28, 48, 28, 28)
            setBackgroundColor(android.graphics.Color.rgb(12, 10, 20))
        }
        val title = TextView(this).apply {
            text = "LuckyKeys ✨"
            textSize = 30f
            setTextColor(android.graphics.Color.WHITE)
        }
        val info = TextView(this).apply {
            text = "Your keyboard is installed. Enable LuckyKeys, then choose it from the keyboard switcher in any text field.\n\n1. Tap Enable LuckyKeys.\n2. Turn on LuckyKeys in the system list.\n3. Return here and tap Choose LuckyKeys."
            textSize = 16f
            setTextColor(android.graphics.Color.LTGRAY)
            setPadding(0, 22, 0, 28)
        }
        val enable = Button(this).apply {
            text = "ENABLE LUCKYKEYS"
            setOnClickListener { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        }
        val choose = Button(this).apply {
            text = "CHOOSE LUCKYKEYS"
            setOnClickListener { (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker() }
        }
        root.addView(title); root.addView(info); root.addView(enable); root.addView(choose)
        setContentView(root)
    }
}
