package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nama: String,
    val email: String,
    val password: String,
    val role: String, // "PELANGGAN" or "ADMIN"
    val noHp: String = "",
    val alamat: String = "",
    val foto: String = "",
    val username: String = "",
) : Serializable

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nama: String
) : Serializable

@Entity(tableName = "menu_items")
data class MenuItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val kategoriId: Int,
    val nama: String,
    val harga: Double,
    val stok: Int,
    val foto: String, // Image resource name or path
    val deskripsi: String,
    val rating: Double,
    val status: String // "TERSEDIA", "HABIS"
) : Serializable

@Entity(tableName = "cart_items")
data class CartItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val menuId: Int,
    val qty: Int,
    val harga: Double,
    val sambal: String,
    val levelPedas: Int,
    val extra: String, // Comma separated extras e.g. "Nasi, Telur"
    val catatan: String
) : Serializable

@Entity(tableName = "orders")
data class Order(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val invoice: String,
    val userId: Int,
    val tanggal: Long = System.currentTimeMillis(),
    val total: Double,
    val ongkir: Double,
    val diskon: Double,
    val status: String, // "MENUNGGU", "DIPROSES", "DIMASAK", "SIAP_DIAMBIL", "DIANTAR", "SELESAI", "DIBATALKAN"
    val pembayaran: String, // "QRIS", "TRANSFER", "COD"
    val nama: String,
    val noHp: String,
    val alamat: String,
    val deliveryMethod: String // "AMBIL_SENDIRI", "DIANTAR"
) : Serializable

@Entity(tableName = "order_items")
data class OrderItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val orderId: Int,
    val menuId: Int,
    val namaMenu: String,
    val qty: Int,
    val harga: Double,
    val sambal: String,
    val levelPedas: Int,
    val extra: String,
    val catatan: String
) : Serializable

@Entity(tableName = "payments")
data class Payment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val orderId: Int,
    val metode: String, // "QRIS", "TRANSFER", "COD"
    val bukti: String, // Local image uri or base64 or status
    val status: String // "PENDING", "VERIFIED", "REJECTED"
) : Serializable

@Entity(tableName = "promos")
data class Promo(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nama: String,
    val diskon: Double, // nominal or percentage
    val tipe: String = "VOUCHER", // "VOUCHER", "DISKON", "FLASH_SALE"
    val tanggalMulai: Long,
    val tanggalSelesai: Long
) : Serializable

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nama: String,
    val nominal: Double,
    val tanggal: Long = System.currentTimeMillis()
) : Serializable

@Entity(tableName = "notifications")
data class Notification(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int, // 0 for broadcast to all
    val judul: String,
    val isi: String,
    val status: String = "UNREAD", // "READ", "UNREAD"
    val tanggal: Long = System.currentTimeMillis()
) : Serializable
