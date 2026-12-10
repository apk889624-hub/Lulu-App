package com.example.luluapp.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.luluapp.ui.components.EmployeeAvatar
import com.example.luluapp.ui.components.EmptyStateCard
import com.example.luluapp.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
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
    employeesState: UiState<List<Employee>>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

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

            val defaultCenter = trackedEmployees.firstOrNull()?.let {
                LatLng(it.latitude ?: 22.5726, it.longitude ?: 88.3639)
            } ?: LatLng(22.5726, 88.3639)

            val cameraPositionState = rememberCameraPositionState {
                position = CameraPosition.fromLatLngZoom(defaultCenter, 12f)
            }

            LaunchedEffect(trackedEmployees.firstOrNull()?.id) {
                val first = trackedEmployees.firstOrNull() ?: return@LaunchedEffect
                val lat = first.latitude ?: return@LaunchedEffect
                val lon = first.longitude ?: return@LaunchedEffect
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(LatLng(lat, lon), 13f)
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    AdminDashboardHeader(
                        activeCount = activeEmployees.size,
                        isBengali = isBengali
                    )
                }

                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                                .clip(MaterialTheme.shapes.large)
                        ) {
                            EmployeeTrackingMap(
                                activeEmployees = trackedEmployees,
                                cameraPositionState = cameraPositionState
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = if (isBengali) {
                            "লাইভ লোকেশন শেয়ারিং (${trackedEmployees.size})"
                        } else {
                            "Live Shared Locations (${trackedEmployees.size})"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (trackedEmployees.isEmpty()) {
                    item {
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
                    items(trackedEmployees, key = { it.id }) { emp ->
                        val lat = emp.latitude ?: 0.0
                        val lon = emp.longitude ?: 0.0
                        val codeLabel = emp.employeeCode.ifBlank { emp.id }
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                EmployeeAvatar(
                                    name = emp.name,
                                    selfieUrl = emp.profileSelfieUrl,
                                    size = 42.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = emp.name,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "ID: $codeLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${"%.4f".format(lat)}, ${"%.4f".format(lon)}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                StatusPill(
                                    label = if (emp.isActive || emp.checkedIn) {
                                        if (isBengali) "সক্রিয়" else "Active"
                                    } else {
                                        if (isBengali) "শেয়ারিং" else "Shared"
                                    },
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            cameraPositionState.animate(
                                                CameraUpdateFactory.newLatLngZoom(LatLng(lat, lon), 15f)
                                            )
                                        }
                                        val mapUri = Uri.parse("geo:$lat,$lon?q=$lat,$lon(${Uri.encode(emp.name)})")
                                        val intent = Intent(Intent.ACTION_VIEW, mapUri)
                                        runCatching { context.startActivity(intent) }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MyLocation,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isBengali) "দেখুন" else "Focus")
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }
}
