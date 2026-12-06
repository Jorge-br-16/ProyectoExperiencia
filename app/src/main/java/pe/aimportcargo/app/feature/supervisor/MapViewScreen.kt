package pe.aimportcargo.app.feature.supervisor

import android.content.Intent
import android.net.Uri
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

fun cleanGeocodeAddress(raw: String): String {
    val cleaned = raw
        .replace("Almacén Central", "")
        .replace("Punto A (Origen Detectado del Repartidor):", "")
        .replace("Punto A", "")
        .replace("Punto B", "")
        .replace("(", "")
        .replace(")", "")
        .trim()
    return if (cleaned.isBlank()) "Lima, Peru" else "$cleaned, Peru"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapViewScreen(
    trackingCode: String,
    clientName: String,
    address: String,
    district: String,
    status: String,
    originAddress: String = "Almacén Central (Av. Argentina 1450, Lima)",
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val displayPuntoA = originAddress.ifBlank { "Almacén Central (Av. Argentina 1450, Lima)" }
    val displayPuntoB = "$address, $district"

    val cleanPuntoA = cleanGeocodeAddress(displayPuntoA)
    val cleanPuntoB = cleanGeocodeAddress(displayPuntoB)

    val originEncoded = Uri.encode(cleanPuntoA)
    val destinationEncoded = Uri.encode(cleanPuntoB)

    // MOTOR DE MAPA RENDERIZADO CON LEAFLET + TILES OPENSTREETMAP (GARANTIZADO SIN PANTALLA GRIS)
    val htmlLeafletMap = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
            <style>
                html, body, #map { height: 100%; width: 100%; margin: 0; padding: 0; background: #e5e3df; }
                .leaflet-container { background: #e5e3df; }
                .custom-badge {
                    display: flex; align-items: center; justify-content: center;
                    width: 32px; height: 32px; border-radius: 50%; color: white;
                    font-weight: bold; font-family: sans-serif; font-size: 14px;
                    border: 2.5px solid white; box-shadow: 0 3px 8px rgba(0,0,0,0.4);
                }
                .badge-a { background-color: #0B57D0; }
                .badge-b { background-color: #D32F2F; }
            </style>
            <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
            <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
        </head>
        <body>
            <div id="map"></div>
            <script>
                document.addEventListener("DOMContentLoaded", function() {
                    var map = L.map('map', {zoomControl: true}).setView([-12.046374, -77.042793], 12);
                    
                    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
                        maxZoom: 19,
                        attribution: '© A Import Cargo'
                    }).addTo(map);

                    var addrA = '${cleanPuntoA.replace("'", "\\'").replace("\"", "\\\"")}';
                    var addrB = '${cleanPuntoB.replace("'", "\\'").replace("\"", "\\\"")}';

                    fetch('https://nominatim.openstreetmap.org/search?format=json&q=' + encodeURIComponent(addrA))
                        .then(function(res) { return res.json(); })
                        .then(function(dataA) {
                            var latA = (dataA && dataA.length > 0) ? parseFloat(dataA[0].lat) : -12.046374;
                            var lonA = (dataA && dataA.length > 0) ? parseFloat(dataA[0].lon) : -77.042793;

                            var iconA = L.divIcon({className: 'custom-badge badge-a', html: 'A', iconSize: [32, 32], iconAnchor: [16, 16]});
                            var markerA = L.marker([latA, lonA], {icon: iconA}).addTo(map).bindPopup('<b>Punto A (Origen):</b><br>' + addrA);

                            fetch('https://nominatim.openstreetmap.org/search?format=json&q=' + encodeURIComponent(addrB))
                                .then(function(res) { return res.json(); })
                                .then(function(dataB) {
                                    var latB = (dataB && dataB.length > 0) ? parseFloat(dataB[0].lat) : -12.0912;
                                    var lonB = (dataB && dataB.length > 0) ? parseFloat(dataB[0].lon) : -77.0315;

                                    var iconB = L.divIcon({className: 'custom-badge badge-b', html: 'B', iconSize: [32, 32], iconAnchor: [16, 16]});
                                    var markerB = L.marker([latB, lonB], {icon: iconB}).addTo(map).bindPopup('<b>Punto B (Destino):</b><br>' + addrB).openPopup();

                                    var line = L.polyline([[latA, lonA], [latB, lonB]], {color: '#0B57D0', weight: 5, opacity: 0.85, dashArray: '8, 8'}).addTo(map);
                                    map.fitBounds(line.getBounds(), {padding: [50, 50]});
                                })
                                .catch(function() {
                                    map.setView([latA, lonA], 14);
                                });
                        })
                        .catch(function() {
                            var latA = -12.046374, lonA = -77.042793, latB = -12.0912, lonB = -77.0315;
                            var iconA = L.divIcon({className: 'custom-badge badge-a', html: 'A', iconSize: [32, 32]});
                            var iconB = L.divIcon({className: 'custom-badge badge-b', html: 'B', iconSize: [32, 32]});
                            L.marker([latA, lonA], {icon: iconA}).addTo(map);
                            L.marker([latB, lonB], {icon: iconB}).addTo(map);
                            var line = L.polyline([[latA, lonA], [latB, lonB]], {color: '#0B57D0', weight: 5}).addTo(map);
                            map.fitBounds(line.getBounds(), {padding: [40, 40]});
                        });
                });
            </script>
        </body>
        </html>
    """.trimIndent()

    val statusColor = when (status) {
        "Entregado" -> Color(0xFF2E7D32)
        "En Ruta" -> Color(0xFF0288D1)
        else -> Color(0xFFEF6C00)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0B57D0),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                ),
                title = {
                    Column {
                        Text("Ruta de Entrega (Punto A ➔ Punto B)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Guía: $trackingCode · A Import Cargo", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver al panel")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFF0F4F9))
        ) {
            // TARJETA DETALLADA DE LA RUTA DE PUNTO A A PUNTO B
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(trackingCode, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = statusColor.copy(alpha = 0.15f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (status == "Entregado") Icons.Default.CheckCircle else Icons.Default.LocalShipping,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = status,
                                    color = statusColor,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    // PUNTO A: ORIGEN DETECTADO DEL REPARTIDOR O ALMACÉN
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(Color(0xFF0B57D0), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("A", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Punto A (Origen Detectado del Repartidor):", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text(displayPuntoA, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color(0xFF0B57D0))
                        }
                    }

                    // PUNTO B: DESTINO DEL CLIENTE
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(Color(0xFFD32F2F), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("B", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Punto B (Destino del Cliente): $clientName", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("$address ($district)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Button(
                        onClick = {
                            val gmmIntentUri = Uri.parse("google.navigation:q=$destinationEncoded")
                            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply {
                                setPackage("com.google.android.apps.maps")
                            }
                            try {
                                context.startActivity(mapIntent)
                            } catch (_: Exception) {
                                val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&origin=$originEncoded&destination=$destinationEncoded"))
                                context.startActivity(browserIntent)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4285F4)),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Directions, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Iniciar Navegación GPS Externa", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // VISOR DE MAPA INTEGRADO DENTRO DE LA APLICACIÓN
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 14.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, Color.LightGray, RoundedCornerShape(16.dp))
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = android.view.ViewGroup.LayoutParams(
                                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                android.view.ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            webViewClient = WebViewClient()
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                databaseEnabled = true
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                allowFileAccess = true
                                allowContentAccess = true
                                setSupportZoom(true)
                                builtInZoomControls = true
                                displayZoomControls = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            }
                            loadDataWithBaseURL("https://tile.openstreetmap.org", htmlLeafletMap, "text/html", "utf-8", null)
                        }
                    }
                )
            }
        }
    }
}
