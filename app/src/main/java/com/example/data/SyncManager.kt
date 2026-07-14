package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.TimeUnit

enum class SyncMode {
    STANDALONE, HOST, CLIENT, CLOUD
}

object SyncManager {
    private const val TAG = "SyncManager"
    private const val PORT = 8080

    private var db: AppDatabase? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // Live state flows for UI update
    private val _syncMode = MutableStateFlow(SyncMode.STANDALONE)
    val syncMode = _syncMode.asStateFlow()

    private val _hostIp = MutableStateFlow("127.0.0.1")
    val hostIp = _hostIp.asStateFlow()

    private val _clientTargetIp = MutableStateFlow("")
    val clientTargetIp = _clientTargetIp.asStateFlow()

    // Cloud Sync specific state flows
    private val _cloudSyncCode = MutableStateFlow("")
    val cloudSyncCode = _cloudSyncCode.asStateFlow()

    private val _syncStatus = MutableStateFlow("Standalone Mode (Offline/Lokal)")
    val syncStatus = _syncStatus.asStateFlow()

    private val _lastSyncTime = MutableStateFlow(0L)
    val lastSyncTime = _lastSyncTime.asStateFlow()

    // Android-friendly socket-based HTTP server for LAN mode
    private var serverSocket: java.net.ServerSocket? = null
    private var serverJob: Job? = null
    private var clientJob: Job? = null
    private var cloudJob: Job? = null

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .build()

    fun init(database: AppDatabase, context: Context) {
        this.db = database
        val prefs = context.getSharedPreferences("sync_prefs", Context.MODE_PRIVATE)
        _clientTargetIp.value = prefs.getString("client_target_ip", "") ?: ""
        _cloudSyncCode.value = prefs.getString("cloud_sync_code", "") ?: ""
        val savedMode = prefs.getString("sync_mode", SyncMode.STANDALONE.name) ?: SyncMode.STANDALONE.name
        setSyncMode(SyncMode.valueOf(savedMode), _clientTargetIp.value, _cloudSyncCode.value, context)
    }

