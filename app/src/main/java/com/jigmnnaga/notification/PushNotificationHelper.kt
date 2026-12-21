package com.jigmnnaga.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.jigmnnaga.R

/**
 * 푸시 알림(시스템 알림) 채널 초기화 및 빌더 헬퍼. Figma COM-004 참조.
 *
 * 채널은 앱 시작 시 한 번만 등록하면 되므로 [com.jigmnnaga.JigmnnagaApplication.onCreate]에서 호출한다.
 *
 * 주의: Android 8.0(API 26) 이상에서는 한 번 생성된 채널의 중요도를 앱이 변경할 수 없다.
 * 채팅 알림 채널([CHANNEL_ID_CHAT])은 처음부터 [NotificationManager.IMPORTANCE_HIGH]로 등록한다.
 */
object PushNotificationHelper {

    /** 범용 알림 채널 ID. */
    const val CHANNEL_ID_GENERAL = "jigmnnaga_general"

    /**
     * 채팅 알림 채널 ID.
     * [NotificationManager.IMPORTANCE_HIGH]로 등록하여 앱 포그라운드 시에도 헤드업 배너가 표시된다.
     */
    const val CHANNEL_ID_CHAT = "jigmnnaga_chat"

    /** 채팅 알림 클릭 시 MainActivity에 전달하는 appointmentId extra 키. */
    const val EXTRA_APPOINTMENT_ID = "appointmentId"

    /**
     * 알림 클릭 시 MainActivity에 전달하는 알림 종류 extra 키. FCM data의 `type`과 같은 키라,
     * 백그라운드에서 FCM이 직접 띄운 알림을 눌러도 같은 값이 들어온다.
     */
    const val EXTRA_TYPE = "type"

    /**
     * 앱에서 사용할 알림 채널을 등록한다.
     * Android 8.0(API 26) 미만에서는 채널 개념이 없으므로 호출해도 무해하다.
     * 이미 존재하는 채널은 중요도가 변경되지 않으므로 멱등적으로 호출 가능하다.
     */
    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val generalChannel = NotificationChannel(
            CHANNEL_ID_GENERAL,
            context.getString(R.string.push_notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.push_notification_channel_description)
        }

        val chatChannel = NotificationChannel(
            CHANNEL_ID_CHAT,
            context.getString(R.string.push_notification_chat_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.push_notification_chat_channel_description)
        }

        manager.createNotificationChannel(generalChannel)
        manager.createNotificationChannel(chatChannel)
    }

    /**
     * 채팅 메시지 푸시 알림을 빌드한다. Figma COM-004 디자인 준수.
     *
     * @param title 약속 이름 (FCM notification.title)
     * @param body  "{발신자}: {메시지 내용}" (FCM notification.body)
     * @param appointmentId 클릭 시 이동할 약속 ID
     * @param notificationId 알림 고유 ID (동일 messageId는 같은 ID로 갱신)
     */
    fun buildChatNotification(
        context: Context,
        title: String,
        body: String,
        appointmentId: Long,
        notificationId: Int
    ): Notification {
        val pendingIntent = buildChatPendingIntent(context, appointmentId, notificationId)
        return NotificationCompat.Builder(context, CHANNEL_ID_CHAT)
            .setSmallIcon(R.drawable.ic_push_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .build()
    }

    /**
     * 주어진 제목과 본문으로 범용 알림을 빌드한다.
     */
    fun buildNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int = 0
    ): Notification = NotificationCompat.Builder(context, CHANNEL_ID_GENERAL)
        .setSmallIcon(R.drawable.ic_push_notification)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .build()

    /**
     * 약속 관련 푸시 알림(도착 승인 등)을 빌드한다. 누르면 [type]에 맞는 약속방 탭으로 들어간다.
     *
     * @param type FCM data의 `type`. 앱이 열릴 때 어느 탭으로 갈지 정한다.
     */
    fun buildAppointmentNotification(
        context: Context,
        title: String,
        body: String,
        appointmentId: Long,
        type: String,
        notificationId: Int
    ): Notification = NotificationCompat.Builder(context, CHANNEL_ID_GENERAL)
        .setSmallIcon(R.drawable.ic_push_notification)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setContentIntent(buildChatPendingIntent(context, appointmentId, notificationId, type))
        .build()

    private fun buildChatPendingIntent(
        context: Context,
        appointmentId: Long,
        requestCode: Int,
        type: String? = null
    ): PendingIntent {
        val intent = Intent(context, Class.forName("com.jigmnnaga.MainActivity")).apply {
            putExtra(EXTRA_APPOINTMENT_ID, appointmentId.toString())
            type?.let { putExtra(EXTRA_TYPE, it) }
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
