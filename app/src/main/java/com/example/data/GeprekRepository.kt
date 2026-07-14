package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject

class GeprekRepository(val db: AppDatabase) {

    val allUsers: Flow<List<User>> = db.userDao().getAllUsers()
    val allCategories: Flow<List<Category>> = db.categoryDao().getAllCategories()
    val allMenuItems: Flow<List<MenuItem>> = db.menuItemDao().getAllMenuItems()
    val allOrders: Flow<List<Order>> = db.orderDao().getAllOrders()
    val allPromos: Flow<List<Promo>> = db.promoDao().getAllPromos()
    val allExpenses: Flow<List<Expense>> = db.expenseDao().getAllExpenses()

    fun getUserById(id: Int): Flow<User?> = db.userDao().getUserById(id)
    fun getMenuItemById(id: Int): Flow<MenuItem?> = db.menuItemDao().getMenuItemById(id)
    fun getCartItems(userId: Int): Flow<List<CartItem>> = db.cartDao().getCartItemsForUser(userId)
    fun getOrdersForUser(userId: Int): Flow<List<Order>> = db.orderDao().getOrdersForUser(userId)
    fun getOrderById(orderId: Int): Flow<Order?> = db.orderDao().getOrderById(orderId)
    fun getOrderItems(orderId: Int): Flow<List<OrderItem>> = db.orderDao().getOrderItemsForOrder(orderId)
    fun getNotifications(userId: Int): Flow<List<Notification>> = db.notificationDao().getNotificationsForUser(userId)

    suspend fun getUserByEmail(email: String): User? = withContext(Dispatchers.IO) {
        db.userDao().getUserByEmail(email)
    }

    suspend fun getUserByUsername(username: String): User? = withContext(Dispatchers.IO) {
        db.userDao().getUserByUsername(username)
    }

