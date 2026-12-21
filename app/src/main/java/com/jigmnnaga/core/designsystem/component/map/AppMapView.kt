package com.jigmnnaga.core.designsystem.component.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.DrawableRes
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
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.jigmnnaga.BuildConfig
import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.component.profileBackgroundOf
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

    /** 내 위치. 내 프로필 사진(없으면 프로필 색 위의 기본 아이콘)이 들어간 원. */
    ME,

    /** 친구 위치. 그 친구의 프로필 사진(없으면 프로필 색 위의 기본 아이콘)이 들어간 원. */
    FRIEND,

    /** 약속 장소. 위치 아이콘 윤곽을 그대로 따르는 한 덩어리 핀. */
    DESTINATION
}

/**
 * 지도에 표시할 마커 한 개. 좌표는 위도·경도(WGS84)입니다.
 * [profileColor]는 서버가 내려 주는 프로필 색상 이름, [profileImageUrl]은 프로필 사진 주소이며
 * 내 위치·친구 마커([AppMapMarkerKind.ME], [AppMapMarkerKind.FRIEND])에서만 씁니다.
 */
data class AppMapMarker(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val kind: AppMapMarkerKind = AppMapMarkerKind.DEFAULT,
    val profileColor: String? = null,
    val profileImageUrl: String? = null,
    val badge: AppMapMarkerBadge? = null,
    /** 오래된 위치라 프로필을 흐리게 그린다. */
    val dimmed: Boolean = false
)

/**
 * 프로필 원 아래에 붙는 알약 모양 배지. 아이콘과 문구를 가로로 나란히 그린다.
 * 둘 중 하나만 있어도 되고, 둘 다 없으면 그리지 않는다. [emphasized]는 내 마커처럼 진한 배경으로 그린다.
 * [stale]은 오래된 위치라서 점선 테두리와 옅은 글자·아이콘으로 그린다.
 */
data class AppMapMarkerBadge(
    @DrawableRes val iconRes: Int? = null,
    val text: String? = null,
    val emphasized: Boolean = false,
    val stale: Boolean = false
)

/** 프로필 사진을 내려받을 주소 목록. 비어 있는 주소는 빼고 중복은 한 번만 담습니다. */
fun List<AppMapMarker>.profileImageUrls(): List<String> =
    mapNotNull { it.profileImageUrl?.takeIf { url -> url.isNotBlank() } }.distinct()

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

    // 프로필 사진은 내려받는 동안 기본 모양으로 그리고, 받는 대로 마커를 다시 그린다. 실패하면 기본 모양을 그대로 쓴다.
    var photos by remember { mutableStateOf<Map<String, Bitmap>>(emptyMap()) }
    val photoUrls = markers.profileImageUrls()
    LaunchedEffect(photoUrls) {
        val loader = SingletonImageLoader.get(context)
        val sizePx = (ME_SIZE_DP * context.resources.displayMetrics.density).toInt()
        photoUrls.filter { it !in photos }.forEach { url ->
            val request = ImageRequest.Builder(context).data(url).size(sizePx, sizePx).allowHardware(false).build()
            val bitmap = (loader.execute(request) as? SuccessResult)?.image?.toBitmap()
            if (bitmap != null) photos = photos + (url to bitmap)
        }
    }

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
    DisposableEffect(kakaoMap, markers, routePath, routeColor, photos) {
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
                val photo = marker.profileImageUrl?.let { photos[it] }
                val styleKey = "${marker.kind}|${marker.profileColor.orEmpty()}|${marker.profileImageUrl.orEmpty()}|${photo != null}|${marker.badge}|${marker.dimmed}"
                val styles = styleCache.getOrPut(styleKey) {
                    val image = createMarkerBitmap(context, marker, photo)
                    LabelStyles.from(LabelStyle.from(image.bitmap).setAnchorPoint(0.5f, image.anchorY))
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

    AndroidView(
        factory = { viewContext ->
            ParentScrollBlockingLayout(viewContext).apply {
                addView(
                    mapView,
                    ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                )
            }
        },
        modifier = modifier
    )
}

/**
 * 지도를 감싸는 컨테이너. 스크롤되는 화면 안에 지도를 두면 위아래 드래그를 바깥 스크롤이 가져가서
 * 지도가 좌우로만 움직이므로, 지도를 터치하는 동안에는 바깥 스크롤이 터치를 가로채지 못하게 한다.
 */
private class ParentScrollBlockingLayout(context: Context) : FrameLayout(context) {
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> parent?.requestDisallowInterceptTouchEvent(true)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> parent?.requestDisallowInterceptTouchEvent(false)
        }
        return super.dispatchTouchEvent(event)
    }
}


