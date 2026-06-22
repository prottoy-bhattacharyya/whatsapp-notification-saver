# ProGuard rules for Notification Archive
# Keep Room entities (used via reflection by Room annotation processor)
-keep class com.notificationarchive.data.entity.** { *; }

# Keep NotificationListenerService subclass
-keep class com.notificationarchive.service.WhatsAppNotificationListener { *; }
