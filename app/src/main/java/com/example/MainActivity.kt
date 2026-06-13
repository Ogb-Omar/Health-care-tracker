package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.HealthViewModel
import com.example.ui.screens.CentersScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.PatientsScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val viewModel: HealthViewModel by viewModels()

    // Location Permission Launcher
    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        if (fineGranted || coarseGranted) {
            Toast.makeText(this, "Location permission granted!", Toast.LENGTH_SHORT).show()
            viewModel.requestDeviceLocation()
        } else {
            Toast.makeText(this, "Standard/Estimated GPS coordinates loaded from seed DB.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Trigger GPS request on launch
        checkAndRequestLocation()

        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        AdaptiveScreenManager(
                            viewModel = viewModel,
                            onRequestPermission = { checkAndRequestLocation() }
                        )
                    }
                }
            }
        }
    }

    private fun checkAndRequestLocation() {
        val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            viewModel.requestDeviceLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }
}

enum class NavigationTabs {
    PATIENTS, MAP, CENTERS
}

@Composable
fun AdaptiveScreenManager(
    viewModel: HealthViewModel,
    onRequestPermission: () -> Unit
) {
    var activeTab by remember { mutableStateOf(NavigationTabs.PATIENTS) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWidescreen = maxWidth >= 600.dp

        if (isWidescreen) {
            // Widescreen / Tablet Split Layout
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ) {
                    NavigationRailItem(
                        selected = activeTab == NavigationTabs.PATIENTS,
                        onClick = { activeTab = NavigationTabs.PATIENTS },
                        icon = { Icon(Icons.Default.Person, contentDescription = "Patients") },
                        label = { Text("EHR Profiles") },
                        modifier = Modifier.testTag("rail_tab_patients")
                    )
                    NavigationRailItem(
                        selected = activeTab == NavigationTabs.CENTERS,
                        onClick = { activeTab = NavigationTabs.CENTERS },
                        icon = { Icon(Icons.Default.Favorite, contentDescription = "Clinics") },
                        label = { Text("Care Directory") },
                        modifier = Modifier.testTag("rail_tab_centers")
                    )
                }

                // Split Pane
                Row(modifier = Modifier.weight(1f)) {
                    // Left directory column (width limit to avoid stretching)
                    Box(
                        modifier = Modifier
                            .width(380.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        when (activeTab) {
                            NavigationTabs.PATIENTS -> {
                                PatientsScreen(
                                    viewModel = viewModel,
                                    onNavigateToMap = {} // No navigate needed on split-screen
                                )
                            }
                            NavigationTabs.CENTERS -> {
                                CentersScreen(
                                    viewModel = viewModel,
                                    onNavigateToMap = {}
                                )
                            }
                            NavigationTabs.MAP -> {
                                PatientsScreen(
                                    viewModel = viewModel,
                                    onNavigateToMap = {}
                                )
                            }
                        }
                    }

                    // Vertical divider
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )

                    // Right full-width Map column
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        MapScreen(
                            viewModel = viewModel,
                            onRequestLocationPermission = onRequestPermission
                        )
                    }
                }
            }
        } else {
            // Compact Mobile: Navigation tabs
            Scaffold(
                bottomBar = {
                    NavigationBar(
                        modifier = Modifier.testTag("bottom_nav_bar")
                    ) {
                        NavigationBarItem(
                            selected = activeTab == NavigationTabs.PATIENTS,
                            onClick = { activeTab = NavigationTabs.PATIENTS },
                            icon = { Icon(Icons.Default.Person, contentDescription = "Patients") },
                            label = { Text("Patients") },
                            modifier = Modifier.testTag("nav_tab_patients")
                        )
                        NavigationBarItem(
                            selected = activeTab == NavigationTabs.MAP,
                            onClick = { activeTab = NavigationTabs.MAP },
                            icon = { Icon(Icons.Default.LocationOn, contentDescription = "Map") },
                            label = { Text("Map Tracker") },
                            modifier = Modifier.testTag("nav_tab_map")
                        )
                        NavigationBarItem(
                            selected = activeTab == NavigationTabs.CENTERS,
                            onClick = { activeTab = NavigationTabs.CENTERS },
                            icon = { Icon(Icons.Default.Favorite, contentDescription = "Clinics") },
                            label = { Text("Services") },
                            modifier = Modifier.testTag("nav_tab_centers")
                        )
                    }
                }
            ) { padding ->
                Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                    when (activeTab) {
                        NavigationTabs.PATIENTS -> {
                            PatientsScreen(
                                viewModel = viewModel,
                                onNavigateToMap = { activeTab = NavigationTabs.MAP }
                            )
                        }
                        NavigationTabs.MAP -> {
                            MapScreen(
                                viewModel = viewModel,
                                onRequestLocationPermission = onRequestPermission
                            )
                        }
                        NavigationTabs.CENTERS -> {
                            CentersScreen(
                                viewModel = viewModel,
                                onNavigateToMap = { activeTab = NavigationTabs.MAP }
                            )
                        }
                    }
                }
            }
        }
    }
}