/**
 * 마커 그림 한 장과 좌표에 닿는 세로 위치(0이 위, 1이 아래).
 * 핀 모양은 아래 끝이, 원 모양은 프로필 원의 가운데가 좌표에 닿는다. 배지가 붙어도 원의 가운데가 기준이다.
 */
private class MarkerImage(val bitmap: Bitmap, val anchorY: Float)

private fun createMarkerBitmap(context: Context, marker: AppMapMarker, photo: Bitmap?): MarkerImage {
    val density = context.resources.displayMetrics.density
    return when (marker.kind) {
        AppMapMarkerKind.DESTINATION -> MarkerImage(createDestinationBitmap(density), 1f)
        AppMapMarkerKind.ME -> createProfileBitmap(
            context, density, ME_SIZE_DP,
            background = profileBackgroundOf(marker.profileColor, isMe = true).toArgb(),
            ring = AppColors.MainGreen.Green700.toArgb(),
            ringDp = 3f,
            photo = photo
        ).withBadge(context, density, ME_SIZE_DP, marker.badge)
        AppMapMarkerKind.FRIEND -> createProfileBitmap(
            context, density, FRIEND_SIZE_DP,
            background = profileBackgroundOf(marker.profileColor).toArgb(),
            ring = AndroidColor.WHITE,
            ringDp = 2.5f,
            photo = photo
        ).let { if (marker.dimmed) it.withAlpha(STALE_ALPHA) else it }
            .withBadge(context, density, FRIEND_SIZE_DP, marker.badge)
        AppMapMarkerKind.DEFAULT -> MarkerImage(createDotBitmap(density), 0.5f)
    }
}

/**
 * 프로필 원 그림 아래에 [badge] 알약을 붙인다. 배지가 없거나 비어 있으면 원 그림 그대로 돌려준다.
 * 알약은 가로로 가운데에 맞추고, 원과 [BADGE_GAP_DP]만큼 띄운다.
 */
