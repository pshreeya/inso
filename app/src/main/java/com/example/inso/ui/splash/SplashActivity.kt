package com.example.inso.ui.splash

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.example.inso.R
import com.example.inso.ui.scan.ScanActivity

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // Show splash screen for 2 seconds, then transition to Home Screen
        Handler(Looper.getMainLooper()).postDelayed({
            startActivity(Intent(this, ScanActivity::class.java))
            finish() // Close splash so user can't press Back to re-open it
        }, 2000)
    }
}