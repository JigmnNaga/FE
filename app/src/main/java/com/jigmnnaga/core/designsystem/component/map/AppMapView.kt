package com.jigmnnaga.core.designsystem.component.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jigmnnaga.BuildConfig
import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.theme.AppColors
import com.kakao.vectormap.KakaoMap
import com.kakao.vectormap.KakaoMapReadyCallback
import com.kakao.vectormap.LatLng
import com.kakao.vectormap.MapLifeCycleCallback
import com.kakao.vectormap.MapView
import com.kakao.vectormap.camera.CameraUpdateFactory
import com.kakao.vectormap.label.LabelOptions
import com.kakao.vectormap.label.LabelStyle
import com.kakao.vectormap.label.LabelStyles
import com.kakao.vectormap.route.RouteLineOptions
import com.kakao.vectormap.route.RouteLineSegment
import com.kakao.vectormap.route.RouteLineStyle
import com.kakao.vectormap.route.RouteLineStyles

/** 지도에 표시할 마커의 모양. [DEFAULT]는 작은 점이고 나머지는 약속방 지도에서 쓴다. */
enum class AppMapMarkerKind {
    DEFAULT,

    /** 내 위치. "나" 글자가 들어간 진한 원. */
    ME,

    /** 친구 위치. 이름 첫 글자가 들어간 흰 원. */
    FRIEND,

    /** 약속 장소. 장소 아이콘이 들어간 핀. */
    DESTINATION
}

/** 지도에 표시할 마커 한 개. 좌표는 위도·경도(WGS84)입니다. [label]은 원 안에 쓸 글자 한 자 정도입니다. */
data class AppMapMarker(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val kind: AppMapMarkerKind = AppMapMarkerKind.DEFAULT,
    val label: String? = null
)

/** 위도·경도 한 점(WGS84). */
data class AppMapPoint(
    val latitude: Double,
    val longitude: Double
)

/** 카메라를 한 점으로 옮기라는 요청. [token]이 바뀔 때마다 새 요청으로 보고 옮깁니다. */
data class AppMapFocus(
    val point: AppMapPoint,
    val token: Int
)

/** 지도를 쓸 수 없는 이유. 호출 측에서 대체 UI를 고를 때 사용합니다. */
enum class AppMapStatus {
    LOADING,
    READY,
    UNAVAILABLE
}

/** 카메라를 어디에 맞출지. 점이 없으면 움직이지 않고, 한 점이면 그 점을 가운데에, 여러 점이면 모두 보이게 맞춥니다. */
sealed interface AppMapCameraTarget {
    data object None : AppMapCameraTarget
    data class Center(val point: AppMapPoint) : AppMapCameraTarget
    data class Fit(val points: List<AppMapPoint>) : AppMapCameraTarget
}

/** 같은 좌표는 한 점으로 보고 카메라 목표를 정합니다. 모든 점이 같은 곳이면 영역이 없어서 가운데 맞춤으로 둡니다. */
fun cameraTargetOf(points: List<AppMapPoint>): AppMapCameraTarget {
    val distinct = points.distinct()
    return when {
        distinct.isEmpty() -> AppMapCameraTarget.None
        distinct.size == 1 -> AppMapCameraTarget.Center(distinct.first())
        else -> AppMapCameraTarget.Fit(distinct)
    }
}

/** 카카오 앱 키가 없거나, Compose 미리보기처럼 지도를 띄울 수 없는 환경인지 판단합니다. */
fun isMapSupported(appKey: String = BuildConfig.KAKAO_NATIVE_APP_KEY): Boolean = appKey.isNotBlank()

/** 마커가 없으면 기본 위치(서울 시청 부근)를, 있으면 첫 마커를 지도 중심으로 삼습니다. */
fun List<AppMapMarker>.initialCenter(): LatLng {
    val first = firstOrNull()
    return if (first != null) {
        LatLng.from(first.latitude, first.longitude)
    } else {
        LatLng.from(DEFAULT_LATITUDE, DEFAULT_LONGITUDE)
    }
}

/**
 * 카카오맵을 Compose 안에 띄우는 공통 지도 컴포저블입니다.
 *
 * - 지도 시작·일시정지·재개·종료는 화면 생명주기에 맞춰 이 함수가 처리합니다.
 * - [markers]나 [routePath]가 바뀌면 기존 마커와 경로선을 지우고 새로 그립니다.
 * - 마커 종류나 경로 좌표가 달라질 때만 카메라를 모든 점이 보이게 맞춥니다. 마커가 움직이기만 할 때는
 *   사용자가 지도를 옮긴 위치를 그대로 둡니다.
 * - [focus]의 [AppMapFocus.token]이 바뀌면 카메라를 그 점으로 옮깁니다.
 * - 인증 실패 등으로 지도를 쓸 수 없게 되면 [onStatusChange]에 [AppMapStatus.UNAVAILABLE]을 알립니다.
 */
