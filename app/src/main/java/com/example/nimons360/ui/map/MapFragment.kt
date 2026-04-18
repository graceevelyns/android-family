package com.example.nimons360.ui.map

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.nimons360.R
import com.example.nimons360.databinding.FragmentMapBinding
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
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

@AndroidEntryPoint
class MapFragment : Fragment() {

    private var _binding: FragmentMapBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MapViewModel by viewModels()
    private lateinit var mapLibre: MapLibreMap

    private var hasCenteredOnUserLocation = false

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
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        observeViewModel()

        val (bottomSheetView, behavior) = setupBottomSheet()

        binding.mapView.onCreate(savedInstanceState)

        binding.mapView.getMapAsync { map ->
            this.mapLibre = map

            map.setStyle(MAP_STYLE_URL) { style ->
                setupCustomMarker(style)
                moveCameraToInitialLocation()
                checkPermissions()
                map.addOnMapClickListener { pointLatLng ->
                    val screenPoint = map.projection.toScreenLocation(pointLatLng)

                    val features = map.queryRenderedFeatures(
                        screenPoint,
                        ICON_LAYER_ID,
                        BG_LAYER_ID
                    )

                    if (features.isNotEmpty()) {
                        bottomSheetView.visibility = View.VISIBLE
                        bottomSheetView.post {
                            behavior.state = BottomSheetBehavior.STATE_EXPANDED
                        }
                        return@addOnMapClickListener true
                    }

                    return@addOnMapClickListener false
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
                    renderBottomSheetInfo(state)

                    val location = state.location
                    val heading = state.heading

                    if (location == null || !::mapLibre.isInitialized) {
                        return@collect
                    }

                    val style = mapLibre.style ?: return@collect
                    val source = style.getSourceAs<GeoJsonSource>(SOURCE_ID) ?: return@collect
                    val point = Point.fromLngLat(location.longitude, location.latitude)
                    val feature = Feature.fromGeometry(point)

                    feature.addNumberProperty("heading", heading)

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
        val bottomSheet = binding.persistentBottomSheet
        bottomSheet.batteryValueText.text = state.batteryInfo
        bottomSheet.locationValueText.text = state.locationInfo
        bottomSheet.networkValueText.text = state.networkInfo

        state.profile?.let { profile ->
            bottomSheet.profileName.text = profile.fullName
            bottomSheet.profileEmail.text = profile.email
            bottomSheet.profileImage.text = profile.fullName.take(1).uppercase()
        }
    }

    private fun setupCustomMarker(style: Style) {
        style.addImage(ICON_USER_ID, BitmapFactory.decodeResource(resources, R.drawable.ic_profile2))
        style.addImage(ICON_PIN_BG_ID, BitmapFactory.decodeResource(resources, R.drawable.self_pin))

        style.addSource(GeoJsonSource(SOURCE_ID))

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
        viewModel.stopTracking()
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
        private const val ICON_USER_ID = "icon-user"
        private const val ICON_PIN_BG_ID = "icon-pin-bg"

        // Fallback
        private val DEFAULT_INDONESIA_LOCATION = LatLng(-2.5489, 118.0149)
    }
}
