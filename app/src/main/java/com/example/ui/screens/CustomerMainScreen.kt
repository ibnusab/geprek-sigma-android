package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.GeprekViewModel
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerMainScreen(
    viewModel: GeprekViewModel,
    onNavigateToProductDetail: (Int) -> Unit,
    onNavigateToTracking: (Int) -> Unit,
    onLogout: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0: Home, 1: Cart, 2: Orders, 3: Profile
    val user by viewModel.currentUser.collectAsState()

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceWhite,
                tonalElevation = 8.dp,
                modifier = Modifier.navigationBarsPadding()
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.Home, contentDescription = "Home") },
                    label = { Text("Home") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = RedGeprek,
                        selectedTextColor = RedGeprek,
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray,
                        indicatorColor = RedGeprek.copy(alpha = 0.15f)
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        val cartItems by viewModel.activeCartItems.collectAsState()
                        BadgedBox(badge = {
                            if (cartItems.isNotEmpty()) {
                                Badge(containerColor = RedGeprek, contentColor = Color.White) {
                                    Text(cartItems.sumOf { it.qty }.toString())
                                }
                            }
                        }) {
                            Icon(Icons.Rounded.ShoppingCart, contentDescription = "Keranjang")
                        }
                    },
                    label = { Text("Keranjang") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = RedGeprek,
                        selectedTextColor = RedGeprek,
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray,
                        indicatorColor = RedGeprek.copy(alpha = 0.15f)
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = "Pesanan") },
                    label = { Text("Pesanan") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = RedGeprek,
                        selectedTextColor = RedGeprek,
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray,
                        indicatorColor = RedGeprek.copy(alpha = 0.15f)
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Rounded.Person, contentDescription = "Profil") },
                    label = { Text("Profil") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = RedGeprek,
                        selectedTextColor = RedGeprek,
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray,
                        indicatorColor = RedGeprek.copy(alpha = 0.15f)
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(BackgroundLight)
        ) {
            when (selectedTab) {
                0 -> CustomerHomeScreen(viewModel, onNavigateToProductDetail)
                1 -> CustomerCartScreen(viewModel, onCheckoutSuccess = { order ->
                    selectedTab = 2 // Move to tracking/receipt list
                    onNavigateToTracking(order.id)
                })
                2 -> CustomerOrdersScreen(viewModel, onNavigateToTracking)
                3 -> CustomerProfileScreen(viewModel, onLogout)
            }
        }
    }
}

