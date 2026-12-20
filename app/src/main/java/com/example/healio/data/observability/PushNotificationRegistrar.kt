package com.example.healio.data.observability

/**
 * Abstraksi registrasi token push notification (OBS-03 / T15).
 * Saat ini menggunakan [NoOpPushNotificationRegistrar] tanpa dependensi Firebase/google-services.json.
 * Setelah backend screna-pwa (T22/T24) dan proyek Firebase siap, cukup pasang implementasi FCM di AppContainer.
 */
interface PushNotificationRegistrar {
    suspend fun registerCurrentDeviceIfAllowed(expertNoteEnabled: Boolean)
    suspend fun unregisterCurrentDevice()
}

class NoOpPushNotificationRegistrar : PushNotificationRegistrar {
    override suspend fun registerCurrentDeviceIfAllowed(expertNoteEnabled: Boolean) = Unit
    override suspend fun unregisterCurrentDevice() = Unit
}
