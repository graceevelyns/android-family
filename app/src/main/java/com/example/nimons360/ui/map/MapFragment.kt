package com.example.nimons360.ui.map

import android.Manifest
import android.content.res.ColorStateList
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.widget.EditText
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import android.widget.ArrayAdapter
import androidx.appcompat.app.AlertDialog
import androidx.core.content.res.ResourcesCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.nimons360.R
import com.example.nimons360.databinding.FragmentMapBinding
import com.example.nimons360.ui.components.MainTopBar
import com.example.nimons360.ui.theme.Nimons360Theme
import com.example.nimons360.viewmodel.MapViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import dagger.hilt.android.AndroidEntryPoint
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

    private var hasCenteredOnUserLocation = false
    private var _onProfileClickListener by mutableStateOf<(() -> Unit)?>(null)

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
        binding.persistentBottomSheet.greetingFamilySpinner.adapter = ArrayAdapter<String>(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            emptyList()
        )

        binding.persistentBottomSheet.btnDeleteFavorite.setOnClickListener {
            val favoriteId = selectedFavoriteId ?: return@setOnClickListener
            viewModel.removeFavoriteLocation(favoriteId)
            selectedFavoriteId = null
            Toast.makeText(requireContext(), R.string.favorite_removed, Toast.LENGTH_SHORT).show()
        }

        binding.persistentBottomSheet.btnEditFavorite.setOnClickListener {
            val favoriteId = selectedFavoriteId ?: return@setOnClickListener
            val currentFavorite = viewModel.mapState.value.favoriteLocations
                .firstOrNull { it.id == favoriteId } ?: return@setOnClickListener
            showEditFavoriteNameDialog(currentFavorite.id, currentFavorite.name)
        }

        binding.persistentBottomSheet.btnSendGreeting.setOnClickListener {
            val family = viewModel.mapState.value.greetingFamilies.getOrNull(
                binding.persistentBottomSheet.greetingFamilySpinner.selectedItemPosition
            ) ?: return@setOnClickListener
            viewModel.sendGreeting(family.id)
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
                        viewModel.clearGreeting()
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
                        selectedMemberId?.let(viewModel::prepareGreeting)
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
                        viewModel.clearGreeting()
                        renderBottomSheetInfo(viewModel.mapState.value)
                        showBottomSheet(bottomSheetView)
                        return@addOnMapClickListener true
                    }

                    return@addOnMapClickListener false
                }

                map.addOnMapLongClickListener { pointLatLng ->
                    viewModel.addFavoriteLocation(
                        latitude = pointLatLng.latitude,
                        longitude = pointLatLng.longitude
                    )
                    Toast.makeText(requireContext(), R.string.favorite_added, Toast.LENGTH_SHORT).show()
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

                    renderBottomSheetInfo(state)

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

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.messages.collect { message ->
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun renderBottomSheetInfo(state: com.example.nimons360.viewmodel.UserMapState) {
        val selectedFavorite = selectedFavoriteId?.let { favoriteId ->
            state.favoriteLocations.firstOrNull { it.id == favoriteId }
        }

        if (selectedFavorite != null) {
            binding.persistentBottomSheet.batteryInfoContainer.visibility = View.GONE
            binding.persistentBottomSheet.locationInfoContainer.visibility = View.GONE
            binding.persistentBottomSheet.networkInfoContainer.visibility = View.GONE
            binding.persistentBottomSheet.profileName.text = selectedFavorite.name
            binding.persistentBottomSheet.profileEmail.text = getString(R.string.favorite)
            binding.persistentBottomSheet.profileImage.text = getInitial(selectedFavorite.name)
            val favoriteBg = ResourcesCompat.getDrawable(
                resources,
                R.drawable.bg_circle_avatar,
                requireContext().theme
            )?.mutate()
            binding.persistentBottomSheet.profileImage.background = favoriteBg
            binding.persistentBottomSheet.profileImage.backgroundTintList = ColorStateList.valueOf(
                Color.parseColor(FAVORITE_COLOR)
            )
            binding.persistentBottomSheet.favoriteActionsContainer.visibility = View.VISIBLE
            binding.persistentBottomSheet.greetingContainer.visibility = View.GONE
            return
        }

        binding.persistentBottomSheet.batteryInfoContainer.visibility = View.VISIBLE
        binding.persistentBottomSheet.locationInfoContainer.visibility = View.VISIBLE
        binding.persistentBottomSheet.networkInfoContainer.visibility = View.VISIBLE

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
            binding.persistentBottomSheet.favoriteActionsContainer.visibility = View.GONE
            renderGreeting(state)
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
        binding.persistentBottomSheet.favoriteActionsContainer.visibility = View.GONE
        binding.persistentBottomSheet.greetingContainer.visibility = View.GONE
    }

    private fun renderGreeting(state: com.example.nimons360.viewmodel.UserMapState) {
        val sheet = binding.persistentBottomSheet
        sheet.greetingContainer.visibility = View.VISIBLE
        sheet.greetingMessageText.text = state.greetingMessage
        sheet.btnSendGreeting.isEnabled =
            state.greetingFamilies.isNotEmpty() && !state.isGreetingLoading
        sheet.btnSendGreeting.text = if (state.isGreetingLoading) {
            getString(R.string.loading)
        } else {
            getString(R.string.send_greeting)
        }

        val names = state.greetingFamilies.map { it.name }
        val adapter = sheet.greetingFamilySpinner.adapter
        val currentNames = (0 until adapter.count).map { adapter.getItem(it).toString() }
        if (currentNames != names) {
            sheet.greetingFamilySpinner.adapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                names
            )
        }
        sheet.greetingFamilySpinner.visibility =
            if (names.size > 1) View.VISIBLE else View.GONE
    }

    private fun showBottomSheet(bottomSheetView: View) {
        bottomSheetView.visibility = View.VISIBLE
        if (bottomSheetBehavior.state == BottomSheetBehavior.STATE_HIDDEN) {
            bottomSheetView.post {
                bottomSheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
            }
        }
    }

    private fun showEditFavoriteNameDialog(favoriteId: Long, currentName: String) {
        val input = EditText(requireContext()).apply {
            setText(currentName)
            hint = getString(R.string.favorite_name_hint)
            setSelection(text.length)
        }

        AlertDialog.Builder(requireContext())
            .setTitle(R.string.edit_favorite_name)
            .setView(input)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.save) { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotBlank() && newName != currentName) {
                    viewModel.renameFavoriteLocation(favoriteId, newName)
                    Toast.makeText(requireContext(), R.string.favorite_name_updated, Toast.LENGTH_SHORT).show()
                }
            }
            .show()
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
}
