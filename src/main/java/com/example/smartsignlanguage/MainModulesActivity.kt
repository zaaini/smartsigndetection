package com.example.smartsignlanguage

import android.os.Bundle
import android.view.ViewGroup
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.smartsignlanguage.databinding.ActivityMainModulesBinding

class MainModulesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainModulesBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        binding = ActivityMainModulesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupBottomNavigation()
        setupInsets()
    }

    private fun setupBottomNavigation() {

        val navHostFragment =
            supportFragmentManager.findFragmentById(
                R.id.nav_host_fragment_main
            ) as NavHostFragment

        val navController = navHostFragment.navController

        binding.bottomNav.setupWithNavController(navController)
    }

    private fun setupInsets() {

        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomNav) { view, insets ->

            val bottomInset =
                insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                ).bottom

            val params =
                view.layoutParams as ViewGroup.MarginLayoutParams

            params.bottomMargin = bottomInset + 16

            view.layoutParams = params

            insets
        }
    }
}