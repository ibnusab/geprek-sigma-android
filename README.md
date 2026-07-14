<div align="center">

# 🍗 Geprek Sigma Android

### Modern Food Ordering Application

Android application for ordering food online, developed using **Kotlin**, **Jetpack Compose**, **Room Database**, and **Supabase**.

![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-Studio-3DDC84?logo=android)
![Compose](https://img.shields.io/badge/Jetpack-Compose-4285F4?logo=jetpackcompose)
![Room](https://img.shields.io/badge/Room-Database-green)
![Supabase](https://img.shields.io/badge/Supabase-3ECF8E?logo=supabase&logoColor=white)
![Material3](https://img.shields.io/badge/Material-3-2196F3)

</div>

---

# 📖 About

**Geprek Sigma Android** is a modern Android application that allows customers to browse menus, place food orders, and manage transactions through an intuitive mobile interface.

The application also provides an **Admin Panel** to manage menu items, monitor customer orders, and synchronize data with Supabase.

This project was developed as an academic project and personal portfolio.

---

# ✨ Features

## 👤 Customer

- Login & Register
- Browse Food Menu
- Menu Details
- Shopping Cart
- Checkout
- Order History
- Profile Management

---

## 🛠 Admin

- Admin Login
- Dashboard
- Manage Menu
- Manage Orders
- Customer Management
- Sales Monitoring

---

## 📦 Database

- Local Database (Room)
- Cloud Synchronization (Supabase)
- Offline Support

---

## 🎨 UI

- Material Design 3
- Jetpack Compose UI
- Responsive Layout
- Modern Navigation

---

# 🛠 Technologies

- Kotlin
- Android Studio
- Jetpack Compose
- Material 3
- Room Database
- Supabase
- ViewModel
- Repository Pattern
- Navigation Compose
- Gradle Kotlin DSL

---

# 📂 Project Structure

```text
geprek-sigma/
│
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   │   ├── data/
│   │   │   │   ├── ui/
│   │   │   │   └── viewmodel/
│   │   │   └── res/
│   │
│   ├── build.gradle.kts
│
├── gradle/
├── README.md
├── settings.gradle.kts
└── build.gradle.kts
```

---

# 📱 Screenshots

## Splash Screen

> Add screenshot here

---

## Login

> Add screenshot here

---

## Home

> Add screenshot here

---

## Menu

> Add screenshot here

---

## Cart

> Add screenshot here

---

## Admin Dashboard

> Add screenshot here

---

# 🚀 Installation

Clone repository

```bash
git clone https://github.com/ibnusab/geprek-sigma-android.git
```

Open the project using **Android Studio**.

---

## Configure Secrets

Create a file named:

```text
secrets.properties
```

Example:

```properties
GEMINI_API_KEY=YOUR_API_KEY
SUPABASE_URL=YOUR_SUPABASE_URL
SUPABASE_KEY=YOUR_SUPABASE_PUBLISHABLE_KEY
```

> **Important:** Never commit `secrets.properties` to GitHub.

---

# 📦 Dependencies

- AndroidX
- Kotlin
- Jetpack Compose
- Material 3
- Room Database
- Supabase SDK

---

# 🏗 Architecture

```
UI (Jetpack Compose)
        │
ViewModel
        │
Repository
        │
 ┌──────────────┐
 │ Room Database│
 └──────────────┘
        │
     Supabase
```

---

# 🎯 Future Improvements

- Push Notification
- Online Payment
- QRIS Payment
- Google Maps Integration
- Food Tracking
- Admin Analytics
- Dark Mode
- Multi-language Support

---

# 👨‍💻 Developer

**Ibnu Sabrian**

Information Systems Student

GitHub:
https://github.com/ibnusab

---

# ⭐ Support

If you find this project useful, don't forget to ⭐ star this repository.

---

# 📄 License

This project is developed for educational purposes and portfolio development.