private fun Bitmap.withBadge(context: Context, density: Float, circleDp: Int, badge: AppMapMarkerBadge?): MarkerImage {
    val text = badge?.text?.takeIf { it.isNotBlank() }
    val icon = badge?.iconRes?.let { ContextCompat.getDrawable(context, it)?.mutate() }
    if (badge == null || (text == null && icon == null)) return MarkerImage(this, 0.5f)

    // Figma 시안(ROU-001-03 멤버 도착 예정 표시)의 값. 내 배지는 36dp 알약에 안쪽 흰 테두리 2dp,
    // 친구 배지는 32dp 알약에 안쪽 연한 초록 테두리 1dp다. 테두리는 알약 안쪽으로 그린다.
    val emphasized = badge.emphasized
    val pillHeight = (if (emphasized) BADGE_HEIGHT_ME_DP else BADGE_HEIGHT_DP) * density
    val iconSize = BADGE_ICON_DP * density
    val padding = (if (emphasized) BADGE_PADDING_ME_DP else BADGE_PADDING_DP) * density
    val gap = (if (emphasized) BADGE_CONTENT_GAP_ME_DP else BADGE_CONTENT_GAP_DP) * density
    val border = (if (emphasized) BADGE_BORDER_ME_DP else BADGE_BORDER_DP) * density
    val radius = if (emphasized) pillHeight / 2f else minOf(BADGE_RADIUS_DP * density, pillHeight / 2f)
    val stale = badge.stale
    val contentColor = when {
        stale -> AppColors.Monotone.Gray600.toArgb()
        emphasized -> AndroidColor.WHITE
        else -> AppColors.MainGreen.Green700.toArgb()
    }

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = contentColor
        typeface = ResourcesCompat.getFont(context, R.font.noto_sans_kr_bold) ?: Typeface.DEFAULT_BOLD
        textSize = (if (emphasized) BADGE_TEXT_ME_DP else BADGE_TEXT_DP) * density
    }
    val textWidth = text?.let { textPaint.measureText(it) } ?: 0f
    val contentWidth = (if (icon != null) iconSize else 0f) +
        (if (icon != null && text != null) gap else 0f) +
        textWidth
    val pillWidth = contentWidth + padding * 2

    val circle = this
    val width = maxOf(circle.width.toFloat(), pillWidth).toInt().coerceAtLeast(1)
    val badgeTop = circle.height + BADGE_GAP_DP * density
    val height = (badgeTop + pillHeight).toInt().coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawBitmap(circle, (width - circle.width) / 2f, 0f, null)

    val left = (width - pillWidth) / 2f
    val pill = RectF(left, badgeTop, left + pillWidth, badgeTop + pillHeight)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.style = Paint.Style.FILL
    paint.color = if (emphasized) AppColors.MainGreen.Green700.toArgb() else AndroidColor.WHITE
    canvas.drawRoundRect(pill, radius, radius, paint)
    val inner = RectF(pill).apply { inset(border / 2f, border / 2f) }
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = border
    paint.color = when {
        stale -> AppColors.Monotone.Gray600.toArgb()
        emphasized -> AndroidColor.WHITE
        else -> AppColors.MainGreen.Green400.toArgb()
    }
    // 오래된 위치는 점선(3dp 선, 3dp 틈) 테두리로 그린다.
    if (stale) paint.pathEffect = DashPathEffect(floatArrayOf(STALE_DASH_DP * density, STALE_DASH_DP * density), 0f)
    canvas.drawRoundRect(inner, radius - border / 2f, radius - border / 2f, paint)
    paint.pathEffect = null

    var x = left + padding
    if (icon != null) {
        icon.setTint(contentColor)
        if (stale) icon.alpha = (STALE_ALPHA * 255).toInt()
        val top = pill.centerY() - iconSize / 2f
        icon.setBounds(x.toInt(), top.toInt(), (x + iconSize).toInt(), (top + iconSize).toInt())
        icon.draw(canvas)
        x += iconSize + gap
    }
    if (text != null) {
        val baseline = pill.centerY() - (textPaint.ascent() + textPaint.descent()) / 2f
        canvas.drawText(text, x, baseline, textPaint)
    }
    return MarkerImage(bitmap, (circle.height / 2f) / height)
}

/** 마커 그림을 [alpha](0~1) 투명도로 다시 그린다. 앵커 위치는 그대로다. */
private fun Bitmap.withAlpha(alpha: Float): Bitmap {
    val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.alpha = (alpha * 255).toInt() }
    Canvas(result).drawBitmap(this, 0f, 0f, paint)
    return result
}

private fun createDotBitmap(density: Float): Bitmap {
    val size = (MARKER_SIZE_DP * density).toInt().coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val center = size / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = MARKER_BORDER_COLOR
    canvas.drawCircle(center, center, center, paint)
    paint.color = MARKER_FILL_COLOR
    canvas.drawCircle(center, center, center - MARKER_BORDER_DP * density, paint)
    return bitmap
}

/**
 * 프로필 원형 마커. 사진이 있으면 원 안을 사진으로 채우고(가운데를 잘라 맞춤),
 * 없으면 [background] 색 위에 앱의 프로필 아이콘을 그린다. 앱의 ProfileAvatar와 같은 모양이다.
 */
