package com.example.smartsignlanguage.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.smartsignlanguage.R
import com.example.smartsignlanguage.databinding.FragmentSplashBinding

class splashFragment : Fragment() {

    private var _binding: FragmentSplashBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _binding = FragmentSplashBinding.inflate(inflater, container, false)
        return binding.root

    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        startAnimation()

        binding.bnStarts.setOnClickListener {

            binding.bnStarts.animate()
                .scaleX(0.92f)
                .scaleY(0.92f)
                .setDuration(120)
                .withEndAction {

                    binding.bnStarts.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(120)
                        .withEndAction {

                            findNavController().navigate(
                                R.id.action_splashFragment_to_nameFragment
                            )

                        }
                }

        }

    }

    private fun startAnimation() {

        binding.ivintro.alpha = 0f
        binding.ivintro.scaleX = 0.4f
        binding.ivintro.scaleY = 0.4f

        binding.tvWelcome.alpha = 0f
        binding.tvWelcome.translationY = 100f

        binding.bnStarts.alpha = 0f
        binding.bnStarts.translationY = 150f

        binding.ivintro.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(900)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .withEndAction {
                floatingLogo()
            }
            .start()

        binding.tvWelcome.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(500)
            .setDuration(700)
            .start()

        binding.bnStarts.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(900)
            .setDuration(700)
            .start()

    }

    private fun floatingLogo() {

        _binding?.ivintro?.animate()
            ?.translationY(-20f)
            ?.setDuration(1800)
            ?.withEndAction {

                _binding?.ivintro?.animate()
                    ?.translationY(20f)
                    ?.setDuration(1800)
                    ?.withEndAction {

                        if (isAdded && _binding != null) {
                            floatingLogo()
                        }

                    }

            }

    }
    override fun onDestroyView() {

        binding.ivintro.animate().cancel()
        binding.bnStarts.animate().cancel()
        binding.tvWelcome.animate().cancel()

        _binding = null

        super.onDestroyView()
    }
}