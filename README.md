# Notification Save — WhatsApp Message Archiver

> Never lose a WhatsApp message again. Notification Save captures and archives all incoming WhatsApp messages — even if the sender deletes them — so you always have a record.

---

## Screenshots

| Permission Setup | Home Screen | Contact Filter |
|:---:|:---:|:---:|
| ![Permission Page](screenshots/permision%20page.jpg) | ![Home Screen](screenshots/home.jpg) | ![Filter](screenshots/filter.jpg) |

---

## Key Features

### Deleted Messages Remain Visible

If someone sends you a WhatsApp message and then deletes it using "Delete for Everyone", you have already lost it — right? Not with Notification Save. Our app captures the message the moment it arrives as a notification, so even after it is deleted from WhatsApp, the message is safely stored and accessible at any time.

### No WhatsApp Access Required

Notification Save does not access your WhatsApp account, chat history, or any WhatsApp data whatsoever. It works entirely through Android's built-in Notification Listener — the same system feature that powers your phone's Do Not Disturb settings and notification controls.

- No need to share your WhatsApp login or phone number
- No reading of WhatsApp's internal database
- No connection to WhatsApp servers
- Only reads the notification banner that Android displays on your lock screen

Your WhatsApp account remains completely private. Notification Save only sees the same notification that appears at the top of your screen — nothing more.

### Search and Filter

- Search messages instantly by sender name or message content
- Filter messages by specific contacts with a single tap
- View the count of archived messages for each contact or filter combination

### Lightweight Background Service

A foreground service runs in the background, capturing messages as they arrive. You will see a small persistent notification — but it is silent, non-intrusive, and uses minimal battery.

### Dark Mode

Full dark theme support for comfortable reading at night.

---

## Important: Locked Chats

WhatsApp's Locked Chats feature keeps conversations hidden from notifications entirely. If a chat is locked, WhatsApp does not show message content in notifications — it only shows a generic "WhatsApp: new message" notification without the sender name or message text.

Because of this, messages from locked chats will not be saved by Notification Save. This is a limitation of how WhatsApp handles locked chat notifications, not a limitation of our app.

---

## Privacy and Security

| Concern | Our Approach |
|---|---|
| WhatsApp access | Not required — never accessed |
| Data storage | 100% local on your device (Room database) |
| Cloud sync | None — nothing leaves your phone |
| Third-party servers | None — completely offline |
| Data sharing | Zero — we do not collect or sell any data |

---

## How It Works

```
WhatsApp Notification → Android System → Notification Listener → Notification Save → Local Database
```

1. When a WhatsApp message arrives, Android shows a notification.
2. Notification Save intercepts that notification (with your permission).
3. The message text, sender name, and timestamp are extracted.
4. The data is stored securely in a local Room database on your device.
5. Open the app anytime to view, search, or filter your archived messages.

---

## Requirements

- **Android 7.0 (API 24)** or higher
- **Notification Access** permission (one-time setup via system settings)

---

## Getting Started

1. Install the app from the Google Play Store or build from source.
2. Open the app and tap **Grant Notification Access**.
3. Enable notification access for **Notification Save** in system settings.
4. Messages will start appearing in the app as they arrive.

---

## Tech Stack

| Component | Technology |
|---|---|
| Language | Kotlin |
| Local Database | Room (SQLite) |
| UI | RecyclerView + Paging 3 |
| Architecture | MVVM with Coroutines |
| Min SDK | 24 (Android 7.0) |
| Target SDK | 35 (Android 15) |

---

## Project Structure

```
app/src/main/java/com/notificationarchive/
├── MainActivity.kt              # Main UI — permission gate, search, filter, message list
├── NotificationArchiveApp.kt    # Application class — Room database initialization
├── data/
│   ├── entity/
│   │   └── WhatsAppMessage.kt   # Room entity for a single archived message
│   ├── dao/
│   │   └── MessageDao.kt        # Data access — queries, paging, search, count
│   └── database/
│       └── AppDatabase.kt       # Room database singleton
└── service/
    └── WhatsAppNotificationListener.kt  # Core notification interception pipeline
```

---

## Disclaimer

Notification Save is designed for personal use to help you keep a backup of important messages. The developers are not responsible for how this app is used. Please respect applicable laws and the privacy of others when using this application.

---

