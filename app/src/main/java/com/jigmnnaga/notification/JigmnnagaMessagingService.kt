package com.jigmnnaga.notification

import android.app.NotificationManager
import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.jigmnnaga.di.FcmTokenEntryPoint
import com.jigmnnaga.domain.model.NotificationType
import com.jigmnnaga.domain.repository.DeviceRepository
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "JigmnnagaFCM"

/** FCM 데이터 필드 키 */
private const val DATA_TYPE = "type"
private const val DATA_APPOINTMENT_ID = "appointmentId"
private const val DATA_MESSAGE_ID = "messageId"
private const val DATA_APPROVAL_ID = "approvalId"
private const val TYPE_CHAT_MESSAGE = "CHAT_MESSAGE"

@AndroidEntryPoint
class JigmnnagaMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var deviceRepository: DeviceRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    /**
     * FCM 토큰이 갱신되면 서버에 새 토큰을 등록한다.
     * 로그인하지 않은 상태이면 [DeviceRepository.registerToken] 내부에서 토큰이 없으므로 조용히 종료된다.
     */
    override fun onNewToken(token: String) {
        Log.d(TAG, "FCM 토큰 갱신됨")
        serviceScope.launch {
            deviceRepository.registerToken(token)
        }
    }

    /**
     * 포그라운드 상태에서 FCM 메시지를 수신하면 시스템 알림을 직접 표시한다.
     *
     * - 백그라운드/종료 상태: FCM SDK가 notification 필드로 자동 알림 표시 (이 메서드 미호출)
     * - 포그라운드: notification 필드가 있어도 FCM SDK가 자동 표시하지 않으므로 직접 표시
     *
     * notification + data 방식의 한계:
     * - 백그라운드 자동 알림은 Android가 그룹화할 수 있으며, 메시지별 개별 표시를 보장하지 않는다.
     * - 메시지별 개별 알림을 보장하려면 BE가 data-only 방식으로 전환해야 한다. (백엔드 별도 보고 사항)
     */
    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val type = data[DATA_TYPE] ?: return

        if (NotificationType.from(type) in NotificationType.ArrivalApprovalTypes) {
            showArrivalApprovalNotification(message, type)
            return
        }
        if (type != TYPE_CHAT_MESSAGE) return

        val appointmentId = data[DATA_APPOINTMENT_ID]?.toLongOrNull() ?: return
        val messageId = data[DATA_MESSAGE_ID] ?: message.messageId ?: return

        // notification+data 방식: notification 필드에서 꺼냄
        // data-only 방식: data["title"] / data["body"] fallback
        val title = message.notification?.title ?: data["title"] ?: return
        val body = message.notification?.body ?: data["body"] ?: return

        // messageId를 Int notification ID로 변환하여 동일 메시지 중복 표시 방지
        val notificationId = messageId.hashCode()

        val notification = PushNotificationHelper.buildChatNotification(
            context = applicationContext,
            title = title,
            body = body,
            appointmentId = appointmentId,
            notificationId = notificationId
        )

        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(notificationId, notification)
    }

    /**
     * 포그라운드에서 받은 도착 승인 알림(요청·승인·거절·취소, 도착 시각 수정)을 시스템 알림으로 띄운다.
     * 누르면 해당 약속방의 지도·현황 탭으로 들어간다. 같은 요청의 같은 종류 알림은 하나로 갱신한다.
     */
    private fun showArrivalApprovalNotification(message: RemoteMessage, type: String) {
        val data = message.data
        val appointmentId = data[DATA_APPOINTMENT_ID]?.toLongOrNull() ?: return
        val title = message.notification?.title ?: data["title"] ?: return
        val body = message.notification?.body ?: data["body"] ?: return
        val notificationId = (type + (data[DATA_APPROVAL_ID] ?: message.messageId ?: body)).hashCode()

        val notification = PushNotificationHelper.buildAppointmentNotification(
            context = applicationContext,
            title = title,
            body = body,
            appointmentId = appointmentId,
            type = type,
            notificationId = notificationId
        )
        getSystemService(NotificationManager::class.java)?.notify(notificationId, notification)
    }
}
