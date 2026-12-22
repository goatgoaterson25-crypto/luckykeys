package com.mechphone
object Transliterator {
 val langs=listOf("EN","HI","RU","AR","JA")
 val hindi=mapOf("namaste" to "नमस्ते","kaise" to "कैसे","ho" to "हो","kya" to "क्या","hai" to "है","mera" to "मेरा","dost" to "दोस्त","shukriya" to "शुक्रिया","pyar" to "प्यार","bhai" to "भाई","main" to "मैं","tum" to "तुम","aap" to "आप","dil" to "दिल","khana" to "खाना")
 val russian=mapOf("privet" to "привет","spasibo" to "спасибо","kak" to "как","dela" to "дела","da" to "да","net" to "нет")
 val arabic=mapOf("salaam" to "سلام","shukran" to "شكرا","habibi" to "حبيبي")
 val japanese=mapOf("ka" to "か","ki" to "き","ku" to "く","ke" to "け","ko" to "こ","sa" to "さ","shi" to "し","su" to "す","ta" to "た","chi" to "ち","tsu" to "つ","na" to "な","ni" to "に","ha" to "は","hi" to "ひ","ma" to "ま","mi" to "み","ya" to "や","yu" to "ゆ","yo" to "よ","ra" to "ら","ri" to "り","wa" to "わ","a" to "あ","i" to "い","u" to "う","e" to "え","o" to "お","n" to "ん","arigato" to "ありがとう","konnichiwa" to "こんにちは")
 fun convert(word:String, lang:String):String{
  val w=word.lowercase()
  return when(lang){
   "HI"->hindi[w]?:word
   "RU"->russian[w]?:word
   "AR"->arabic[w]?:word
   "JA"->{
     if(japanese.containsKey(w)) return japanese[w]!!
     var out=""; var i=0
     while(i<w.length){
       var matched=false
       for(len in 3 downTo 1){ if(i+len<=w.length){ val sub=w.substring(i,i+len); if(japanese.containsKey(sub)){ out+=japanese[sub]; i+=len; matched=true; break } } }
       if(!matched){ out+=w[i]; i++ }
     }; out
   }
   else->word
  }
 }
}
