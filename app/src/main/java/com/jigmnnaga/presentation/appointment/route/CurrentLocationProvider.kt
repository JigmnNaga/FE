package com.jigmnnaga.presentation.appointment.route

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/** 현재 위치 좌표. */
data class RouteCoordinates(val latitude: Double, val longitude: Double)

/** 현재 위치를 한 번 가져온다. 가져오지 못하면 null을 돌려 준다. */
fun interface CurrentLocationProvider {
    suspend fun current(): RouteCoordinates?

    /** 기기의 위치 서비스가 켜져 있는지. null을 돌려 준 이유가 꺼짐인지 구분하는 데 쓴다. */
    fun isLocationEnabled(): Boolean = true
}

/** 좌표를 사람이 읽는 주소로 바꾼다. 바꾸지 못하면 null을 돌려 준다. */
fun interface CurrentAddressResolver {
    suspend fun resolve(latitude: Double, longitude: Double): String?
}

/** 안드로이드 [Geocoder]로 좌표를 도로명·지번 주소 문자열로 바꾼다. */
class AndroidCurrentAddressResolver(context: Context) : CurrentAddressResolver {
    private val appContext = context.applicationContext

    @Suppress("DEPRECATION")
    override suspend fun resolve(latitude: Double, longitude: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(appContext, Locale.KOREA)
        val address: Address? = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine<Address?> { continuation ->
                    geocoder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) = continuation.resume(addresses.firstOrNull())
                        override fun onError(errorMessage: String?) = continuation.resume(null)
                    })
                }
            } else {
                withContext(Dispatchers.IO) { geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull() }
            }
        }.getOrNull()
        return address?.getAddressLine(0)?.removePrefix("대한민국")?.trim()?.takeIf { it.isNotBlank() }
    }
}

/** 위치 권한을 이미 받았는지. */
fun Context.hasLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/** 이 앱의 시스템 설정 화면을 연다. 열 수 있는 화면이 없으면 아무 일도 하지 않는다. */
fun Context.openAppSettings() {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { startActivity(intent) }
}

/** 기기의 위치 설정 화면을 연다. 열 수 있는 화면이 없으면 아무 일도 하지 않는다. */
fun Context.openLocationSettings() {
    val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { startActivity(intent) }
}

/** 안드로이드 위치 서비스로 현재 위치를 가져온다. 권한이 없거나 위치를 켜지 않았으면 null이다. */
class AndroidCurrentLocationProvider(context: Context) : CurrentLocationProvider {
    private val appContext = context.applicationContext

    override fun isLocationEnabled(): Boolean {
        val manager = appContext.getSystemService(LocationManager::class.java) ?: return false
        return listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .any { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
    }

    @SuppressLint("MissingPermission")
    override suspend fun current(): RouteCoordinates? = withContext(Dispatchers.Main) {
        if (!appContext.hasLocationPermission()) return@withContext null
        val manager = appContext.getSystemService(LocationManager::class.java) ?: return@withContext null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
        if (providers.isEmpty()) return@withContext null

        val lastKnown = providers
            .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val fresh = withTimeoutOrNull(FreshLocationTimeoutMillis) {
                suspendCancellableCoroutine<Location?> { continuation ->
                    val signal = CancellationSignal()
                    continuation.invokeOnCancellation { signal.cancel() }
                    manager.getCurrentLocation(providers.first(), signal, ContextCompat.getMainExecutor(appContext)) {
                        continuation.resume(it)
                    }
                }
            }
            (fresh ?: lastKnown)?.toCoordinates()
        } else {
            lastKnown?.toCoordinates()
        }
    }

    private fun Location.toCoordinates() = RouteCoordinates(latitude, longitude)

    private companion object {
        const val FreshLocationTimeoutMillis = 5_000L
    }
}
