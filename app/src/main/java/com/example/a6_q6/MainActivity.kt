package com.example.a6_q6

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
//New Imports
import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.*

class MainActivity : ComponentActivity() {
    private var hasLocationPermission = mutableStateOf(false)

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission.value = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        checkAndRequestPermissions()

        setContent {
            TrailsMapTheme {
                MapScreenWithOverlays(hasPermission = hasLocationPermission.value)
            }
        }
    }

    private fun checkAndRequestPermissions() {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED -> {
                hasLocationPermission.value = true
            }
            else -> {
                requestPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }
}

data class TrailData(
    val name: String,
    val description: String,
    val distance: String,
    val difficulty: String,
    val points: List<LatLng>,
    var color: Color = Color(0xFF4CAF50),
    var width: Float = 10f
)

data class ParkData(
    val name: String,
    val description: String,
    val area: String,
    val features: String,
    val points: List<LatLng>,
    var fillColor: Color = Color(0xFF4CAF50),
    var strokeColor: Color = Color(0xFF2E7D32),
    var strokeWidth: Float = 5f
)

@SuppressLint("MissingPermission")
@Composable
fun MapScreenWithOverlays(hasPermission: Boolean) {
    val context = LocalContext.current
    var googleMap by remember { mutableStateOf<GoogleMap?>(null) }
    var showCustomizeDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf<Any?>(null) }
    var customizeType by remember { mutableStateOf("trail") }

    // Sample hiking trail - Yosemite Valley Loop
    var hikingTrail by remember {
        mutableStateOf(
            TrailData(
                name = "Yosemite Valley Loop Trail",
                description = "A scenic loop trail offering stunning views of El Capitan, Half Dome, and Yosemite Falls.",
                distance = "7.2 miles",
                difficulty = "Moderate",
                points = listOf(
                    LatLng(37.7459, -119.5937),
                    LatLng(37.7489, -119.5897),
                    LatLng(37.7519, -119.5877),
                    LatLng(37.7549, -119.5847),
                    LatLng(37.7569, -119.5807),
                    LatLng(37.7579, -119.5767),
                    LatLng(37.7569, -119.5727),
                    LatLng(37.7539, -119.5707),
                    LatLng(37.7509, -119.5697),
                    LatLng(37.7479, -119.5717),
                    LatLng(37.7459, -119.5757),
                    LatLng(37.7449, -119.5797),
                    LatLng(37.7439, -119.5857),
                    LatLng(37.7449, -119.5907),
                    LatLng(37.7459, -119.5937)
                ),
                color = Color(0xFF4CAF50),
                width = 10f
            )
        )
    }

    // Sample park area - Yosemite Meadow
    var parkArea by remember {
        mutableStateOf(
            ParkData(
                name = "Yosemite Meadow Park",
                description = "Beautiful meadow area with wildflowers and wildlife viewing opportunities.",
                area = "2.5 square miles",
                features = "Picnic areas, Wildlife viewing, Photography spots, Nature trails",
                points = listOf(
                    LatLng(37.7520, -119.5820),
                    LatLng(37.7560, -119.5820),
                    LatLng(37.7570, -119.5780),
                    LatLng(37.7560, -119.5740),
                    LatLng(37.7520, -119.5740),
                    LatLng(37.7510, -119.5780)
                ),
                fillColor = Color(0xFF81C784).copy(alpha = 0.5f),
                strokeColor = Color(0xFF2E7D32),
                strokeWidth = 5f
            )
        )
    }

    var polyline by remember { mutableStateOf<Polyline?>(null) }
    var polygon by remember { mutableStateOf<Polygon?>(null) }

    // Function to redraw overlays
    fun updateOverlays(map: GoogleMap) {
        // Remove old overlays
        polyline?.remove()
        polygon?.remove()

        // Draw polyline (trail)
        polyline = map.addPolyline(
            PolylineOptions()
                .addAll(hikingTrail.points)
                .color(hikingTrail.color.toArgb())
                .width(hikingTrail.width)
                .clickable(true)
        )

        // Draw polygon (park)
        polygon = map.addPolygon(
            PolygonOptions()
                .addAll(parkArea.points)
                .fillColor(parkArea.fillColor.toArgb())
                .strokeColor(parkArea.strokeColor.toArgb())
                .strokeWidth(parkArea.strokeWidth)
                .clickable(true)
        )

        // Set click listeners
        map.setOnPolylineClickListener { clickedPolyline ->
            if (clickedPolyline == polyline) {
                selectedItem = hikingTrail
                showInfoDialog = true
            }
        }

        map.setOnPolygonClickListener { clickedPolygon ->
            if (clickedPolygon == polygon) {
                selectedItem = parkArea
                showInfoDialog = true
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Map view
        AndroidView(
            factory = { context ->
                MapView(context).apply {
                    onCreate(Bundle())
                    getMapAsync { map ->
                        googleMap = map

                        // Enable location if permission granted
                        if (hasPermission) {
                            map.isMyLocationEnabled = true
                        }

                        // Move camera to trail center
                        val trailCenter = LatLng(37.7514, -119.5817)
                        map.moveCamera(CameraUpdateFactory.newLatLngZoom(trailCenter, 13f))

                        // Draw initial overlays
                        updateOverlays(map)
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Top info card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White.copy(alpha = 0.95f)
            ),
            elevation = CardDefaults.cardElevation(8.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "🥾 Trails & Parks Map",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LegendItem(
                        color = hikingTrail.color,
                        label = "Hiking Trail",
                        icon = "🥾"
                    )
                    LegendItem(
                        color = parkArea.fillColor,
                        label = "Park Area",
                        icon = "🏞️"
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Tap on trails or parks for more info",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )
            }
        }

        // Customize buttons
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            horizontalAlignment = Alignment.End
        ) {
            // Customize Trail button
            FloatingActionButton(
                onClick = {
                    customizeType = "trail"
                    selectedItem = hikingTrail
                    showCustomizeDialog = true
                },
                containerColor = hikingTrail.color,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Customize Trail",
                    tint = Color.White
                )
            }

            // Customize Park button
            FloatingActionButton(
                onClick = {
                    customizeType = "park"
                    selectedItem = parkArea
                    showCustomizeDialog = true
                },
                containerColor = parkArea.strokeColor
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Customize Park",
                    tint = Color.White
                )
            }
        }

        // Customize dialog
        if (showCustomizeDialog) {
            CustomizeDialog(
                type = customizeType,
                trail = if (customizeType == "trail") hikingTrail else null,
                park = if (customizeType == "park") parkArea else null,
                onDismiss = { showCustomizeDialog = false },
                onApply = { updatedTrail, updatedPark ->
                    if (updatedTrail != null) {
                        hikingTrail = updatedTrail
                    }
                    if (updatedPark != null) {
                        parkArea = updatedPark
                    }
                    googleMap?.let { updateOverlays(it) }
                    showCustomizeDialog = false
                }
            )
        }

        // Info dialog
        if (showInfoDialog) {
            when (selectedItem) {
                is TrailData -> {
                    TrailInfoDialog(
                        trail = selectedItem as TrailData,
                        onDismiss = { showInfoDialog = false }
                    )
                }
                is ParkData -> {
                    ParkInfoDialog(
                        park = selectedItem as ParkData,
                        onDismiss = { showInfoDialog = false }
                    )
                }
            }
        }
    }
}

@Composable
fun LegendItem(color: Color, label: String, icon: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = icon, fontSize = 16.sp)
        Spacer(modifier = Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            fontSize = 14.sp,
            color = Color(0xFF475569)
        )
    }
}

