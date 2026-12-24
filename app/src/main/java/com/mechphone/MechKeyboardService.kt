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

 override fun onCreateInputView():View{
  macros=MacroStore.load(this)
  copyNext=prefs().getBoolean("copy_next",true)
  rootView=LayoutInflater.from(this).inflate(R.layout.keyboard_layout,null)
  refreshMacroLabels(); updateTerminalUi(); wire(rootView)
  return rootView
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