    suspend fun registerUser(user: User): Long = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            val res = SupabaseManager.insertRow("users", user.toJSONObject())
            if (res != null) {
                val newId = res.optInt("id", user.id)
                val finalUser = user.copy(id = newId)
                db.userDao().insertUser(finalUser)
                return@withContext newId.toLong()
            }
        }
        db.userDao().insertUser(user)
    }

    suspend fun deleteUser(user: User) = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            SupabaseManager.deleteRow("users", user.id)
        }
        db.userDao().deleteUser(user)
    }

    suspend fun updateUser(user: User) = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            SupabaseManager.updateRow("users", user.id, user.toJSONObject())
        }
        db.userDao().updateUser(user)
    }

    suspend fun insertCategory(category: Category): Long = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            val res = SupabaseManager.insertRow("categories", category.toJSONObject())
            if (res != null) {
                val newId = res.optInt("id", category.id)
                val finalCategory = category.copy(id = newId)
                db.categoryDao().insertCategory(finalCategory)
                return@withContext newId.toLong()
            }
        }
        db.categoryDao().insertCategory(category)
    }

    suspend fun updateCategory(category: Category) = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            SupabaseManager.updateRow("categories", category.id, category.toJSONObject())
        }
        db.categoryDao().updateCategory(category)
    }

    suspend fun deleteCategory(category: Category) = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            SupabaseManager.deleteRow("categories", category.id)
        }
        db.categoryDao().deleteCategory(category)
    }

    suspend fun insertMenuItem(menuItem: MenuItem): Long = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            val res = SupabaseManager.insertRow("menu_items", menuItem.toJSONObject())
            if (res != null) {
                val newId = res.optInt("id", menuItem.id)
                val finalMenu = menuItem.copy(id = newId)
                db.menuItemDao().insertMenuItem(finalMenu)
                return@withContext newId.toLong()
            }
        }
        db.menuItemDao().insertMenuItem(menuItem)
    }

    suspend fun updateMenuItem(menuItem: MenuItem) = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            SupabaseManager.updateRow("menu_items", menuItem.id, menuItem.toJSONObject())
        }
        db.menuItemDao().updateMenuItem(menuItem)
    }

    suspend fun deleteMenuItem(menuItem: MenuItem) = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            SupabaseManager.deleteRow("menu_items", menuItem.id)
        }
        db.menuItemDao().deleteMenuItem(menuItem)
    }

    suspend fun addToCart(cartItem: CartItem): Long = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            val res = SupabaseManager.insertRow("cart_items", cartItem.toJSONObject())
            if (res != null) {
                val newId = res.optInt("id", cartItem.id)
                val finalCart = cartItem.copy(id = newId)
                db.cartDao().insertCartItem(finalCart)
                return@withContext newId.toLong()
            }
        }
        db.cartDao().insertCartItem(cartItem)
    }

    suspend fun updateCartItem(cartItem: CartItem) = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            SupabaseManager.updateRow("cart_items", cartItem.id, cartItem.toJSONObject())
        }
        db.cartDao().updateCartItem(cartItem)
    }

    suspend fun deleteCartItem(cartItem: CartItem) = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            SupabaseManager.deleteRow("cart_items", cartItem.id)
        }
        db.cartDao().deleteCartItem(cartItem)
    }

    suspend fun clearCart(userId: Int) = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            SupabaseManager.deleteWithQuery("cart_items", "userId=eq.$userId")
        }
        db.cartDao().clearCartForUser(userId)
    }

    suspend fun createOrder(order: Order, items: List<CartItem>): Long = withContext(Dispatchers.IO) {
        var finalOrderId: Long = 0
        
        if (SupabaseManager.isConfigured()) {
            val res = SupabaseManager.insertRow("orders", order.toJSONObject())
            if (res != null) {
                val newOrderId = res.optInt("id", order.id)
                val finalOrder = order.copy(id = newOrderId)
                db.orderDao().insertOrder(finalOrder)
                finalOrderId = newOrderId.toLong()
                
                for (item in items) {
                    val menuItem = db.menuItemDao().getMenuItemById(item.menuId).first()
                    val orderItem = OrderItem(
                        orderId = newOrderId,
                        menuId = item.menuId,
                        namaMenu = menuItem?.nama ?: "Ayam Geprek",
                        qty = item.qty,
                        harga = item.harga,
                        sambal = item.sambal,
                        levelPedas = item.levelPedas,
                        extra = item.extra,
                        catatan = item.catatan,
                    )
                    val oiRes = SupabaseManager.insertRow("order_items", orderItem.toJSONObject())
                    if (oiRes != null) {
                        val newOiId = oiRes.optInt("id", 0)
                        db.orderDao().insertOrderItem(orderItem.copy(id = newOiId))
                    } else {
                        db.orderDao().insertOrderItem(orderItem)
                    }
                }
                
                SupabaseManager.deleteWithQuery("cart_items", "userId=eq.${order.userId}")
                db.cartDao().clearCartForUser(order.userId)
                
                val notif = Notification(
                    userId = order.userId,
                    judul = "Pesanan Dibuat",
                    isi = "Pesanan Anda ${order.invoice} sedang menunggu konfirmasi admin."
                )
                val notifRes = SupabaseManager.insertRow("notifications", notif.toJSONObject())
                if (notifRes != null) {
                    db.notificationDao().insertNotification(notif.copy(id = notifRes.optInt("id", 0)))
                } else {
                    db.notificationDao().insertNotification(notif)
                }
                
                return@withContext finalOrderId
            }
        }
        
        // Offline / Fallback insertion
        val orderId = db.orderDao().insertOrder(order)
        for (item in items) {
            val menuItem = db.menuItemDao().getMenuItemById(item.menuId).first()
            val orderItem = OrderItem(
                orderId = orderId.toInt(),
                menuId = item.menuId,
                namaMenu = menuItem?.nama ?: "Ayam Geprek",
                qty = item.qty,
                harga = item.harga,
                sambal = item.sambal,
                levelPedas = item.levelPedas,
                extra = item.extra,
                catatan = item.catatan,
            )
            db.orderDao().insertOrderItem(orderItem)
        }
        db.cartDao().clearCartForUser(order.userId)
        
        db.notificationDao().insertNotification(
            Notification(
                userId = order.userId,
                judul = "Pesanan Dibuat",
                isi = "Pesanan Anda ${order.invoice} sedang menunggu konfirmasi admin."
            )
        )
        orderId
    }

    suspend fun updateOrderStatus(order: Order, newStatus: String) = withContext(Dispatchers.IO) {
        val updatedOrder = order.copy(status = newStatus)
        
        if (SupabaseManager.isConfigured()) {
            SupabaseManager.updateRow("orders", order.id, updatedOrder.toJSONObject())
        }
        db.orderDao().updateOrder(updatedOrder)

        val notificationText = when (newStatus) {
            "DIPROSES" -> "Pesanan Anda telah diterima admin dan sedang diproses."
            "DIMASAK" -> "Ayam Geprek Sigma Anda sedang dimasak hangat-hangat!"
            "SIAP_DIAMBIL" -> "Pesanan Anda siap diambil di outlet Geprek Sigma!"
            "DIANTAR" -> "Pesanan Anda sedang diantar oleh kurir kami!"
            "SELESAI" -> "Pesanan telah selesai! Nikmati Geprek Sigma Anda!"
            "DIBATALKAN" -> "Pesanan Anda telah dibatalkan."
            else -> "Status pesanan Anda: $newStatus"
        }
        
        val notification = Notification(
            userId = order.userId,
            judul = "Update Pesanan: $newStatus",
            isi = notificationText
        )
        
        if (SupabaseManager.isConfigured()) {
            val res = SupabaseManager.insertRow("notifications", notification.toJSONObject())
            if (res != null) {
                db.notificationDao().insertNotification(notification.copy(id = res.optInt("id", 0)))
                return@withContext
            }
        }
        db.notificationDao().insertNotification(notification)
    }

    suspend fun insertPromo(promo: Promo): Long = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            val res = SupabaseManager.insertRow("promos", promo.toJSONObject())
            if (res != null) {
                val newId = res.optInt("id", promo.id)
                db.promoDao().insertPromo(promo.copy(id = newId))
                return@withContext newId.toLong()
            }
        }
        db.promoDao().insertPromo(promo)
    }

    suspend fun deletePromo(promo: Promo) = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            SupabaseManager.deleteRow("promos", promo.id)
        }
        db.promoDao().deletePromo(promo)
    }

    suspend fun insertExpense(expense: Expense): Long = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            val res = SupabaseManager.insertRow("expenses", expense.toJSONObject())
            if (res != null) {
                val newId = res.optInt("id", expense.id)
                db.expenseDao().insertExpense(expense.copy(id = newId))
                return@withContext newId.toLong()
            }
        }
        db.expenseDao().insertExpense(expense)
    }

    suspend fun deleteExpense(expense: Expense) = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            SupabaseManager.deleteRow("expenses", expense.id)
        }
        db.expenseDao().deleteExpense(expense)
    }

    suspend fun addNotification(notification: Notification) = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            val res = SupabaseManager.insertRow("notifications", notification.toJSONObject())
            if (res != null) {
                db.notificationDao().insertNotification(notification.copy(id = res.optInt("id", 0)))
                return@withContext
            }
        }
        db.notificationDao().insertNotification(notification)
    }

    suspend fun markNotificationAsRead(id: Int) = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            val updateObj = JSONObject().apply {
                put("status", "READ")
            }
            SupabaseManager.updateRow("notifications", id, updateObj)
        }
        db.notificationDao().markAsRead(id)
    }

    suspend fun seedDatabaseIfEmpty() = withContext(Dispatchers.IO) {
        if (SupabaseManager.isConfigured()) {
            // First attempt to synchronize everything from Supabase
            val isSuccess = SupabaseManager.syncFromSupabase(db)
            if (isSuccess) {
                val existingCategories = db.categoryDao().getAllCategories().first()
                if (existingCategories.isNotEmpty()) {
                    Log.d("GeprekRepository", "Synced existing data from Supabase successfully. Skipping local seeding.")
                    return@withContext
                }
            }
        }

        // Seeding database if totally empty
        val categories = db.categoryDao().getAllCategories().first()
        if (categories.isEmpty()) {
            // Seed Users
            val adminId = registerUser(
                User(
                    nama = "Admin Geprek Sigma",
                    email = "admin@gepreksigma.com",
                    password = "admin",
                    role = "ADMIN",
                    noHp = "08111111111",
                    alamat = "Outlet Utama Geprek Sigma",
                    foto = "",
                    username = "admin"
                )
            )

            val customerId = registerUser(
                User(
                    nama = "Ibnu",
                    email = "ibnupes90@gmail.com",
                    password = "user",
                    role = "PELANGGAN",
                    noHp = "08123456789",
                    alamat = "Jl. Sigma No. 45, Jakarta Selatan",
                    foto = "",
                    username = "ibnu"
                )
            )

            // Seed Categories
            val catGeprek = insertCategory(Category(nama = "Ayam Geprek")).toInt()
            val catGoreng = insertCategory(Category(nama = "Ayam Goreng")).toInt()
            val catBakar = insertCategory(Category(nama = "Ayam Bakar")).toInt()
            val catMinuman = insertCategory(Category(nama = "Minuman")).toInt()
            val catSambal = insertCategory(Category(nama = "Sambal")).toInt()
            val catPaket = insertCategory(Category(nama = "Paket Hemat")).toInt()

            // Seed Menu Items
            insertMenuItem(
                MenuItem(
                    kategoriId = catGeprek,
                    nama = "Geprek Original Sigma",
                    harga = 15000.0,
                    stok = 50,
                    foto = "ic_launcher_foreground",
                    deskripsi = "Ayam geprek krispi renyah dengan ulekan cabai rawit merah segar, bawang putih, dan siraman minyak panas gurih.",
                    rating = 4.8,
                    status = "TERSEDIA"
                )
            )
            insertMenuItem(
                MenuItem(
                    kategoriId = catGeprek,
                    nama = "Geprek Sambal Matah",
                    harga = 17000.0,
                    stok = 35,
                    foto = "ic_launcher_foreground",
                    deskripsi = "Ayam geprek krispi disiram sambal matah Bali segar dengan irisan serai, daun jeruk, bawang merah, dan cabai rawit.",
                    rating = 4.7,
                    status = "TERSEDIA"
                )
            )
            insertMenuItem(
                MenuItem(
                    kategoriId = catGoreng,
                    nama = "Ayam Goreng Serundeng",
                    harga = 14000.0,
                    stok = 20,
                    foto = "ic_launcher_foreground",
                    deskripsi = "Ayam goreng bumbu tradisional kuning dengan parutan kelapa serundeng yang gurih dan manis.",
                    rating = 4.6,
                    status = "TERSEDIA"
                )
            )
            insertMenuItem(
                MenuItem(
                    kategoriId = catBakar,
                    nama = "Ayam Bakar Madu",
                    harga = 18000.0,
                    stok = 25,
                    foto = "ic_launcher_foreground",
                    deskripsi = "Ayam bakar bumbu ungkep madu manis legit beraroma asap pembakaran arang.",
                    rating = 4.9,
                    status = "TERSEDIA"
                )
            )
            insertMenuItem(
                MenuItem(
                    kategoriId = catMinuman,
                    nama = "Es Teh Manis Jumbo",
                    harga = 5000.0,
                    stok = 100,
                    foto = "ic_launcher_foreground",
                    deskripsi = "Es teh manis segar ukuran jumbo pelepas dahaga dari daun teh pilihan.",
                    rating = 4.8,
                    status = "TERSEDIA"
                )
            )
            insertMenuItem(
                MenuItem(
                    kategoriId = catMinuman,
                    nama = "Es Jeruk Peras",
                    harga = 7000.0,
                    stok = 40,
                    foto = "ic_launcher_foreground",
                    deskripsi = "Minuman es jeruk peras buah asli segar kaya vitamin C.",
                    rating = 4.5,
                    status = "TERSEDIA"
                )
            )
            insertMenuItem(
                MenuItem(
                    kategoriId = catSambal,
                    nama = "Sambal Ijo Sigma",
                    harga = 3000.0,
                    stok = 80,
                    foto = "ic_launcher_foreground",
                    deskripsi = "Satu porsi ekstra sambal ijo geprek gurih pedas sedang.",
                    rating = 4.6,
                    status = "TERSEDIA"
                )
            )
            insertMenuItem(
                MenuItem(
                    kategoriId = catPaket,
                    nama = "Paket Hemat Sigma 1",
                    harga = 22000.0,
                    stok = 30,
                    foto = "ic_launcher_foreground",
                    deskripsi = "Paket komplit kenyang: Nasi Putih + Geprek Original Sigma + Es Teh Manis Jumbo.",
                    rating = 4.9,
                    status = "TERSEDIA"
                )
            )

            // Seed Promos
            val now = System.currentTimeMillis()
            val weekLater = now + (7 * 24 * 60 * 60 * 1000)
            insertPromo(Promo(nama = "GEPREKMAT", diskon = 5000.0, tipe = "VOUCHER", tanggalMulai = now, tanggalSelesai = weekLater))
            insertPromo(Promo(nama = "SIGMASPESIAL", diskon = 10000.0, tipe = "VOUCHER", tanggalMulai = now, tanggalSelesai = weekLater))
            insertPromo(Promo(nama = "DISKON77", diskon = 7000.0, tipe = "DISKON", tanggalMulai = now, tanggalSelesai = weekLater))

            // Seed Expenses for charts (Historical)
            insertExpense(Expense(nama = "Beli Ayam 20kg", nominal = 650000.0, tanggal = now - (3 * 24 * 60 * 60 * 1000)))
            insertExpense(Expense(nama = "Beli Minyak Goreng 5L", nominal = 95000.0, tanggal = now - (2 * 24 * 60 * 60 * 1000)))
            insertExpense(Expense(nama = "Beli Cabai Rawit & Bawang", nominal = 180000.0, tanggal = now - (1 * 24 * 60 * 60 * 1000)))
            insertExpense(Expense(nama = "Gas LPG 3kg x 3", nominal = 66000.0, tanggal = now))

            // Seed Historical Orders (Selesai) for dashboard metrics
            val order1Id = createOrder(
                Order(
                    invoice = "INV/20260707/001",
                    userId = customerId.toInt(),
                    tanggal = now - (3 * 24 * 60 * 60 * 1000),
                    total = 37000.0,
                    ongkir = 5000.0,
                    diskon = 5000.0,
                    status = "SELESAI",
                    pembayaran = "QRIS",
                    nama = "Ibnu",
                    noHp = "08123456789",
                    alamat = "Jl. Sigma No. 45",
                    deliveryMethod = "DIANTAR"
                ),
                listOf(
                    CartItem(userId = customerId.toInt(), menuId = 1, qty = 2, harga = 15000.0, sambal = "Sambal Original", levelPedas = 3, extra = "Nasi", catatan = ""),
                    CartItem(userId = customerId.toInt(), menuId = 5, qty = 1, harga = 5000.0, sambal = "Tidak Ada", levelPedas = 0, extra = "", catatan = "")
                )
            )

            val order2Id = createOrder(
                Order(
                    invoice = "INV/20260708/001",
                    userId = customerId.toInt(),
                    tanggal = now - (2 * 24 * 60 * 60 * 1000),
                    total = 44000.0,
                    ongkir = 5000.0,
                    diskon = 0.0,
                    status = "SELESAI",
                    pembayaran = "TRANSFER",
                    nama = "Ibnu",
                    noHp = "08123456789",
                    alamat = "Jl. Sigma No. 45",
                    deliveryMethod = "DIANTAR"
                ),
                listOf(
                    CartItem(userId = customerId.toInt(), menuId = 8, qty = 2, harga = 22000.0, sambal = "Sambal Original", levelPedas = 2, extra = "", catatan = "")
                )
            )

            val order3Id = createOrder(
                Order(
                    invoice = "INV/20260709/001",
                    userId = customerId.toInt(),
                    tanggal = now - (1 * 24 * 60 * 60 * 1000),
                    total = 22000.0,
                    ongkir = 0.0,
                    diskon = 10000.0,
                    status = "SELESAI",
                    pembayaran = "COD",
                    nama = "Ibnu",
                    noHp = "08123456789",
                    alamat = "Jl. Sigma No. 45",
                    deliveryMethod = "AMBIL_SENDIRI"
                ),
                listOf(
                    CartItem(userId = customerId.toInt(), menuId = 4, qty = 1, harga = 18000.0, sambal = "Sambal Bawang", levelPedas = 1, extra = "Nasi, Keju", catatan = ""),
                    CartItem(userId = customerId.toInt(), menuId = 6, qty = 2, harga = 7000.0, sambal = "Tidak Ada", levelPedas = 0, extra = "", catatan = "")
                )
            )

            val order4Id = createOrder(
                Order(
                    invoice = "INV/20260710/001",
                    userId = customerId.toInt(),
                    tanggal = now,
                    total = 22000.0,
                    ongkir = 5000.0,
                    diskon = 5000.0,
                    status = "DIMASAK",
                    pembayaran = "QRIS",
                    nama = "Ibnu",
                    noHp = "08123456789",
                    alamat = "Jl. Sigma No. 45",
                    deliveryMethod = "DIANTAR"
                ),
                listOf(
                    CartItem(userId = customerId.toInt(), menuId = 1, qty = 1, harga = 15000.0, sambal = "Sambal Matah", levelPedas = 5, extra = "Telur", catatan = "Pedas banget, ulek rata"),
                    CartItem(userId = customerId.toInt(), menuId = 5, qty = 1, harga = 5000.0, sambal = "Tidak Ada", levelPedas = 0, extra = "", catatan = "")
                )
            )

            // Seed Initial Notification
            addNotification(
                Notification(
                    userId = customerId.toInt(),
                    judul = "Selamat Datang!",
                    isi = "Selamat datang di aplikasi Geprek Sigma. Dapatkan diskon spesial untuk pemesanan pertama Anda dengan kode promo: GEPREKMAT"
                )
            )
        }
    }
}
