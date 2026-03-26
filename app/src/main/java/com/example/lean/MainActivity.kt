package com.example.lean

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.lean.ui.applications.ApplicationsFragment
import com.example.lean.ui.credits.CreditsFragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_nav)
        bottomNav.setOnItemSelectedListener { item ->
            val fragment = when (item.itemId) {
                R.id.nav_applications -> ApplicationsFragment()
                R.id.nav_credits -> CreditsFragment()
                else -> CreditsFragment()
            }
            supportFragmentManager.beginTransaction()
                .replace(R.id.main_container, fragment)
                .commit()
            true
        }

        if (savedInstanceState == null) {
            bottomNav.selectedItemId = R.id.nav_credits
        }
    }
}
