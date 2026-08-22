    package com.example.smartsignlanguage

    import android.os.Bundle
    import androidx.activity.enableEdgeToEdge
    import androidx.appcompat.app.AppCompatActivity
    import androidx.navigation.NavController
    import androidx.navigation.findNavController
    import androidx.navigation.ui.setupWithNavController
    import com.example.smartsignlanguage.databinding.ActivityMainModulesBinding

    class MainModulesActivity : AppCompatActivity() {

        private lateinit var binding: ActivityMainModulesBinding

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)


            // Initialize Binding
            binding = ActivityMainModulesBinding.inflate(layoutInflater)

            // Set Layout
            setContentView(binding.root)

            // Insets

            // Nav Controller
            val navHostFragment  =
                supportFragmentManager.findFragmentById(R.id.nav_host_fragment_main)
                        as androidx.navigation.fragment.NavHostFragment

            // Connect Bottom Nav with Navigation Graph
            val navController = navHostFragment.navController
            binding.bottomNav.setupWithNavController(navController)

        }
    }