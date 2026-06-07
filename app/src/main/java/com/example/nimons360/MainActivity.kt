package com.example.nimons360

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentContainerView
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.commitNow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.nimons360.service.LiveTrackingForegroundService
import com.example.nimons360.data.auth.SessionManager
import com.example.nimons360.data.repository.IDeviceStatusRepository
import com.example.nimons360.data.storage.DataStoreManager
import com.example.nimons360.data.repository.INotificationRepository
import com.example.nimons360.ui.auth.LoginActivity
import com.example.nimons360.ui.components.BottomNavDestination
import com.example.nimons360.ui.components.MainBottomBar
import com.example.nimons360.ui.components.NoInternetDialogFragment
import com.example.nimons360.ui.families.CreateFamilyFragment
import com.example.nimons360.ui.families.FamiliesScreen
import com.example.nimons360.ui.families.FamilyDetailScreen
import com.example.nimons360.ui.home.HomeScreen
import com.example.nimons360.ui.map.MapFragment
import com.example.nimons360.ui.profile.ProfileFragment
import com.example.nimons360.ui.theme.Nimons360Theme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var deviceStatusRepository: IDeviceStatusRepository

    @Inject
    lateinit var dataStoreManager: DataStoreManager

    @Inject
    lateinit var notificationRepository: INotificationRepository

    private var pendingFamilyDeepLink by mutableStateOf<FamilyDeepLink?>(null)

    private val requestTrackingPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val hasLocation = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (hasLocation) {
            startLiveTrackingService()
        } else {
            Toast.makeText(this, "Location permission is needed for live tracking", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingFamilyDeepLink = intent.toFamilyDeepLink()

        if (!hasSavedToken()) {
            startActivity(Intent(this, LoginActivity::class.java).apply {
                data = intent?.data
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
            return
        }

        observeSessionExpiry()
        observeNetworkStatus()
        requestTrackingPermissionsIfNeeded()
        lifecycleScope.launch {
            notificationRepository.syncSubscriptionIfEnabled()
        }

        setContent {
            Nimons360Theme {
                MainScreen(
                    fragmentManager = supportFragmentManager,
                    familyDeepLink = pendingFamilyDeepLink,
                    onFamilyDeepLinkConsumed = { pendingFamilyDeepLink = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingFamilyDeepLink = intent.toFamilyDeepLink()
    }

    private fun requestTrackingPermissionsIfNeeded() {
        if (hasLocationPermission()) {
            startLiveTrackingService()
            return
        }

        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        requestTrackingPermissionLauncher.launch(permissions.toTypedArray())
    }

    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun startLiveTrackingService() {
        LiveTrackingForegroundService.start(this)
    }

    private fun observeSessionExpiry() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                sessionManager.sessionExpired.collect {
                    LiveTrackingForegroundService.stop(this@MainActivity)
                    val intent = Intent(this@MainActivity, LoginActivity::class.java).apply {
                        data = this@MainActivity.intent?.data
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                    finish()
                }
            }
        }
    }

    private fun observeNetworkStatus() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                deviceStatusRepository.observeIsOnline().collect { isOnline ->
                    if (isOnline) {
                        NoInternetDialogFragment.dismiss(supportFragmentManager)
                    } else {
                        NoInternetDialogFragment.show(supportFragmentManager)
                    }
                }
            }
        }
    }

    private fun hasSavedToken(): Boolean {
        return !runBlocking { dataStoreManager.getToken().firstOrNull() }.isNullOrBlank()
    }
}

private object MainRoutes {
    const val HOME = "home"
    const val MAP = "map"
    const val FAMILIES = "families"
    const val PROFILE = "profile"
    const val CREATE_FAMILY = "create_family"
    const val FAMILY_DETAIL = "family_detail/{familyId}?code={familyCode}"

    fun familyDetail(familyId: Int, familyCode: String? = null): String {
        return if (familyCode.isNullOrBlank()) {
            "family_detail/$familyId"
        } else {
            "family_detail/$familyId?code=${Uri.encode(familyCode)}"
        }
    }
}

private data class FamilyDeepLink(
    val familyId: Int,
    val familyCode: String?
)

private val topLevelDestinations = listOf(
    BottomNavDestination(MainRoutes.HOME, R.string.home, R.drawable.ic_home_24),
    BottomNavDestination(MainRoutes.MAP, R.string.map, R.drawable.ic_map_pin_24),
    BottomNavDestination(MainRoutes.FAMILIES, R.string.families, R.drawable.ic_groups_24)
)

private val topLevelRoutes = setOf(
    MainRoutes.HOME,
    MainRoutes.MAP,
    MainRoutes.FAMILIES
)

@Composable
private fun MainScreen(
    fragmentManager: FragmentManager,
    familyDeepLink: FamilyDeepLink?,
    onFamilyDeepLinkConsumed: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: MainRoutes.HOME

    LaunchedEffect(familyDeepLink) {
        familyDeepLink?.let { link ->
            navController.navigate(MainRoutes.familyDetail(link.familyId, link.familyCode)) {
                launchSingleTop = true
            }
            onFamilyDeepLinkConsumed()
        }
    }

    BackHandler(enabled = currentRoute == MainRoutes.PROFILE || currentRoute == MainRoutes.CREATE_FAMILY) {
        navController.popBackStack()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (currentRoute in topLevelRoutes) {
                MainBottomBar(
                    destinations = topLevelDestinations,
                    currentRoute = currentRoute,
                    onDestinationClick = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = MainRoutes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            composable(MainRoutes.HOME) {
                HomeScreen(
                    onProfileClick = {
                        navController.navigate(MainRoutes.PROFILE) {
                            launchSingleTop = true
                        }
                    },
                    onFamilyClick = { familyId ->
                        navController.navigate(MainRoutes.familyDetail(familyId)) {
                            launchSingleTop = true
                        }
                    },
                    onAddFamilyClick = {
                        navController.navigate(MainRoutes.CREATE_FAMILY) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(MainRoutes.MAP) {
                FragmentScreenHost(fragmentManager, MainRoutes.MAP) { 
                    MapFragment().apply {
                        setOnProfileClickListener {
                            navController.navigate(MainRoutes.PROFILE) {
                                launchSingleTop = true
                            }
                        }
                    }
                }
            }
            composable(MainRoutes.FAMILIES) {
                FamiliesScreen(
                    onProfileClick = {
                        navController.navigate(MainRoutes.PROFILE) {
                            launchSingleTop = true
                        }
                    },
                    onFamilyClick = { familyId ->
                        navController.navigate(MainRoutes.familyDetail(familyId)) {
                            launchSingleTop = true
                        }
                    },
                    onAddFamilyClick = {
                        navController.navigate(MainRoutes.CREATE_FAMILY) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(MainRoutes.CREATE_FAMILY) {
                FragmentScreenHost(fragmentManager, MainRoutes.CREATE_FAMILY) {
                    CreateFamilyFragment().apply {
                        setNavigationListeners(
                            onBack = { navController.popBackStack() },
                            onSuccess = { familyId ->
                                navController.navigate(MainRoutes.familyDetail(familyId)) {
                                    popUpTo(MainRoutes.HOME)
                                }
                            }
                        )
                    }
                }
            }
            composable(
                route = MainRoutes.FAMILY_DETAIL,
                arguments = listOf(
                    navArgument("familyId") { type = NavType.IntType },
                    navArgument("familyCode") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStack ->
                FamilyDetailScreen(
                    familyId = backStack.arguments?.getInt("familyId") ?: 1,
                    initialFamilyCode = backStack.arguments?.getString("familyCode"),
                    onBackClick = { navController.popBackStack() }
                )
            }
            composable(MainRoutes.PROFILE) {
                FragmentScreenHost(fragmentManager, MainRoutes.PROFILE) { ProfileFragment() }
            }
        }
    }
}

private fun Intent.toFamilyDeepLink(): FamilyDeepLink? {
    val uri = data ?: return null
    if (uri.scheme != "nimons360" || uri.host != "family") return null

    val familyId = uri.pathSegments.firstOrNull()?.toIntOrNull() ?: return null
    return FamilyDeepLink(
        familyId = familyId,
        familyCode = uri.getQueryParameter("code")
    )
}

@Composable
private fun FragmentScreenHost(
    fragmentManager: FragmentManager,
    tag: String,
    fragmentFactory: () -> Fragment
) {
    val containerId = remember(tag) { View.generateViewId() }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            FragmentContainerView(context).apply {
                id = containerId
            }
        },
        update = {
            if (fragmentManager.findFragmentByTag(tag) == null && !fragmentManager.isStateSaved) {
                fragmentManager.commitNow {
                    replace(containerId, fragmentFactory(), tag)
                }
            }
        }
    )

    DisposableEffect(tag) {
        onDispose {
            val fragment = fragmentManager.findFragmentByTag(tag)
            if (fragment != null && !fragmentManager.isStateSaved) {
                fragmentManager.commitNow {
                    remove(fragment)
                }
            }
        }
    }
}
