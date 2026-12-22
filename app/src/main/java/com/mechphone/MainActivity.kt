package com.mechphone
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import android.content.Intent
import android.provider.Settings
import android.widget.Button
class MainActivity: AppCompatActivity(){
 override fun onCreate(s:Bundle?){ super.onCreate(s); setContentView(R.layout.activity_main)
  findViewById<Button>(R.id.btnEnable).setOnClickListener{ startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
 }
}
