package com.example.nimons360.ui.profile

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.core.content.ContextCompat
import coil.load
import coil.transform.CircleCropTransformation
import com.example.nimons360.databinding.BottomSheetEditNameBinding
import com.example.nimons360.databinding.DialogSignOutBinding
import com.example.nimons360.databinding.FragmentProfileBinding
import com.example.nimons360.service.LiveTrackingForegroundService
import com.example.nimons360.ui.auth.LoginActivity
import com.example.nimons360.viewmodel.ProfileState
import com.example.nimons360.viewmodel.ProfileViewModel
import com.example.nimons360.viewmodel.UpdateProfileState
import com.example.nimons360.viewmodel.NotificationPreferenceState
import com.google.android.material.bottomsheet.BottomSheetDialog
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.io.File

@AndroidEntryPoint
class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by viewModels()
    private var updatingNotificationSwitch = false

    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.enableNotifications()
        else viewModel.onNotificationPermissionDenied()
    }

    private var latestTmpUri: Uri? = null

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { uploadImageFromUri(it) }
    }

    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            latestTmpUri?.let { uploadImageFromUri(it) }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupObservers()
        setupListeners()

        viewModel.getProfile()
    }

    private fun setupObservers() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.profileState.collect { state ->
                    when (state) {
                        is ProfileState.Loading -> {
                            binding.progressBar.visibility = View.VISIBLE
                        }
                        is ProfileState.Success -> {
                            binding.progressBar.visibility = View.GONE
                            val profile = state.profile
                            binding.tvFullName.text = profile.fullName
                            binding.tvEmail.text = profile.email

                            if (!profile.profileImageUrl.isNullOrEmpty()) {
                                binding.ivProfilePicture.visibility = View.VISIBLE
                                binding.tvAvatar.visibility = View.GONE
                                val fullUrl = if (profile.profileImageUrl.startsWith("/")) {
                                    "https://mad.labpro.hmif.dev${profile.profileImageUrl}"
                                } else {
                                    profile.profileImageUrl
                                }
                                binding.ivProfilePicture.load(fullUrl.withCacheKey(profile.updatedAt)) {
                                    crossfade(true)
                                    transformations(CircleCropTransformation())
                                }
                            } else {
                                binding.ivProfilePicture.visibility = View.GONE
                                binding.tvAvatar.visibility = View.VISIBLE
                                binding.tvAvatar.text = profile.fullName.take(1).uppercase()
                            }
                        }
                        is ProfileState.Error -> {
                            binding.progressBar.visibility = View.GONE
                            Toast.makeText(requireContext(), state.message, Toast.LENGTH_SHORT).show()
                        }
                        else -> {}
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.notificationsEnabled.collect { enabled ->
                    updatingNotificationSwitch = true
                    binding.switchNotifications.isChecked = enabled
                    updatingNotificationSwitch = false
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.notificationPreferenceState.collect { state ->
                    binding.switchNotifications.isEnabled = state !is NotificationPreferenceState.Loading
                    if (state is NotificationPreferenceState.Error) {
                        Toast.makeText(requireContext(), state.message, Toast.LENGTH_SHORT).show()
                        viewModel.resetNotificationPreferenceState()
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.updateState.collect { state ->
                    when (state) {
                        is UpdateProfileState.Loading -> {
                            binding.progressBar.visibility = View.VISIBLE
                        }
                        is UpdateProfileState.Success -> {
                            binding.progressBar.visibility = View.GONE
                            Toast.makeText(requireContext(), "Profile updated", Toast.LENGTH_SHORT).show()
                            viewModel.resetUpdateState()
                        }
                        is UpdateProfileState.Error -> {
                            binding.progressBar.visibility = View.GONE
                            Toast.makeText(requireContext(), state.message, Toast.LENGTH_SHORT).show()
                        }
                        else -> {}
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.shareLocationEnabled.collect { enabled ->
                    if (binding.switchLocation.isChecked != enabled) {
                        binding.switchLocation.isChecked = enabled
                    }
                }
            }
        }
    }

    private fun setupListeners() {
        binding.tvBack.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        binding.btnSignOut.setOnClickListener {
            showSignOutDialog()
        }

        binding.tvFullName.setOnClickListener {
            showEditNameBottomSheet()
        }

        binding.switchNotifications.setOnCheckedChangeListener { _, checked ->
            if (updatingNotificationSwitch) return@setOnCheckedChangeListener
            if (checked) {
                updatingNotificationSwitch = true
                binding.switchNotifications.isChecked = false
                updatingNotificationSwitch = false
                requestNotificationPermissionOrSubscribe()
            } else {
                viewModel.disableNotifications()
            }
        }

        binding.btnEditProfileAction.setOnClickListener {
            showImagePickerOptions()
        }

        binding.switchLocation.setOnClickListener {
            viewModel.setShareLocation(binding.switchLocation.isChecked)
        }
    }

    private fun requestNotificationPermissionOrSubscribe() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            viewModel.enableNotifications()
        } else {
            requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun showImagePickerOptions() {
        val options = arrayOf("Take Photo", "Choose from Gallery", "Edit Name")
        AlertDialog.Builder(requireContext())
            .setTitle("Edit Profile")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        val uri = getTmpFileUri()
                        latestTmpUri = uri
                        takePictureLauncher.launch(uri)
                    }
                    1 -> pickImageLauncher.launch("image/*")
                    2 -> showEditNameBottomSheet()
                }
            }
            .show()
    }

    private fun getTmpFileUri(): Uri {
        val tmpFile = File.createTempFile("tmp_image_file", ".png", requireContext().cacheDir).apply {
            createNewFile()
            deleteOnExit()
        }
        return FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.fileprovider",
            tmpFile
        )
    }

    private fun uploadImageFromUri(uri: Uri) {
        try {
            val inputStream = requireContext().contentResolver.openInputStream(uri)
            val bytes = inputStream?.readBytes()
            if (bytes != null) {
                viewModel.uploadPhoto(bytes)
            }
            inputStream?.close()
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Failed to read image", Toast.LENGTH_SHORT).show()
        }
    }

    private fun String.withCacheKey(cacheKey: String?): String {
        val safeCacheKey = cacheKey?.trim().orEmpty()
        if (safeCacheKey.isBlank()) return this

        val separator = if (contains("?")) "&" else "?"
        return "$this${separator}v=$safeCacheKey"
    }

    private fun showSignOutDialog() {
        val dialogBinding = DialogSignOutBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialogBinding.btnConfirmSignOut.setOnClickListener {
            viewModel.signOut {
                LiveTrackingForegroundService.stop(requireContext())
                val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
                dialog.dismiss()
            }
        }

        dialogBinding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showEditNameBottomSheet() {
        val bottomSheetDialog = BottomSheetDialog(requireContext())
        val bottomSheetBinding = BottomSheetEditNameBinding.inflate(layoutInflater)
        bottomSheetDialog.setContentView(bottomSheetBinding.root)

        bottomSheetBinding.etFullName.setText(binding.tvFullName.text)

        bottomSheetBinding.btnSave.setOnClickListener {
            val newName = bottomSheetBinding.etFullName.text.toString()
            if (newName.isNotBlank()) {
                viewModel.updateProfile(newName)
                bottomSheetDialog.dismiss()
            } else {
                bottomSheetBinding.tilFullName.error = "Name cannot be empty"
            }
        }

        bottomSheetBinding.btnCancel.setOnClickListener {
            bottomSheetDialog.dismiss()
        }

        bottomSheetDialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
