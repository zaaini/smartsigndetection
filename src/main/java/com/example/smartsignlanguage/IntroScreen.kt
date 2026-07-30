package com.example.smartsignlanguage

import android.content.Intent
import android.os.Bundle
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.smartsignlanguage.databinding.ActivityIntroScreenBinding

class IntroScreen : AppCompatActivity() {

    private lateinit var binding: ActivityIntroScreenBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityIntroScreenBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        // Wait until layout is drawn
        binding.root.post {
            startIntroAnimation()
        }

        binding.bnStart.setOnClickListener {

            binding.bnStart.animate()
                .scaleX(0.93f)
                .scaleY(0.93f)
                .setDuration(120)
                .withEndAction {

                    binding.bnStart.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(120)
                        .withEndAction {

                            startActivity(
                                Intent(this, MainActivity::class.java)
                            )

                            finish()

                        }
                }
        }

    }

    private fun startIntroAnimation() {

        // Initial State

        binding.badgeLayout.alpha = 0f
        binding.badgeLayout.translationY = -100f

        binding.ivintro.alpha = 0f
        binding.ivintro.scaleX = 0.4f
        binding.ivintro.scaleY = 0.4f

        binding.tvWelcome.alpha = 0f
        binding.tvWelcome.translationY = 80f

        binding.tvDesc.alpha = 0f
        binding.tvDesc.translationY = 80f

        binding.bnStart.alpha = 0f
        binding.bnStart.translationY = 120f


        // Badge

        binding.badgeLayout.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(600)
            .start()

        // Logo

        binding.ivintro.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setStartDelay(250)
            .setDuration(800)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .withEndAction {
                floatingLogo()
            }
            .start()

        // Title

        binding.tvWelcome.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(500)
            .setDuration(700)
            .start()

        // Description

        binding.tvDesc.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(700)
            .setDuration(700)
            .start()

        // Button

        binding.bnStart.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(1000)
            .setDuration(700)
            .start()

    }


    private fun floatingLogo() {

        binding.ivintro.animate()
            .translationY(-18f)
            .setDuration(1800)
            .withEndAction {

                binding.ivintro.animate()
                    .translationY(18f)
                    .setDuration(1800)
                    .withEndAction {
                        floatingLogo()
                    }

            }

    }

}