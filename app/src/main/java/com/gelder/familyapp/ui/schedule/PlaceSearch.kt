package com.gelder.familyapp.ui.schedule

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Free place search (OpenStreetMap data via Photon): no key, no billing. */
suspend fun searchPlaces(query: String): List<String> = withContext(Dispatchers.IO) {
    try {
        val url = URL("https://photon.komoot.io/api/?limit=5&q=" + URLEncoder.encode(query, "UTF-8"))
        val c = url.openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", "GeldersFamilyApp/1.0")
        c.connectTimeout = 8000; c.readTimeout = 8000
        if (c.responseCode != 200) return@withContext emptyList()
        val features = JSONObject(c.inputStream.bufferedReader().readText()).getJSONArray("features")
        (0 until features.length()).mapNotNull { i ->
            val p = features.getJSONObject(i).optJSONObject("properties") ?: return@mapNotNull null
            val street = listOfNotNull(
                p.optString("housenumber").ifBlank { null },
                p.optString("street").ifBlank { null },
            ).joinToString(" ").ifBlank { null }
            listOfNotNull(
                p.optString("name").ifBlank { null },
                street,
                p.optString("city").ifBlank { null },
                p.optString("postcode").ifBlank { null },
                p.optString("country").ifBlank { null },
            ).distinct().joinToString(", ").ifBlank { null }
        }.distinct()
    } catch (e: Exception) {
        emptyList()
    }
}

/** Text field that suggests places as you type; tapping one fills the field. */
@Composable
fun PlaceField(value: String, onValueChange: (String) -> Unit) {
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var justPicked by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(value) {
        if (value == justPicked || value.trim().length < 3) { suggestions = emptyList(); return@LaunchedEffect }
        delay(400)
        suggestions = searchPlaces(value.trim())
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = value, onValueChange = { onValueChange(it) }, label = { Text("Where (optional)") },
            singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
        )
        suggestions.forEach { s ->
            Text(
                s, maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth()
                    .clickable { justPicked = s; suggestions = emptyList(); onValueChange(s) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

/** mode: walking, driving or transit. Opens Google Maps (or the browser as a fallback). */
fun openDirections(context: Context, place: String, mode: String) {
    val uri = Uri.parse(
        "https://www.google.com/maps/dir/?api=1&travelmode=$mode&destination=" + URLEncoder.encode(place, "UTF-8")
    )
    val maps = Intent(Intent.ACTION_VIEW, uri).setPackage("com.google.android.apps.maps")
    try { context.startActivity(maps.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    catch (e: ActivityNotFoundException) {
        try { context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
    }
}

@Composable
fun DirectionsRow(place: String) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 12.dp)) {
        Text("Directions", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { openDirections(context, place, "walking") }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)) { Text("Walk") }
            OutlinedButton(onClick = { openDirections(context, place, "driving") }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)) { Text("Drive") }
            OutlinedButton(onClick = { openDirections(context, place, "transit") }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)) { Text("Transit") }
        }
    }
}