@Composable
fun AppMapView(
    markers: List<AppMapMarker>,
    modifier: Modifier = Modifier,
    zoomLevel: Int = DEFAULT_ZOOM_LEVEL,
    routePath: List<AppMapPoint> = emptyList(),
    routeColor: Color = AppColors.MainGreen.Green700,
    focus: AppMapFocus? = null,
    onStatusChange: (AppMapStatus) -> Unit = {}
) {
    if (LocalInspectionMode.current || !isMapSupported()) {
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnStatusChange by rememberUpdatedState(onStatusChange)
    val currentMarkers by rememberUpdatedState(markers)
    var kakaoMap by remember { mutableStateOf<KakaoMap?>(null) }
    val mapView = remember { MapView(context) }
    val styleCache = remember(context) { HashMap<String, LabelStyles>() }

    DisposableEffect(mapView, lifecycleOwner) {
        mapView.start(
            object : MapLifeCycleCallback() {
                override fun onMapDestroy() = Unit

                override fun onMapError(error: Exception) {
                    kakaoMap = null
                    currentOnStatusChange(AppMapStatus.UNAVAILABLE)
                }
            },
            object : KakaoMapReadyCallback() {
                override fun onMapReady(map: KakaoMap) {
                    kakaoMap = map
                    currentOnStatusChange(AppMapStatus.READY)
                }

                override fun getPosition(): LatLng = currentMarkers.initialCenter()

                override fun getZoomLevel(): Int = zoomLevel
            }
        )
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.resume()
                Lifecycle.Event.ON_PAUSE -> mapView.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            kakaoMap = null
            mapView.finish()
        }
    }

    // 지도 준비가 끝났거나 마커·경로가 바뀔 때마다 마커와 경로선을 다시 그린다.
    DisposableEffect(kakaoMap, markers, routePath, routeColor) {
        val map = kakaoMap
        if (map != null) {
            val routeLayer = map.routeLineManager?.layer
            routeLayer?.removeAll()
            if (routePath.size >= 2) {
                val density = context.resources.displayMetrics.density
                val style = RouteLineStyle.from(
                    ROUTE_WIDTH_DP * density,
                    routeColor.toArgb(),
                    ROUTE_STROKE_DP * density,
                    AndroidColor.WHITE
                )
                val segment = RouteLineSegment.from(
                    routePath.map { LatLng.from(it.latitude, it.longitude) },
                    RouteLineStyles.from(style)
                )
                routeLayer?.addRouteLine(RouteLineOptions.from(segment))
            }

            val labelLayer = map.labelManager?.layer
            labelLayer?.removeAll()
            markers.forEach { marker ->
                val styles = styleCache.getOrPut("${marker.kind}|${marker.label.orEmpty()}") {
                    LabelStyles.from(
                        LabelStyle.from(createMarkerBitmap(context, marker.kind, marker.label))
                            .setAnchorPoint(0.5f, marker.kind.anchorY())
                    )
                }
                labelLayer?.addLabel(
                    LabelOptions.from(marker.id, LatLng.from(marker.latitude, marker.longitude))
                        .setStyles(styles)
                )
            }
        }
        onDispose { }
    }

    // 어떤 마커가 있는지, 경로가 무엇인지가 바뀔 때만 카메라를 맞춘다. 위치만 조금씩 바뀔 때는 건드리지 않는다.
    val cameraKey = Triple(markers.map { it.id }, routePath.size, routePath.firstOrNull())
    LaunchedEffect(kakaoMap, cameraKey) {
        val map = kakaoMap ?: return@LaunchedEffect
        val points = markers.map { AppMapPoint(it.latitude, it.longitude) } + routePath
        when (val target = cameraTargetOf(points)) {
            AppMapCameraTarget.None -> Unit
            is AppMapCameraTarget.Center -> map.moveCamera(
                CameraUpdateFactory.newCenterPosition(
                    LatLng.from(target.point.latitude, target.point.longitude),
                    zoomLevel
                )
            )
            is AppMapCameraTarget.Fit -> map.moveCamera(
                CameraUpdateFactory.fitMapPoints(
                    target.points.map { LatLng.from(it.latitude, it.longitude) }.toTypedArray(),
                    (FIT_PADDING_DP * context.resources.displayMetrics.density).toInt()
                )
            )
        }
    }

    LaunchedEffect(kakaoMap, focus?.token) {
        val map = kakaoMap
        val target = focus
        if (map != null && target != null) {
            map.moveCamera(
                CameraUpdateFactory.newCenterPosition(LatLng.from(target.point.latitude, target.point.longitude))
            )
        }
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

/** 핀 모양은 아래 끝이 좌표에 닿고, 원 모양은 가운데가 좌표에 닿는다. */
private fun AppMapMarkerKind.anchorY(): Float = if (this == AppMapMarkerKind.DESTINATION) 1f else 0.5f

private fun createMarkerBitmap(context: Context, kind: AppMapMarkerKind, label: String?): Bitmap {
    val density = context.resources.displayMetrics.density
    return when (kind) {
        AppMapMarkerKind.DESTINATION -> createDestinationBitmap(context, density)
        AppMapMarkerKind.ME -> createCircleBitmap(
            context, density, ME_SIZE_DP, label,
            fill = AppColors.MainGreen.Green700.toArgb(),
            border = AndroidColor.WHITE,
            borderDp = 3f,
            textColor = AppColors.MainGreen.Green200.toArgb()
        )
        AppMapMarkerKind.FRIEND -> createCircleBitmap(
            context, density, FRIEND_SIZE_DP, label,
            fill = AndroidColor.WHITE,
            border = AppColors.MainGreen.Green400.toArgb(),
            borderDp = 2f,
            textColor = AppColors.MainGreen.Green700.toArgb()
        )
        AppMapMarkerKind.DEFAULT -> createCircleBitmap(
            context, density, MARKER_SIZE_DP, null,
            fill = MARKER_FILL_COLOR,
            border = MARKER_BORDER_COLOR,
            borderDp = MARKER_BORDER_DP.toFloat(),
            textColor = AndroidColor.WHITE
        )
    }
}

private fun createCircleBitmap(
    context: Context,
    density: Float,
    sizeDp: Int,
    label: String?,
    fill: Int,
    border: Int,
    borderDp: Float,
    textColor: Int
): Bitmap {
    val size = (sizeDp * density).toInt().coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val center = size / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = border
    canvas.drawCircle(center, center, center, paint)
    paint.color = fill
    canvas.drawCircle(center, center, center - borderDp * density, paint)
    if (!label.isNullOrBlank()) {
        paint.color = textColor
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = size * LABEL_TEXT_RATIO
        ResourcesCompat.getFont(context, R.font.noto_sans_kr_bold)?.let { paint.typeface = it }
        val baseline = center - (paint.ascent() + paint.descent()) / 2f
        canvas.drawText(label.take(1), center, baseline, paint)
    }
    return bitmap
}

/** 진한 원 안에 장소 아이콘을 넣고 아래로 뾰족한 꼬리를 단 핀. */
private fun createDestinationBitmap(context: Context, density: Float): Bitmap {
    val width = (DESTINATION_SIZE_DP * density).toInt().coerceAtLeast(1)
    val tail = (DESTINATION_TAIL_DP * density).toInt()
    val bitmap = Bitmap.createBitmap(width, width + tail, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val radius = width / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val color = AppColors.MainGreen.Green900.toArgb()

    paint.color = AndroidColor.WHITE
    canvas.drawCircle(radius, radius, radius, paint)
    paint.color = color
    canvas.drawCircle(radius, radius, radius - 2f * density, paint)

    val pointer = Path().apply {
        moveTo(radius - 6f * density, width - 3f * density)
        lineTo(radius, (width + tail).toFloat())
        lineTo(radius + 6f * density, width - 3f * density)
        close()
    }
    canvas.drawPath(pointer, paint)

    ContextCompat.getDrawable(context, R.drawable.place)?.mutate()?.let { icon ->
        icon.setTint(AndroidColor.WHITE)
        val half = (DESTINATION_ICON_DP * density / 2f).toInt()
        icon.setBounds(radius.toInt() - half, radius.toInt() - half, radius.toInt() + half, radius.toInt() + half)
        icon.draw(canvas)
    }
    return bitmap
}

private const val DEFAULT_LATITUDE = 37.5665
private const val DEFAULT_LONGITUDE = 126.9780
private const val DEFAULT_ZOOM_LEVEL = 15
private const val MARKER_SIZE_DP = 20
private const val MARKER_BORDER_DP = 3
private const val MARKER_FILL_COLOR = 0xFF566149.toInt()
private const val MARKER_BORDER_COLOR = 0xFFF7F9ED.toInt()
private const val ME_SIZE_DP = 34
private const val FRIEND_SIZE_DP = 32
private const val DESTINATION_SIZE_DP = 36
private const val DESTINATION_TAIL_DP = 8
private const val DESTINATION_ICON_DP = 22
private const val LABEL_TEXT_RATIO = 0.42f
private const val ROUTE_WIDTH_DP = 5f
private const val ROUTE_STROKE_DP = 1.5f
private const val FIT_PADDING_DP = 48
