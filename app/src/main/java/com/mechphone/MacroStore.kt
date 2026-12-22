package com.mechphone
import android.content.Context
data class MacroConfig(var name:String,var type:String,var value:String,var altValue:String)
object MacroStore{
 val ids=listOf("MACRO_CTRL_C_ENTER","MACRO_CTRL_C","MACRO_CTRL_Z","MACRO_ESC","MACRO_TAB","MACRO_START_ENGINE","MACRO_RESTART","MACRO_TOKEN","MACRO_CLEAR")
 fun defaults()=listOf(
  MacroConfig("CTRL+C+ENT","CTRL_C_ENTER","",""),
  MacroConfig("CTRL+C","CTRL_C","",""),
  MacroConfig("CTRL+Z","CTRL_Z","",""),
  MacroConfig("ESC","ESC","",""),
  MacroConfig("TAB","TAB","",""),
  MacroConfig("DEV ~/","TEXT","~/",""),
  MacroConfig("COPY/PASTE","COPY_PASTE","",""),
  MacroConfig("GIT ST","COMMAND_TEXT","git status\n",""),
  MacroConfig("CLEAR","CLEAR_CTRL_L","","")
 )
 fun load(ctx:Context):MutableList<MacroConfig>{
  val p=ctx.getSharedPreferences("mech_macros",Context.MODE_PRIVATE)
  val d=defaults()
  return d.mapIndexed{i,def->
   MacroConfig(
    p.getString("m${i}_name",def.name)?:def.name,
    p.getString("m${i}_type",def.type)?:def.type,
    p.getString("m${i}_value",def.value)?:def.value,
    p.getString("m${i}_alt",def.altValue)?:def.altValue
   )
  }.toMutableList()
 }
 fun save(ctx:Context,list:List<MacroConfig>){
  val e=ctx.getSharedPreferences("mech_macros",Context.MODE_PRIVATE).edit()
  list.forEachIndexed{i,m->e.putString("m${i}_name",m.name);e.putString("m${i}_type",m.type);e.putString("m${i}_value",m.value);e.putString("m${i}_alt",m.altValue)}
  e.apply()
 }
 fun restore(ctx:Context){save(ctx,defaults())}
 val presets=listOf("~/","./","../","&&","||","|","--","sudo ","git status","git add .","git commit -m \"\"","git push","npm run build","vercel --prod")
}
