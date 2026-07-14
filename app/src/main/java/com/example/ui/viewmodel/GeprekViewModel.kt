package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class GeprekViewModel(application: Application, private val repository: GeprekRepository) : AndroidViewModel(application) {

    // Auth State
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _otpState = MutableStateFlow<String?>(null) // Simulation OTP
    val otpState: StateFlow<String?> = _otpState.asStateFlow()

    // Browse Menu States
    val categories: StateFlow<List<Category>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val menuItems: StateFlow<List<MenuItem>> = repository.allMenuItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search and Filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow<Int?>(null)
    val selectedCategoryId: StateFlow<Int?> = _selectedCategoryId.asStateFlow()

    private val _selectedRatingFilter = MutableStateFlow<Double?>(null)
    val selectedRatingFilter: StateFlow<Double?> = _selectedRatingFilter.asStateFlow()

    val filteredMenuItems: StateFlow<List<MenuItem>> = combine(
        menuItems, searchQuery, selectedCategoryId, selectedRatingFilter
    ) { items, query, catId, rating ->
        items.filter { item ->
            val matchesQuery = item.nama.contains(query, ignoreCase = true) || item.deskripsi.contains(query, ignoreCase = true)
            val matchesCat = catId == null || item.kategoriId == catId
            val matchesRating = rating == null || item.rating >= rating
            matchesQuery && matchesCat && matchesRating
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Cart States
    private val _activeCartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val activeCartItems: StateFlow<List<CartItem>> = _activeCartItems.asStateFlow()

    // Voucher / Promo State
    private val _appliedPromo = MutableStateFlow<Promo?>(null)
    val appliedPromo: StateFlow<Promo?> = _appliedPromo.asStateFlow()

    // Order tracking & active notifications
    val allOrders: StateFlow<List<Order>> = repository.allOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPromos: StateFlow<List<Promo>> = repository.allPromos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allExpenses: StateFlow<List<Expense>> = repository.allExpenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsers: StateFlow<List<User>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Store settings mockup
    private val _storeSettings = MutableStateFlow(
        StoreSettings(
            nama = "Geprek Sigma Outlet Utama",
            alamat = "Jl. Raya Foodies No. 101, Jakarta",
            wa = "081234567890",
            jamOperasional = "09:00 - 21:00",
            rekening = "BCA 87201923 a/n PT Geprek Sigma Indonesia"
        )
    )
    val storeSettings: StateFlow<StoreSettings> = _storeSettings.asStateFlow()

    // Dark Mode State
    private val prefs = application.getSharedPreferences("geprek_prefs", Context.MODE_PRIVATE)
    private val _isDarkMode = MutableStateFlow(prefs.getBoolean("dark_mode", false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    fun setDarkMode(enabled: Boolean) {
        _isDarkMode.value = enabled
        prefs.edit().putBoolean("dark_mode", enabled).apply()
    }

    init {
        SyncManager.init(repository.db, application)
        viewModelScope.launch {
            repository.seedDatabaseIfEmpty()
            
            // Watch current user's cart items
            currentUser.collectLatest { user ->
                SyncManager.setCurrentUserRole(user?.role ?: "PELANGGAN")
                if (user != null) {
                    repository.getCartItems(user.id).collectLatest { cart ->
                        _activeCartItems.value = cart
                    }
                } else {
                    _activeCartItems.value = emptyList()
                }
            }
        }

        // Periodic Supabase Synchronization (Real-time updates)
        viewModelScope.launch {
            while (true) {
                if (SupabaseManager.isConfigured()) {
                    try {
                        SupabaseManager.syncFromSupabase(repository.db)
                    } catch (e: Exception) {
                        android.util.Log.e("GeprekViewModel", "Periodic Supabase sync error", e)
                    }
                }
                kotlinx.coroutines.delay(10000) // Polling every 10 seconds
            }
        }
    }

    // AUTH ACTIONS
    fun login(username: String, password: String, onSuccess: (User) -> Unit) {
        viewModelScope.launch {
            val user = repository.getUserByUsername(username)
            if (user != null && user.password == password) {
                _currentUser.value = user
                _authError.value = null
                onSuccess(user)
            } else {
                _authError.value = "Username atau Password salah!"
            }
        }
    }

    fun register(nama: String, username: String, email: String, noHp: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            if (username.isBlank()) {
                _authError.value = "Username tidak boleh kosong!"
                return@launch
            }
            val currentMode = SyncManager.syncMode.value
            if (currentMode == SyncMode.CLIENT || currentMode == SyncMode.CLOUD) {
                val newUser = User(
                    nama = nama,
                    username = username,
                    email = email,
                    noHp = noHp,
                    password = password,
                    role = "PELANGGAN"
                )
                try {
                    val registeredUser = SyncManager.registerUserOnServer(newUser)
                    if (registeredUser != null) {
                        // Immediately save to local database for immediate use
                        repository.registerUser(registeredUser)
                        _authError.value = null
                        onSuccess()
                    } else {
                        _authError.value = "Gagal mendaftar ke server!"
                    }
                } catch (e: Exception) {
                    _authError.value = e.localizedMessage ?: "Gagal terhubung ke server!"
                }
                return@launch
            }
            val existingUsername = repository.getUserByUsername(username)
            if (existingUsername != null) {
                _authError.value = "Username sudah terdaftar!"
                return@launch
            }
            val existingEmail = repository.getUserByEmail(email)
            if (existingEmail != null) {
                _authError.value = "Email sudah terdaftar!"
                return@launch
            }
            val newUser = User(
                nama = nama,
                username = username,
                email = email,
                noHp = noHp,
                password = password,
                role = "PELANGGAN"
            )
            repository.registerUser(newUser)
            _authError.value = null
            onSuccess()
        }
    }

    fun forgotPassword(email: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val user = repository.getUserByEmail(email)
            if (user == null) {
                _authError.value = "Email tidak ditemukan!"
            } else {
                // Simulate OTP
                val randomOtp = (100000..999999).random().toString()
                _otpState.value = randomOtp
                _authError.value = null
                onSuccess()
            }
        }
    }

    fun verifyOtpAndResetPassword(email: String, otp: String, passwordBaru: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            if (_otpState.value == otp) {
                val user = repository.getUserByEmail(email)
                if (user != null) {
                    repository.updateUser(user.copy(password = passwordBaru))
                    _otpState.value = null
                    _authError.value = null
                    onSuccess()
                } else {
                    _authError.value = "Kesalahan sistem!"
                }
            } else {
                _authError.value = "Kode OTP tidak valid!"
            }
        }
    }

    fun logout() {
        _currentUser.value = null
        _appliedPromo.value = null
        _activeCartItems.value = emptyList()
    }

    // SEARCH & FILTER ACTIONS
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(categoryId: Int?) {
        _selectedCategoryId.value = categoryId
    }

    fun selectRatingFilter(rating: Double?) {
        _selectedRatingFilter.value = rating
    }

    // CART ACTIONS
    fun addToCart(menuItem: MenuItem, qty: Int, sambal: String, levelPedas: Int, extras: List<String>, catatan: String, onFinished: () -> Unit) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val existingList = _activeCartItems.value
            val match = existingList.find { 
                it.menuId == menuItem.id && it.sambal == sambal && it.levelPedas == levelPedas && it.extra == extras.joinToString(", ") 
            }
            if (match != null) {
                repository.updateCartItem(match.copy(qty = match.qty + qty))
            } else {
                repository.addToCart(
                    CartItem(
                        userId = user.id,
                        menuId = menuItem.id,
                        qty = qty,
                        harga = menuItem.harga,
                        sambal = sambal,
                        levelPedas = levelPedas,
                        extra = extras.joinToString(", "),
                        catatan = catatan
                    )
                )
            }
            onFinished()
        }
    }

    fun increaseCartQty(item: CartItem) {
        viewModelScope.launch {
            repository.updateCartItem(item.copy(qty = item.qty + 1))
        }
    }

    fun decreaseCartQty(item: CartItem) {
        viewModelScope.launch {
            if (item.qty > 1) {
                repository.updateCartItem(item.copy(qty = item.qty - 1))
            } else {
                repository.deleteCartItem(item)
            }
        }
    }

    fun deleteFromCart(item: CartItem) {
        viewModelScope.launch {
            repository.deleteCartItem(item)
        }
    }

    fun applyPromo(promoCode: String): Boolean {
        val promo = allPromos.value.find { it.nama.equals(promoCode, ignoreCase = true) }
        return if (promo != null) {
            _appliedPromo.value = promo
            true
        } else {
            false
        }
    }

    fun removePromo() {
        _appliedPromo.value = null
    }

    // CHECKOUT & ORDERS ACTIONS
    fun checkout(
        deliveryMethod: String,
        pembayaran: String,
        nama: String,
        noHp: String,
        alamat: String,
        onSuccess: (Order) -> Unit
    ) {
        val user = _currentUser.value ?: return
        val cartList = _activeCartItems.value
        if (cartList.isEmpty()) return

        viewModelScope.launch {
            val subtotal = cartList.sumOf { it.qty * it.harga }
            val discount = _appliedPromo.value?.diskon ?: 0.0
            val shipping = if (deliveryMethod == "DIANTAR") 5000.0 else 0.0
            val total = (subtotal + shipping - discount).coerceAtLeast(0.0)

            val invoiceNo = "INV/${SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())}/${(100..999).random()}"
            val newOrder = Order(
                invoice = invoiceNo,
                userId = user.id,
                total = total,
                ongkir = shipping,
                diskon = discount,
                status = "MENUNGGU",
                pembayaran = pembayaran,
                nama = nama,
                noHp = noHp,
                alamat = if (deliveryMethod == "DIANTAR") alamat else "Ambil di Toko",
                deliveryMethod = deliveryMethod
            )

            val currentMode = SyncManager.syncMode.value
            val isCloudCustomer = currentMode == SyncMode.CLOUD && (user.role == "PELANGGAN" || user.role == "MEMBER")
            if (currentMode == SyncMode.CLIENT || isCloudCustomer) {
                try {
                    // Convert CartItem to OrderItem
                    val orderItems = cartList.map { item ->
                        val menuItem = repository.getMenuItemById(item.menuId).first()
                        OrderItem(
                            orderId = 0,
                            menuId = item.menuId,
                            namaMenu = menuItem?.nama ?: "Ayam Geprek",
                            qty = item.qty,
                            harga = item.harga,
                            sambal = item.sambal,
                            levelPedas = item.levelPedas,
                            extra = item.extra,
                            catatan = item.catatan
                        )
                    }
                    val serverOrderId = SyncManager.placeOrderOnServer(newOrder, orderItems)
                    if (serverOrderId > 0) {
                        val savedOrder = newOrder.copy(id = serverOrderId)
                        repository.db.orderDao().insertOrder(savedOrder)
                        for (item in orderItems) {
                            repository.db.orderDao().insertOrderItem(item.copy(id = 0, orderId = serverOrderId))
                        }
                        repository.db.notificationDao().insertNotification(
                            Notification(
                                userId = user.id,
                                judul = "Pesanan Dibuat",
                                isi = "Pesanan Anda ${newOrder.invoice} sedang menunggu konfirmasi admin."
                            )
                        )
                        repository.db.cartDao().clearCartForUser(user.id)
                        _appliedPromo.value = null
                        onSuccess(savedOrder)
                    } else {
                        // Fallback to local if server sync failed
                        val orderId = repository.createOrder(newOrder, cartList)
                        _appliedPromo.value = null
                        onSuccess(newOrder.copy(id = orderId.toInt()))
                    }
                } catch (e: Exception) {
                    // Fallback to local on error
                    val orderId = repository.createOrder(newOrder, cartList)
                    _appliedPromo.value = null
                    onSuccess(newOrder.copy(id = orderId.toInt()))
                }
            } else {
                val orderId = repository.createOrder(newOrder, cartList)
                val createdOrder = newOrder.copy(id = orderId.toInt())
                _appliedPromo.value = null
                onSuccess(createdOrder)
            }
        }
    }

    fun getOrderItemsForOrderFlow(orderId: Int): Flow<List<OrderItem>> {
        return repository.getOrderItems(orderId)
    }

    fun updateOrderStatus(order: Order, newStatus: String) {
        viewModelScope.launch {
            if (SyncManager.syncMode.value == SyncMode.CLIENT) {
                val success = SyncManager.updateOrderStatusOnServer(order.id, newStatus)
                if (success) {
                    val updatedOrder = order.copy(status = newStatus)
                    repository.db.orderDao().updateOrder(updatedOrder)
                }
            } else {
                repository.updateOrderStatus(order, newStatus)
            }
        }
    }

    // ADMIN: CATEGORY MANAGEMENT
    fun addCategory(nama: String) {
        viewModelScope.launch {
            repository.insertCategory(Category(nama = nama))
        }
    }

    fun updateCategory(category: Category) {
        viewModelScope.launch {
            repository.updateCategory(category)
        }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            repository.deleteCategory(category)
        }
    }

    // ADMIN: MENU ITEMS MANAGEMENT
    fun addMenuItem(nama: String, kategoriId: Int, harga: Double, stok: Int, deskripsi: String, foto: String = "ic_launcher_foreground") {
        viewModelScope.launch {
            repository.insertMenuItem(
                MenuItem(
                    nama = nama,
                    kategoriId = kategoriId,
                    harga = harga,
                    stok = stok,
                    foto = foto,
                    deskripsi = deskripsi,
                    rating = 5.0,
                    status = "TERSEDIA"
                )
            )
        }
    }

    fun updateMenuItem(menuItem: MenuItem) {
        viewModelScope.launch {
            repository.updateMenuItem(menuItem)
        }
    }

    fun deleteMenuItem(menuItem: MenuItem) {
        viewModelScope.launch {
            repository.deleteMenuItem(menuItem)
        }
    }

    // ADMIN: EXPENSE ACTIONS
    fun addExpense(nama: String, nominal: Double) {
        viewModelScope.launch {
            repository.insertExpense(Expense(nama = nama, nominal = nominal))
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
        }
    }

    // ADMIN: PROMO ACTIONS
    fun addPromo(nama: String, diskon: Double, tipe: String) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            repository.insertPromo(
                Promo(
                    nama = nama,
                    diskon = diskon,
                    tipe = tipe,
                    tanggalMulai = now,
                    tanggalSelesai = now + (30L * 24 * 60 * 60 * 1000) // 30 Days
                )
            )
        }
    }

    // ADMIN: BROADCAST NOTIFICATION
    fun broadcastNotification(judul: String, isi: String) {
        viewModelScope.launch {
            repository.addNotification(
                Notification(
                    userId = 0, // Broadcast to all
                    judul = judul,
                    isi = isi
                )
            )
        }
    }

    // ADMIN: UPDATE STORE SETTINGS
    fun updateStoreSettings(nama: String, jam: String, alamat: String, wa: String, rek: String) {
        _storeSettings.value = StoreSettings(
            nama = nama,
            jamOperasional = jam,
            alamat = alamat,
            wa = wa,
            rekening = rek
        )
    }

    // ADMIN FINANCIAL AND ANALYTICAL REPORTS COMPUTED STATE
    val adminReportState: StateFlow<AdminReportState> = combine(
        allOrders, allExpenses, allUsers, menuItems
    ) { orders, expenses, users, items ->
        val completedOrders = orders.filter { it.status == "SELESAI" }
        
        val totalRevenue = completedOrders.sumOf { it.total }
        val totalExpenses = expenses.sumOf { it.nominal }
        val netProfit = totalRevenue - totalExpenses

        // Current calendar variables
        val cal = Calendar.getInstance()
        val todayStart = cal.apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        cal.set(Calendar.DAY_OF_MONTH, 1)
        val monthStart = cal.timeInMillis

        cal.set(Calendar.DAY_OF_YEAR, 1)
        val yearStart = cal.timeInMillis

        val revenueToday = completedOrders.filter { it.tanggal >= todayStart }.sumOf { it.total }
        val revenueMonth = completedOrders.filter { it.tanggal >= monthStart }.sumOf { it.total }
        val revenueYear = completedOrders.filter { it.tanggal >= yearStart }.sumOf { it.total }

        // Orders metrics
        val pendingCount = orders.count { it.status == "MENUNGGU" }
        val processingCount = orders.count { it.status == "DIPROSES" || it.status == "DIMASAK" }
        val completedCount = orders.count { it.status == "SELESAI" }
        val cancelledCount = orders.count { it.status == "DIBATALKAN" }

        // Top Customer computation
        val customerTotalMap = completedOrders.groupBy { it.nama }
            .mapValues { entry -> entry.value.sumOf { it.total } }
        val topCustomer = customerTotalMap.maxByOrNull { it.value }?.key ?: "Belum ada"

        // Best seller dish computation
        // Note: For simplicity, we can do a mock map or extract popular items based on menu ids or names
        val popularMenu = "Geprek Original Sigma"

        AdminReportState(
            totalRevenue = totalRevenue,
            revenueToday = revenueToday,
            revenueMonth = revenueMonth,
            revenueYear = revenueYear,
            totalExpenses = totalExpenses,
            netProfit = netProfit,
            pendingOrdersCount = pendingCount,
            processingOrdersCount = processingCount,
            completedOrdersCount = completedCount,
            cancelledOrdersCount = cancelledCount,
            totalCustomersCount = users.filter { it.role == "PELANGGAN" }.size,
            totalMenusCount = items.size,
            topCustomerName = topCustomer,
            bestSellerItemName = popularMenu
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdminReportState())

    fun getMenuItemById(id: Int): Flow<MenuItem?> {
        return repository.getMenuItemById(id)
    }

    fun getOrderById(orderId: Int): Flow<Order?> {
        return repository.getOrderById(orderId)
    }

    fun updateUser(user: User, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val currentMode = SyncManager.syncMode.value
            if (currentMode == SyncMode.CLIENT || currentMode == SyncMode.CLOUD) {
                try {
                    val success = SyncManager.updateUserOnServer(user)
                    if (success) {
                        repository.updateUser(user)
                        if (_currentUser.value?.id == user.id) {
                            _currentUser.value = user
                        }
                    } else {
                        // fallback to local update anyway
                        repository.updateUser(user)
                        if (_currentUser.value?.id == user.id) {
                            _currentUser.value = user
                        }
                    }
                } catch (e: Exception) {
                    repository.updateUser(user)
                    if (_currentUser.value?.id == user.id) {
                        _currentUser.value = user
                    }
                }
            } else {
                repository.updateUser(user)
                if (_currentUser.value?.id == user.id) {
                    _currentUser.value = user
                }
            }
            onComplete()
        }
    }

    fun deleteUser(user: User, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteUser(user)
            onComplete()
        }
    }

    fun createUser(user: User, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.registerUser(user)
            onComplete()
        }
    }

    fun exportLocalDataToSupabase(onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                if (!SupabaseManager.isConfigured()) {
                    onComplete(false, "Supabase belum dikonfigurasi di .env")
                    return@launch
                }
                val success = SupabaseManager.exportToSupabase(repository.db)
                if (success) {
                    onComplete(true, "Berhasil mengunggah semua data ke Supabase!")
                } else {
                    onComplete(false, "Gagal mengunggah data. Cek koneksi internet & pastikan RLS di Supabase sudah dinonaktifkan.")
                }
            } catch (e: Exception) {
                onComplete(false, "Terjadi kesalahan: ${e.localizedMessage}")
            }
        }
    }
}

data class StoreSettings(
    val nama: String,
    val alamat: String,
    val wa: String,
    val jamOperasional: String,
    val rekening: String
)

data class AdminReportState(
    val totalRevenue: Double = 0.0,
    val revenueToday: Double = 0.0,
    val revenueMonth: Double = 0.0,
    val revenueYear: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val netProfit: Double = 0.0,
    val pendingOrdersCount: Int = 0,
    val processingOrdersCount: Int = 0,
    val completedOrdersCount: Int = 0,
    val cancelledOrdersCount: Int = 0,
    val totalCustomersCount: Int = 0,
    val totalMenusCount: Int = 0,
    val topCustomerName: String = "-",
    val bestSellerItemName: String = "-"
)

class GeprekViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val db = AppDatabase.getDatabase(context)
        val repository = GeprekRepository(db)
        return GeprekViewModel(context.applicationContext as Application, repository) as T
    }
}
