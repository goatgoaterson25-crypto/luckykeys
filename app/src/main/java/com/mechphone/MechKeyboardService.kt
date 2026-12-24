package com.mechphone
import android.inputmethodservice.InputMethodService
import android.view.*
import android.widget.*
import android.os.*
import android.content.*
import android.content.pm.PackageManager
import java.net.*
import java.io.*
import org.json.JSONObject

class MechKeyboardService:InputMethodService(){
 var caps=false; var langIndex=0; val composing=StringBuilder()
 var macros:MutableList<MacroConfig> = mutableListOf()
 var copyNext=true
 var terminalOpen=false; var inputToTerminal=false
 val termCmd=StringBuilder(); val history=mutableListOf<String>(); var histIndex=-1
 lateinit var rootView:View
 fun lang()=Transliterator.langs[langIndex]
 fun prefs()=getSharedPreferences("mech_settings",Context.MODE_PRIVATE)
 data class KbTheme(val bg:String,val keyTop:String,val key:String,val pressed:String,val stroke:String,val text:String,val accentTop:String,val accent:String,val accentText:String,val panel:String,val panelText:String,val status:String,val cmd:String,val radius:Float,val strokeWidth:Int)
 fun kbTheme(name:String):KbTheme{return when(name){
  "soft_black"->KbTheme("#050505","#1C1C1C","#121212","#262626","#303030","#B8B8B8","#262626","#1A1A1A","#E6E6E6","#0A0A0A","#AFAFAF","#7A7A7A","#E6E6E6",10f,1)
  "pink_glass"->KbTheme("#F9E3EE","#FFFFFF","#F6C7DA","#F0A8C6","#E58AB0","#8E244D","#FBD3E4","#F2A9C8","#7A1740","#FFF0F6","#7A1740","#B44A78","#5E1232",18f,2)
  "lavender"->KbTheme("#E9E2F7","#FFFFFF","#D9CCF5","#C3ADEF","#B7A6E8","#4B2E83","#E4D9FB","#C9B8F2","#3D256E","#F3EFFF","#3D256E","#7356B8","#3D256E",14f,2)
  "ice"->KbTheme("#DDEFF7","#FFFFFF","#BFE3F2","#9ED2EA","#7FB8D4","#14506B","#D6F0FA","#A9D8EE","#0E3A4D","#EFF9FD","#0E3A4D","#2E7FA3","#0E3A4D",14f,2)
  else->KbTheme("#000000","#001A08","#000000","#003B0F","#00AA2A","#00FF41","#003B0F","#001A08","#00FF41","#000000","#00FF41","#00AA2A","#FFFFFF",6f,1)
 }}
 fun themedColor(hex:String,alpha:Float=1f):Int{
  val c=android.graphics.Color.parseColor(hex)
  val a=(alpha*255f).toInt().coerceIn(0,255)
  return android.graphics.Color.argb(a,android.graphics.Color.red(c),android.graphics.Color.green(c),android.graphics.Color.blue(c))
 }
 fun keyDrawable(top:String,fill:String,pressed:String,stroke:String,radius:Float,strokeWidth:Int,alpha:Float):android.graphics.drawable.StateListDrawable{
  fun shape(topColor:String,fillColor:String):android.graphics.drawable.GradientDrawable{
   val d=android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,intArrayOf(themedColor(topColor,alpha),themedColor(fillColor,alpha)))
   d.cornerRadius=radius*resources.displayMetrics.density
   d.setStroke((strokeWidth*resources.displayMetrics.density).toInt().coerceAtLeast(1),themedColor(stroke,minOf(1f,alpha+0.15f)))
   return d
  }
  val states=android.graphics.drawable.StateListDrawable()
  states.addState(intArrayOf(android.R.attr.state_pressed),shape(pressed,pressed))
  states.addState(intArrayOf(),shape(top,fill))
  return states
 }
 fun applyTheme(){
  if(!::rootView.isInitialized)return
  val theme=kbTheme(prefs().getString("theme","matrix")?:"matrix")
  val translucent=prefs().getBoolean("translucent",false)
  val bgAlpha=if(translucent)0.68f else 1f
  val keyAlpha=if(translucent)0.80f else 1f
  val panelAlpha=if(translucent)0.84f else 1f
  window?.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
  window?.window?.setFormat(android.graphics.PixelFormat.TRANSLUCENT)
  rootView.setBackgroundColor(themedColor(theme.bg,bgAlpha))
  fun walk(v:View){
   when(v){
    is Button->{
     val tag=v.tag?.toString()?:""
     val accent=tag.startsWith("BB_")||tag=="TERM_RUN"||tag=="SPACE"||tag=="SHIFT"||tag=="BACK"||tag=="ENTER"||tag=="TERM_TOGGLE"
     v.background=keyDrawable(if(accent)theme.accentTop else theme.keyTop,if(accent)theme.accent else theme.key,theme.pressed,theme.stroke,theme.radius,theme.strokeWidth,keyAlpha)
     v.setTextColor(themedColor(if(accent)theme.accentText else theme.text))
    }
    is TextView->{
     v.setTextColor(themedColor(when(v.id){
      R.id.terminalStatus->theme.status
      R.id.terminalCmd->theme.cmd
      R.id.terminalOutput->theme.panelText
      else->theme.text
     }))
    }
   }
   if(v.id==R.id.terminalPanel){
    val d=android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,intArrayOf(themedColor(theme.panel,panelAlpha),themedColor(theme.panel,panelAlpha)))
    d.cornerRadius=theme.radius*resources.displayMetrics.density
    d.setStroke((theme.strokeWidth*resources.displayMetrics.density).toInt().coerceAtLeast(1),themedColor(theme.stroke,minOf(1f,panelAlpha+0.1f)))
    v.background=d
   }
   if(v is ViewGroup)for(i in 0 until v.childCount)walk(v.getChildAt(i))
  }
  walk(rootView)
 }

 override fun onCreateInputView():View{
  macros=MacroStore.load(this)
  copyNext=prefs().getBoolean("copy_next",true)
  rootView=LayoutInflater.from(this).inflate(R.layout.keyboard_layout,null)
  refreshMacroLabels(); updateTerminalUi(); wire(rootView)
  applyTheme()
  return rootView
 }
 override fun onStartInputView(info:android.view.inputmethod.EditorInfo?,restarting:Boolean){
  super.onStartInputView(info,restarting)
  if(::rootView.isInitialized)applyTheme()
 }
 fun refreshMacroLabels(){
  for(i in macros.indices){
   val b=rootView.findViewById<Button>(resources.getIdentifier("macro$i","id",packageName))?:continue
   b.text=if(macros[i].type=="COPY_PASTE") (if(copyNext)"COPY>" else "PASTE>") else macros[i].name
  }
  rootView.findViewById<TextView>(R.id.langIndicator)?.text="LANG: "+lang()
 }
 fun wire(root:View){
  if(root is ViewGroup) for(i in 0 until root.childCount) wire(root.getChildAt(i))
  if(root is Button) root.setOnClickListener{ onKey(root) }
 }
 fun onKey(btn:Button){
  val ic=currentInputConnection
  try{val v=getSystemService(Context.VIBRATOR_SERVICE) as Vibrator;v.vibrate(VibrationEffect.createOneShot(8,VibrationEffect.DEFAULT_AMPLITUDE))}catch(e:Exception){}
  val key=btn.tag?.toString()?:btn.text.toString()
  when{
   key=="TERM_TOGGLE"->{terminalOpen=!terminalOpen;if(terminalOpen)inputToTerminal=true;updateTerminalUi();checkTermux()}
   key=="TERM_FOCUS"->{inputToTerminal=!inputToTerminal;updateTerminalUi()}
   key=="TERM_RUN"->runTerminalCommand()
   key=="TERM_INT"->interruptTerminal()
   key=="TERM_CLEAR"->{termCmd.clear();updateTerminalUi();rootView.findViewById<TextView>(R.id.terminalOutput)?.text=""}
   key=="TERM_COPY"->copyText(rootView.findViewById<TextView>(R.id.terminalOutput)?.text?.toString()?:"")
   key=="TERM_PASTE"->pasteClipboard()
   key.startsWith("BB_")->runBroBrain(key)
   key=="TERM_HIST"->{if(history.isNotEmpty()){histIndex=(histIndex+1)%history.size;termCmd.clear();termCmd.append(history[history.size-1-histIndex]);updateTerminalUi()}}
   key.startsWith("MACRO_")->{val idx=MacroStore.ids.indexOf(key);if(idx>=0)runMacro(idx)}
   key=="SHIFT"->caps=!caps
   key=="LANG"->{commitComposing();langIndex=(langIndex+1)%Transliterator.langs.size;refreshMacroLabels()}
   key=="BACK"->{
     if(inputToTerminal&&terminalOpen){if(termCmd.isNotEmpty())termCmd.deleteCharAt(termCmd.length-1);updateTerminalUi()}
     else if(composing.isNotEmpty()){composing.deleteCharAt(composing.length-1);ic?.setComposingText(Transliterator.convert(composing.toString(),lang()),1)}
     else ic?.deleteSurroundingText(1,0)
   }
   key=="SPACE"->{
     if(inputToTerminal&&terminalOpen){termCmd.append(" ");updateTerminalUi()}
     else{commitComposing();ic?.commitText(" ",1)}
   }
   key=="ENTER"->{
     if(inputToTerminal&&terminalOpen)runTerminalCommand()
     else{commitComposing();ic?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_ENTER));ic?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP,KeyEvent.KEYCODE_ENTER))}
   }
   else->{
     val ch=if(caps&&key.length==1)key.uppercase() else key
     if(inputToTerminal&&terminalOpen){termCmd.append(ch);updateTerminalUi()}
     else if(lang()!="EN"&&ch.length==1&&ch[0].isLetter()){
       composing.append(ch.lowercase());ic?.setComposingText(Transliterator.convert(composing.toString(),lang()),1)
     }else{commitComposing();ic?.commitText(ch,1)}
   }
  }
 }
 fun runMacro(idx:Int){
  val m=macros[idx]; val ic=currentInputConnection
  // Sequential actions: split value by ";;" for TEXT/COMMAND_TEXT
  when(m.type){
   "CTRL_C_ENTER"->{sendCtrl(KeyEvent.KEYCODE_C);ic?.commitText("\n",1)}
   "CTRL_C"->sendCtrl(KeyEvent.KEYCODE_C)
   "CTRL_Z"->sendCtrl(KeyEvent.KEYCODE_Z)
   "ESC"->{ic?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_ESCAPE));ic?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP,KeyEvent.KEYCODE_ESCAPE))}
   "TAB"->ic?.commitText("\t",1)
   "CLEAR_CTRL_L"->sendCtrl(KeyEvent.KEYCODE_L) // FIX: no literal "clear" text
   "COPY_PASTE"->{
     if(copyNext){ic?.performContextMenuAction(android.R.id.copy)}else{ic?.performContextMenuAction(android.R.id.paste)}
     copyNext=!copyNext;prefs().edit().putBoolean("copy_next",copyNext).apply();refreshMacroLabels()
   }
   "TEXT","COMMAND_TEXT"->{
     val parts=m.value.split(";;")
     for(part in parts){
       if(inputToTerminal&&terminalOpen){termCmd.append(part);updateTerminalUi()}else{commitComposing();ic?.commitText(part,1)}
     }
   }
   "ALTERNATING_TEXT"->{
     val useAlt=prefs().getBoolean("alt_$idx",false)
     val txt=if(useAlt)m.altValue else m.value
     prefs().edit().putBoolean("alt_$idx",!useAlt).apply()
     commitComposing();ic?.commitText(txt,1)
   }
   else->{commitComposing();ic?.commitText(m.value,1)}
  }
 }
 fun updateTerminalUi(){
  if(!::rootView.isInitialized)return
  rootView.findViewById<View>(R.id.terminalPanel)?.visibility=if(terminalOpen)View.VISIBLE else View.GONE
  rootView.findViewById<TextView>(R.id.terminalCmd)?.text="> "+termCmd.toString()
  rootView.findViewById<Button>(R.id.btnFocusToggle)?.text=if(inputToTerminal&&terminalOpen)"INPUT: TERM" else "INPUT: APP"
  rootView.findViewById<Button>(R.id.btnTerminalToggle)?.text=if(terminalOpen)"[ HIDE TERMINAL ]" else "[ TERMINAL ]"
 }
 fun appendOutput(s:String){
  Handler(Looper.getMainLooper()).post{
   val tv=rootView.findViewById<TextView>(R.id.terminalOutput)?:return@post
   tv.text=tv.text.toString()+s
   val sv=rootView.findViewById<ScrollView>(R.id.terminalScroll)?:return@post
   sv.post{sv.fullScroll(View.FOCUS_DOWN)}
  }
 }
 fun setStatus(s:String){Handler(Looper.getMainLooper()).post{rootView.findViewById<TextView>(R.id.terminalStatus)?.text=s}}
 fun checkTermux(){
  val installed=try{packageManager.getPackageInfo("com.termux",0);true}catch(e:Exception){false}
  val perm=checkSelfPermission("com.termux.permission.RUN_COMMAND")==PackageManager.PERMISSION_GRANTED
  setStatus("TERMUX: "+(if(installed)"INSTALLED" else "NOT INSTALLED")+" | RUN_COMMAND: "+(if(perm)"GRANTED" else "NOT GRANTED")+" | CWD: "+prefs().getString("cwd","~/myhub-pro"))
 }
 fun runTerminalCommand(timeoutSec:Int=35){
  val cmd=termCmd.toString().trim()
  if(cmd.isEmpty())return
  // Safety: only on explicit RUN/ENTER in terminal mode, exact command shown first
  appendOutput("\n$ "+cmd+"\n");history.add(cmd);histIndex=-1;termCmd.clear();updateTerminalUi()
  val bridgeUrl=prefs().getString("bridge_url","http://127.0.0.1:47832")?:"http://127.0.0.1:47832"
  val token=prefs().getString("bridge_token","")?:""
  val cwd=prefs().getString("cwd","~/myhub-pro")?:"~/myhub-pro"
  Thread{
   try{
    val conn=URL(bridgeUrl.trimEnd('/')+"/exec").openConnection() as HttpURLConnection
    conn.requestMethod="POST";conn.connectTimeout=3000;conn.readTimeout=(timeoutSec+5)*1000;conn.doOutput=true
    conn.setRequestProperty("Content-Type","application/json")
    if(token.isNotEmpty())conn.setRequestProperty("X-Mech-Token",token)
    val body=JSONObject().put("cmd",cmd).put("cwd",cwd).put("timeout",timeoutSec).toString()
    conn.outputStream.use{it.write(body.toByteArray())}
    val text=(if(conn.responseCode in 200..299)conn.inputStream else conn.errorStream)?.bufferedReader()?.readText()?:""
    val j=try{JSONObject(text)}catch(e:Exception){null}
    if(j!=null){
      val out=j.optString("stdout");val err=j.optString("stderr");val code=j.optInt("exit",-1);val newCwd=j.optString("cwd")
      if(out.isNotEmpty())appendOutput(out)
      if(err.isNotEmpty())appendOutput("[stderr] "+err)
      appendOutput("[exit "+code+"] "+newCwd+"\n")
      if(newCwd.isNotEmpty())prefs().edit().putString("cwd",newCwd).apply()
      setStatus("TERMUX BRIDGE: CONNECTED | CWD: "+newCwd)
    }else appendOutput(text+"\n")
   }catch(e:Exception){
    appendOutput("[bridge offline] "+e.message+"\nStart bridge in Termux: python ~/mechphone-bridge/bridge.py\nOr use RUN_COMMAND fallback from Macro Studio.\n")
    setStatus("TERMUX BRIDGE: OFFLINE")
    runViaTermuxIntent(cmd,cwd)
   }
  }.start()
 }
 fun runBroBrain(tag:String){
  val repo="~/luckykeys"
  val base="cd ~/brobrain_loop_proof && python3 brobrain.py "
  val cmd=when(tag){
   "BB_STATUS"->base+"metrics --repo "+repo
   "BB_PANEL"->base+"panel --repo "+repo+" --html"
   "BB_BENCH"->base+"bench --repo "+repo
   "BB_ASK"->{
    val task=termCmd.toString().trim()
    if(task.isEmpty()){setStatus("BB ASK: TYPE TASK FIRST");appendOutput("[bb ask] type task in terminal line, then tap BB ASK\n");return}
    base+"ask --repo "+repo+" --task '"+task.replace("'","'\\''")+"'"
   }
   else->return
  }
  termCmd.clear();termCmd.append(cmd);updateTerminalUi();runTerminalCommand(180)
 }
 fun runViaTermuxIntent(cmd:String,cwd:String){
  // RUN_COMMAND: launches in Termux, result return is limited and not a PTY stream.
  try{
   val intent=Intent().apply{
    setClassName("com.termux","com.termux.app.RunCommandService")
    action="com.termux.RUN_COMMAND"
    putExtra("com.termux.RUN_COMMAND_PATH","/data/data/com.termux/files/usr/bin/bash")
    putExtra("com.termux.RUN_COMMAND_ARGUMENTS",arrayOf("-lc",cmd))
    putExtra("com.termux.RUN_COMMAND_WORKDIR",cwd.replace("~","/data/data/com.termux/files/home"))
    putExtra("com.termux.RUN_COMMAND_BACKGROUND",true)
    putExtra("com.termux.RUN_COMMAND_SESSION_ACTION","0")
   }
   startService(intent);appendOutput("[RUN_COMMAND sent to Termux - check Termux for output]\n")
  }catch(e:Exception){appendOutput("[RUN_COMMAND failed] "+e.message+"\nEnable allow-external-apps=true in ~/.termux/termux.properties and grant RUN_COMMAND permission in Macro Studio.\n")}
 }
 fun interruptTerminal(){
  sendCtrl(KeyEvent.KEYCODE_C)
  val bridgeUrl=prefs().getString("bridge_url","http://127.0.0.1:47832")?:""
  val token=prefs().getString("bridge_token","")?:""
  Thread{try{val c=URL(bridgeUrl.trimEnd('/')+"/interrupt").openConnection() as HttpURLConnection;c.requestMethod="POST";c.connectTimeout=2000;if(token.isNotEmpty())c.setRequestProperty("X-Mech-Token",token);c.doOutput=true;c.outputStream.use{it.write("{}".toByteArray())};c.inputStream.bufferedReader().readText()}catch(e:Exception){}}.start()
  appendOutput("[interrupt requested]\n")
 }
 fun pasteClipboard(){
  val cm=getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
  val clip=cm.primaryClip
  if(clip==null||clip.itemCount==0){setStatus("CLIPBOARD EMPTY");return}
  val value=clip.getItemAt(0).coerceToText(this)?.toString().orEmpty()
  if(value.isEmpty()){setStatus("CLIPBOARD EMPTY");return}
  if(inputToTerminal&&terminalOpen){
   termCmd.append(value)
   updateTerminalUi()
   setStatus("PASTED "+value.length+" CHARACTERS INTO TERMINAL")
  }else{
   commitComposing()
   currentInputConnection?.commitText(value,1)
   setStatus("PASTED "+value.length+" CHARACTERS INTO APP")
  }
 }
 fun copyText(s:String){val cm=getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager;cm.setPrimaryClip(ClipData.newPlainText("mechphone",s))}
 fun commitComposing(){val ic=currentInputConnection?:return;if(composing.isNotEmpty()){ic.commitText(Transliterator.convert(composing.toString(),lang()),1);composing.clear()}}
 fun sendCtrl(code:Int){val ic=currentInputConnection?:return;val now=System.currentTimeMillis();ic.sendKeyEvent(KeyEvent(now,now,KeyEvent.ACTION_DOWN,code,0,KeyEvent.META_CTRL_ON));ic.sendKeyEvent(KeyEvent(now,now,KeyEvent.ACTION_UP,code,0,KeyEvent.META_CTRL_ON))}
}
