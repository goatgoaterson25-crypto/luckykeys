package com.mechphone
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import android.content.*
import android.provider.Settings
import android.widget.*
import android.graphics.Color
import android.view.ViewGroup

class MainActivity:AppCompatActivity(){
 val nameFields=mutableListOf<EditText>();val typeFields=mutableListOf<EditText>();val valueFields=mutableListOf<EditText>();val altFields=mutableListOf<EditText>()
 lateinit var cwdField:EditText;lateinit var bridgeField:EditText;lateinit var tokenField:EditText
 var uiBg=Color.BLACK;var uiText=Color.parseColor("#00FF41");var uiButtonBg=Color.BLACK;var uiFieldText=Color.WHITE
 fun tv(s:String,size:Float=14f):TextView{val t=TextView(this);t.text=s;t.setTextColor(uiText);t.textSize=size;t.typeface=android.graphics.Typeface.MONOSPACE;return t}
 fun et(s:String,hint:String):EditText{val e=EditText(this);e.setText(s);e.hint=hint;e.setTextColor(uiFieldText);e.setHintTextColor(Color.GRAY);e.typeface=android.graphics.Typeface.MONOSPACE;return e}
 fun btn(s:String,fn:()->Unit):Button{val b=Button(this);b.text=s;b.setTextColor(uiText);b.setBackgroundColor(uiButtonBg);b.setOnClickListener{fn()};return b}
 fun settingsColors(theme:String):IntArray{return when(theme){
  "soft_black"->intArrayOf(Color.parseColor("#050505"),Color.parseColor("#C9C9C9"),Color.parseColor("#151515"),Color.parseColor("#E6E6E6"))
  "pink_glass"->intArrayOf(Color.parseColor("#F9E3EE"),Color.parseColor("#8E244D"),Color.parseColor("#F6C7DA"),Color.parseColor("#5E1232"))
  "lavender"->intArrayOf(Color.parseColor("#E9E2F7"),Color.parseColor("#4B2E83"),Color.parseColor("#D9CCF5"),Color.parseColor("#3D256E"))
  "ice"->intArrayOf(Color.parseColor("#DDEFF7"),Color.parseColor("#14506B"),Color.parseColor("#BFE3F2"),Color.parseColor("#0E3A4D"))
  else->intArrayOf(Color.BLACK,Color.parseColor("#00FF41"),Color.BLACK,Color.WHITE)
 }}
 fun applySettingsTheme(root:ViewGroup,theme:String){
  val c=settingsColors(theme);uiBg=c[0];uiText=c[1];uiButtonBg=c[2];uiFieldText=c[3]
  root.setBackgroundColor(uiBg);(root.parent as? android.view.View)?.setBackgroundColor(uiBg)
  fun walk(v:android.view.View){
   when(v){
    is Switch->{v.setTextColor(uiText)}
    is EditText->{v.setTextColor(uiFieldText)}
    is Button->{v.setTextColor(uiText);v.setBackgroundColor(uiButtonBg)}
    is TextView->{v.setTextColor(uiText)}
   }
   if(v is ViewGroup)for(i in 0 until v.childCount)walk(v.getChildAt(i))
  }
  walk(root)
 }
 override fun onCreate(s:Bundle?){
  super.onCreate(s);setContentView(R.layout.activity_main)
  val root=findViewById<LinearLayout>(R.id.root)
    val prefs=getSharedPreferences("mech_settings",Context.MODE_PRIVATE)
    applySettingsTheme(root,prefs.getString("theme","matrix")?:"matrix")
  root.addView(tv("MECHPHONE MATRIX // MACRO STUDIO",20f))
  root.addView(tv("Types: CTRL_C_ENTER, CTRL_C, CTRL_Z, ESC, TAB, CLEAR_CTRL_L, COPY_PASTE, TEXT, COMMAND_TEXT, ALTERNATING_TEXT\nSequential actions: separate TEXT value with ;;  Example: git add .;;git status\nPresets: "+MacroStore.presets.joinToString("  "),12f))
  root.addView(btn("OPEN KEYBOARD SETTINGS"){startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))})
  root.addView(btn("REQUEST TERMUX RUN_COMMAND PERMISSION"){requestPermissions(arrayOf("com.termux.permission.RUN_COMMAND"),42)})
  root.addView(tv("Termux setup: 1) Install Termux  2) In Termux edit ~/.termux/termux.properties and set allow-external-apps=true  3) Restart Termux  4) Grant permission above. Never enable this silently - it allows external apps to run commands.",12f))
    root.addView(tv("KEYBOARD THEME",16f))
    val themeStatus=tv("Selected: "+(prefs.getString("theme","matrix")?:"matrix")+". Reopen keyboard to apply.",12f)
    root.addView(themeStatus)
    listOf("matrix" to "MATRIX GREEN","soft_black" to "SOFT BLACK","pink_glass" to "PINK GLASS","lavender" to "LAVENDER","ice" to "ICE BLUE").forEach{(value,label)->
     root.addView(btn(label){
      prefs.edit().putString("theme",value).apply()
      applySettingsTheme(root,value)
      themeStatus.text="Selected: "+label+". Reopen keyboard to apply."
     })
    }
    val translucentSwitch=Switch(this)
    translucentSwitch.text="TRANSLUCENT KEYBOARD"
    translucentSwitch.isChecked=prefs.getBoolean("translucent",false)
    translucentSwitch.setTextColor(uiText)
    translucentSwitch.setOnCheckedChangeListener{_,checked->
     prefs.edit().putBoolean("translucent",checked).apply()
     Toast.makeText(this,if(checked)"Translucent on. Reopen keyboard to apply." else "Translucent off. Reopen keyboard to apply.",Toast.LENGTH_SHORT).show()
    }
    root.addView(translucentSwitch)
  root.addView(tv("TERMUX / BRIDGE SETTINGS",16f))
  cwdField=et(prefs.getString("cwd","~/myhub-pro")?:"","Working directory");root.addView(cwdField)
  bridgeField=et(prefs.getString("bridge_url","http://127.0.0.1:47832")?:"","Bridge URL (localhost only)");root.addView(bridgeField)
  tokenField=et(prefs.getString("bridge_token","")?:"","Bridge token from Termux bridge.py");root.addView(tokenField)
  val macros=MacroStore.load(this)
  macros.forEachIndexed{i,m->
   root.addView(tv("SLOT ${i+1}  ${MacroStore.ids[i]}",15f))
   val n=et(m.name,"Name");val t=et(m.type,"Type");val v=et(m.value,"Value / command / text");val a=et(m.altValue,"Alt value (alternating)")
   nameFields.add(n);typeFields.add(t);valueFields.add(v);altFields.add(a)
   root.addView(n);root.addView(t);root.addView(v);root.addView(a)
  }
  root.addView(btn("SAVE ALL"){
   val list=nameFields.indices.map{i->MacroConfig(nameFields[i].text.toString(),typeFields[i].text.toString().trim(),valueFields[i].text.toString(),altFields[i].text.toString())}
   MacroStore.save(this,list)
   prefs.edit().putString("cwd",cwdField.text.toString()).putString("bridge_url",bridgeField.text.toString()).putString("bridge_token",tokenField.text.toString()).apply()
   Toast.makeText(this,"Saved. Reopen keyboard to apply.",Toast.LENGTH_LONG).show()
  })
  root.addView(btn("RESTORE DEFAULTS"){MacroStore.restore(this);recreate()})
  root.addView(tv("Bridge: copy termux-bridge/bridge.py to Termux, run: python bridge.py  It binds 127.0.0.1 only and prints a token. Paste token above. Do not expose it to the internet.",12f))
 }
}
