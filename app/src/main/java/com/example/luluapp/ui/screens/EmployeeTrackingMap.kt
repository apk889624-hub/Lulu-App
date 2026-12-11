package com.example.luluapp.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.luluapp.model.Employee
import com.example.luluapp.model.UiState
import com.example.luluapp.ui.components.EmptyStateCard
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import kotlinx.coroutines.launch

@Composable
fun EmployeeTrackingMap(
    activeEmployees: List<Employee>,
    cameraPositionState: CameraPositionState,
    modifier: Modifier = Modifier
) {
    val mapsKey = BuildConfig.MAPS_API_KEY
    val hasValidMapsKey = mapsKey.isNotBlank() && mapsKey != "MY_MAPS_API_KEY"

    if (hasValidMapsKey) {
        GoogleMap(
            modifier = modifier
                .fillMaxSize()
                .testTag("employee_tracking_google_map"),
            cameraPositionState = cameraPositionState
        ) {
            activeEmployees.forEach { emp ->
                val lat = emp.latitude
                val lon = emp.longitude
                if (lat != null && lon != null) {
                    val codeLabel = emp.employeeCode.ifBlank { emp.id }
                    val markerState = rememberMarkerState(key = emp.id, position = LatLng(lat, lon))
                    LaunchedEffect(lat, lon) {
                        markerState.position = LatLng(lat, lon)
                    }
                    Marker(
                        state = markerState,
                        title = emp.name,
                        snippet = "ID: $codeLabel - Active"
                    )
                }
            }
        }
    } else {
        Surface(
            modifier = modifier
                .fillMaxSize()
                .testTag("maps_key_notice"),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Map,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Maps API Key Needed for Embedded Map",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Add MAPS_API_KEY in the AI Studio Secrets panel to render the interactive Google Map. Live GPS coordinates remain accessible below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun AdminLiveMapTab(
    isBengali: Boolean,
    employeesState: UiState<List<Employee>>,
    focusedEmployeeId: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hasValidMapsKey = BuildConfig.MAPS_API_KEY.isNotBlank() &&
        BuildConfig.MAPS_API_KEY != "MY_MAPS_API_KEY"

    when (employeesState) {
        UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                icon = Icons.Outlined.Map,
                title = "Unable to Load Map Data",
                subtitle = employeesState.message
            )
        }
        is UiState.Success -> {
            val allEmployees = employeesState.data
            val activeEmployees = allEmployees.filter { it.isActive || it.checkedIn }
            val trackedEmployees = allEmployees.filter {
                (it.isActive || it.checkedIn || it.isLocationSharingActive) &&
                    it.latitude != null && it.longitude != null
            }
            val focusedEmployee = focusedEmployeeId?.let { targetId ->
                allEmployees.firstOrNull { it.id == targetId }
            }

            val defaultCenter = (focusedEmployee?.takeIf { it.latitude != null && it.longitude != null }
                ?: trackedEmployees.firstOrNull())?.let {
                LatLng(it.latitude ?: 23.8103, it.longitude ?: 90.4125)
            } ?: LatLng(23.8103, 90.4125)

            val cameraPositionState = rememberCameraPositionState {
                position = CameraPosition.fromLatLngZoom(defaultCenter, 12f)
            }

            LaunchedEffect(focusedEmployeeId, trackedEmployees.firstOrNull()?.id) {
                val target = focusedEmployee?.takeIf { it.latitude != null && it.longitude != null }
                    ?: trackedEmployees.firstOrNull()
                    ?: return@LaunchedEffect
                val lat = target.latitude ?: return@LaunchedEffect
                val lon = target.longitude ?: return@LaunchedEffect
                val zoom = if (focusedEmployee != null) 17f else 13f
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(LatLng(lat, lon), zoom)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // ১. হেডার
                AdminDashboardHeader(
                    activeCount = activeEmployees.size,
                    isBengali = isBengali
                )

                if (focusedEmployee != null) {
                    val hasCoords = focusedEmployee.latitude != null && focusedEmployee.longitude != null
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (hasCoords) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (hasCoords) {
                                if (isBengali) {
                                    "ট্র্যাক করা হচ্ছে: ${focusedEmployee.name}"
                                } else {
                                    "Tracking ${focusedEmployee.name} on map"
                                }
                            } else {
                                if (isBengali) {
                                    "${focusedEmployee.name} এখনও লাইভ লোকেশন শেয়ারিং চালু করেননি।"
                                } else {
                                    "${focusedEmployee.name} has not shared live GPS coordinates yet."
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // ২. ম্যাপ ভিউ
                Card(
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(MaterialTheme.shapes.large)
                    ) {
                        EmployeeTrackingMap(
                            activeEmployees = trackedEmployees,
                            cameraPositionState = cameraPositionState
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (isBengali) "কর্মচারী তালিকা (Employee List)" else "Employee List",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                // ৩. লিস্ট ও ট্র্যাকিং বাটন
                if (trackedEmployees.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.85f)
                    ) {
                        EmptyStateCard(
                            icon = Icons.Outlined.LocationOn,
                            title = if (isBengali) "কোনো লাইভ লোকেশন নেই" else "No Live Locations Shared",
                            subtitle = if (isBengali) {
                                "কর্মচারীরা তাদের ড্যাশবোর্ড থেকে লোকেশন শেয়ারিং চালু করলে এখানে ও ম্যাপে দেখা যাবে।"
                            } else {
                                "When employees enable Live Location Sharing from their portal, markers and coordinates appear here."
                            }
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.85f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(trackedEmployees, key = { it.id }) { emp ->
                            EmployeeListItem(
                                employee = emp,
                                isBengali = isBengali,
                                onTrackClick = {
                                    val lat = emp.latitude
                                    val lng = emp.longitude
                                    if (lat != null && lng != null) {
                                        scope.launch {
                                            cameraPositionState.animate(
                                                CameraUpdateFactory.newLatLngZoom(LatLng(lat, lng), 17f)
                                            )
                                        }
                                        if (!hasValidMapsKey) {
                                            val mapUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(emp.name)})")
                                            val intent = Intent(Intent.ACTION_VIEW, mapUri)
                                            runCatching { context.startActivity(intent) }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
