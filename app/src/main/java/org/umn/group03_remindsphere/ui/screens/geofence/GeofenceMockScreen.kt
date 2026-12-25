package org.umn.group03_remindsphere.ui.screens.geofence

import android.content.Context
import android.view.ViewGroup
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.umn.group03_remindsphere.ui.theme.PrimaryPurple
import java.net.URL
import java.net.URLEncoder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeofenceMockScreen(
    onSave: (String, Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    Configuration.getInstance().load(context, context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE))

    var radius by remember { mutableFloatStateOf(100f) }
    var searchQuery by remember { mutableStateOf("") }
    var locationName by remember { mutableStateOf("Mencari lokasi...") }
    var currentGeoPoint by remember { mutableStateOf(GeoPoint(-6.200000, 106.816666)) } // Default Jakarta

    val scope = rememberCoroutineScope()
    var mapView by remember { mutableStateOf<MapView?>(null) }

    // Fungsi Pencarian (Menggunakan Nominatim)
    fun searchLocation(query: String) {
        if (query.isBlank()) return
        scope.launch {
            try {
                val encodedQuery = URLEncoder.encode(query, "UTF-8")
                val url = "https://nominatim.openstreetmap.org/search?q=$encodedQuery&format=json&limit=1"

                // Tambahkan User-Agent agar tidak diblokir Nominatim
                val connection = URL(url).openConnection()
                connection.setRequestProperty("User-Agent", "org.umn.group03_remindsphere")

                val response = withContext(Dispatchers.IO) { connection.getInputStream().bufferedReader().readText() }
                val jsonArray = JSONArray(response)

                if (jsonArray.length() > 0) {
                    val firstResult = jsonArray.getJSONObject(0)
                    val lat = firstResult.getString("lat").toDouble()
                    val lon = firstResult.getString("lon").toDouble()
                    // Ambil nama depan saja (sebelum koma) agar rapi
                    val displayName = firstResult.getString("display_name").split(",").first()

                    val newPoint = GeoPoint(lat, lon)
                    currentGeoPoint = newPoint
                    locationName = displayName

                    // Pindahkan Peta & Pin
                    mapView?.let { map ->
                        // Pindahkan kamera ke koordinat baru
                        map.controller.animateTo(newPoint)
                        map.controller.setZoom(16.0) // Zoom in sedikit

                        // Pindahkan Marker
                        val marker = map.overlays.filterIsInstance<Marker>().firstOrNull()
                        marker?.position = newPoint

                        // Pindahkan Circle
                        val circle = map.overlays.filterIsInstance<Polygon>().firstOrNull()
                        circle?.points = Polygon.pointsAsCircle(newPoint, radius.toDouble())

                        map.invalidate() // Refresh peta
                    }
                } else {
                    locationName = "Lokasi tidak ditemukan"
                }
            } catch (e: Exception) {
                e.printStackTrace()
                locationName = "Gagal mencari lokasi"
            }
        }
    }

    // Fungsi Reverse Geocoding (Pin digeser -> Nama berubah)
    fun getLocationNameFromCoords(point: GeoPoint) {
        scope.launch {
            try {
                val url = "https://nominatim.openstreetmap.org/reverse?lat=${point.latitude}&lon=${point.longitude}&format=json"
                val connection = URL(url).openConnection()
                connection.setRequestProperty("User-Agent", "org.umn.group03_remindsphere")

                val response = withContext(Dispatchers.IO) { connection.getInputStream().bufferedReader().readText() }
                val jsonObject = JSONObject(response)
                if (jsonObject.has("display_name")) {
                    locationName = jsonObject.getString("display_name").split(",").first()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Set Location", color = PrimaryPurple, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PrimaryPurple)
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {

            // --- SEARCH BAR ---
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search Location (e.g., Monas)") },
                trailingIcon = {
                    IconButton(onClick = { searchLocation(searchQuery) }) {
                        Icon(Icons.Default.Search, contentDescription = "Search", tint = PrimaryPurple)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Nama Lokasi Real-time
            Text(
                text = "Selected: $locationName",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = PrimaryPurple
            )

            Spacer(modifier = Modifier.height(16.dp))

            // --- PETA ---
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                AndroidView(
                    factory = { ctx ->
                        MapView(ctx).apply {
                            setTileSource(org.osmdroid.tileprovider.tilesource.TileSourceFactory.MAPNIK)
                            setMultiTouchControls(true)

                            // Set posisi awal tanpa animasi
                            controller.setZoom(15.0)
                            controller.setCenter(currentGeoPoint)

                            // Layout Params agar pas di Box
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )

                            mapView = this

                            // --- MARKER (PIN) YANG BISA DIGESER ---
                            val marker = Marker(this)
                            marker.position = currentGeoPoint
                            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            marker.isDraggable = true // <-- Aktifkan fitur geser

                            // Listener saat pin digeser
                            marker.setOnMarkerDragListener(object : Marker.OnMarkerDragListener {
                                override fun onMarkerDrag(marker: Marker) {
                                    // Update posisi lingkaran secara realtime saat digeser
                                    val circle = overlays.filterIsInstance<Polygon>().firstOrNull()
                                    circle?.points = Polygon.pointsAsCircle(marker.position, radius.toDouble())
                                    invalidate()
                                }
                                override fun onMarkerDragEnd(marker: Marker) {
                                    val newPoint = marker.position
                                    currentGeoPoint = newPoint
                                    // Update nama lokasi secara realtime setelah pin dilepas
                                    getLocationNameFromCoords(newPoint)

                                    val circle = overlays.filterIsInstance<Polygon>().firstOrNull()
                                    circle?.points = Polygon.pointsAsCircle(newPoint, radius.toDouble())
                                    invalidate()
                                }
                                override fun onMarkerDragStart(marker: Marker) {}
                            })
                            overlays.add(marker)

                            // --- LINGKARAN RADIUS ---
                            val circle = Polygon(this)
                            circle.points = Polygon.pointsAsCircle(currentGeoPoint, radius.toDouble())
                            circle.outlinePaint.color = 0xFF0000FF.toInt()
                            circle.outlinePaint.strokeWidth = 4f
                            circle.fillPaint.color = 0x220000FF
                            overlays.add(circle)
                        }
                    },
                    update = { map ->
                        // Update circle setiap kali slider radius berubah
                        val circle = map.overlays.filterIsInstance<Polygon>().firstOrNull()
                        circle?.points = Polygon.pointsAsCircle(currentGeoPoint, radius.toDouble())
                        map.invalidate()
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Radius Peringatan: ${radius.toInt()} meter", fontWeight = FontWeight.Bold)
            Slider(
                value = radius,
                onValueChange = { radius = it },
                valueRange = 50f..5000f
            )

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { if (locationName.isNotBlank() && locationName != "Mencari lokasi...") onSave(locationName, radius.toInt()) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) {
                Text("Save Location")
            }
        }
    }
}