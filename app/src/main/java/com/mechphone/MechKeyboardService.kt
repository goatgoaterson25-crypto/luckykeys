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

class MechKeyboardService : InputMethodService() {
 var caps=false
 var langIndex=0
 val composing=StringBuilder()
 fun lang()=Transliterator.langs[langIndex]

 override fun onCreateInputView(): View {
  val v=LayoutInflater.from(this).inflate(R.layout.keyboard_layout,null)
  wire(v); return v
 }
 fun wire(root:View){
  if(root is ViewGroup){ for(i in 0 until root.childCount) wire(root.getChildAt(i)) }
  if(root is Button){
   root.setOnClickListener{
    val ic=currentInputConnection ?: return@setOnClickListener
    try{ val vib=getSystemService(Context.VIBRATOR_SERVICE) as Vibrator; vib.vibrate(VibrationEffect.createOneShot(10,VibrationEffect.DEFAULT_AMPLITUDE)) }catch(e:Exception){}
    val key=root.tag?.toString() ?: root.text.toString()
    when(key){
     "BACK"->{
       if(composing.isNotEmpty()){ composing.deleteCharAt(composing.length-1); ic.setComposingText(Transliterator.convert(composing.toString(),lang()),1) }
       else ic.deleteSurroundingText(1,0)
     }
     "SHIFT"->caps=!caps
     "LANG"->{ commitComposing(); langIndex=(langIndex+1)%Transliterator.langs.size; root.text="🌐 "+lang() }
     "SPACE"->{ commitComposing(); ic.commitText(" ",1) }
     "ENTER"->{ commitComposing(); ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_ENTER)); ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP,KeyEvent.KEYCODE_ENTER)) }
     "MACRO_CTRL_C"->sendCtrl(KeyEvent.KEYCODE_C)
     "MACRO_CTRL_C_ENTER"->{ sendCtrl(KeyEvent.KEYCODE_C); ic.commitText("\n",1) }
     "MACRO_CTRL_Z"->sendCtrl(KeyEvent.KEYCODE_Z)
     "MACRO_ESC"->{ ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_ESCAPE)); ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP,KeyEvent.KEYCODE_ESCAPE)) }
     "MACRO_TAB"->ic.commitText("\t",1)
     "MACRO_CLEAR"->ic.commitText("clear\n",1)
     "MACRO_START_ENGINE"->ic.commitText("cd ~/myhub-pro && node scripts/myhub-local-engine.mjs\n",1)
     "MACRO_RESTART"->ic.commitText("pkill -f '[m]yhub-local-engine.mjs' || true; sleep 2; cd ~/myhub-pro && node scripts/myhub-local-engine.mjs\n",1)
     "MACRO_TOKEN"->ic.commitText("cat \"\$HOME/.config/myhub/engine.token\"\n",1)
     else->{
       val ch=if(caps) key.uppercase() else key
       if(lang()!="EN" && ch.length==1 && ch[0].isLetter()){
         composing.append(ch.lowercase())
         ic.setComposingText(Transliterator.convert(composing.toString(),lang()),1)
       } else {
         commitComposing(); ic.commitText(ch,1)
       }
     }
    }
   }
  }
 }
 fun commitComposing(){
  val ic=currentInputConnection ?: return
  if(composing.isNotEmpty()){
    ic.commitText(Transliterator.convert(composing.toString(),lang()),1)
    composing.clear()
  }
 }
 fun sendCtrl(code:Int){
  val ic=currentInputConnection ?: return
  val now=System.currentTimeMillis()
  ic.sendKeyEvent(KeyEvent(now,now,KeyEvent.ACTION_DOWN,code,0,KeyEvent.META_CTRL_ON))
  ic.sendKeyEvent(KeyEvent(now,now,KeyEvent.ACTION_UP,code,0,KeyEvent.META_CTRL_ON))
 }
}
