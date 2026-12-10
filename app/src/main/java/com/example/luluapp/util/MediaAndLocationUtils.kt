package com.example.luluapp.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.coroutines.resume
import kotlin.math.min

fun hasLocationPermission(context: Context): Boolean {
    val coarse = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val fine = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return coarse || fine
}

suspend fun fetchCurrentCoordinates(context: Context): Pair<Double, Double>? {
    if (!hasLocationPermission(context)) return null
    val fusedResult = fetchFromFusedClient(context)
    if (fusedResult != null) return fusedResult
    return fetchFromLocationManager(context)
}

@SuppressLint("MissingPermission")
private suspend fun fetchFromFusedClient(context: Context): Pair<Double, Double>? =
    suspendCancellableCoroutine { cont ->
        val client = LocationServices.getFusedLocationProviderClient(context.applicationContext)
        val cts = CancellationTokenSource()
        cont.invokeOnCancellation { cts.cancel() }
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    if (cont.isActive) cont.resume(location.latitude to location.longitude)
                } else {
                    client.lastLocation
                        .addOnSuccessListener { last ->
                            if (cont.isActive) {
                                cont.resume(last?.let { it.latitude to it.longitude })
                            }
                        }
                        .addOnFailureListener {
                            if (cont.isActive) cont.resume(null)
                        }
                }
            }
            .addOnFailureListener {
                client.lastLocation
                    .addOnSuccessListener { last ->
                        if (cont.isActive) {
                            cont.resume(last?.let { it.latitude to it.longitude })
                        }
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }
    }

@SuppressLint("MissingPermission")
private fun fetchFromLocationManager(context: Context): Pair<Double, Double>? {
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(
        LocationManager.NETWORK_PROVIDER,
        LocationManager.GPS_PROVIDER,
        LocationManager.PASSIVE_PROVIDER
    )
    var best: Location? = null
    for (provider in providers) {
        val loc = runCatching { manager.getLastKnownLocation(provider) }.getOrNull() ?: continue
        if (best == null || loc.time > best.time) {
            best = loc
        }
    }
    return best?.let { it.latitude to it.longitude }
}

fun bitmapToProfileDataUri(bitmap: Bitmap): String {
    val size = min(bitmap.width, bitmap.height).coerceAtLeast(1)
    val startX = (bitmap.width - size) / 2
    val startY = (bitmap.height - size) / 2
    val cropped = Bitmap.createBitmap(bitmap, startX, startY, size, size)
    val scaled = Bitmap.createScaledBitmap(cropped, 192, 192, true)
    if (cropped !== bitmap && cropped !== scaled) {
        cropped.recycle()
    }
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 72, out)
    if (scaled !== bitmap) {
        scaled.recycle()
    }
    val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    return "data:image/jpeg;base64,$encoded"
}

suspend fun uriToProfileDataUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val maxDim = maxOf(info.size.width, info.size.height)
                if (maxDim > 512) {
                    val sample = (maxDim / 256).coerceAtLeast(1)
                    decoder.setTargetSampleSize(sample)
                }
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input)
            }
        } ?: return@runCatching null
        val dataUri = bitmapToProfileDataUri(bitmap)
        bitmap.recycle()
        dataUri
    }.getOrNull()
}

fun decodeProfileDataUri(url: String?): ByteArray? {
    val raw = url?.trim().orEmpty()
    if (!raw.startsWith("data:image/", ignoreCase = true)) return null
    val commaIdx = raw.indexOf(',')
    if (commaIdx <= 0 || commaIdx >= raw.lastIndex) return null
    val base64Part = raw.substring(commaIdx + 1)
    return runCatching { Base64.decode(base64Part, Base64.DEFAULT) }.getOrNull()
}
