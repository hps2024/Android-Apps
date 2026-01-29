# Rudraksha Mala Digital Counter

A simple, modern Android application for Japa counting, designed to simulate the experience of a traditional Rudraksha Mala.

## 📱 Features

* **Digital Bead Interface:** A large, textured central button that feels natural to tap.
* **Haptic Feedback:** * *Short vibration* for every bead count.
    * *Long vibration* when you complete a Mala (108 counts).
* **Variable Targets:** Defaults to 108, but easily adjustable to 27 or 54.
* **Memory Persistence:**
    * **Accidental Shutdown Protection:** Automatically saves the current count count instantly. If the battery dies, your count is waiting for you when you reboot.
    * **7-Day History:** A local database tracks your daily total counts for the past week.

## 🛠 Tech Stack

* **Language:** Kotlin
* **UI:** Jetpack Compose (Material3)
* **Architecture:** MVVM (Model-View-ViewModel)
* **Local Storage:** * `Room Database` for history.
    * `SharedPreferences` for immediate state persistence.

## 🚀 How to Run

1.  Clone this repository.
2.  Open in **Android Studio**.
3.  Sync Gradle files.
4.  Run on an Emulator or Physical Device.
    * *Note: For Haptic feedback, a physical device is recommended.*