    fun setSyncMode(mode: SyncMode, targetIp: String = "", syncCode: String = "", context: Context) {
        lastAppliedJsonHash = 0
        _syncMode.value = mode
        _clientTargetIp.value = targetIp
        _cloudSyncCode.value = syncCode

        // Save preferences
        val prefs = context.getSharedPreferences("sync_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("sync_mode", mode.name)
            .putString("client_target_ip", targetIp)
            .putString("cloud_sync_code", syncCode)
            .apply()

        // Stop current routines
        stopServer()
        stopClientLoop()
        stopCloudLoop()

        when (mode) {
            SyncMode.STANDALONE -> {
                _syncStatus.value = "Standalone Mode (Offline/Lokal)"
            }
            SyncMode.HOST -> {
                _hostIp.value = getLocalIpAddress()
                startServer()
            }
            SyncMode.CLIENT -> {
                if (targetIp.isNotBlank()) {
                    startClientLoop(targetIp)
                } else {
                    _syncStatus.value = "Masukkan IP Host untuk memulai"
                }
            }
            SyncMode.CLOUD -> {
                if (syncCode.isNotBlank()) {
                    startCloudLoop(syncCode)
                } else {
                    _syncStatus.value = "Masukkan Kode Sinkronisasi"
                }
            }
        }
    }

    private fun getLocalIpAddress(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val networkInterface = interfaces.nextElement()
                val addresses = networkInterface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    if (!address.isLoopbackAddress && address is Inet4Address) {
                        return address.hostAddress ?: "127.0.0.1"
                    }
                }
            }
        } catch (ex: Exception) {
            Log.e(TAG, "Error getting IP", ex)
        }
        return "127.0.0.1"
    }

    // ==========================================
    // SERVER / HOST IMPLEMENTATION (SOCKET-BASED)
    // ==========================================
    private fun startServer() {
        serverJob = scope.launch(Dispatchers.IO) {
            try {
                serverSocket = java.net.ServerSocket(PORT)
                _syncStatus.value = "Host Server LAN Aktif di ${_hostIp.value}:$PORT"
                Log.d(TAG, "Sync server socket listening on port $PORT")

                while (isActive) {
                    val socket = serverSocket?.accept() ?: break
                    launch(Dispatchers.IO) {
                        handleClientSocket(socket)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start server", e)
                if (isActive) {
                    _syncStatus.value = "Gagal memulai Host: ${e.localizedMessage}"
                }
            }
        }
    }

    private fun stopServer() {
        try {
            serverSocket?.close()
            serverSocket = null
            serverJob?.cancel()
            serverJob = null
            Log.d(TAG, "Sync server stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping server", e)
        }
    }

    private suspend fun handleClientSocket(socket: java.net.Socket) = withContext(Dispatchers.IO) {
        try {
            socket.use { s ->
                val reader = s.getInputStream().bufferedReader(Charsets.UTF_8)
                val firstLine = reader.readLine() ?: return@use
                val parts = firstLine.split(" ")
                if (parts.size < 2) return@use
                val method = parts[0].uppercase()
                val path = parts[1]

                // Read request headers
                var contentLength = 0
                while (isActive) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    if (line.lowercase().startsWith("content-length:")) {
                        contentLength = line.substring("content-length:".length).trim().toIntOrNull() ?: 0
                    }
                }

                // Read body
                val body = if (contentLength > 0) {
                    val charArray = CharArray(contentLength)
                    var readTotal = 0
                    while (readTotal < contentLength && isActive) {
                        val read = reader.read(charArray, readTotal, contentLength - readTotal)
                        if (read == -1) break
                        readTotal += read
                    }
                    String(charArray, 0, readTotal)
                } else {
                    ""
                }

                val (statusCode, responseBody) = routeHttpRequest(method, path, body)
                val responseBytes = responseBody.toByteArray(Charsets.UTF_8)

                val outputStream = s.getOutputStream()
                val headerWriter = outputStream.bufferedWriter(Charsets.UTF_8)
                headerWriter.write("HTTP/1.1 $statusCode ${getStatusMessage(statusCode)}\r\n")
                headerWriter.write("Content-Type: application/json; charset=utf-8\r\n")
                headerWriter.write("Content-Length: ${responseBytes.size}\r\n")
                headerWriter.write("Connection: close\r\n")
                headerWriter.write("\r\n")
                headerWriter.flush()

                outputStream.write(responseBytes)
                outputStream.flush()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error handling client socket interaction", e)
        }
    }

    private fun getStatusMessage(code: Int): String {
        return when (code) {
            200 -> "OK"
            400 -> "Bad Request"
            405 -> "Method Not Allowed"
            500 -> "Internal Server Error"
            else -> "OK"
        }
    }

    private suspend fun routeHttpRequest(method: String, path: String, body: String): Pair<Int, String> {
        val db = db ?: return Pair(500, JSONObject().put("error", "Database not ready").toString())
        return try {
            when {
                path == "/api/status" && method == "GET" -> {
                    val response = JSONObject().put("status", "ok").put("role", "admin").toString()
                    Pair(200, response)
                }
                path == "/api/get_all_data" && method == "GET" -> {
                    val allDataJson = compileAllDataAsJson()
                    Pair(200, allDataJson)
                }
                path == "/api/register_user" && method == "POST" -> {
                    val json = JSONObject(body)
                    val user = json.toUser()
                    
                    val existingUser = db.userDao().getUserByUsername(user.username)
                    val existingEmail = db.userDao().getUserByEmail(user.email)
                    if (existingUser != null) {
                        return Pair(400, JSONObject().put("error", "Username sudah terdaftar!").toString())
                    }
                    if (existingEmail != null) {
                        return Pair(400, JSONObject().put("error", "Email sudah terdaftar!").toString())
                    }
                    
                    val newId = db.userDao().insertUser(user)
                    val createdUser = user.copy(id = newId.toInt())
                    Pair(200, createdUser.toJSONObject().toString())
                }
                path == "/api/update_user" && method == "POST" -> {
                    val json = JSONObject(body)
                    val user = json.toUser()
                    db.userDao().updateUser(user)
                    Pair(200, JSONObject().put("status", "ok").toString())
                }
                path == "/api/place_order" && method == "POST" -> {
                    val json = JSONObject(body)
                    val orderJson = json.getJSONObject("order")
                    val itemsJsonArray = json.getJSONArray("items")

                    val order = orderJson.toOrder()
                    val items = mutableListOf<OrderItem>()
                    for (i in 0 until itemsJsonArray.length()) {
                        items.add(itemsJsonArray.getJSONObject(i).toOrderItem())
                    }

                    val orderId = db.orderDao().insertOrder(order).toInt()
                    for (item in items) {
                        db.orderDao().insertOrderItem(item.copy(orderId = orderId))
                    }
                    
                    db.notificationDao().insertNotification(
                        Notification(
                            userId = order.userId,
                            judul = "Pesanan Dibuat 🎉",
                            isi = "Pesanan #${order.invoice} berhasil dibuat."
                        )
                    )

                    Pair(200, JSONObject().put("id", orderId).toString())
                }
                path == "/api/update_order_status" && method == "POST" -> {
                    val json = JSONObject(body)
                    val orderId = json.getInt("orderId")
                    val status = json.getString("status")

                    val order = db.orderDao().getOrderById(orderId).first()
                    if (order != null) {
                        val updatedOrder = order.copy(status = status)
                        db.orderDao().updateOrder(updatedOrder)
                        
                        val descStatus = when(status) {
                            "DIPROSES" -> "sedang diproses"
                            "DIMASAK" -> "sedang dimasak"
                            "SIAP_DIAMBIL" -> "siap diambil"
                            "DIANTAR" -> "sedang diantar"
                            "SELESAI" -> "telah selesai"
                            "DIBATALKAN" -> "telah dibatalkan"
                            else -> "diperbarui"
                        }
                        db.notificationDao().insertNotification(
                            Notification(
                                userId = order.userId,
                                judul = "Status Pesanan Diperbarui 📋",
                                isi = "Pesanan #${order.invoice} Anda $descStatus."
                            )
                        )
                    }
                    Pair(200, JSONObject().put("status", "ok").toString())
                }
                else -> {
                    Pair(405, JSONObject().put("error", "Method not allowed").toString())
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error processing HTTP routing", e)
            Pair(500, JSONObject().put("error", e.localizedMessage ?: "Unknown routing error").toString())
        }
    }

    private suspend fun compileAllDataAsJson(): String {
        val db = db ?: return "{}"
        val root = JSONObject()

        val users = db.userDao().getAllUsers().first()
        val categories = db.categoryDao().getAllCategories().first()
        val menuItems = db.menuItemDao().getAllMenuItems().first()
        val orders = db.orderDao().getAllOrders().first()
        val expenses = db.expenseDao().getAllExpenses().first()
        val promos = db.promoDao().getAllPromos().first()

        val ordersArray = JSONArray()
        val orderItemsArray = JSONArray()
        for (order in orders) {
            ordersArray.put(order.toJSONObject())
            val items = db.orderDao().getOrderItemsForOrder(order.id).first()
            for (item in items) {
                orderItemsArray.put(item.toJSONObject())
            }
        }

        root.put("users", JSONArray(users.map { it.toJSONObject() }))
        root.put("categories", JSONArray(categories.map { it.toJSONObject() }))
        root.put("menu_items", JSONArray(menuItems.map { it.toJSONObject() }))
        root.put("orders", ordersArray)
        root.put("order_items", orderItemsArray)
        root.put("expenses", JSONArray(expenses.map { it.toJSONObject() }))
        root.put("promos", JSONArray(promos.map { it.toJSONObject() }))

        return root.toString()
    }


    // ==========================================
    // LOCAL LAN CLIENT LOOP
    // ==========================================
    private fun startClientLoop(targetIp: String) {
        _syncStatus.value = "Menghubungkan ke $targetIp..."
        clientJob = scope.launch {
            while (isActive) {
                try {
                    val url = "http://$targetIp:$PORT/api/get_all_data"
                    val request = Request.Builder().url(url).build()

                    okHttpClient.newCall(request).execute().use { response ->
                        if (response.isSuccessful) {
                            val jsonString = response.body?.string() ?: ""
                            if (jsonString.isNotBlank()) {
                                syncDataWithLocalDatabase(jsonString)
                                _syncStatus.value = "LAN Terkoneksi ke Host"
                                _lastSyncTime.value = System.currentTimeMillis()
                            }
                        } else {
                            _syncStatus.value = "Koneksi Gagal (Kode ${response.code})"
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error in sync client loop", e)
                    _syncStatus.value = "Terputus (Mencoba Menghubungkan...)"
                }
                delay(2000)
            }
        }
    }

    private fun stopClientLoop() {
        clientJob?.cancel()
        clientJob = null
    }


    // ==========================================
    // CLOUD SYNC ROUTINE (LINTAS JARINGAN / TANPA WI-FI)
    // ==========================================
    private const val MASTER_MAP_BIN_ID = "dcfbdfd"
    private const val EXTENDSCLASS_BASE_URL = "https://extendsclass.com/api/json-storage/bin"
    private var activeCloudBinId: String? = null
    private var lastAppliedJsonHash: Int = 0

    private suspend fun resolveCloudBinId(syncCode: String, isHost: Boolean): String? {
        val cleanCode = syncCode.trim().replace("[^a-zA-Z0-9_]".toRegex(), "").lowercase()
        if (cleanCode.isBlank()) return null
        
        val cached = activeCloudBinId
        if (cached != null) return cached

        return withContext(Dispatchers.IO) {
            try {
                val masterUrl = "$EXTENDSCLASS_BASE_URL/$MASTER_MAP_BIN_ID"
                val getRequest = Request.Builder().url(masterUrl).build()
                
                var masterJsonStr = ""
                okHttpClient.newCall(getRequest).execute().use { response ->
                    if (response.isSuccessful) {
                        masterJsonStr = response.body?.string() ?: ""
                    }
                }
                
                if (masterJsonStr.isNotBlank() && masterJsonStr.startsWith("{")) {
                    val root = JSONObject(masterJsonStr)
                    if (root.has(cleanCode)) {
                        val binId = root.getString(cleanCode)
                        activeCloudBinId = binId
                        return@withContext binId
                    }
                    
                    if (isHost) {
                        val initialData = compileAllDataAsJson()
                        val body = initialData.toRequestBody("application/json; charset=utf-8".toMediaType())
                        val postRequest = Request.Builder()
                            .url(EXTENDSCLASS_BASE_URL)
                            .post(body)
                            .build()
                            
                        var newBinId: String? = null
                        okHttpClient.newCall(postRequest).execute().use { response ->
                            if (response.isSuccessful) {
                                val respStr = response.body?.string() ?: ""
                                val respObj = JSONObject(respStr)
                                newBinId = respObj.optString("id")
                            }
                        }
                        
                        val createdId = newBinId
                        if (createdId != null && createdId.isNotBlank()) {
                            root.put(cleanCode, createdId)
                            val putBody = root.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
                            val putRequest = Request.Builder()
                                .url(masterUrl)
                                .put(putBody)
                                .build()
                                
                            okHttpClient.newCall(putRequest).execute().use { response ->
                                if (response.isSuccessful) {
                                    activeCloudBinId = createdId
                                    return@withContext createdId
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error resolving cloud bin ID", e)
            }
            return@withContext null
        }
    }

    private fun mergeCloudDataIntoLocalDatabase(jsonStr: String): Boolean {
        val db = this.db ?: return false
        try {
            val root = JSONObject(jsonStr)
            val usersArray = root.optJSONArray("users") ?: JSONArray()
            val ordersArray = root.optJSONArray("orders") ?: JSONArray()
            val orderItemsArray = root.optJSONArray("order_items") ?: JSONArray()

            val cloudUsers = mutableListOf<User>()
            for (i in 0 until usersArray.length()) cloudUsers.add(usersArray.getJSONObject(i).toUser())

            val cloudOrders = mutableListOf<Order>()
            for (i in 0 until ordersArray.length()) cloudOrders.add(ordersArray.getJSONObject(i).toOrder())

            val cloudOrderItems = mutableListOf<OrderItem>()
            for (i in 0 until orderItemsArray.length()) cloudOrderItems.add(orderItemsArray.getJSONObject(i).toOrderItem())

            var localChanged = false

            runBlocking {
                // Merge users
                val localUsers = db.userDao().getAllUsers().first()
                val localUserIds = localUsers.map { it.id }.toSet()
                for (cu in cloudUsers) {
                    if (cu.id !in localUserIds) {
                        db.userDao().insertUser(cu)
                        localChanged = true
                    } else {
                        val localUser = localUsers.firstOrNull { it.id == cu.id }
                        if (localUser != null && (localUser.nama != cu.nama || localUser.noHp != cu.noHp || localUser.email != cu.email || localUser.password != cu.password)) {
                            db.userDao().insertUser(cu) // Upsert/update
                            localChanged = true
                        }
                    }
                }

                // Merge orders
                val localOrders = db.orderDao().getAllOrders().first()
                val localOrderIds = localOrders.map { it.id }.toSet()
                for (co in cloudOrders) {
                    if (co.id !in localOrderIds) {
                        db.orderDao().insertOrder(co)
                        localChanged = true
                    }
                }

                // Merge order items
                for (co in cloudOrders) {
                    if (co.id !in localOrderIds) {
                        // Find items for this order in cloudOrderItems
                        val itemsForOrder = cloudOrderItems.filter { it.orderId == co.id }
                        for (item in itemsForOrder) {
                            db.orderDao().insertOrderItem(item)
                        }
                    }
                }
            }
            return localChanged
        } catch (e: Exception) {
            Log.e(TAG, "Error merging cloud data", e)
        }
        return false
    }

    private fun startCloudLoop(syncCode: String) {
        val cleanCode = syncCode.trim().replace("[^a-zA-Z0-9_]".toRegex(), "").lowercase()
        _syncStatus.value = "Menghubungkan ke Cloud Room..."
        activeCloudBinId = null // Reset cache
        cloudJob = scope.launch {
            while (isActive) {
                try {
                    val currentUserRole = getLocalCurrentUserRole()
                    val isHost = (currentUserRole == "ADMIN" || currentUserRole == "KASIR")
                    
                    val binId = resolveCloudBinId(cleanCode, isHost)
                    if (binId == null) {
                        if (isHost) {
                            _syncStatus.value = "Gagal Inisialisasi Cloud Room"
                        } else {
                            _syncStatus.value = "Menunggu Inisialisasi Host"
                        }
                        delay(5000)
                        continue
                    }
                    
                    val url = "$EXTENDSCLASS_BASE_URL/$binId"
                    
                    if (isHost) {
                        // 1. GET current cloud state to merge any client orders/registrations
                        var cloudJsonStr = ""
                        try {
                            val getRequest = Request.Builder().url(url).build()
                            okHttpClient.newCall(getRequest).execute().use { response ->
                                if (response.isSuccessful) {
                                    cloudJsonStr = response.body?.string() ?: ""
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error polling cloud state for host merge", e)
                        }

                        // 2. Merge cloud state into local database
                        if (cloudJsonStr.isNotBlank() && cloudJsonStr != "null" && cloudJsonStr.startsWith("{")) {
                            mergeCloudDataIntoLocalDatabase(cloudJsonStr)
                        }

                        // 3. Compile updated local state and PUT back to cloud
                        val localData = compileAllDataAsJson()
                        val body = localData.toRequestBody("application/json; charset=utf-8".toMediaType())
                        val request = Request.Builder().url(url).put(body).build()
                        
                        okHttpClient.newCall(request).execute().use { response ->
                            if (response.isSuccessful) {
                                _syncStatus.value = "Online Cloud (Host Aktif)"
                                _lastSyncTime.value = System.currentTimeMillis()
                            } else {
                                _syncStatus.value = "Gagal Sync Cloud (${response.code})"
                            }
                        }
                    } else {
                        val request = Request.Builder().url(url).build()
                        okHttpClient.newCall(request).execute().use { response ->
                            if (response.isSuccessful) {
                                val jsonString = response.body?.string() ?: ""
                                if (jsonString.isNotBlank() && jsonString != "null" && jsonString.startsWith("{")) {
                                    syncDataWithLocalDatabase(jsonString)
                                    _syncStatus.value = "Online Cloud (Terkoneksi)"
                                    _lastSyncTime.value = System.currentTimeMillis()
                                } else {
                                    _syncStatus.value = "Menunggu Inisialisasi Host"
                                }
                            } else if (response.code == 404) {
                                _syncStatus.value = "Kamar Baru (Belum ada data)"
                            } else {
                                _syncStatus.value = "Akses Cloud Gagal (${response.code})"
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error in cloud loop", e)
                    _syncStatus.value = "Koneksi Cloud Terputus"
                }
                delay(3000)
            }
        }
    }

    private var activeUserRole: String = "PELANGGAN"

    fun setCurrentUserRole(role: String) {
        activeUserRole = role
    }

    private fun stopCloudLoop() {
        cloudJob?.cancel()
        cloudJob = null
    }

    private suspend fun getLocalCurrentUserRole(): String {
        return activeUserRole
    }


    // ==========================================
    // SYNC DATA PERSISTENCE
    // ==========================================
    private fun syncDataWithLocalDatabase(jsonStr: String) {
        val hash = jsonStr.hashCode()
        if (hash == lastAppliedJsonHash) {
            return // Skip writing if data is identical, avoiding any UI recomposition
        }
        val db = this.db ?: return
        try {
            val root = JSONObject(jsonStr)

            val usersArray = root.getJSONArray("users")
            val categoriesArray = root.getJSONArray("categories")
            val menuItemsArray = root.getJSONArray("menu_items")
            val ordersArray = root.getJSONArray("orders")
            val orderItemsArray = root.getJSONArray("order_items")
            val expensesArray = root.getJSONArray("expenses")
            val promosArray = root.getJSONArray("promos")

            val users = mutableListOf<User>()
            for (i in 0 until usersArray.length()) users.add(usersArray.getJSONObject(i).toUser())

            val categories = mutableListOf<Category>()
            for (i in 0 until categoriesArray.length()) categories.add(categoriesArray.getJSONObject(i).toCategory())

            val menuItems = mutableListOf<MenuItem>()
            for (i in 0 until menuItemsArray.length()) menuItems.add(menuItemsArray.getJSONObject(i).toMenuItem())

            val orders = mutableListOf<Order>()
            for (i in 0 until ordersArray.length()) orders.add(ordersArray.getJSONObject(i).toOrder())

            val orderItems = mutableListOf<OrderItem>()
            for (i in 0 until orderItemsArray.length()) orderItems.add(orderItemsArray.getJSONObject(i).toOrderItem())

            val expenses = mutableListOf<Expense>()
            for (i in 0 until expensesArray.length()) expenses.add(expensesArray.getJSONObject(i).toExpense())

            val promos = mutableListOf<Promo>()
            for (i in 0 until promosArray.length()) promos.add(promosArray.getJSONObject(i).toPromo())

            runBlocking {
                db.openHelper.writableDatabase.let { rawDb ->
                    // Delete only the items that are no longer in the synced list
                    val userIds = users.map { it.id }.joinToString(",")
                    if (userIds.isNotEmpty()) rawDb.execSQL("DELETE FROM users WHERE id NOT IN ($userIds)") else rawDb.execSQL("DELETE FROM users")

                    val categoryIds = categories.map { it.id }.joinToString(",")
                    if (categoryIds.isNotEmpty()) rawDb.execSQL("DELETE FROM categories WHERE id NOT IN ($categoryIds)") else rawDb.execSQL("DELETE FROM categories")

                    val menuIds = menuItems.map { it.id }.joinToString(",")
                    if (menuIds.isNotEmpty()) rawDb.execSQL("DELETE FROM menu_items WHERE id NOT IN ($menuIds)") else rawDb.execSQL("DELETE FROM menu_items")

                    val orderIds = orders.map { it.id }.joinToString(",")
                    if (orderIds.isNotEmpty()) rawDb.execSQL("DELETE FROM orders WHERE id NOT IN ($orderIds)") else rawDb.execSQL("DELETE FROM orders")

                    val orderItemIds = orderItems.map { it.id }.joinToString(",")
                    if (orderItemIds.isNotEmpty()) rawDb.execSQL("DELETE FROM order_items WHERE id NOT IN ($orderItemIds)") else rawDb.execSQL("DELETE FROM order_items")

                    val expenseIds = expenses.map { it.id }.joinToString(",")
                    if (expenseIds.isNotEmpty()) rawDb.execSQL("DELETE FROM expenses WHERE id NOT IN ($expenseIds)") else rawDb.execSQL("DELETE FROM expenses")

                    val promoIds = promos.map { it.id }.joinToString(",")
                    if (promoIds.isNotEmpty()) rawDb.execSQL("DELETE FROM promos WHERE id NOT IN ($promoIds)") else rawDb.execSQL("DELETE FROM promos")
                }

                // Perform update or insert (upsert) on items.
                // Room's OnConflictStrategy.REPLACE will replace changed fields and insert new rows.
                // Existing, unchanged records remain intact, preserving UI layout, scroll state, and preventing flicker.
                for (u in users) db.userDao().insertUser(u)
                for (c in categories) db.categoryDao().insertCategory(c)
                for (m in menuItems) db.menuItemDao().insertMenuItem(m)
                for (o in orders) db.orderDao().insertOrder(o)
                for (oi in orderItems) db.orderDao().insertOrderItem(oi)
                for (e in expenses) db.expenseDao().insertExpense(e)
                for (p in promos) db.promoDao().insertPromo(p)
                
                lastAppliedJsonHash = hash
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error saving synced data to local database", e)
        }
    }


    // ==========================================
    // CLIENT NETWORK MUTATION ENDPOINTS (DIRECT DISPATCH)
    // ==========================================
    suspend fun registerUserOnServer(user: User): User? = withContext(Dispatchers.IO) {
        if (_syncMode.value == SyncMode.CLOUD) {
            return@withContext registerUserOnCloud(user)
        }
        if (_syncMode.value != SyncMode.CLIENT) return@withContext null
        try {
            val ip = _clientTargetIp.value
            val url = "http://$ip:$PORT/api/register_user"
            val body = user.toJSONObject().toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder().url(url).post(body).build()

            okHttpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val respStr = response.body?.string() ?: ""
                    return@withContext JSONObject(respStr).toUser()
                } else if (response.code == 400) {
                    val respStr = response.body?.string() ?: ""
                    val error = JSONObject(respStr).optString("error", "Username/Email sudah terdaftar!")
                    throw IOException(error)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network registration error", e)
            throw e
        }
        return@withContext null
    }

    private suspend fun registerUserOnCloud(user: User): User? = withContext(Dispatchers.IO) {
        try {
            val cleanCode = _cloudSyncCode.value.trim().replace("[^a-zA-Z0-9_]".toRegex(), "").lowercase()
            val binId = resolveCloudBinId(cleanCode, false) ?: return@withContext null
            val url = "$EXTENDSCLASS_BASE_URL/$binId"

            var responseJsonStr = ""
            val getRequest = Request.Builder().url(url).build()
            okHttpClient.newCall(getRequest).execute().use { response ->
                if (response.isSuccessful) {
                    responseJsonStr = response.body?.string() ?: ""
                }
            }

            val root = if (responseJsonStr.isNotBlank() && responseJsonStr != "null" && responseJsonStr.startsWith("{")) {
                JSONObject(responseJsonStr)
            } else {
                JSONObject().apply {
                    put("users", JSONArray())
                    put("categories", JSONArray())
                    put("menu_items", JSONArray())
                    put("orders", JSONArray())
                    put("order_items", JSONArray())
                    put("expenses", JSONArray())
                    put("promos", JSONArray())
                }
            }

            val usersArray = root.getJSONArray("users")
            // Check conflicts
            for (i in 0 until usersArray.length()) {
                val u = usersArray.getJSONObject(i).toUser()
                if (u.username.lowercase() == user.username.lowercase()) {
                    throw IOException("Username sudah terdaftar di Cloud!")
                }
                if (u.email.lowercase() == user.email.lowercase()) {
                    throw IOException("Email sudah terdaftar di Cloud!")
                }
            }

            val nextId = usersArray.length() + 101
            val createdUser = user.copy(id = nextId)
            usersArray.put(createdUser.toJSONObject())

            val body = root.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val putRequest = Request.Builder().url(url).put(body).build()
            okHttpClient.newCall(putRequest).execute().use { response ->
                if (response.isSuccessful) {
                    return@withContext createdUser
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Cloud registration error", e)
            throw e
        }
        return@withContext null
    }

    suspend fun updateUserOnServer(user: User): Boolean = withContext(Dispatchers.IO) {
        if (_syncMode.value == SyncMode.CLOUD) {
            return@withContext updateUserOnCloud(user)
        }
        if (_syncMode.value != SyncMode.CLIENT) return@withContext false
        try {
            val ip = _clientTargetIp.value
            val url = "http://$ip:$PORT/api/update_user"
            val body = user.toJSONObject().toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder().url(url).post(body).build()

            okHttpClient.newCall(request).execute().use { response ->
                return@withContext response.isSuccessful
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network user update error", e)
        }
        return@withContext false
    }

    private suspend fun updateUserOnCloud(user: User): Boolean = withContext(Dispatchers.IO) {
        try {
            val cleanCode = _cloudSyncCode.value.trim().replace("[^a-zA-Z0-9_]".toRegex(), "").lowercase()
            val binId = resolveCloudBinId(cleanCode, false) ?: return@withContext false
            val url = "$EXTENDSCLASS_BASE_URL/$binId"

            var responseJsonStr = ""
            val getRequest = Request.Builder().url(url).build()
            okHttpClient.newCall(getRequest).execute().use { response ->
                if (response.isSuccessful) {
                    responseJsonStr = response.body?.string() ?: ""
                }
            }

            if (responseJsonStr.isNotBlank() && responseJsonStr != "null" && responseJsonStr.startsWith("{")) {
                val root = JSONObject(responseJsonStr)
                val usersArray = root.getJSONArray("users")
                var updated = false
                for (i in 0 until usersArray.length()) {
                    val u = usersArray.getJSONObject(i).toUser()
                    if (u.id == user.id) {
                        usersArray.put(i, user.toJSONObject())
                        updated = true
                        break
                    }
                }
                if (!updated) {
                    usersArray.put(user.toJSONObject())
                }

                val body = root.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
                val putRequest = Request.Builder().url(url).put(body).build()
                okHttpClient.newCall(putRequest).execute().use { response ->
                    return@withContext response.isSuccessful
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Cloud update user error", e)
        }
        return@withContext false
    }

    suspend fun placeOrderOnServer(order: Order, items: List<OrderItem>): Int = withContext(Dispatchers.IO) {
        if (_syncMode.value == SyncMode.CLOUD) {
            return@withContext placeOrderOnCloud(order, items)
        }
        if (_syncMode.value != SyncMode.CLIENT) return@withContext -1
        try {
            val ip = _clientTargetIp.value
            val url = "http://$ip:$PORT/api/place_order"

            val root = JSONObject()
            root.put("order", order.toJSONObject())
            root.put("items", JSONArray(items.map { it.toJSONObject() }))

            val body = root.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder().url(url).post(body).build()

            okHttpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val respStr = response.body?.string() ?: ""
                    return@withContext JSONObject(respStr).getInt("id")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network place order error", e)
        }
        return@withContext -1
    }

    private suspend fun placeOrderOnCloud(order: Order, items: List<OrderItem>): Int = withContext(Dispatchers.IO) {
        try {
            val cleanCode = _cloudSyncCode.value.trim().replace("[^a-zA-Z0-9_]".toRegex(), "").lowercase()
            val binId = resolveCloudBinId(cleanCode, false) ?: return@withContext -1
            val url = "$EXTENDSCLASS_BASE_URL/$binId"

            var responseJsonStr = ""
            val getRequest = Request.Builder().url(url).build()
            okHttpClient.newCall(getRequest).execute().use { response ->
                if (response.isSuccessful) {
                    responseJsonStr = response.body?.string() ?: ""
                }
            }

            if (responseJsonStr.isNotBlank() && responseJsonStr != "null" && responseJsonStr.startsWith("{")) {
                val root = JSONObject(responseJsonStr)
                val ordersArray = root.optJSONArray("orders") ?: JSONArray().also { root.put("orders", it) }
                val orderItemsArray = root.optJSONArray("order_items") ?: JSONArray().also { root.put("order_items", it) }

                // Generate highly unique positive Int ID to prevent collisions
                val generatedId = ((System.currentTimeMillis() % 10000000).toInt().coerceAtLeast(1) + (100..999).random())
                val newOrder = order.copy(id = generatedId)
                
                ordersArray.put(newOrder.toJSONObject())
                val baseItemId = ((System.currentTimeMillis() % 10000000).toInt().coerceAtLeast(1) + (1000..9999).random())
                for ((index, item) in items.withIndex()) {
                    val newItem = item.copy(id = baseItemId + index, orderId = generatedId)
                    orderItemsArray.put(newItem.toJSONObject())
                }

                val body = root.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
                val putRequest = Request.Builder().url(url).put(body).build()
                okHttpClient.newCall(putRequest).execute().use { response ->
                    if (response.isSuccessful) {
                        return@withContext generatedId
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Cloud place order error", e)
        }
        return@withContext -1
    }

    suspend fun updateOrderStatusOnServer(orderId: Int, status: String): Boolean = withContext(Dispatchers.IO) {
        if (_syncMode.value == SyncMode.CLOUD) {
            return@withContext updateOrderStatusOnCloud(orderId, status)
        }
        if (_syncMode.value != SyncMode.CLIENT) return@withContext false
        try {
            val ip = _clientTargetIp.value
            val url = "http://$ip:$PORT/api/update_order_status"

            val bodyObj = JSONObject().put("orderId", orderId).put("status", status)
            val body = bodyObj.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder().url(url).post(body).build()

            okHttpClient.newCall(request).execute().use { response ->
                return@withContext response.isSuccessful
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network status update error", e)
        }
        return@withContext false
    }

    private suspend fun updateOrderStatusOnCloud(orderId: Int, status: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val cleanCode = _cloudSyncCode.value.trim().replace("[^a-zA-Z0-9_]".toRegex(), "").lowercase()
            val binId = resolveCloudBinId(cleanCode, false) ?: return@withContext false
            val url = "$EXTENDSCLASS_BASE_URL/$binId"

            var responseJsonStr = ""
            val getRequest = Request.Builder().url(url).build()
            okHttpClient.newCall(getRequest).execute().use { response ->
                if (response.isSuccessful) {
                    responseJsonStr = response.body?.string() ?: ""
                }
            }

            if (responseJsonStr.isNotBlank() && responseJsonStr != "null" && responseJsonStr.startsWith("{")) {
                val root = JSONObject(responseJsonStr)
                val ordersArray = root.getJSONArray("orders")
                var orderFound = false
                
                for (i in 0 until ordersArray.length()) {
                    val orderObj = ordersArray.getJSONObject(i)
                    if (orderObj.optInt("id") == orderId) {
                        val order = orderObj.toOrder()
                        val updatedOrder = order.copy(status = status)
                        ordersArray.put(i, updatedOrder.toJSONObject())
                        orderFound = true
                        break
                    }
                }

                if (orderFound) {
                    val body = root.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
                    val putRequest = Request.Builder().url(url).put(body).build()
                    okHttpClient.newCall(putRequest).execute().use { response ->
                        return@withContext response.isSuccessful
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Cloud order status update error", e)
        }
        return@withContext false
    }
}

// Extension Conversions
fun User.toJSONObject(): JSONObject = JSONObject().apply {
    put("id", id)
    put("nama", nama)
    put("username", username)
    put("email", email)
    put("password", password)
    put("role", role)
    put("noHp", noHp)
    put("alamat", alamat)
    put("foto", foto)
}

fun JSONObject.toUser(): User = User(
    id = optInt("id", 0),
    nama = optString("nama", ""),
    username = optString("username", ""),
    email = optString("email", ""),
    password = optString("password", ""),
    role = optString("role", "PELANGGAN"),
    noHp = optString("noHp", ""),
    alamat = optString("alamat", ""),
    foto = optString("foto", "")
)

fun Category.toJSONObject(): JSONObject = JSONObject().apply {
    put("id", id)
    put("nama", nama)
}

fun JSONObject.toCategory(): Category = Category(
    id = optInt("id", 0),
    nama = optString("nama", "")
)

fun MenuItem.toJSONObject(): JSONObject = JSONObject().apply {
    put("id", id)
    put("kategoriId", kategoriId)
    put("nama", nama)
    put("harga", harga)
    put("stok", stok)
    put("foto", foto)
    put("deskripsi", deskripsi)
    put("rating", rating)
    put("status", status)
}

fun JSONObject.toMenuItem(): MenuItem = MenuItem(
    id = optInt("id", 0),
    kategoriId = optInt("kategoriId", 0),
    nama = optString("nama", ""),
    harga = optDouble("harga", 0.0),
    stok = optInt("stok", 0),
    foto = optString("foto", ""),
    deskripsi = optString("deskripsi", ""),
    rating = optDouble("rating", 0.0),
    status = optString("status", "TERSEDIA")
)

fun Order.toJSONObject(): JSONObject = JSONObject().apply {
    put("id", id)
    put("invoice", invoice)
    put("userId", userId)
    put("tanggal", tanggal)
    put("total", total)
    put("ongkir", ongkir)
    put("diskon", diskon)
    put("status", status)
    put("pembayaran", pembayaran)
    put("nama", nama)
    put("noHp", noHp)
    put("alamat", alamat)
    put("deliveryMethod", deliveryMethod)
}

fun JSONObject.toOrder(): Order = Order(
    id = optInt("id", 0),
    invoice = optString("invoice", ""),
    userId = optInt("userId", 0),
    tanggal = optLong("tanggal", System.currentTimeMillis()),
    total = optDouble("total", 0.0),
    ongkir = optDouble("ongkir", 0.0),
    diskon = optDouble("diskon", 0.0),
    status = optString("status", "MENUNGGU"),
    pembayaran = optString("pembayaran", "COD"),
    nama = optString("nama", ""),
    noHp = optString("noHp", ""),
    alamat = optString("alamat", ""),
    deliveryMethod = optString("deliveryMethod", "AMBIL_SENDIRI")
)

fun OrderItem.toJSONObject(): JSONObject = JSONObject().apply {
    put("id", id)
    put("orderId", orderId)
    put("menuId", menuId)
    put("namaMenu", namaMenu)
    put("qty", qty)
    put("harga", harga)
    put("sambal", sambal)
    put("levelPedas", levelPedas)
    put("extra", extra)
    put("catatan", catatan)
}

fun JSONObject.toOrderItem(): OrderItem = OrderItem(
    id = optInt("id", 0),
    orderId = optInt("orderId", 0),
    menuId = optInt("menuId", 0),
    namaMenu = optString("namaMenu", ""),
    qty = optInt("qty", 1),
    harga = optDouble("harga", 0.0),
    sambal = optString("sambal", ""),
    levelPedas = optInt("levelPedas", 0),
    extra = optString("extra", ""),
    catatan = optString("catatan", "")
)

fun Expense.toJSONObject(): JSONObject = JSONObject().apply {
    put("id", id)
    put("nama", nama)
    put("nominal", nominal)
    put("tanggal", tanggal)
}

fun JSONObject.toExpense(): Expense = Expense(
    id = optInt("id", 0),
    nama = optString("nama", ""),
    nominal = optDouble("nominal", 0.0),
    tanggal = optLong("tanggal", System.currentTimeMillis())
)

fun Promo.toJSONObject(): JSONObject = JSONObject().apply {
    put("id", id)
    put("nama", nama)
    put("diskon", diskon)
    put("tipe", tipe)
    put("tanggalMulai", tanggalMulai)
    put("tanggalSelesai", tanggalSelesai)
}

fun JSONObject.toPromo(): Promo = Promo(
    id = optInt("id", 0),
    nama = optString("nama", ""),
    diskon = optDouble("diskon", 0.0),
    tipe = optString("tipe", "VOUCHER"),
    tanggalMulai = optLong("tanggalMulai", 0L),
    tanggalSelesai = optLong("tanggalSelesai", 0L)
)

fun Notification.toJSONObject(): JSONObject = JSONObject().apply {
    put("id", id)
    put("userId", userId)
    put("judul", judul)
    put("isi", isi)
    put("status", status)
    put("tanggal", tanggal)
}

fun JSONObject.toNotification(): Notification = Notification(
    id = optInt("id", 0),
    userId = optInt("userId", 0),
    judul = optString("judul", ""),
    isi = optString("isi", ""),
    status = optString("status", "UNREAD"),
    tanggal = optLong("tanggal", System.currentTimeMillis())
)
