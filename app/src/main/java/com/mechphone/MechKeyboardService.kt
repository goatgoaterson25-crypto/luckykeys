package com.mechphone
import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.LayoutInflater
import android.widget.Button
import android.os.Vibrator
import android.os.VibrationEffect
import android.media.AudioManager
import android.media.ToneGenerator

class MechKeyboardService : InputMethodService() {
 var caps=false; var lang="hindi"
 override fun onCreateInputView(): View {
  val v = LayoutInflater.from(this).inflate(R.layout.keyboard_layout, null)
  // Wire every button with tag = key
  fun wire(root: View){
   if(root is android.view.ViewGroup){ for(i in 0 until root.childCount) wire(root.getChildAt(i)) }
   if(root is Button){
    root.setOnClickListener{
     val ic = currentInputConnection ?: return@setOnClickListener
     val key = root.tag?.toString() ?: root.text.toString()
     val vib = getSystemService(VIBRATOR_SERVICE) as Vibrator
     vib.vibrate(VibrationEffect.createOneShot(10, VibrationEffect.DEFAULT_AMPLITUDE))
     when(key){
      "BACK" -> ic.deleteSurroundingText(1,0)
      "SHIFT" -> { caps=!caps }
      "SPACE" -> ic.commitText(" ",1)
      "ENTER" -> ic.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_ENTER))
      "LANG" -> { lang = if(lang=="hindi") "english" else "hindi" }
      else -> {
       var out = if(caps) key.uppercase() else key.lowercase()
       // Transliteration hook - same engine as web app
       out = Transliterator.convert(out, lang)
       ic.commitText(out,1)
      }
     }
    }
   }
  }
  wire(v)
  return v
 }
}