@Composable
fun CustomizeDialog(
    type: String,
    trail: TrailData?,
    park: ParkData?,
    onDismiss: () -> Unit,
    onApply: (TrailData?, ParkData?) -> Unit
) {
    var selectedColor by remember {
        mutableStateOf(trail?.color ?: park?.strokeColor ?: Color(0xFF4CAF50))
    }
    var width by remember {
        mutableStateOf(trail?.width ?: park?.strokeWidth ?: 10f)
    }
    var fillColor by remember {
        mutableStateOf(park?.fillColor ?: Color(0xFF81C784).copy(alpha = 0.5f))
    }

    val colors = listOf(
        Color(0xFF4CAF50) to "Green",
        Color(0xFF2196F3) to "Blue",
        Color(0xFFFF5722) to "Orange",
        Color(0xFFE91E63) to "Pink",
        Color(0xFF9C27B0) to "Purple",
        Color(0xFFFF9800) to "Amber",
        Color(0xFF00BCD4) to "Cyan",
        Color(0xFFF44336) to "Red"
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = if (type == "trail") "Customize Trail" else "Customize Park",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Color selection
                Text(
                    text = if (type == "trail") "Trail Color" else "Border Color",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF475569)
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Color grid
                Column {
                    for (row in 0..1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            for (col in 0..3) {
                                val index = row * 4 + col
                                if (index < colors.size) {
                                    val (color, name) = colors[index]
                                    Box(
                                        modifier = Modifier
                                            .size(60.dp)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(color)
                                            .clickable { selectedColor = color }
                                            .then(
                                                if (selectedColor == color) {
                                                    Modifier.padding(4.dp)
                                                } else Modifier
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selectedColor == color) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Width/Stroke slider
                Text(
                    text = "Width: ${width.toInt()}dp",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF475569)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Slider(
                    value = width,
                    onValueChange = { width = it },
                    valueRange = 3f..30f,
                    colors = SliderDefaults.colors(
                        thumbColor = selectedColor,
                        activeTrackColor = selectedColor
                    )
                )

                if (type == "park") {
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Fill Color",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF475569)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        listOf(0.3f, 0.5f, 0.7f).forEach { alpha ->
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .padding(4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(selectedColor.copy(alpha = alpha))
                                    .clickable { fillColor = selectedColor.copy(alpha = alpha) }
                            ) {
                                if (fillColor.alpha == alpha && fillColor.red == selectedColor.red) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(32.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (type == "trail" && trail != null) {
                                onApply(
                                    trail.copy(color = selectedColor, width = width),
                                    null
                                )
                            } else if (type == "park" && park != null) {
                                onApply(
                                    null,
                                    park.copy(
                                        fillColor = fillColor,
                                        strokeColor = selectedColor,
                                        strokeWidth = width
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = selectedColor
                        )
                    ) {
                        Text("Apply", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun TrailInfoDialog(trail: TrailData, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "🥾", fontSize = 32.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = trail.name,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                InfoRow(label = "Distance:", value = trail.distance)
                InfoRow(label = "Difficulty:", value = trail.difficulty)

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = trail.description,
                    fontSize = 14.sp,
                    color = Color(0xFF475569),
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = trail.color
                    )
                ) {
                    Text("Close", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun ParkInfoDialog(park: ParkData, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "🏞️", fontSize = 32.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = park.name,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                InfoRow(label = "Area:", value = park.area)

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = park.description,
                    fontSize = 14.sp,
                    color = Color(0xFF475569),
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Features:",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1E293B)
                )
                Text(
                    text = park.features,
                    fontSize = 14.sp,
                    color = Color(0xFF475569),
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = park.strokeColor
                    )
                ) {
                    Text("Close", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF64748B)
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF1E293B)
        )
    }
}

@Composable
fun TrailsMapTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF4CAF50),
            secondary = Color(0xFF2196F3)
        ),
        content = content
    )
}