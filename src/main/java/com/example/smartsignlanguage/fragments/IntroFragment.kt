package com.example.smartsignlanguage.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.smartsignlanguage.R
import com.example.smartsignlanguage.adapters.LanguageAdapter
import com.example.smartsignlanguage.databinding.FragmentIntroBinding
import com.example.smartsignlanguage.model.LanguageModel


class IntroFragment : Fragment() {
    private var _binding: FragmentIntroBinding? = null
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
        _binding = FragmentIntroBinding.inflate(
            inflater, container, false
        )
        initRescycleView()
        binding.bnNext.setOnClickListener {
            GotoNext()
        }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = null

    }

    private fun initRescycleView() {
        val languageList = mutableListOf(
            LanguageModel(
                "en",
                getString(R.string.english),
                getString(R.string.english), R.drawable.flag_for_flag_united_kingdom_svgrepo_com
            ),
            LanguageModel(
                "de",
                "German",
                "Deutsch",
                R.drawable.flag_for_flag_germany_svgrepo_com
            ),
            LanguageModel(
                "ur",
                "Urdu",
                "اردو",
                R.drawable.flag_for_flag_pakistan_svgrepo_com
            ),
            LanguageModel(
                "ru",
                "Russian",
                "русский",
                R.drawable.flag_ru_svgrepo_com
            ),
            LanguageModel(
                " it",
                "itlain ",
                "italiano",
                R.drawable.flag_for_flag_italy_svgrepo_com__1_
            ),
            LanguageModel(
                "Ar",
                "Arabic",
                "عربي",
                R.drawable.flag_for_flag_saudi_arabia_svgrepo_com
            ),
            LanguageModel(
                "hi",
                "Hindi",
                "हिंदी",
                R.drawable.flag_for_flag_india_svgrepo_com
            ),
            LanguageModel(
                "en",
                "Chinese",
                "中国人",
                R.drawable.flag_for_flag_china_svgrepo_com
            ),
            LanguageModel(
                "fa",
                "Persian ",
                "فارسی",
                R.drawable.flag_for_flag_iran_svgrepo_com
            ),

            )

        val adapter = LanguageAdapter(languageList) { selected, position ->
            Toast.makeText(
                requireContext(),
                "Selected: ${selected.languageName}",
                Toast.LENGTH_SHORT
            ).show()
        }

        binding.resApplangauge.layoutManager = LinearLayoutManager(requireContext())
        binding.resApplangauge.adapter = adapter
    }

    private fun GotoNext() {
        findNavController().navigate(
            R.id.action_introFragment_to_nameFragment
        )

    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}