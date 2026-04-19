package com.example.nimons360.ui.families

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.nimons360.R
import com.example.nimons360.databinding.FragmentCreateFamilyBinding
import com.example.nimons360.databinding.ItemFamilyIconBinding
import com.example.nimons360.viewmodel.CreateFamilyUiState
import com.example.nimons360.viewmodel.CreateFamilyViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class CreateFamilyFragment : Fragment() {

    private var _binding: FragmentCreateFamilyBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CreateFamilyViewModel by viewModels()
    private lateinit var iconAdapter: IconAdapter

    private val iconList = listOf(
        R.drawable.family_icon_1 to R.string.icon_family_1,
        R.drawable.family_icon_2 to R.string.icon_family_2,
        R.drawable.family_icon_3 to R.string.icon_camping,
        R.drawable.family_icon_4 to R.string.icon_school,
        R.drawable.family_icon_5 to R.string.icon_football,
        R.drawable.family_icon_6 to R.string.icon_graduation,
        R.drawable.family_icon_7 to R.string.icon_star,
        R.drawable.family_icon_8 to R.string.icon_party
    )

    private var onNavigateBack: (() -> Unit)? = null
    private var onSuccess: ((Int) -> Unit)? = null

    fun setNavigationListeners(onBack: () -> Unit, onSuccess: (Int) -> Unit) {
        this.onNavigateBack = onBack
        this.onSuccess = onSuccess
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCreateFamilyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupIconGrid()
        setupListeners()
        observeViewModel()
    }

    private fun setupIconGrid() {
        iconAdapter = IconAdapter(iconList) { selectedIconRes ->
            viewModel.setIconResId(selectedIconRes)
            binding.ivIconPreview.setImageResource(selectedIconRes)
        }

        binding.rvIcons.apply {
            layoutManager = GridLayoutManager(requireContext(), 4)
            adapter = iconAdapter
        }
    }

    private fun setupListeners() {
        binding.btnCancel.setOnClickListener {
            onNavigateBack?.invoke()
        }

        binding.btnCreate.setOnClickListener {
            val name = binding.etFamilyName.text.toString()
            viewModel.createFamily(name)
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    handleUiState(state)
                }
            }
        }
    }

    private fun handleUiState(state: CreateFamilyUiState) {
        when (state) {
            is CreateFamilyUiState.Loading -> {
                binding.btnCreate.isEnabled = false
            }
            is CreateFamilyUiState.Success -> {
                Toast.makeText(requireContext(), "Family Created!", Toast.LENGTH_SHORT).show()
                onSuccess?.invoke(state.family.id)
            }
            is CreateFamilyUiState.Error -> {
                binding.btnCreate.isEnabled = true
                Toast.makeText(requireContext(), state.message, Toast.LENGTH_LONG).show()
            }
            is CreateFamilyUiState.Idle -> {
                binding.btnCreate.isEnabled = true
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

class IconAdapter(
    private val icons: List<Pair<Int, Int>>,
    private val onIconSelected: (Int) -> Unit
) : RecyclerView.Adapter<IconAdapter.IconViewHolder>() {

    private var selectedPosition = 0

    inner class IconViewHolder(val binding: ItemFamilyIconBinding) : 
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): IconViewHolder {
        val binding = ItemFamilyIconBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return IconViewHolder(binding)
    }

    override fun onBindViewHolder(holder: IconViewHolder, position: Int) {
        val (iconRes, descriptionRes) = icons[position]
        val context = holder.itemView.context
        
        holder.binding.ivIcon.setImageResource(iconRes)
        holder.binding.cardIcon.contentDescription = context.getString(descriptionRes)
        
        holder.binding.cardIcon.isSelected = (position == selectedPosition)

        holder.itemView.setOnClickListener {
            val previousPosition = selectedPosition
            selectedPosition = holder.adapterPosition
            notifyItemChanged(previousPosition)
            notifyItemChanged(selectedPosition)
            onIconSelected(iconRes)
        }
    }

    override fun getItemCount() = icons.size
}