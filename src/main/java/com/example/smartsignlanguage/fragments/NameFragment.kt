package com.example.smartsignlanguage.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.smartsignlanguage.MainModulesActivity
import com.example.smartsignlanguage.R
import com.example.smartsignlanguage.databinding.FragmentNameBinding
import com.example.smartsignlanguage.databinding.FragmentSplashBinding


class NameFragment : Fragment() {
    private var _binding: FragmentNameBinding? = null
    private val binding get() = _binding!!


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {


        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _binding = FragmentNameBinding.inflate(inflater, container, false)
        binding.bnStarts.setOnClickListener {
            gotoNext()
        }
        return binding.root
    }

    fun gotoNext() {
        startActivity(Intent(requireContext(), MainModulesActivity::class.java))
        requireActivity().finish()
    }


}