private fun createProfileBitmap(
    context: Context,
    density: Float,
    sizeDp: Int,
    background: Int,
    ring: Int,
    ringDp: Float,
    photo: Bitmap?
): Bitmap {
    val size = (sizeDp * density).toInt().coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val center = size / 2f
    val inner = center - ringDp * density
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = ring
    canvas.drawCircle(center, center, center, paint)

    if (photo != null && photo.width > 0 && photo.height > 0) {
        val scale = maxOf(2f * inner / photo.width, 2f * inner / photo.height)
        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate(center - photo.width * scale / 2f, center - photo.height * scale / 2f)
        }
        val shader = BitmapShader(photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        shader.setLocalMatrix(matrix)
        paint.shader = shader
        canvas.drawCircle(center, center, inner, paint)
        paint.shader = null
    } else {
        paint.color = background
        canvas.drawCircle(center, center, inner, paint)
        ContextCompat.getDrawable(context, R.drawable.profile)?.mutate()?.let { icon ->
            icon.setTint(AppColors.MainGreen.Green200.toArgb())
            val clip = Path().apply { addCircle(center, center, inner, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clip)
            icon.setBounds((center - inner).toInt(), (center - inner).toInt(), (center + inner).toInt(), (center + inner).toInt())
            icon.draw(canvas)
            canvas.restore()
        }
    }
    return bitmap
}

/**
 * 도착지 핀. 위치 아이콘(Material place) 윤곽을 그대로 따르는 한 덩어리 모양에 흰 테두리를 두르고,
 * 가운데에 흰 점을 둔다. 아래 끝이 좌표에 닿는다.
 */
private fun createDestinationBitmap(density: Float): Bitmap {
    val pad = DESTINATION_STROKE_DP * density
    val unit = DESTINATION_WIDTH_DP * density / PIN_VIEWBOX_WIDTH
    val width = (DESTINATION_WIDTH_DP * density + pad * 2).toInt().coerceAtLeast(1)
    val height = (PIN_VIEWBOX_HEIGHT * unit + pad * 2).toInt().coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // 아이콘 좌표(x 5..19, y 2..22)를 비트맵 좌표로 옮기고 확대한다.
    val matrix = Matrix().apply {
        setScale(unit, unit)
        postTranslate(pad - PIN_VIEWBOX_LEFT * unit, pad - PIN_VIEWBOX_TOP * unit)
    }
    val pin = Path().apply {
        moveTo(12f, 2f)
        cubicTo(8.13f, 2f, 5f, 5.13f, 5f, 9f)
        cubicTo(5f, 14.25f, 12f, 22f, 12f, 22f)
        cubicTo(12f, 22f, 19f, 14.25f, 19f, 9f)
        cubicTo(19f, 5.13f, 15.87f, 2f, 12f, 2f)
        close()
        transform(matrix)
    }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.style = Paint.Style.STROKE
    paint.strokeJoin = Paint.Join.ROUND
    paint.strokeWidth = pad * 2
    paint.color = AndroidColor.WHITE
    canvas.drawPath(pin, paint)
    paint.style = Paint.Style.FILL
    paint.color = AppColors.MainGreen.Green900.toArgb()
    canvas.drawPath(pin, paint)

    paint.color = AndroidColor.WHITE
    canvas.drawCircle(
        pad + (12f - PIN_VIEWBOX_LEFT) * unit,
        pad + (9f - PIN_VIEWBOX_TOP) * unit,
        PIN_HOLE_RADIUS * unit,
        paint
    )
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
private const val FRIEND_SIZE_DP = 30
private const val BADGE_GAP_DP = 1f

/** 오래된 위치 마커의 투명도, 점선 배지의 선·틈 길이(dp). Figma ROU-001-03 / 13~14. */
private const val STALE_ALPHA = 0.55f
private const val STALE_DASH_DP = 3f
private const val BADGE_ICON_DP = 18f
private const val BADGE_RADIUS_DP = 14f
private const val BADGE_HEIGHT_DP = 32f
private const val BADGE_BORDER_DP = 1f
private const val BADGE_PADDING_DP = 6f
private const val BADGE_CONTENT_GAP_DP = 4f
private const val BADGE_TEXT_DP = 11f
private const val BADGE_HEIGHT_ME_DP = 36f
private const val BADGE_BORDER_ME_DP = 2f
private const val BADGE_PADDING_ME_DP = 10f
private const val BADGE_CONTENT_GAP_ME_DP = 6f
private const val BADGE_TEXT_ME_DP = 12f
private const val DESTINATION_WIDTH_DP = 28f
private const val DESTINATION_STROKE_DP = 1.5f
private const val PIN_VIEWBOX_LEFT = 5f
private const val PIN_VIEWBOX_TOP = 2f
private const val PIN_VIEWBOX_WIDTH = 14f
private const val PIN_VIEWBOX_HEIGHT = 20f
private const val PIN_HOLE_RADIUS = 3.2f
private const val ROUTE_WIDTH_DP = 5f
private const val ROUTE_STROKE_DP = 1.5f
private const val FIT_PADDING_DP = 80
