package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object SupabaseManager {
    private const val TAG = "SupabaseManager"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun resolveUrl(): String {
        return try {
            val url = com.example.BuildConfig.SUPABASE_URL
            if (url.isNotBlank() && !url.contains("your-project-id") && !url.contains("xxxx")) {
                url.trim()
            } else {
                val nextUrl = com.example.BuildConfig.NEXT_PUBLIC_SUPABASE_URL
                if (nextUrl.isNotBlank() && !nextUrl.contains("your-project-id") && !nextUrl.contains("xxxx")) {
                    nextUrl.trim()
                } else {
                    ""
                }
            }
        } catch (e: Exception) {
            ""
        }
    }

    private fun resolveKey(): String {
        return try {
            val key = com.example.BuildConfig.SUPABASE_KEY
            if (key.isNotBlank() && !key.contains("your-supabase-anon-key")) {
                key.trim()
            } else {
                val nextKey = com.example.BuildConfig.NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY
                if (nextKey.isNotBlank() && !nextKey.contains("your-supabase-anon-key")) {
                    nextKey.trim()
                } else {
                    ""
                }
            }
        } catch (e: Exception) {
            ""
        }
    }

    fun isConfigured(): Boolean {
        val url = resolveUrl()
        val key = resolveKey()
        return url.isNotBlank() && key.isNotBlank()
    }

    private fun getBaseUrl(): String {
        val url = resolveUrl()
        return if (url.endsWith("/")) url.substring(0, url.length - 1) else url
    }

    private fun getKey(): String {
        return resolveKey()
    }

    // Generic GET Table
    suspend fun fetchTable(tableName: String): JSONArray = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext JSONArray()
        
        val url = "${getBaseUrl()}/rest/v1/$tableName?select=*"
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", getKey())
            .addHeader("Authorization", "Bearer ${getKey()}")
            .build()

        try {
            okHttpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val jsonStr = response.body?.string() ?: "[]"
                    return@withContext JSONArray(jsonStr)
                } else {
                    Log.e(TAG, "Error fetching $tableName: ${response.code} - ${response.message}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network exception fetching $tableName", e)
        }
        return@withContext JSONArray()
    }

    // Generic INSERT Row (Returns the inserted object with generated ID)
    suspend fun insertRow(tableName: String, json: JSONObject): JSONObject? = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext null

        val url = "${getBaseUrl()}/rest/v1/$tableName"
        
        // Prepare clean payload (Remove "id" key if 0 so Postgres serial handles autoincrement)
        val payload = JSONObject(json.toString())
        if (payload.optInt("id", 0) == 0) {
            payload.remove("id")
        }

        val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(body)
            .addHeader("apikey", getKey())
            .addHeader("Authorization", "Bearer ${getKey()}")
            .addHeader("Prefer", "return=representation")
            .build()

        try {
            okHttpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val jsonStr = response.body?.string() ?: "[]"
                    val array = JSONArray(jsonStr)
                    if (array.length() > 0) {
                        return@withContext array.getJSONObject(0)
                    }
                } else {
                    Log.e(TAG, "Error inserting into $tableName: ${response.code} - ${response.body?.string()}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network exception inserting into $tableName", e)
        }
        return@withContext null
    }

    // Generic UPDATE Row
    suspend fun updateRow(tableName: String, id: Any, json: JSONObject): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false

        val url = "${getBaseUrl()}/rest/v1/$tableName?id=eq.$id"
        val body = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url(url)
            .patch(body)
            .addHeader("apikey", getKey())
            .addHeader("Authorization", "Bearer ${getKey()}")
            .build()

        try {
            okHttpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    return@withContext true
                } else {
                    Log.e(TAG, "Error updating $tableName id $id: ${response.code} - ${response.body?.string()}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network exception updating $tableName", e)
        }
        return@withContext false
    }

    // Generic DELETE Row
    suspend fun deleteRow(tableName: String, id: Any): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false

        val url = "${getBaseUrl()}/rest/v1/$tableName?id=eq.$id"
        val request = Request.Builder()
            .url(url)
            .delete()
            .addHeader("apikey", getKey())
            .addHeader("Authorization", "Bearer ${getKey()}")
            .build()

        try {
            okHttpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    return@withContext true
                } else {
                    Log.e(TAG, "Error deleting from $tableName id $id: ${response.code} - ${response.body?.string()}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network exception deleting from $tableName", e)
        }
        return@withContext false
    }

    // Delete with custom query filter
    suspend fun deleteWithQuery(tableName: String, query: String): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false

        val url = "${getBaseUrl()}/rest/v1/$tableName?$query"
        val request = Request.Builder()
            .url(url)
            .delete()
            .addHeader("apikey", getKey())
            .addHeader("Authorization", "Bearer ${getKey()}")
            .build()

        try {
            okHttpClient.newCall(request).execute().use { response ->
                return@withContext response.isSuccessful
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network exception deleting with query on $tableName", e)
        }
        return@withContext false
    }

    // Bidirectional/Initial synchronization from Supabase to local Room database
    suspend fun syncFromSupabase(db: AppDatabase): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false

        try {
            Log.d(TAG, "Starting synchronization from Supabase...")

            // 1. Sync Categories
            val categoriesArray = fetchTable("categories")
            if (categoriesArray.length() > 0) {
                for (i in 0 until categoriesArray.length()) {
                    db.categoryDao().insertCategory(categoriesArray.getJSONObject(i).toCategory())
                }
            }

            // 2. Sync Menu Items
            val menuArray = fetchTable("menu_items")
            if (menuArray.length() > 0) {
                for (i in 0 until menuArray.length()) {
                    db.menuItemDao().insertMenuItem(menuArray.getJSONObject(i).toMenuItem())
                }
            }

            // 3. Sync Users
            val usersArray = fetchTable("users")
            if (usersArray.length() > 0) {
                for (i in 0 until usersArray.length()) {
                    db.userDao().insertUser(usersArray.getJSONObject(i).toUser())
                }
            }

            // 4. Sync Cart Items
            val cartArray = fetchTable("cart_items")
            if (cartArray.length() > 0) {
                for (i in 0 until cartArray.length()) {
                    db.cartDao().insertCartItem(cartArray.getJSONObject(i).toCartItem())
                }
            }

            // 5. Sync Orders
            val ordersArray = fetchTable("orders")
            if (ordersArray.length() > 0) {
                for (i in 0 until ordersArray.length()) {
                    db.orderDao().insertOrder(ordersArray.getJSONObject(i).toOrder())
                }
            }

            // 6. Sync Order Items
            val orderItemsArray = fetchTable("order_items")
            if (orderItemsArray.length() > 0) {
                for (i in 0 until orderItemsArray.length()) {
                    db.orderDao().insertOrderItem(orderItemsArray.getJSONObject(i).toOrderItem())
                }
            }

            // 7. Sync Promos
            val promosArray = fetchTable("promos")
            if (promosArray.length() > 0) {
                for (i in 0 until promosArray.length()) {
                    db.promoDao().insertPromo(promosArray.getJSONObject(i).toPromo())
                }
            }

            // 8. Sync Expenses
            val expensesArray = fetchTable("expenses")
            if (expensesArray.length() > 0) {
                for (i in 0 until expensesArray.length()) {
                    db.expenseDao().insertExpense(expensesArray.getJSONObject(i).toExpense())
                }
            }

            // 9. Sync Notifications
            val notifArray = fetchTable("notifications")
            if (notifArray.length() > 0) {
                for (i in 0 until notifArray.length()) {
                    db.notificationDao().insertNotification(notifArray.getJSONObject(i).toNotification())
                }
            }

            Log.d(TAG, "Supabase synchronization completed successfully.")
            return@withContext true
        } catch (e: Exception) {
            Log.e(TAG, "Error during Supabase synchronization", e)
        }
        return@withContext false
    }

    // Force upload / export of all local Room tables to Supabase
    suspend fun exportToSupabase(db: AppDatabase): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false

        try {
            Log.d(TAG, "Starting export to Supabase...")
            
            // 1. Delete all existing data in Supabase tables (respecting foreign key order)
            val tablesToDelete = listOf(
                "order_items", "orders", "cart_items", "menu_items", "categories", 
                "users", "promos", "expenses", "notifications"
            )
            for (table in tablesToDelete) {
                // Delete everything where id >= 0
                val deleted = deleteWithQuery(table, "id=gte.0")
                if (!deleted) {
                    Log.w(TAG, "Could not delete all rows from $table or table is empty")
                }
            }

            // 2. Fetch local data from Room Flow using .first()
            val localUsers = db.userDao().getAllUsers().first()
            val localCategories = db.categoryDao().getAllCategories().first()
            val localMenuItems = db.menuItemDao().getAllMenuItems().first()
            val localCartItems = db.cartDao().getAllCartItems().first()
            val localOrders = db.orderDao().getAllOrders().first()
            val localOrderItems = db.orderDao().getAllOrderItems().first()
            val localPromos = db.promoDao().getAllPromos().first()
            val localExpenses = db.expenseDao().getAllExpenses().first()
            val localNotifications = db.notificationDao().getAllNotifications().first()

            // 3. Upload users
            for (user in localUsers) {
                insertRow("users", user.toJSONObject())
            }

            // 4. Upload categories
            for (category in localCategories) {
                insertRow("categories", category.toJSONObject())
            }

            // 5. Upload menu items
            for (item in localMenuItems) {
                insertRow("menu_items", item.toJSONObject())
            }

            // 6. Upload orders
            for (order in localOrders) {
                insertRow("orders", order.toJSONObject())
            }

            // 7. Upload order items
            for (item in localOrderItems) {
                insertRow("order_items", item.toJSONObject())
            }

            // 8. Upload cart items
            for (item in localCartItems) {
                insertRow("cart_items", item.toJSONObject())
            }

            // 9. Upload promos
            for (promo in localPromos) {
                insertRow("promos", promo.toJSONObject())
            }

            // 10. Upload expenses
            for (expense in localExpenses) {
                insertRow("expenses", expense.toJSONObject())
            }

            // 11. Upload notifications
            for (notification in localNotifications) {
                insertRow("notifications", notification.toJSONObject())
            }

            Log.d(TAG, "Supabase export completed successfully.")
            return@withContext true
        } catch (e: Exception) {
            Log.e(TAG, "Error during Supabase export", e)
        }
        return@withContext false
    }
}

// CartItem specific JSON conversions
fun CartItem.toJSONObject(): JSONObject = JSONObject().apply {
    put("id", id)
    put("userId", userId)
    put("menuId", menuId)
    put("qty", qty)
    put("harga", harga)
    put("sambal", sambal)
    put("levelPedas", levelPedas)
    put("extra", extra)
    put("catatan", catatan)
}

fun JSONObject.toCartItem(): CartItem = CartItem(
    id = optInt("id", 0),
    userId = optInt("userId", 0),
    menuId = optInt("menuId", 0),
    qty = optInt("qty", 1),
    harga = optDouble("harga", 0.0),
    sambal = optString("sambal", ""),
    levelPedas = optInt("levelPedas", 0),
    extra = optString("extra", ""),
    catatan = optString("catatan", "")
)
