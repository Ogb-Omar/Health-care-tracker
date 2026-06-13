package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.HealthCenterEntity
import com.example.data.PatientEntity
import com.example.ui.HealthViewModel
import com.example.ui.MapUiEvent
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalLayoutApi::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MapScreen(
    viewModel: HealthViewModel,
    onRequestLocationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val patients by viewModel.patients.collectAsState()
    val centers by viewModel.filteredCenters.collectAsState()
    
    val selectedPatient by viewModel.selectedPatient.collectAsState()
    val selectedCenter by viewModel.selectedCenter.collectAsState()
    val userLocation by viewModel.userLocation.collectAsState()

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isMapLoaded by remember { mutableStateOf(false) }

    // Custom helper to serialize patients to custom JSON array
    fun serializePatients(list: List<PatientEntity>): String {
        return list.joinToString(prefix = "[", postfix = "]") { p ->
            """
            {
                "id": ${p.id},
                "identifier": "${p.identifier}",
                "name": "${p.name.replace("\"", "\\\"")}",
                "latitude": ${p.latitude},
                "longitude": ${p.longitude},
                "vitals": "${p.systolicBp}/${p.diastolicBp}",
                "heartRate": ${p.heartRate},
                "bloodSugar": ${p.bloodSugar},
                "oxygenSaturation": ${p.oxygenSaturation},
                "conditions": "${p.conditions.replace("\"", "\\\"")}"
            }
            """.trimIndent()
        }
    }

    // Custom helper to serialize health centers / pharmacies to custom JSON array
    fun serializeCenters(list: List<HealthCenterEntity>): String {
        return list.joinToString(prefix = "[", postfix = "]") { c ->
            """
            {
                "id": ${c.id},
                "name": "${c.name.replace("\"", "\\\"")}",
                "type": "${c.type}",
                "latitude": ${c.latitude},
                "longitude": ${c.longitude},
                "address": "${c.address.replace("\"", "\\\"")}",
                "phone": "${c.phone}",
                "operatingHours": "${c.operatingHours}",
                "servicesOffered": "${c.servicesOffered.replace("\"", "\\\"")}"
            }
            """.trimIndent()
        }
    }

    // Monitor map updates and plot when loaded
    LaunchedEffect(patients, centers, isMapLoaded, webViewRef) {
        val webView = webViewRef
        if (isMapLoaded && webView != null) {
            val patientsJson = serializePatients(patients)
            val centersJson = serializeCenters(centers)
            
            webView.evaluateJavascript("plotPatients($patientsJson);", null)
            webView.evaluateJavascript("plotCenters($centersJson);", null)
        }
    }

    // Update GPS indicator on map
    LaunchedEffect(userLocation, isMapLoaded, webViewRef) {
        val webView = webViewRef
        val loc = userLocation
        if (isMapLoaded && webView != null && loc != null) {
            webView.evaluateJavascript("updateUserLocation(${loc.latitude}, ${loc.longitude}, ${loc.accuracy});", null)
        }
    }

    // Monitor Shared Events Flow (flyTo coordinates)
    LaunchedEffect(isMapLoaded, webViewRef) {
        val webView = webViewRef
        if (isMapLoaded && webView != null) {
            viewModel.mapEvents.collectLatest { event ->
                when (event) {
                    is MapUiEvent.FlyTo -> {
                        webView.evaluateJavascript("funFlyTo(${event.lat}, ${event.lon}, ${event.zoom});", null)
                    }
                    is MapUiEvent.OpenPopup -> {
                        webView.evaluateJavascript("openMarkerPopup('${event.type}', ${event.id});", null)
                    }
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize().testTag("map_screen")) {
        // Leaflet OpenStreetMap WebView Container
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        useWideViewPort = true
                        loadWithOverviewMode = true
                    }
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            isMapLoaded = true
                        }
                    }

                    // JavaScript-to-Kotlin bridge
                    addJavascriptInterface(object {
                        @JavascriptInterface
                        fun onMarkerClicked(type: String, id: Long) {
                            post {
                                if (type == "patient") {
                                    viewModel.selectPatient(id, triggerFlyTo = false)
                                } else {
                                    viewModel.selectCenter(id, triggerFlyTo = false)
                                }
                            }
                        }

                        @JavascriptInterface
                        fun onElementSelected(type: String, id: Long) {
                            post {
                                if (type == "patient") {
                                    viewModel.selectPatient(id, triggerFlyTo = false)
                                } else {
                                    viewModel.selectCenter(id, triggerFlyTo = false)
                                }
                            }
                        }
                    }, "AndroidInterface")

                    loadDataWithBaseURL(
                        "https://unpkg.com",
                        MapHtmlBuilder.build(),
                        "text/html",
                        "UTF-8",
                        null
                    )
                    webViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize(),
            update = { /* Update is handled via flow listeners */ }
        )

        // Floating GPS Locating Button
        FloatingActionButton(
            onClick = {
                onRequestLocationPermission()
                viewModel.requestDeviceLocation()
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 80.dp, end = 16.dp)
                .testTag("my_location_fab")
        ) {
            Icon(Icons.Default.LocationOn, contentDescription = "My GPS Location")
        }

        // Overlay Slide Up Details Card for Selected Item
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            AnimatedVisibility(
                visible = selectedPatient != null,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                selectedPatient?.let { p ->
                    PatientOverlayCard(
                        patient = p,
                        onDismiss = { viewModel.selectPatient(null, triggerFlyTo = false) }
                    )
                }
            }

            AnimatedVisibility(
                visible = selectedCenter != null,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                selectedCenter?.let { c ->
                    CenterOverlayCard(
                        center = c,
                        onDismiss = { viewModel.selectCenter(null, triggerFlyTo = false) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatientOverlayCard(
    patient: PatientEntity,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("patient_overlay_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE53E3E))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Selected Patient EHR",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE53E3E)
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(16.dp))
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = patient.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${patient.gender} • DOB: ${patient.birthDate} • Phone: ${patient.phone}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Conditions Row Map Preview
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                patient.conditions.split(",").forEach { cond ->
                    if (cond.trim().isNotEmpty()) {
                        SuggestionChip(
                            onClick = {},
                            label = { Text(cond.trim(), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Vitals indicators inside overlay
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniVitalGridItem(
                    title = "BP",
                    value = "${patient.systolicBp}/${patient.diastolicBp}",
                    isAlert = patient.systolicBp >= 130 || patient.diastolicBp >= 85,
                    modifier = Modifier.weight(1f)
                )
                MiniVitalGridItem(
                    title = "HR",
                    value = "${patient.heartRate} bpm",
                    isAlert = patient.heartRate > 100 || patient.heartRate < 60,
                    modifier = Modifier.weight(1f)
                )
                MiniVitalGridItem(
                    title = "Glucose",
                    value = "${patient.bloodSugar} mg",
                    isAlert = patient.bloodSugar > 140 || patient.bloodSugar < 70,
                    modifier = Modifier.weight(1f)
                )
                MiniVitalGridItem(
                    title = "SpO2 Oxygen",
                    value = "${patient.oxygenSaturation}%",
                    isAlert = patient.oxygenSaturation < 95,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CenterOverlayCard(
    center: HealthCenterEntity,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("center_overlay_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val statusColor = when (center.type) {
                    "Pharmacy" -> Color(0xFF38A169)
                    "Hospital" -> Color(0xFFDD6B20)
                    else -> Color(0xFF3182CE)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Nearest ${center.type}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(16.dp))
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = center.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = center.address,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Hours: ${center.operatingHours} • Tele: ${center.phone}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                center.servicesOffered.split(",").forEach { s ->
                    if (s.trim().isNotEmpty()) {
                        SuggestionChip(
                            onClick = {},
                            label = { Text(s.trim(), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MiniVitalGridItem(
    title: String,
    value: String,
    isAlert: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isAlert) Color(0xFFFFF5F5) else Color(0xFFF7FAFC))
            .border(1.dp, if (isAlert) Color(0xFFFEB2B2) else Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = if (isAlert) Color(0xFFE53E3E) else Color(0xFF718096),
            maxLines = 1,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = if (isAlert) Color(0xFF9B2C2C) else Color(0xFF2D3748),
            maxLines = 1
        )
    }
}
