# <span style="color:#25D366">Notification Save</span> — <span style="color:#075E54">WhatsApp Message Archiver</span>

> **<span style="color:#128C7E">Never lose a WhatsApp message again.</span>** Notification Save captures and archives **<span style="color:#25D366">all incoming WhatsApp messages</span>** — even if the sender **<span style="color:#DC3545">deletes them</span>** — so you always have a record.

---

## Screenshots

| Permission Setup | Home Screen | Contact Filter |
|:---:|:---:|:---:|
| ![Permission Page](screenshots/permision%20page.jpg) | ![Home Screen](screenshots/home.jpg) | ![Filter](screenshots/filter.jpg) |

---

## Key Features

### <span style="color:#DC3545">Deleted Messages Remain Visible</span>

If someone sends you a WhatsApp message and then deletes it using **"Delete for Everyone"**, you have already lost it — right? **<span style="color:#25D366">Not with Notification Save.</span>** Our app captures the message **the moment it arrives** as a notification, so even after it is deleted from WhatsApp, the message is **<span style="color:#128C7E">safely stored and accessible at any time</span>**.

### <span style="color:#075E54">No WhatsApp Access Required</span>

> **<span style="color:#DC3545">Notification Save does NOT access</span> your WhatsApp account, chat history, or any WhatsApp data whatsoever.**

It works entirely through **<span style="color:#25D366">Android's built-in Notification Listener</span>** — the same system feature that powers your phone's Do Not Disturb settings and notification controls.

- **<span style="color:#DC3545">No</span>** need to share your WhatsApp login or phone number
- **<span style="color:#DC3545">No</span>** reading of WhatsApp's internal database
- **<span style="color:#DC3545">No</span>** connection to WhatsApp servers
- **<span style="color:#25D366">Only</span>** reads the notification banner that Android displays on your lock screen

Your WhatsApp account remains **<span style="color:#128C7E">completely private</span>**. Notification Save only sees the **same notification** that appears at the top of your screen — **<span style="color:#075E54">nothing more</span>**.

### <span style="color:#075E54">Search and Filter</span>

- **<span style="color:#25D366">Search</span>** messages instantly by sender name or message content
- **<span style="color:#25D366">Filter</span>** messages by specific contacts with a single tap
- **<span style="color:#25D366">View the count</span>** of archived messages for each contact or filter combination

### <span style="color:#075E54">Lightweight Background Service</span>

A **<span style="color:#128C7E">foreground service</span>** runs in the background, capturing messages as they arrive. You will see a small persistent notification — but it is **<span style="color:#25D366">silent, non-intrusive, and uses minimal battery</span>**.

### <span style="color:#075E54">Dark Mode</span>

Full **<span style="color:#128C7E">dark theme</span>** support for comfortable reading at night.

---

> ## <span style="color:#DC3545">Important: Locked Chats</span>
>
> **<span style="color:#DC3545">This is a known limitation — please read before using the app.</span>**
>
> WhatsApp's **<span style="color:#DC3545">Locked Chats</span>** feature keeps conversations **<span style="color:#DC3545">hidden from notifications entirely</span>**. If a chat is locked, WhatsApp **<span style="color:#DC3545">does not show message content</span>** in notifications — it only shows a generic *"WhatsApp: new message"* notification **<span style="color:#DC3545">without the sender name or message text</span>**.
>
> **<span style="color:#DC3545">Because of this, messages from locked chats will NOT be saved by Notification Save.</span>**
>
> This is a **<span style="color:#FFC107">limitation of how WhatsApp handles locked chat notifications</span>**, not a limitation of our app.

---

## Privacy and Security

| Concern | Our Approach |
|---|---|
| WhatsApp access | **<span style="color:#DC3545">Not required — never accessed</span>** |
| Data storage | **<span style="color:#25D366">100% local</span>** on your device (Room database) |
| Cloud sync | **<span style="color:#25D366">None</span>** — nothing leaves your phone |
| Third-party servers | **<span style="color:#25D366">None</span>** — completely offline |
| Data sharing | **<span style="color:#25D366">Zero</span>** — we do not collect or sell any data |

---

## How It Works

```
WhatsApp Notification → Android System → Notification Listener → Notification Save → Local Database
```

1. When a WhatsApp message arrives, Android shows a notification.
2. Notification Save **<span style="color:#25D366">intercepts</span>** that notification (with your permission).
3. The message text, sender name, and timestamp are **<span style="color:#25D366">extracted</span>**.
4. The data is stored **<span style="color:#128C7E">securely</span>** in a local Room database **<span style="color:#075E54">on your device</span>**.
5. Open the app anytime to **<span style="color:#25D366">view, search, or filter</span>** your archived messages.

---

## Requirements

- **<span style="color:#128C7E">Android 7.0 (API 24)</span>** or higher
- **<span style="color:#25D366">Notification Access</span>** permission (one-time setup via system settings)

---

## Getting Started

1. Install the app from the Google Play Store or build from source.
2. Open the app and tap **<span style="color:#25D366">Grant Notification Access</span>**.
3. Enable notification access for **<span style="color:#075E54">Notification Save</span>** in system settings.
4. Messages will start appearing in the app **<span style="color:#25D366">as they arrive</span>**.

---

## Tech Stack

| Component | Technology |
|---|---|
| Language | <span style="color:#7F52FF">Kotlin</span> |
| Local Database | <span style="color:#DC3545">Room (SQLite)</span> |
| UI | <span style="color:#25D366">RecyclerView + Paging 3</span> |
| Architecture | <span style="color:#FFC107">MVVM with Coroutines</span> |
| Min SDK | <span style="color:#128C7E">24 (Android 7.0)</span> |
| Target SDK | <span style="color:#075E54">35 (Android 15)</span> |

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

Notification Save is designed for **<span style="color:#128C7E">personal use</span>** to help you keep a backup of important messages. The developers are **<span style="color:#DC3545">not responsible</span>** for how this app is used. Please respect applicable laws and the privacy of others when using this application.
