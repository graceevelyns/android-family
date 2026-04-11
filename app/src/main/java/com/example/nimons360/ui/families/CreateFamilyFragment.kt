package com.example.nimons360.ui.families

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.nimons360.databinding.FragmentCreateFamilyBinding

class CreateFamilyFragment : Fragment() {

    private var _binding: FragmentCreateFamilyBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCreateFamilyBinding.inflate(inflater, container, false)

        // TODO: Set up create/join family form interactions and submit actions.
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

