package com.mechphone
object Transliterator {
 val hindi = mapOf("namaste" to "नमस्ते","kaise" to "कैसे","ho" to "हो","shukriya" to "शुक्रिया","dost" to "दोस्त","pyar" to "प्यार")
 fun convert(input:String, lang:String): String {
  if(lang!="hindi") return input
  return hindi[input.lowercase()] ?: input
 }
}
