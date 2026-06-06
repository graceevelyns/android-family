package com.example.nimons360.ui.map

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.content.res.ResourcesCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.nimons360.R
import com.example.nimons360.data.model.FavoriteLocation
import com.example.nimons360.databinding.FragmentMapBinding
import com.example.nimons360.ui.components.MainTopBar
import com.example.nimons360.ui.theme.Nimons360Theme
import com.example.nimons360.utils.copyGalleryPhotoToAppStorage
import com.example.nimons360.utils.createPhotoFile
import com.example.nimons360.viewmodel.MapViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import java.util.Locale

@AndroidEntryPoint
class MapFragment : Fragment() {

    private var _binding: FragmentMapBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MapViewModel by activityViewModels()
    private lateinit var mapLibre: MapLibreMap
    private var selectedMemberId: Int? = null
    private var selectedFavoriteId: Long? = null
    private lateinit var bottomSheetBehavior: BottomSheetBehavior<*>
    private var currentBottomSheetMode: BottomSheetMode = BottomSheetMode.HIDDEN
    private var editingFavoriteId: Long? = null
    private var draftExistingPhotoPaths: Set<String> = emptySet()
    private val draftPhotoPaths = mutableListOf<String>()
    private var pendingCameraFile: File? = null

    private var hasCenteredOnUserLocation = false
    private var _onProfileClickListener by mutableStateOf<(() -> Unit)?>(null)

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri ?: return@registerForActivityResult
        runCatching {
            copyGalleryPhotoToAppStorage(requireContext(), uri)
        }.onSuccess { path ->
            draftPhotoPaths += path
            renderFormPhotos()
            Toast.makeText(requireContext(), R.string.photo_added, Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(requireContext(), it.localizedMessage ?: getString(R.string.error_unknown), Toast.LENGTH_SHORT).show()
        }
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val photoFile = pendingCameraFile
        pendingCameraFile = null

        if (success && photoFile != null) {
            draftPhotoPaths += photoFile.absolutePath
            renderFormPhotos()
            Toast.makeText(requireContext(), R.string.photo_added, Toast.LENGTH_SHORT).show()
        } else {
            photoFile?.delete()
        }
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            viewModel.startTracking()
        } else {
            Toast.makeText(requireContext(), "Izin lokasi dibutuhkan", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        MapLibre.getInstance(requireContext())
        _binding = FragmentMapBinding.inflate(inflater, container, false)
        
        binding.topBarComposeView.setContent {
            Nimons360Theme {
                val state by viewModel.mapState.collectAsState()
                MainTopBar(
                    title = stringResource(id = R.string.map),
                    initial = getInitial(state.currentUserName),
                    onProfileClick = { _onProfileClickListener?.invoke() },
                    isFloating = true
                )
            }
        }
        
        return binding.root
    }

    fun setOnProfileClickListener(listener: () -> Unit) {
        _onProfileClickListener = listener
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        observeViewModel()

        val (bottomSheetView, behavior) = setupBottomSheet()
        bottomSheetBehavior = behavior

        binding.persistentBottomSheet.btnCloseBottomSheet.setOnClickListener {
            cleanupUnsavedDraftPhotos()
            hideBottomSheet()
        }

        binding.persistentBottomSheet.btnCancelLocation.setOnClickListener {
            cleanupUnsavedDraftPhotos()
            hideBottomSheet()
        }

        binding.persistentBottomSheet.btnUseCurrentLocation.setOnClickListener {
            val location = viewModel.mapState.value.location
            if (location != null) {
                setFormCoordinates(location.latitude, location.longitude)
            } else {
                Toast.makeText(requireContext(), "Lokasi belum tersedia", Toast.LENGTH_SHORT).show()
            }
        }

        binding.persistentBottomSheet.btnCamera.setOnClickListener {
            openCameraForDraftPhoto()
        }

        binding.persistentBottomSheet.btnGallery.setOnClickListener {
            galleryLauncher.launch("image/*")
        }

        binding.persistentBottomSheet.btnSaveLocation.setOnClickListener {
            saveLocationForm()
        }

        binding.persistentBottomSheet.btnNavigateFavorite.setOnClickListener {
            selectedFavorite()?.let(::openGoogleMapsNavigation)
        }

        binding.persistentBottomSheet.btnDeleteFavorite.setOnClickListener {
            val favoriteId = selectedFavoriteId ?: return@setOnClickListener
            viewModel.removeFavoriteLocation(favoriteId)
            selectedFavoriteId = null
            hideBottomSheet()
            Toast.makeText(requireContext(), R.string.favorite_removed, Toast.LENGTH_SHORT).show()
        }

        binding.persistentBottomSheet.btnEditFavorite.setOnClickListener {
            selectedFavorite()?.let { favorite ->
                showLocationForm(
                    favorite = favorite,
                    latitude = favorite.latitude,
                    longitude = favorite.longitude
                )
            }
        }

        binding.mapView.onCreate(savedInstanceState)

        binding.mapView.getMapAsync { map ->
            this.mapLibre = map

            map.setStyle(MAP_STYLE_URL) { style ->
                setupCustomMarker(style)
                moveCameraToInitialLocation()
                checkPermissions()
                map.addOnMapClickListener { pointLatLng ->
                    val screenPoint = map.projection.toScreenLocation(pointLatLng)

                    val favoriteFeatures = map.queryRenderedFeatures(
                        screenPoint,
                        FAVORITES_TEXT_LAYER_ID,
                        FAVORITES_CIRCLE_LAYER_ID
                    )

                    if (favoriteFeatures.isNotEmpty()) {
                        selectedFavoriteId = favoriteFeatures.first()
                            .getStringProperty(PROP_FAVORITE_ID)
                            ?.toLongOrNull()

                        selectedMemberId = null
                        renderBottomSheetInfo(viewModel.mapState.value)
                        showBottomSheet(bottomSheetView)
                        return@addOnMapClickListener true
                    }

                    val memberFeatures = map.queryRenderedFeatures(
                        screenPoint,
                        MEMBERS_LAYER_ID,
                        MEMBERS_CIRCLE_LAYER_ID
                    )

                    if (memberFeatures.isNotEmpty()) {
                        selectedFavoriteId = null
                        selectedMemberId = runCatching {
                            memberFeatures.first().getNumberProperty(PROP_USER_ID).toInt()
                        }.getOrNull()
                        renderBottomSheetInfo(viewModel.mapState.value)
                        showBottomSheet(bottomSheetView)
                        return@addOnMapClickListener true
                    }

                    val selfFeatures = map.queryRenderedFeatures(
                        screenPoint,
                        ICON_LAYER_ID,
                        BG_LAYER_ID
                    )

                    if (selfFeatures.isNotEmpty()) {
                        selectedFavoriteId = null
                        selectedMemberId = null
                        renderBottomSheetInfo(viewModel.mapState.value)
                        showBottomSheet(bottomSheetView)
                        return@addOnMapClickListener true
                    }

                    return@addOnMapClickListener false
                }

                map.addOnMapLongClickListener { pointLatLng ->
                    selectedFavoriteId = null
                    selectedMemberId = null
                    showLocationForm(
                        favorite = null,
                        latitude = pointLatLng.latitude,
                        longitude = pointLatLng.longitude
                    )
                    true
                }
            }
        }

        binding.fabMyLocation.setOnClickListener {
            val location = viewModel.mapState.value.location
            if (location != null && ::mapLibre.isInitialized) {
                val latLng = LatLng(location.latitude, location.longitude)
                mapLibre.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16.0), 1000)
            } else {
                Toast.makeText(requireContext(), "Lokasi belum tersedia", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupBottomSheet(): Pair<View, BottomSheetBehavior<*>> {
        val bottomSheetView = binding.bottomSheetContainer
        val behavior = BottomSheetBehavior.from(bottomSheetView)

        behavior.isHideable = true
        behavior.skipCollapsed = true
        behavior.state = BottomSheetBehavior.STATE_HIDDEN

        bottomSheetView.visibility = View.INVISIBLE

        behavior.addBottomSheetCallback(object : BottomSheetBehavior.BottomSheetCallback() {
            override fun onStateChanged(bottomSheet: View, newState: Int) {
                when (newState) {
                    BottomSheetBehavior.STATE_HIDDEN -> {
                        bottomSheet.visibility = View.INVISIBLE
                    }
                    BottomSheetBehavior.STATE_DRAGGING,
                    BottomSheetBehavior.STATE_SETTLING,
                    BottomSheetBehavior.STATE_HALF_EXPANDED,
                    BottomSheetBehavior.STATE_COLLAPSED,
                    BottomSheetBehavior.STATE_EXPANDED -> {
                        bottomSheet.visibility = View.VISIBLE
                    }
                }
            }

            override fun onSlide(bottomSheet: View, slideOffset: Float) = Unit
        })

        return bottomSheetView to behavior
    }

    private fun checkPermissions() {
        val hasFinePermission = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val hasCoarsePermission = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFinePermission || hasCoarsePermission) {
            viewModel.startTracking()
        } else {
            requestPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.mapState.collect { state ->
                    if (selectedMemberId != null && state.activeMembers.none { it.userId == selectedMemberId }) {
                        selectedMemberId = null
                    }
                    if (selectedFavoriteId != null && state.favoriteLocations.none { it.id == selectedFavoriteId }) {
                        selectedFavoriteId = null
                    }

                    if (currentBottomSheetMode != BottomSheetMode.FORM) {
                        renderBottomSheetInfo(state)
                    }

                    if (!::mapLibre.isInitialized) return@collect

                    val style = mapLibre.style ?: return@collect

                    val activeMembersSource = style.getSourceAs<GeoJsonSource>(MEMBERS_SOURCE_ID)
                    if (activeMembersSource != null) {
                        val memberFeatures = state.activeMembers.map { member ->
                            Feature.fromGeometry(
                                Point.fromLngLat(member.longitude, member.latitude)
                            ).apply {
                                addNumberProperty(PROP_USER_ID, member.userId)
                                addStringProperty("initial", getInitial(member.fullName))
                                addStringProperty("color", getMemberColor(member.userId))
                            }
                        }
                        activeMembersSource.setGeoJson(FeatureCollection.fromFeatures(memberFeatures))
                    }

                    val favoriteSource = style.getSourceAs<GeoJsonSource>(FAVORITES_SOURCE_ID)
                    if (favoriteSource != null) {
                        val favoriteFeatures = state.favoriteLocations.map { favorite ->
                            Feature.fromGeometry(
                                Point.fromLngLat(favorite.longitude, favorite.latitude)
                            ).apply {
                                addStringProperty(PROP_FAVORITE_ID, favorite.id.toString())
                                addStringProperty(PROP_FAVORITE_INITIAL, getInitial(favorite.name))
                            }
                        }
                        favoriteSource.setGeoJson(FeatureCollection.fromFeatures(favoriteFeatures))
                    }

                    val location = state.location ?: return@collect
                    val source = style.getSourceAs<GeoJsonSource>(SOURCE_ID) ?: return@collect
                    val feature = Feature.fromGeometry(
                        Point.fromLngLat(location.longitude, location.latitude)
                    )
                    feature.addNumberProperty("heading", state.heading)
                    source.setGeoJson(FeatureCollection.fromFeature(feature))

                    if (!hasCenteredOnUserLocation) {
                        val latLng = LatLng(location.latitude, location.longitude)
                        mapLibre.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 15.0), 1000)
                        hasCenteredOnUserLocation = true
                    }
                }
            }
        }
    }

    private fun renderBottomSheetInfo(state: com.example.nimons360.viewmodel.UserMapState) {
        val selectedFavorite = selectedFavoriteId?.let { favoriteId ->
            state.favoriteLocations.firstOrNull { it.id == favoriteId }
        }

        if (selectedFavorite != null) {
            renderFavoriteDetail(selectedFavorite)
            return
        }

        showSheetSection(BottomSheetMode.PERSON)

        val selectedMember = selectedMemberId?.let { memberId ->
            state.activeMembers.firstOrNull { it.userId == memberId }
        }

        if (selectedMember != null) {
            binding.persistentBottomSheet.profileName.text = selectedMember.fullName
            binding.persistentBottomSheet.profileEmail.text = selectedMember.email
            binding.persistentBottomSheet.profileImage.text = getInitial(selectedMember.fullName)
            val memberBg = ResourcesCompat.getDrawable(
                resources,
                R.drawable.bg_circle_avatar,
                requireContext().theme
            )?.mutate()
            binding.persistentBottomSheet.profileImage.background = memberBg
            binding.persistentBottomSheet.profileImage.backgroundTintList = ColorStateList.valueOf(
                Color.parseColor(getMemberColor(selectedMember.userId))
            )
            binding.persistentBottomSheet.batteryValueText.text = "${selectedMember.batteryLevel}%"
            binding.persistentBottomSheet.locationValueText.text = String.format(
                Locale.US,
                "%.5f, %.5f",
                selectedMember.latitude,
                selectedMember.longitude
            )
            binding.persistentBottomSheet.networkValueText.text = selectedMember.internetStatus
            return
        }

        binding.persistentBottomSheet.profileName.text = state.currentUserName
        binding.persistentBottomSheet.profileEmail.text = state.currentUserEmail
        binding.persistentBottomSheet.profileImage.text = getInitial(state.currentUserName)
        binding.persistentBottomSheet.profileImage.background = ResourcesCompat.getDrawable(
            resources,
            R.drawable.bg_circle_blue,
            requireContext().theme
        )?.mutate()
        binding.persistentBottomSheet.profileImage.backgroundTintList = null
        binding.persistentBottomSheet.batteryValueText.text = state.batteryInfo
        binding.persistentBottomSheet.locationValueText.text = state.locationInfo
        binding.persistentBottomSheet.networkValueText.text = state.networkInfo
    }

    private fun showBottomSheet(bottomSheetView: View) {
        bottomSheetView.visibility = View.VISIBLE
        if (bottomSheetBehavior.state == BottomSheetBehavior.STATE_HIDDEN) {
            bottomSheetView.post {
                bottomSheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
            }
        }
    }

    private fun hideBottomSheet() {
        currentBottomSheetMode = BottomSheetMode.HIDDEN
        if (::bottomSheetBehavior.isInitialized) {
            bottomSheetBehavior.state = BottomSheetBehavior.STATE_HIDDEN
        }
    }

    private fun showSheetSection(mode: BottomSheetMode) {
        currentBottomSheetMode = mode
        binding.persistentBottomSheet.formContainer.visibility = if (mode == BottomSheetMode.FORM) View.VISIBLE else View.GONE
        binding.persistentBottomSheet.detailContainer.visibility = if (mode == BottomSheetMode.DETAIL) View.VISIBLE else View.GONE
        binding.persistentBottomSheet.memberInfoContainer.visibility = if (mode == BottomSheetMode.PERSON) View.VISIBLE else View.GONE
    }

    private fun showLocationForm(
        favorite: FavoriteLocation?,
        latitude: Double,
        longitude: Double
    ) {
        cleanupUnsavedDraftPhotos()

        editingFavoriteId = favorite?.id
        draftExistingPhotoPaths = favorite?.photos?.map { it.filePath }?.toSet().orEmpty()
        draftPhotoPaths.clear()
        draftPhotoPaths += draftExistingPhotoPaths

        binding.persistentBottomSheet.tvFormTitle.text = getString(
            if (favorite == null) R.string.mark_location else R.string.edit_location
        )
        binding.persistentBottomSheet.etLocationName.setText(favorite?.name.orEmpty())
        binding.persistentBottomSheet.etLocationDescription.setText(favorite?.description.orEmpty())
        setFormCoordinates(latitude, longitude)
        renderFormPhotos()
        showSheetSection(BottomSheetMode.FORM)
        showBottomSheet(binding.bottomSheetContainer)
    }

    private fun setFormCoordinates(latitude: Double, longitude: Double) {
        binding.persistentBottomSheet.etLatitude.setText(String.format(Locale.US, "%.5f", latitude))
        binding.persistentBottomSheet.etLongitude.setText(String.format(Locale.US, "%.5f", longitude))
    }

    private fun saveLocationForm() {
        val name = binding.persistentBottomSheet.etLocationName.text.toString().trim()
        if (name.isBlank()) {
            Toast.makeText(requireContext(), R.string.location_name_required, Toast.LENGTH_SHORT).show()
            return
        }

        val latitude = binding.persistentBottomSheet.etLatitude.text.toString().toDoubleOrNull()
        val longitude = binding.persistentBottomSheet.etLongitude.text.toString().toDoubleOrNull()
        if (latitude == null || longitude == null) {
            Toast.makeText(requireContext(), R.string.invalid_coordinates, Toast.LENGTH_SHORT).show()
            return
        }

        val description = binding.persistentBottomSheet.etLocationDescription.text.toString()
        val locationId = editingFavoriteId
        if (locationId == null) {
            viewModel.addFavoriteLocation(
                name = name,
                description = description,
                latitude = latitude,
                longitude = longitude,
                photoPaths = draftPhotoPaths
            )
            Toast.makeText(requireContext(), R.string.favorite_added, Toast.LENGTH_SHORT).show()
        } else {
            viewModel.updateFavoriteLocation(
                id = locationId,
                name = name,
                description = description,
                latitude = latitude,
                longitude = longitude,
                photoPaths = draftPhotoPaths
            )
            Toast.makeText(requireContext(), R.string.favorite_name_updated, Toast.LENGTH_SHORT).show()
        }

        editingFavoriteId = null
        draftExistingPhotoPaths = emptySet()
        draftPhotoPaths.clear()
        hideBottomSheet()
    }

    private fun renderFavoriteDetail(favorite: FavoriteLocation) {
        showSheetSection(BottomSheetMode.DETAIL)
        binding.persistentBottomSheet.tvDetailName.text = favorite.name
        binding.persistentBottomSheet.tvDetailCoordinates.text = String.format(
            Locale.US,
            "%.5f, %.5f",
            favorite.latitude,
            favorite.longitude
        )
        binding.persistentBottomSheet.tvDetailDescription.text =
            favorite.description.ifBlank { getString(R.string.location_description_hint) }

        binding.persistentBottomSheet.detailPhotoRow.removeAllViews()
        if (favorite.photos.isEmpty()) {
            binding.persistentBottomSheet.detailPhotoScroll.visibility = View.GONE
            binding.persistentBottomSheet.tvNoPhotos.visibility = View.VISIBLE
        } else {
            binding.persistentBottomSheet.detailPhotoScroll.visibility = View.VISIBLE
            binding.persistentBottomSheet.tvNoPhotos.visibility = View.GONE
            favorite.photos.forEach { photo ->
                binding.persistentBottomSheet.detailPhotoRow.addView(createPhotoThumbnail(photo.filePath, removable = false))
            }
        }
    }

    private fun renderFormPhotos() {
        binding.persistentBottomSheet.formPhotoRow.removeAllViews()
        binding.persistentBottomSheet.formPhotoScroll.visibility =
            if (draftPhotoPaths.isEmpty()) View.GONE else View.VISIBLE

        draftPhotoPaths.forEach { path ->
            binding.persistentBottomSheet.formPhotoRow.addView(createPhotoThumbnail(path, removable = true))
        }
    }

    private fun createPhotoThumbnail(filePath: String, removable: Boolean): ImageView {
        val size = resources.getDimensionPixelSize(R.dimen.map_photo_thumbnail_size)
        return ImageView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                marginEnd = resources.getDimensionPixelSize(R.dimen.map_photo_thumbnail_spacing)
            }
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = ResourcesCompat.getDrawable(resources, R.drawable.bg_square_rounded_gray, requireContext().theme)
            clipToOutline = true
            setImageBitmap(BitmapFactory.decodeFile(filePath))
            if (removable) {
                setOnLongClickListener {
                    draftPhotoPaths.remove(filePath)
                    if (filePath !in draftExistingPhotoPaths) {
                        runCatching { File(filePath).delete() }
                    }
                    renderFormPhotos()
                    true
                }
            }
        }
    }

    private fun openCameraForDraftPhoto() {
        runCatching {
            val photoFile = createPhotoFile(requireContext())
            pendingCameraFile = photoFile
            val uri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                photoFile
            )
            takePictureLauncher.launch(uri)
        }.onFailure {
            pendingCameraFile?.delete()
            pendingCameraFile = null
            Toast.makeText(requireContext(), R.string.camera_unavailable, Toast.LENGTH_SHORT).show()
        }
    }

    private fun openGoogleMapsNavigation(favorite: FavoriteLocation) {
        val navigationUri = Uri.parse("google.navigation:q=${favorite.latitude},${favorite.longitude}")
        val mapsIntent = Intent(Intent.ACTION_VIEW, navigationUri).apply {
            setPackage("com.google.android.apps.maps")
        }

        try {
            startActivity(mapsIntent)
        } catch (_: ActivityNotFoundException) {
            val fallbackUri = Uri.parse("geo:${favorite.latitude},${favorite.longitude}?q=${favorite.latitude},${favorite.longitude}(${Uri.encode(favorite.name)})")
            startActivity(Intent(Intent.ACTION_VIEW, fallbackUri))
        }
    }

    private fun selectedFavorite(): FavoriteLocation? {
        val favoriteId = selectedFavoriteId ?: return null
        return viewModel.mapState.value.favoriteLocations.firstOrNull { it.id == favoriteId }
    }

    private fun cleanupUnsavedDraftPhotos() {
        if (currentBottomSheetMode != BottomSheetMode.FORM) return

        draftPhotoPaths
            .filter { it !in draftExistingPhotoPaths }
            .forEach { runCatching { File(it).delete() } }
        pendingCameraFile?.delete()
        pendingCameraFile = null
        editingFavoriteId = null
        draftExistingPhotoPaths = emptySet()
        draftPhotoPaths.clear()
    }

    private fun setupCustomMarker(style: Style) {
        style.addImage(ICON_USER_ID, BitmapFactory.decodeResource(resources, R.drawable.ic_profile2))
        style.addImage(ICON_PIN_BG_ID, BitmapFactory.decodeResource(resources, R.drawable.self_pin))

        style.addSource(GeoJsonSource(SOURCE_ID))
        style.addSource(GeoJsonSource(MEMBERS_SOURCE_ID))
        style.addSource(GeoJsonSource(FAVORITES_SOURCE_ID))

        val bgLayer = SymbolLayer(BG_LAYER_ID, SOURCE_ID)
            .withProperties(
                PropertyFactory.iconImage(ICON_PIN_BG_ID),
                PropertyFactory.iconRotate(Expression.get("heading")),
                PropertyFactory.iconSize(0.5f),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        style.addLayer(bgLayer)

        val iconLayer = SymbolLayer(ICON_LAYER_ID, SOURCE_ID)
            .withProperties(
                PropertyFactory.iconImage(ICON_USER_ID),
                PropertyFactory.iconSize(0.5f),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        style.addLayer(iconLayer)

        val membersCircleLayer = CircleLayer(MEMBERS_CIRCLE_LAYER_ID, MEMBERS_SOURCE_ID)
            .withProperties(
                PropertyFactory.circleRadius(14f),
                PropertyFactory.circleColor(Expression.get("color")),
                PropertyFactory.circleStrokeColor(Color.WHITE),
                PropertyFactory.circleStrokeWidth(2f)
            )
        style.addLayer(membersCircleLayer)

        val membersLayer = SymbolLayer(MEMBERS_LAYER_ID, MEMBERS_SOURCE_ID)
            .withProperties(
                PropertyFactory.textField(Expression.get("initial")),
                PropertyFactory.textColor(Color.WHITE),
                PropertyFactory.textSize(12f),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.textAllowOverlap(true),
                PropertyFactory.textIgnorePlacement(true)
            )
        style.addLayer(membersLayer)

        val favoritesCircleLayer = CircleLayer(FAVORITES_CIRCLE_LAYER_ID, FAVORITES_SOURCE_ID)
            .withProperties(
                PropertyFactory.circleRadius(12f),
                PropertyFactory.circleColor(Color.parseColor(FAVORITE_COLOR)),
                PropertyFactory.circleStrokeColor(Color.WHITE),
                PropertyFactory.circleStrokeWidth(2f)
            )
        style.addLayer(favoritesCircleLayer)

        val favoritesTextLayer = SymbolLayer(FAVORITES_TEXT_LAYER_ID, FAVORITES_SOURCE_ID)
            .withProperties(
                PropertyFactory.textField(Expression.get(PROP_FAVORITE_INITIAL)),
                PropertyFactory.textColor(Color.WHITE),
                PropertyFactory.textSize(12f),
                PropertyFactory.textAllowOverlap(true),
                PropertyFactory.textIgnorePlacement(true)
            )
        style.addLayer(favoritesTextLayer)
    }

    private fun getInitial(fullName: String): String {
        return fullName.trim().firstOrNull()?.uppercase() ?: "?"
    }

    private fun getMemberColor(userId: Int): String {
        return MEMBER_COLORS[(userId and Int.MAX_VALUE) % MEMBER_COLORS.size]
    }

    private fun moveCameraToInitialLocation() {
        val currentLocation = viewModel.mapState.value.location
        if (currentLocation != null) {
            mapLibre.moveCamera(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(currentLocation.latitude, currentLocation.longitude),
                    15.0
                )
            )
            hasCenteredOnUserLocation = true
        } else {
            mapLibre.moveCamera(CameraUpdateFactory.newLatLngZoom(DEFAULT_INDONESIA_LOCATION, 4.5))
        }
    }

    override fun onStart() {
        super.onStart()
        _binding?.mapView?.onStart()
    }

    override fun onResume() {
        super.onResume()
        _binding?.mapView?.onResume()
    }

    override fun onPause() {
        _binding?.mapView?.onPause()
        super.onPause()
    }

    override fun onStop() {
        _binding?.mapView?.onStop()
        super.onStop()
    }

    @Deprecated("Deprecated in Java")
    override fun onLowMemory() {
        super.onLowMemory()
        _binding?.mapView?.onLowMemory()
    }

    override fun onDestroyView() {
        _binding?.mapView?.onDestroy()
        _binding = null
        super.onDestroyView()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        _binding?.mapView?.onSaveInstanceState(outState)
    }

    companion object {
        private const val MAP_STYLE_URL = "https://tiles.basemaps.cartocdn.com/gl/voyager-gl-style/style.json"

        private const val SOURCE_ID = "my-data"
        private const val BG_LAYER_ID = "my-loc-bg-layer"
        private const val ICON_LAYER_ID = "my-loc-icon-layer"
        private const val MEMBERS_SOURCE_ID = "members-data"
        private const val MEMBERS_CIRCLE_LAYER_ID = "members-circle-layer"
        private const val MEMBERS_LAYER_ID = "members-icon-layer"
        private const val FAVORITES_SOURCE_ID = "favorites-data"
        private const val FAVORITES_CIRCLE_LAYER_ID = "favorites-circle-layer"
        private const val FAVORITES_TEXT_LAYER_ID = "favorites-text-layer"
        private const val ICON_USER_ID = "icon-user"
        private const val ICON_PIN_BG_ID = "icon-pin-bg"
        private const val PROP_USER_ID = "userId"
        private const val PROP_FAVORITE_ID = "favoriteId"
        private const val PROP_FAVORITE_INITIAL = "favoriteInitial"
        private const val FAVORITE_COLOR = "#F59E0B"

        private val MEMBER_COLORS = listOf(
            "#EF4444",
            "#F97316",
            "#EAB308",
            "#22C55E",
            "#06B6D4",
            "#3B82F6",
            "#8B5CF6",
            "#EC4899"
        )

        // Fallback
        private val DEFAULT_INDONESIA_LOCATION = LatLng(-2.5489, 118.0149)
    }

    private enum class BottomSheetMode {
        HIDDEN,
        PERSON,
        DETAIL,
        FORM
    }
}