@Composable
fun CustomerHomeScreen(
    viewModel: GeprekViewModel,
    onNavigateToProductDetail: (Int) -> Unit
) {
    val user by viewModel.currentUser.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val filteredMenuItems by viewModel.filteredMenuItems.collectAsState()
    val selectedCatId by viewModel.selectedCategoryId.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val promos by viewModel.allPromos.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. Header Section
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(RedGeprek, Color(0xFF9E1B1B))
                        ),
                        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
                    )
                    .padding(horizontal = 24.dp, vertical = 28.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Halo, ${user?.nama ?: "Ibnu"}",
                                color = YellowSigma,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = user?.alamat?.takeIf { it.isNotEmpty() } ?: "Atur alamat pengiriman",
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.width(220.dp)
                                )
                            }
                        }

                        // Notification Badge
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Notifikasi",
                                tint = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("Mau makan Ayam Geprek apa hari ini?", color = Color.Gray) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = RedGeprek) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceWhite, RoundedCornerShape(16.dp))
                            .testTag("home_search_input"),
                        shape = RoundedCornerShape(16.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = SurfaceWhite,
                            unfocusedContainerColor = SurfaceWhite,
                            disabledContainerColor = SurfaceWhite,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                }
            }
        }

        // 2. Promotion Banners
        item {
            Column(modifier = Modifier.padding(top = 24.dp)) {
                Text(
                    text = "Promo Spesial Sigma 🎁",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(promos) { promo ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = RedGeprek),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .width(280.dp)
                                .height(120.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = promo.nama,
                                        color = YellowSigma,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = "Diskon Rp ${formatRupiah(promo.diskon)}",
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "S&K Berlaku • Tipe: ${promo.tipe}",
                                        color = Color.White.copy(alpha = 0.8f),
                                        fontSize = 11.sp
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ConfirmationNumber,
                                    contentDescription = null,
                                    tint = YellowSigma,
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Category Selector
        item {
            Column(modifier = Modifier.padding(vertical = 12.dp)) {
                Text(
                    text = "Kategori Menu",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedCatId == null,
                            onClick = { viewModel.selectCategory(null) },
                            label = { Text("Semua") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RedGeprek,
                                selectedLabelColor = Color.White
                            )
                        )
                    }

                    items(categories) { category ->
                        FilterChip(
                            selected = selectedCatId == category.id,
                            onClick = { viewModel.selectCategory(category.id) },
                            label = { Text(category.nama) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RedGeprek,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        // 4. Products List
        if (filteredMenuItems.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SearchOff,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Menu tidak ditemukan!",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Cobalah mencari nama makanan yang lain",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            items(filteredMenuItems) { menu ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                        .clickable { onNavigateToProductDetail(menu.id) }
                        .testTag("food_card_${menu.id}"),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Food Image representation Box
                        Box(
                            modifier = Modifier
                                .size(90.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(RedGeprek.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (menu.foto.isNotEmpty() && (menu.foto.startsWith("/") || menu.foto.startsWith("file:") || menu.foto.startsWith("content:"))) {
                                androidx.compose.foundation.Image(
                                    painter = coil.compose.rememberAsyncImagePainter(
                                        model = if (menu.foto.startsWith("/")) java.io.File(menu.foto) else menu.foto
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                            } else {
                                // Draw a beautiful custom placeholder icon inside food card
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = if (menu.kategoriId == 4) Icons.Rounded.LocalCafe else Icons.Rounded.Restaurant,
                                        contentDescription = null,
                                        tint = RedGeprek,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "GEPREK",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RedGeprek
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = menu.nama,
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = menu.deskripsi,
                                color = TextSecondary,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Rp ${formatRupiah(menu.harga)}",
                                    color = RedGeprek,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(YellowSigma.copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = Color(0xFFF57F17),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = menu.rating.toString(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFF57F17)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    viewModel: GeprekViewModel,
    productId: Int,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val menu by viewModel.getMenuItemById(productId).collectAsState(initial = null)
    var quantity by remember { mutableStateOf(1) }
    var selectedSambal by remember { mutableStateOf("Sambal Original") }
    var selectedLevel by remember { mutableStateOf(3) }
    var noteText by remember { mutableStateOf("") }

    val extraList = listOf(
        ExtraOption("Nasi", 3000.0),
        ExtraOption("Telur", 4000.0),
        ExtraOption("Keju", 4000.0),
        ExtraOption("Kol Goreng", 2000.0),
        ExtraOption("Timun", 1000.0),
        ExtraOption("Es Teh", 5000.0),
        ExtraOption("Air Mineral", 4000.0)
    )
    val chosenExtras = remember { mutableStateListOf<String>() }

    if (menu == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = RedGeprek)
        }
        return
    }

    val basePrice = menu!!.harga
    val extrasPrice = extraList.filter { chosenExtras.contains(it.name) }.sumOf { it.price }
    val totalPrice = (basePrice + extrasPrice) * quantity

    Scaffold(
        topBar = {
            OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = { Text("Detail Menu", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(BackgroundLight)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header Food Poster
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(RedGeprek, Color(0xFFE53935))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (menu!!.foto.isNotEmpty() && (menu!!.foto.startsWith("/") || menu!!.foto.startsWith("file:") || menu!!.foto.startsWith("content:"))) {
                        androidx.compose.foundation.Image(
                            painter = coil.compose.rememberAsyncImagePainter(
                                model = if (menu!!.foto.startsWith("/")) java.io.File(menu!!.foto) else menu!!.foto
                            ),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (menu!!.kategoriId == 4) Icons.Rounded.LocalCafe else Icons.Rounded.Restaurant,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(72.dp)
                             )
                             Spacer(modifier = Modifier.height(12.dp))
                             Text(
                                 text = "Sigma Food Experience 🔥",
                                 color = YellowSigma,
                                 fontWeight = FontWeight.Bold,
                                 fontSize = 18.sp
                             )
                        }
                    }
                }

                // Food Details
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = menu!!.nama,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(YellowSigma.copy(alpha = 0.2f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = Color(0xFFF57F17),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = menu!!.rating.toString(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF57F17)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Rp ${formatRupiah(menu!!.harga)}",
                        color = RedGeprek,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = menu!!.deskripsi,
                        color = TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )

                    Divider(modifier = Modifier.padding(vertical = 20.dp))

                    // 1. Pilih Sambal Options
                    Text(
                        text = "Pilih Sambal 🌶️",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextPrimary
                    )

                    val sambalOptions = listOf("Sambal Original", "Sambal Matah", "Sambal Ijo", "Sambal Bawang")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sambalOptions.forEach { sambal ->
                            val isSelected = selectedSambal == sambal
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) RedGeprek else Color.White)
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) RedGeprek else Color.Gray.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedSambal = sambal }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = sambal.replace("Sambal ", ""),
                                    color = if (isSelected) Color.White else TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // 2. Pilih Level Pedas
                    Text(
                        text = "Level Pedas: Level $selectedLevel",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextPrimary
                    )

                    Slider(
                        value = selectedLevel.toFloat(),
                        onValueChange = { selectedLevel = it.toInt() },
                        valueRange = 0f..5f,
                        steps = 4,
                        colors = SliderDefaults.colors(
                            thumbColor = RedGeprek,
                            activeTrackColor = RedGeprek,
                            inactiveTrackColor = Color.Gray.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        (0..5).forEach { lvl ->
                            Text(
                                text = "Lvl $lvl",
                                fontSize = 11.sp,
                                fontWeight = if (selectedLevel == lvl) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedLevel == lvl) RedGeprek else TextSecondary
                            )
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 20.dp))

                    // 3. Extra Add-ons
                    Text(
                        text = "Tambah Ekstra Luar Biasa (Opsional) ➕",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextPrimary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    extraList.forEach { extra ->
                        val isChecked = chosenExtras.contains(extra.name)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isChecked) chosenExtras.remove(extra.name) else chosenExtras.add(extra.name)
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = {
                                        if (isChecked) chosenExtras.remove(extra.name) else chosenExtras.add(extra.name)
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = RedGeprek)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = extra.name, color = TextPrimary, fontSize = 14.sp)
                            }
                            Text(
                                text = "+Rp ${formatRupiah(extra.price)}",
                                color = RedGeprek,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 20.dp))

                    // 4. Catatan Khusus
                    Text(
                        text = "Catatan Khusus",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextPrimary
                    )

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        placeholder = { Text("Contoh: Tidak pakai kol goreng, sendok plastik.") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Footer Cart Actions
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = "Total Harga", color = TextSecondary, fontSize = 13.sp)
                            Text(
                                text = "Rp ${formatRupiah(totalPrice)}",
                                color = RedGeprek,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        // Qty Controller
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .border(1.dp, Color.LightGray, CircleShape)
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            IconButton(
                                onClick = { if (quantity > 1) quantity-- },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = null, tint = RedGeprek)
                            }
                            Text(
                                text = quantity.toString(),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            IconButton(
                                onClick = { quantity++ },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = RedGeprek)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            viewModel.addToCart(
                                menuItem = menu!!,
                                qty = quantity,
                                sambal = selectedSambal,
                                levelPedas = selectedLevel,
                                extras = chosenExtras.toList(),
                                catatan = noteText
                            ) {
                                Toast.makeText(context, "Masuk keranjang!", Toast.LENGTH_SHORT).show()
                                onNavigateBack()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RedGeprek),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("detail_add_to_cart")
                    ) {
                        Text(
                            text = "Tambah ke Keranjang",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

data class ExtraOption(val name: String, val price: Double)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerCartScreen(
    viewModel: GeprekViewModel,
    onCheckoutSuccess: (Order) -> Unit
) {
    val context = LocalContext.current
    val cartItems by viewModel.activeCartItems.collectAsState()
    val appliedPromo by viewModel.appliedPromo.collectAsState()
    val allPromos by viewModel.allPromos.collectAsState()
    val user by viewModel.currentUser.collectAsState()

    var showPromoDialog by remember { mutableStateOf(false) }
    var promoCodeInput by remember { mutableStateOf("") }
    var showCheckoutSheet by remember { mutableStateOf(false) }

    // Checkout form variables
    var deliveryMethod by remember { mutableStateOf("DIANTAR") } // "DIANTAR" or "AMBIL_SENDIRI"
    var paymentMethod by remember { mutableStateOf("QRIS") } // "QRIS", "TRANSFER", "COD"
    var receiverName by remember { mutableStateOf(user?.nama ?: "") }
    var receiverPhone by remember { mutableStateOf(user?.noHp ?: "") }
    var deliveryAddress by remember { mutableStateOf(user?.alamat ?: "") }

    val subtotal = cartItems.sumOf { it.qty * it.harga }
    val ongkir = if (deliveryMethod == "DIANTAR") 5000.0 else 0.0
    val diskon = appliedPromo?.diskon ?: 0.0
    val grandTotal = (subtotal + ongkir - diskon).coerceAtLeast(0.0)

    if (cartItems.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.RemoveShoppingCart,
                contentDescription = null,
                tint = RedGeprek.copy(alpha = 0.3f),
                modifier = Modifier.size(100.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Keranjang Belanja Kosong",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Pilihlah geprek lezat kesukaan Anda di halaman home dan kustomisasi sambalnya sekarang!",
                color = TextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Main Cart List
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 24.dp),
            contentPadding = PaddingValues(vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Keranjang Belanja 🛒",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            items(cartItems) { item ->
                // Draw single food cart item
                val menu by viewModel.getMenuItemById(item.menuId).collectAsState(initial = null)
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = menu?.nama ?: "Ayam Geprek",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${item.sambal} • Lvl ${item.levelPedas}",
                                    color = RedGeprek,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (item.extra.isNotEmpty()) {
                                    Text(
                                        text = "Ekstra: ${item.extra}",
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                if (item.catatan.isNotEmpty()) {
                                    Text(
                                        text = "Catatan: \"${item.catatan}\"",
                                        color = Color.Gray,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            IconButton(
                                onClick = { viewModel.deleteFromCart(item) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = Color.LightGray)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Rp ${formatRupiah(item.harga * item.qty)}",
                                color = RedGeprek,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .border(1.dp, Color.LightGray, CircleShape)
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                IconButton(
                                    onClick = { viewModel.decreaseCartQty(item) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = null, tint = RedGeprek)
                                }
                                Text(
                                    text = item.qty.toString(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                IconButton(
                                    onClick = { viewModel.increaseCartQty(item) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = RedGeprek)
                                }
                            }
                        }
                    }
                }
            }

            // Coupon Selection
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RedGeprek.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPromoDialog = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null, tint = RedGeprek)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (appliedPromo != null) "Voucher Diterapkan: ${appliedPromo!!.nama}" else "Pakai Voucher Sigma",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (appliedPromo != null) "Potongan Rp ${formatRupiah(appliedPromo!!.diskon)}" else "Gunakan kode promo hemat gila",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        if (appliedPromo != null) {
                            Text(
                                text = "Hapus",
                                color = RedGeprek,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.clickable { viewModel.removePromo() }
                            )
                        } else {
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray)
                        }
                    }
                }
            }

            // Payment / Order summary overview
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "Rincian Pembayaran", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Subtotal Menu", color = TextSecondary, fontSize = 14.sp)
                            Text(text = "Rp ${formatRupiah(subtotal)}", color = TextPrimary, fontSize = 14.sp)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Biaya Pengiriman", color = TextSecondary, fontSize = 14.sp)
                            Text(text = "Rp ${formatRupiah(ongkir)}", color = TextPrimary, fontSize = 14.sp)
                        }
                        if (appliedPromo != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Diskon Voucher", color = GreenSuccess, fontSize = 14.sp)
                                Text(text = "-Rp ${formatRupiah(diskon)}", color = GreenSuccess, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Divider(modifier = Modifier.padding(vertical = 12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Total Pembayaran", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                text = "Rp ${formatRupiah(grandTotal)}",
                                color = RedGeprek,
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp
                            )
                        }
                    }
                }
            }
        }

        // Checkout Trigger Button Footer
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = { showCheckoutSheet = true },
                colors = ButtonDefaults.buttonColors(containerColor = RedGeprek),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .height(56.dp)
                    .testTag("cart_checkout_button")
            ) {
                Text(text = "Lanjut ke Pembayaran", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    // VOUCHER SELECTION DIALOG
    if (showPromoDialog) {
        AlertDialog(
            onDismissRequest = { showPromoDialog = false },
            title = { Text("Pilih Voucher Hemat") },
            text = {
                Column {
                    OutlinedTextField(
                        value = promoCodeInput,
                        onValueChange = { promoCodeInput = it },
                        placeholder = { Text("Masukkan kode voucher") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(text = "Voucher Tersedia:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(
                        modifier = Modifier.height(150.dp)
                    ) {
                        items(allPromos) { promo ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable {
                                        promoCodeInput = promo.nama
                                    },
                                colors = CardDefaults.cardColors(containerColor = BackgroundLight)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = promo.nama, fontWeight = FontWeight.Bold, color = RedGeprek)
                                        Text(text = "Diskon Rp ${formatRupiah(promo.diskon)}", fontSize = 12.sp)
                                    }
                                    Text(text = "Gunakan", color = RedGeprek, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val ok = viewModel.applyPromo(promoCodeInput.trim())
                        if (ok) {
                            Toast.makeText(context, "Voucher berhasil dipasang!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Kode voucher salah!", Toast.LENGTH_SHORT).show()
                        }
                        showPromoDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedGeprek)
                ) {
                    Text("Terapkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPromoDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // CHECKOUT BOTTOM SHEET / EXPANDED FORM
    if (showCheckoutSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCheckoutSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
                    .navigationBarsPadding()
            ) {
                Text(text = "Checkout Pesanan 📋", fontSize = 20.sp, fontWeight = FontWeight.Bold)

                Spacer(modifier = Modifier.height(16.dp))

                // Delivery Mode Selection
                Text(text = "Metode Pengiriman", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { deliveryMethod = "DIANTAR" },
                        border = BorderStroke(if (deliveryMethod == "DIANTAR") 2.dp else 1.dp, if (deliveryMethod == "DIANTAR") RedGeprek else Color.LightGray),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.DeliveryDining, contentDescription = null, tint = RedGeprek)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "Kirim / Diantar", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { deliveryMethod = "AMBIL_SENDIRI" },
                        border = BorderStroke(if (deliveryMethod == "AMBIL_SENDIRI") 2.dp else 1.dp, if (deliveryMethod == "AMBIL_SENDIRI") RedGeprek else Color.LightGray),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Store, contentDescription = null, tint = RedGeprek)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "Ambil Sendiri", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Destination identity fields
                OutlinedTextField(
                    value = receiverName,
                    onValueChange = { receiverName = it },
                    label = { Text("Nama Penerima") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = receiverPhone,
                    onValueChange = { receiverPhone = it },
                    label = { Text("Nomor HP") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (deliveryMethod == "DIANTAR") {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = deliveryAddress,
                        onValueChange = { deliveryAddress = it },
                        label = { Text("Alamat Pengiriman (Ketik / Klik Map)") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(onClick = {
                                deliveryAddress = "Jl. Sigma Rawit No. 99, Blok C, Jakarta"
                            }) {
                                Icon(Icons.Default.Map, contentDescription = "Peta", tint = RedGeprek)
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Payment selector
                Text(text = "Metode Pembayaran", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("QRIS", "TRANSFER", "COD").forEach { pay ->
                        val isSelected = paymentMethod == pay
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) RedGeprek else Color.White)
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) RedGeprek else Color.LightGray,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { paymentMethod = pay }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = pay,
                                color = if (isSelected) Color.White else TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Dynamic Total Indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Grand Total", color = TextSecondary, fontSize = 12.sp)
                        Text(text = "Rp ${formatRupiah(grandTotal)}", fontSize = 18.sp, fontWeight = FontWeight.Black, color = RedGeprek)
                    }

                    Button(
                        onClick = {
                            if (receiverName.isEmpty() || receiverPhone.isEmpty() || (deliveryMethod == "DIANTAR" && deliveryAddress.isEmpty())) {
                                Toast.makeText(context, "Silakan lengkapi formulir!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            viewModel.checkout(
                                deliveryMethod = deliveryMethod,
                                pembayaran = paymentMethod,
                                nama = receiverName,
                                noHp = receiverPhone,
                                alamat = deliveryAddress
                            ) { createdOrder ->
                                showCheckoutSheet = false
                                Toast.makeText(context, "Pesanan Berhasil!", Toast.LENGTH_LONG).show()
                                onCheckoutSuccess(createdOrder)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RedGeprek),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .width(180.dp)
                            .height(50.dp)
                            .testTag("submit_checkout_form")
                    ) {
                        Text(text = "Buat Pesanan", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerOrdersScreen(
    viewModel: GeprekViewModel,
    onNavigateToTracking: (Int) -> Unit
) {
    val user by viewModel.currentUser.collectAsState()
    val allOrders by viewModel.allOrders.collectAsState()
    val userOrders = remember(allOrders, user) {
        allOrders.filter { it.userId == (user?.id ?: 0) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        Text(
            text = "Pesanan Saya 🧾",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier.padding(vertical = 20.dp)
        )

        if (userOrders.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = RedGeprek.copy(alpha = 0.2f),
                    modifier = Modifier.size(80.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = "Belum Ada Transaksi", fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(text = "Mari berbelanja Ayam Geprek lezat sekarang!", color = TextSecondary, fontSize = 13.sp)
            }
            return
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(userOrders) { order ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToTracking(order.id) },
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = order.invoice,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = formatTimestamp(order.tanggal),
                                    fontSize = 11.sp,
                                    color = TextSecondary
                                )
                            }

                            // Order Status pill
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(getOrderStatusColor(order.status).copy(alpha = 0.15f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = order.status,
                                    color = getOrderStatusColor(order.status),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Divider(modifier = Modifier.padding(vertical = 12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${order.deliveryMethod} • Pembayaran: ${order.pembayaran}",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "Total: Rp ${formatRupiah(order.total)}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    color = RedGeprek
                                )
                            }

                            Button(
                                onClick = { onNavigateToTracking(order.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = RedGeprek.copy(alpha = 0.1f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text(
                                    text = "Lacak",
                                    color = RedGeprek,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderTrackingScreen(
    viewModel: GeprekViewModel,
    orderId: Int,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val order by viewModel.getOrderById(orderId).collectAsState(initial = null)
    val items by viewModel.getOrderItemsForOrderFlow(orderId).collectAsState(initial = emptyList())

    var showPaymentUpload by remember { mutableStateOf(false) }

    if (order == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = RedGeprek)
        }
        return
    }

    val currentStatus = order!!.status

    // Timeline steps
    val steps = listOf(
        TrackingStep("Pesanan dibuat", "Pesanan Anda terdaftar di sistem", "MENUNGGU"),
        TrackingStep("Diproses", "Pesanan diverifikasi & dikonfirmasi admin", "DIPROSES"),
        TrackingStep("Sedang dimasak", "Ayam Geprek Sigma sedang dimasak hangat", "DIMASAK"),
        TrackingStep(
            if (order!!.deliveryMethod == "AMBIL_SENDIRI") "Siap Diambil" else "Sedang diantar",
            if (order!!.deliveryMethod == "AMBIL_SENDIRI") "Silakan ambil pesanan Anda" else "Kurir sedang menuju alamat Anda",
            if (order!!.deliveryMethod == "AMBIL_SENDIRI") "SIAP_DIAMBIL" else "DIANTAR"
        ),
        TrackingStep("Pesanan selesai", "Transaksi sukses & selesai", "SELESAI")
    )

    // Find index of current status
    val currentStepIndex = when (currentStatus) {
        "MENUNGGU" -> 0
        "DIPROSES" -> 1
        "DIMASAK" -> 2
        "SIAP_DIAMBIL", "DIANTAR" -> 3
        "SELESAI" -> 4
        "DIBATALKAN" -> -1
        else -> 0
    }

    Scaffold(
        topBar = {
            OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = { Text(order!!.invoice, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .background(BackgroundLight)
                .padding(24.dp)
        ) {
            // 1. Status Overview Header
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Status Pengiriman", color = TextSecondary, fontSize = 13.sp)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(getOrderStatusColor(currentStatus).copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = currentStatus,
                                color = getOrderStatusColor(currentStatus),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (currentStatus == "SELESAI") "Pesanan Anda telah selesai! 🎉" 
                               else "Pesanan Anda sedang dalam proses ${currentStatus.lowercase()}.",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Metode: ${order!!.deliveryMethod} • Pembayaran: ${order!!.pembayaran}",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 2. Timeline Progress Section
            if (currentStatus == "DIBATALKAN") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(text = "Pesanan Dibatalkan", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            Text(text = "Hubungi admin via WhatsApp untuk info lanjut.", fontSize = 12.sp)
                        }
                    }
                }
            } else {
                Text(text = "Progress Timeline", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        steps.forEachIndexed { index, step ->
                            val isCompleted = index <= currentStepIndex
                            val isActive = index == currentStepIndex

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                // Timeline indicator drawing
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(36.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isCompleted) GreenSuccess else Color.LightGray.copy(alpha = 0.5f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isCompleted) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        } else {
                                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(SurfaceWhite))
                                        }
                                    }

                                    if (index < steps.size - 1) {
                                        Box(
                                            modifier = Modifier
                                                .width(2.dp)
                                                .height(40.dp)
                                                .background(
                                                    if (index < currentStepIndex) GreenSuccess else Color.LightGray.copy(alpha = 0.5f)
                                                )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = step.title,
                                        fontSize = 14.sp,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isActive) RedGeprek else if (isCompleted) TextPrimary else TextSecondary
                                    )
                                    Text(
                                        text = step.desc,
                                        fontSize = 12.sp,
                                        color = TextSecondary
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 3. QRIS Upload Proof trigger if payment is pending QRIS or Transfer
            if (currentStatus == "MENUNGGU" && order!!.pembayaran != "COD") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = YellowSigma.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "Menunggu Pembayaran", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(text = "Silakan selesaikan pembayaran via ${order!!.pembayaran} agar admin dapat memproses pesanan.", fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { showPaymentUpload = true },
                            colors = ButtonDefaults.buttonColors(containerColor = RedGeprek),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = "Selesaikan Pembayaran", color = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // 4. Items Summary
            Text(text = "Item Pesanan", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
            Spacer(modifier = Modifier.height(12.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    items.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "${item.qty}x ${item.namaMenu}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(text = "Sambal: ${item.sambal} (Lvl ${item.levelPedas})", fontSize = 12.sp, color = RedGeprek)
                                if (item.extra.isNotEmpty()) {
                                    Text(text = "Ekstra: ${item.extra}", fontSize = 11.sp, color = TextSecondary)
                                }
                            }
                            Text(text = "Rp ${formatRupiah(item.harga * item.qty)}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Ongkos Kirim", color = TextSecondary, fontSize = 13.sp)
                        Text(text = "Rp ${formatRupiah(order!!.ongkir)}", fontSize = 13.sp)
                    }

                    if (order!!.diskon > 0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Diskon Voucher", color = GreenSuccess, fontSize = 13.sp)
                            Text(text = "-Rp ${formatRupiah(order!!.diskon)}", color = GreenSuccess, fontSize = 13.sp)
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Total Bayar", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(text = "Rp ${formatRupiah(order!!.total)}", fontWeight = FontWeight.Black, color = RedGeprek, fontSize = 18.sp)
                    }
                }
            }
        }
    }

    // PAYMENT INSTRUCTIONS / UPLOAD MODAL
    if (showPaymentUpload) {
        AlertDialog(
            onDismissRequest = { showPaymentUpload = false },
            title = { Text("Instruksi Pembayaran") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (order!!.pembayaran == "QRIS") {
                        Text(text = "Silakan Scan QRIS Geprek Sigma:", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        // Let's draw a mock elegant barcode inside canvas! Beautiful and robust!
                        Box(
                            modifier = Modifier
                                .size(160.dp)
                                .align(Alignment.CenterHorizontally)
                                .background(SurfaceWhite)
                                .border(1.dp, Color.Black)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val size = size
                                val boxCount = 10
                                val boxWidth = size.width / boxCount
                                val boxHeight = size.height / boxCount

                                // Draw QR-like pattern
                                for (i in 0 until boxCount) {
                                    for (j in 0 until boxCount) {
                                        if ((i + j) % 2 == 0 || (i == 0 && j == 0) || (i == boxCount-1 && j == 0) || (i == 0 && j == boxCount-1)) {
                                            drawRect(
                                                color = Color.Black,
                                                topLeft = Offset(i * boxWidth, j * boxHeight),
                                                size = androidx.compose.ui.geometry.Size(boxWidth, boxHeight)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "Geprek Sigma QRIS Merchant", fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    } else {
                        Text(text = "Silakan transfer ke nomor rekening:", fontWeight = FontWeight.Bold)
                        Text(text = "BCA 87201923\na/n PT Geprek Sigma Indonesia", color = RedGeprek, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(text = "Unggah Bukti Pembayaran (Simulasi)", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Simulated upload box
                    Card(
                        colors = CardDefaults.cardColors(containerColor = BackgroundLight),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clickable {
                                // Simulate successful photo proof selection
                                Toast
                                    .makeText(context, "Bukti pembayaran terpilih!", Toast.LENGTH_SHORT)
                                    .show()
                            },
                        border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, tint = RedGeprek)
                            Text(text = "Pilih Bukti Foto / Klik Unggah", fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateOrderStatus(order!!, "DIPROSES")
                        Toast.makeText(context, "Bukti dikirim! Admin sedang memverifikasi pembayaran Anda.", Toast.LENGTH_LONG).show()
                        showPaymentUpload = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedGeprek)
                ) {
                    Text("Konfirmasi Bayar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPaymentUpload = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

data class TrackingStep(val title: String, val desc: String, val status: String)

@Composable
fun CustomerProfileScreen(
    viewModel: GeprekViewModel,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val user by viewModel.currentUser.collectAsState()

    var isEditMode by remember { mutableStateOf(false) }
    var namaInput by remember { mutableStateOf(user?.nama ?: "") }
    var noHpInput by remember { mutableStateOf(user?.noHp ?: "") }
    var alamatInput by remember { mutableStateOf(user?.alamat ?: "") }

    val isDarkMode by viewModel.isDarkMode.collectAsState()
    var language by remember { mutableStateOf("Bahasa Indonesia") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text(
            text = "Profil Saya 👤",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier.padding(bottom = 20.dp)
        )

        // User Avatar Summary
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clip(CircleShape)
                        .background(RedGeprek),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = user?.nama?.take(1)?.uppercase() ?: "I",
                        color = Color.White,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = user?.nama ?: "Ibnu",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                Text(
                    text = user?.email ?: "ibnupes90@gmail.com",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Profile Details Form / Editor
        Text(text = "Informasi Kontak", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
        Spacer(modifier = Modifier.height(12.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                if (!isEditMode) {
                    ProfileItem(label = "Nama Lengkap", value = user?.nama ?: "Ibnu")
                    ProfileItem(label = "Username", value = "@${user?.username?.ifEmpty { "ibnu" } ?: "ibnu"}")
                    ProfileItem(label = "Email", value = user?.email ?: "ibnupes90@gmail.com")
                    ProfileItem(label = "Nomor HP", value = user?.noHp?.takeIf { it.isNotEmpty() } ?: "-")
                    ProfileItem(label = "Alamat Pengiriman", value = user?.alamat?.takeIf { it.isNotEmpty() } ?: "-")

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            namaInput = user?.nama ?: ""
                            noHpInput = user?.noHp ?: ""
                            alamatInput = user?.alamat ?: ""
                            isEditMode = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RedGeprek.copy(alpha = 0.1f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Edit Profil", color = RedGeprek, fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedTextField(
                        value = namaInput,
                        onValueChange = { namaInput = it },
                        label = { Text("Nama Lengkap") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = noHpInput,
                        onValueChange = { noHpInput = it },
                        label = { Text("Nomor HP") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = alamatInput,
                        onValueChange = { alamatInput = it },
                        label = { Text("Alamat") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { isEditMode = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "Batal", color = TextSecondary)
                        }

                        Button(
                            onClick = {
                                if (user != null) {
                                    scope.launch {
                                        viewModel.updateUser(
                                            user!!.copy(nama = namaInput, noHp = noHpInput, alamat = alamatInput)
                                        )
                                        isEditMode = false
                                        Toast.makeText(context, "Profil diperbarui!", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RedGeprek),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "Simpan", color = Color.White)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Application Settings
        Text(text = "Pengaturan Aplikasi", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
        Spacer(modifier = Modifier.height(12.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Mode Gelap (Dark Mode)", fontSize = 14.sp)
                    Switch(
                        checked = isDarkMode,
                        onCheckedChange = { viewModel.setDarkMode(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = RedGeprek, checkedTrackColor = RedGeprek.copy(alpha = 0.5f))
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Bahasa", fontSize = 14.sp)
                    Text(text = language, color = RedGeprek, fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Versi Aplikasi", fontSize = 14.sp)
                    Text(text = "v1.0.0-Sigma", color = Color.LightGray)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(text = "Koneksi Multi-Perangkat (Real-time Sync) 🌐", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
        Spacer(modifier = Modifier.height(12.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                val currentSyncMode by SyncManager.syncMode.collectAsState()
                val currentHostIp by SyncManager.hostIp.collectAsState()
                val currentTargetIp by SyncManager.clientTargetIp.collectAsState()
                val currentSyncCode by SyncManager.cloudSyncCode.collectAsState()
                val currentStatus by SyncManager.syncStatus.collectAsState()
                val lastSync by SyncManager.lastSyncTime.collectAsState()

                var inputIp by remember { mutableStateOf(currentTargetIp) }
                var inputSyncCode by remember { mutableStateOf(currentSyncCode) }

                Text(
                    text = "Hubungkan beberapa HP pelanggan/kasir/admin agar data pesanan & menu tersinkronisasi secara real-time. Sekarang mendukung sinkronisasi cloud lewat internet (tanpa perlu Wi-Fi yang sama)!",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Peran Pemilihan Perangkat
                Text("Pilih Peran Perangkat Ini:", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isStandalone = currentSyncMode == SyncMode.STANDALONE
                        Button(
                            onClick = {
                                SyncManager.setSyncMode(SyncMode.STANDALONE, "", "", context)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isStandalone) RedGeprek else Color(0xFFF5F5F5),
                                contentColor = if (isStandalone) Color.White else TextPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.CloudOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Lokal Offline", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        val isCloud = currentSyncMode == SyncMode.CLOUD
                        Button(
                            onClick = {
                                SyncManager.setSyncMode(SyncMode.CLOUD, "", inputSyncCode, context)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCloud) RedGeprek else Color(0xFFF5F5F5),
                                contentColor = if (isCloud) Color.White else TextPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.CloudQueue, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Cloud Online ☁️", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isHost = currentSyncMode == SyncMode.HOST
                        Button(
                            onClick = {
                                SyncManager.setSyncMode(SyncMode.HOST, "", "", context)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isHost) RedGeprek else Color(0xFFF5F5F5),
                                contentColor = if (isHost) Color.White else TextPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Router, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Host LAN (Wi-Fi)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        val isClient = currentSyncMode == SyncMode.CLIENT
                        Button(
                            onClick = {
                                SyncManager.setSyncMode(SyncMode.CLIENT, inputIp, "", context)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isClient) RedGeprek else Color(0xFFF5F5F5),
                                contentColor = if (isClient) Color.White else TextPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.SettingsEthernet, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Hubung LAN (Wi-Fi)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Detail Konfigurasi Peran
                when (currentSyncMode) {
                    SyncMode.STANDALONE -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF7F7F7), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                "Perangkat berjalan mandiri secara offline. Data disimpan aman di memori HP lokal.",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }
                    SyncMode.CLOUD -> {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFE3F2FD), RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    "Cloud Sync menggunakan internet (Bisa lintas jaringan / mobile data / Wi-Fi berbeda). Masukkan Kode Sinkronisasi yang sama di HP lain untuk menyinkronkan data secara real-time!",
                                    fontSize = 12.sp,
                                    color = Color(0xFF0D47A1),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = inputSyncCode,
                                onValueChange = { inputSyncCode = it },
                                label = { Text("Kode Sinkronisasi") },
                                placeholder = { Text("Contoh: outlet_geprek_kuningan") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    SyncManager.setSyncMode(SyncMode.CLOUD, "", inputSyncCode, context)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RedGeprek),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Simpan & Hubungkan Cloud", color = Color.White)
                            }
                        }
                    }
                    SyncMode.HOST -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFE8F5E9), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column {
                                Text(
                                    "Host Server Aktif! Hubungkan perangkat pelanggan lain ke jaringan Wi-Fi yang sama, kemudian masukkan alamat IP berikut pada perangkat tersebut:",
                                    fontSize = 12.sp,
                                    color = Color(0xFF2E7D32),
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                androidx.compose.foundation.text.selection.SelectionContainer {
                                    Text(
                                        "Alamat IP Host: $currentHostIp",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1B5E20)
                                    )
                                }
                            }
                        }
                    }
                    SyncMode.CLIENT -> {
                        Column {
                            OutlinedTextField(
                                value = inputIp,
                                onValueChange = { inputIp = it },
                                label = { Text("Masukkan IP Host Admin") },
                                placeholder = { Text("Contoh: 192.168.1.15") },
                                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    SyncManager.setSyncMode(SyncMode.CLIENT, inputIp, "", context)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RedGeprek),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Simpan & Hubungkan LAN", color = Color.White)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Garis Pembatas & Status
                HorizontalDivider(color = Color(0xFFEEEEEE))
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Status Koneksi:", fontSize = 11.sp, color = TextSecondary)
                        Text(
                            text = currentStatus,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (currentStatus.contains("Gagal") || currentStatus.contains("Terputus")) Color.Red else if (currentStatus.contains("Terkoneksi") || currentStatus.contains("Host Aktif") || currentStatus.contains("Online")) Color(0xFF2E7D32) else TextPrimary
                        )
                    }
                    if (lastSync > 0) {
                        Text(
                            text = "Update: " + SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(lastSync)),
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Logout Button
        Button(
            onClick = {
                viewModel.logout()
                onLogout()
            },
            colors = ButtonDefaults.buttonColors(containerColor = RedGeprek),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("profile_logout_button")
        ) {
            Icon(Icons.Default.ExitToApp, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Keluar Akun", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ProfileItem(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(text = label, color = TextSecondary, fontSize = 11.sp)
        Text(text = value, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

// Helpers
fun formatRupiah(amount: Double): String {
    val formatter = NumberFormat.getInstance(Locale.GERMANY)
    return formatter.format(amount.toLong())
}

fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

fun getOrderStatusColor(status: String): Color {
    return when (status) {
        "MENUNGGU" -> YellowSigma
        "DIPROSES" -> Color(0xFFFB8C00)
        "DIMASAK" -> Color(0xFFE53935)
        "SIAP_DIAMBIL", "DIANTAR" -> Color(0xFF1E88E5)
        "SELESAI" -> GreenSuccess
        "DIBATALKAN" -> Color.Red
        else -> Color.Gray
    }
}
