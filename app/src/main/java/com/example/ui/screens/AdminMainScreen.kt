package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.GeprekViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminMainScreen(
    viewModel: GeprekViewModel,
    onLogout: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0: Dashboard, 1: Orders, 2: Menu, 3: Finance, 4: Settings
    val user by viewModel.currentUser.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(RedGeprek),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = when (selectedTab) {
                                0 -> "Dashboard Admin"
                                1 -> "Kelola Pesanan"
                                2 -> "Kelola Menu & Kategori"
                                3 -> "Laporan Keuangan"
                                else -> "Pengaturan Toko"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.logout(); onLogout() }) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Logout", tint = RedGeprek)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceWhite,
                tonalElevation = 8.dp,
                modifier = Modifier.navigationBarsPadding()
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.Dashboard, contentDescription = "Dashboard") },
                    label = { Text("Dashboard") },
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
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.RestaurantMenu, contentDescription = "Menu") },
                    label = { Text("Menu") },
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
                    icon = { Icon(Icons.Rounded.Payments, contentDescription = "Keuangan") },
                    label = { Text("Keuangan") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = RedGeprek,
                        selectedTextColor = RedGeprek,
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray,
                        indicatorColor = RedGeprek.copy(alpha = 0.15f)
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") },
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
                0 -> AdminDashboardTab(viewModel)
                1 -> AdminOrdersTab(viewModel)
                2 -> AdminMenuTab(viewModel)
                3 -> AdminFinanceTab(viewModel)
                4 -> AdminSettingsTab(viewModel)
            }
        }
    }
}

@Composable
fun AdminDashboardTab(viewModel: GeprekViewModel) {
    val reportState by viewModel.adminReportState.collectAsState()
    val allOrders by viewModel.allOrders.collectAsState()
    val recentOrders = remember(allOrders) { allOrders.take(3) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Analytical Cards Grid (Row 1)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DashboardMetricCard(
                    title = "Pendapatan Hari Ini",
                    value = "Rp ${formatRupiah(reportState.revenueToday)}",
                    icon = Icons.Rounded.AttachMoney,
                    color = RedGeprek,
                    modifier = Modifier.weight(1f)
                )

                DashboardMetricCard(
                    title = "Pendapatan Bulan Ini",
                    value = "Rp ${formatRupiah(reportState.revenueMonth)}",
                    icon = Icons.Rounded.TrendingUp,
                    color = YellowSigma,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Metrics Grid (Row 2)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DashboardMiniCard(
                    title = "Total Pesanan",
                    value = reportState.completedOrdersCount.toString(),
                    icon = Icons.Rounded.Receipt,
                    modifier = Modifier.weight(1f)
                )
                DashboardMiniCard(
                    title = "Pelanggan",
                    value = reportState.totalCustomersCount.toString(),
                    icon = Icons.Rounded.People,
                    modifier = Modifier.weight(1f)
                )
                DashboardMiniCard(
                    title = "Menu",
                    value = reportState.totalMenusCount.toString(),
                    icon = Icons.Rounded.Restaurant,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Custom Canvas-drawn bar chart
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(text = "Grafik Penjualan Mingguan 📈", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Simple Bar Chart
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val barCount = 7
                            val gap = 16.dp.toPx()
                            val barWidth = (w - (gap * (barCount + 1))) / barCount
                            
                            val mockRevenues = listOf(150000f, 250000f, 180000f, 320000f, 410000f, 280000f, 450000f)
                            val maxRev = mockRevenues.maxOrNull() ?: 1f

                            for (i in mockRevenues.indices) {
                                val barHeight = (mockRevenues[i] / maxRev) * (h - 40.dp.toPx())
                                val x = gap + i * (barWidth + gap)
                                val y = h - barHeight - 20.dp.toPx()

                                drawRect(
                                    color = if (i == 6) RedGeprek else YellowSigma,
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, barHeight)
                                )
                            }

                            // Draw baseline
                            drawLine(
                                color = Color.LightGray,
                                start = Offset(0f, h - 20.dp.toPx()),
                                end = Offset(w, h - 20.dp.toPx()),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").forEach { day ->
                            Text(text = day, fontSize = 11.sp, color = TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.width(36.dp))
                        }
                    }
                }
            }
        }

        // 4. Analytics highlight card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(text = "Rangkuman Bisnis UMKM ✨", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    BusinessSummaryItem(label = "Top Customer", value = reportState.topCustomerName, color = RedGeprek)
                    BusinessSummaryItem(label = "Menu Terfavorit", value = reportState.bestSellerItemName, color = YellowSigma)
                    BusinessSummaryItem(label = "Total Laba Bersih", value = "Rp ${formatRupiah(reportState.netProfit)}", color = GreenSuccess)
                }
            }
        }

        // 5. Recent Orders header
        item {
            Text(text = "Pesanan Masuk Terbaru", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
        }

        if (recentOrders.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Belum ada pesanan hari ini.", modifier = Modifier.padding(16.dp), color = TextSecondary, textAlign = TextAlign.Center)
                }
            }
        } else {
            items(recentOrders) { order ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = order.invoice, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(text = "Dari: ${order.nama} • Total: Rp ${formatRupiah(order.total)}", fontSize = 12.sp, color = TextSecondary)
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(getOrderStatusColor(order.status).copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(text = order.status, color = getOrderStatusColor(order.status), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardMetricCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = color),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.height(110.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Icon(imageVector = icon, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(20.dp))
            }
            Text(text = value, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun DashboardMiniCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .wrapContentHeight()
            .defaultMinSize(minHeight = 95.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = RedGeprek, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = title, color = TextSecondary, fontSize = 10.sp, textAlign = TextAlign.Center, maxLines = 1)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun BusinessSummaryItem(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = TextSecondary, fontSize = 13.sp)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(color.copy(alpha = 0.12f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(text = value, color = if (color == YellowSigma) Color(0xFFF57F17) else color, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOrdersTab(viewModel: GeprekViewModel) {
    val context = LocalContext.current
    val allOrders by viewModel.allOrders.collectAsState()
    var selectedFilterStatus by remember { mutableStateOf("SEMUA") }
    
    val filteredOrders = remember(allOrders, selectedFilterStatus) {
        if (selectedFilterStatus == "SEMUA") allOrders
        else allOrders.filter { it.status == selectedFilterStatus }
    }

    var showDetailSheet by remember { mutableStateOf(false) }
    var orderToView by remember { mutableStateOf<Order?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Status row filters
        val statusFilters = listOf("SEMUA", "MENUNGGU", "DIPROSES", "DIMASAK", "SIAP_DIAMBIL", "DIANTAR", "SELESAI", "DIBATALKAN")
        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(statusFilters) { status ->
                FilterChip(
                    selected = selectedFilterStatus == status,
                    onClick = { selectedFilterStatus = status },
                    label = { Text(status) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RedGeprek,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        if (filteredOrders.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.Inbox, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = "Belum ada pesanan dengan status: $selectedFilterStatus", color = TextSecondary)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filteredOrders) { order ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { orderToView = order; showDetailSheet = true }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(text = order.invoice, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(text = "Pelanggan: ${order.nama}", fontSize = 12.sp, color = TextSecondary)
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(getOrderStatusColor(order.status).copy(alpha = 0.15f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(text = order.status, color = getOrderStatusColor(order.status), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Divider(modifier = Modifier.padding(vertical = 12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Rp ${formatRupiah(order.total)}",
                                    color = RedGeprek,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(text = "Detail >", color = RedGeprek, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    // ORDER DETAIL MODAL FOR ADMIN WITH PRINT RECEIPT & STATUS TRANSITIONS
    if (showDetailSheet && orderToView != null) {
        val currentOrder = orderToView!!
        val orderedItems by viewModel.getOrderItemsForOrderFlow(currentOrder.id).collectAsState(initial = emptyList())
        var showReceiptView by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { showDetailSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
                    .navigationBarsPadding()
            ) {
                if (!showReceiptView) {
                    Text(text = "Detail Pesanan Admin 🥩", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(16.dp))

                    ProfileItem(label = "No Invoice", value = currentOrder.invoice)
                    ProfileItem(label = "Nama Pembeli", value = currentOrder.nama)
                    ProfileItem(label = "Kontak Penerima", value = currentOrder.noHp)
                    ProfileItem(label = "Alamat Pengantaran / Toko", value = currentOrder.alamat)
                    ProfileItem(label = "Metode Pembayaran", value = currentOrder.pembayaran)

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = "Item Pesanan:", fontWeight = FontWeight.Bold, fontSize = 13.sp)

                    orderedItems.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "${item.qty}x ${item.namaMenu} (${item.sambal} Lvl ${item.levelPedas})", fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text(text = "Rp ${formatRupiah(item.harga * item.qty)}", fontSize = 13.sp)
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Total Pembayaran", fontWeight = FontWeight.Bold)
                        Text(text = "Rp ${formatRupiah(currentOrder.total)}", color = RedGeprek, fontWeight = FontWeight.Black)
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Status Change Pipeline Triggers
                    Text(text = "Ganti Status Pesanan", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (currentOrder.status == "MENUNGGU") {
                            Button(
                                onClick = {
                                    viewModel.updateOrderStatus(currentOrder, "DIPROSES")
                                    showDetailSheet = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GreenSuccess),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Terima", color = Color.White)
                            }
                            Button(
                                onClick = {
                                    viewModel.updateOrderStatus(currentOrder, "DIBATALKAN")
                                    showDetailSheet = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Tolak")
                            }
                        } else {
                            val nextStatus = when (currentOrder.status) {
                                "DIPROSES" -> "DIMASAK"
                                "DIMASAK" -> if (currentOrder.deliveryMethod == "AMBIL_SENDIRI") "SIAP_DIAMBIL" else "DIANTAR"
                                "SIAP_DIAMBIL", "DIANTAR" -> "SELESAI"
                                else -> null
                            }

                            if (nextStatus != null) {
                                Button(
                                    onClick = {
                                        viewModel.updateOrderStatus(currentOrder, nextStatus)
                                        showDetailSheet = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RedGeprek),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Ubah Status ke: $nextStatus")
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = { showReceiptView = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, tint = RedGeprek)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Cetak Struk POS Toko", color = RedGeprek)
                    }
                } else {
                    // POS PRINT RECEIPT SIMULATION
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceWhite)
                            .border(1.dp, Color.LightGray)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "== GEPREK SIGMA OUTLET ==", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(text = "Cita Rasa Pedas Juara UMKM", fontSize = 11.sp)
                        Text(text = "Invoice: ${currentOrder.invoice}", fontSize = 11.sp)
                        Text(text = "Tanggal: ${formatTimestamp(currentOrder.tanggal)}", fontSize = 11.sp)
                        Text(text = "--------------------------------------", fontSize = 11.sp)
                        
                        orderedItems.forEach { item ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(text = "${item.qty}x ${item.namaMenu}", fontSize = 12.sp)
                                Text(text = "Rp ${formatRupiah(item.harga * item.qty)}", fontSize = 12.sp)
                            }
                            if (item.extra.isNotEmpty()) {
                                Text(text = "  + ${item.extra}", fontSize = 10.sp, color = Color.Gray, modifier = Modifier.align(Alignment.Start))
                            }
                        }
                        
                        Text(text = "--------------------------------------", fontSize = 11.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = "Subtotal", fontSize = 12.sp)
                            Text(text = "Rp ${formatRupiah(currentOrder.total - currentOrder.ongkir + currentOrder.diskon)}", fontSize = 12.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = "Ongkir", fontSize = 12.sp)
                            Text(text = "Rp ${formatRupiah(currentOrder.ongkir)}", fontSize = 12.sp)
                        }
                        if (currentOrder.diskon > 0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(text = "Diskon", fontSize = 12.sp)
                                Text(text = "-Rp ${formatRupiah(currentOrder.diskon)}", fontSize = 12.sp)
                            }
                        }
                        Text(text = "--------------------------------------", fontSize = 11.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = "GRAND TOTAL", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(text = "Rp ${formatRupiah(currentOrder.total)}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(text = "Terima Kasih Telah Memesan!", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(text = "Geprek Sigma • Support UMKM Indonesia", fontSize = 10.sp)

                        Spacer(modifier = Modifier.height(24.dp))

                        Button(
                            onClick = {
                                Toast.makeText(context, "Struk terkirim ke printer Bluetooth POS!", Toast.LENGTH_SHORT).show()
                                showReceiptView = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RedGeprek)
                        ) {
                            Text("Kirim ke Printer POS")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminMenuTab(viewModel: GeprekViewModel) {
    val context = LocalContext.current
    val menuItems by viewModel.menuItems.collectAsState()
    val categories by viewModel.categories.collectAsState()

    var showAddProductDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }

    // Forms fields
    var newProductName by remember { mutableStateOf("") }
    var selectedCatId by remember { mutableStateOf<Int?>(null) }
    var newProductPrice by remember { mutableStateOf("") }
    var newProductStock by remember { mutableStateOf("") }
    var newProductDesc by remember { mutableStateOf("") }
    var newProductFoto by remember { mutableStateOf("") }

    // Edit Menu state variables
    var showEditProductDialog by remember { mutableStateOf(false) }
    var editingMenuItem by remember { mutableStateOf<MenuItem?>(null) }
    var editProductName by remember { mutableStateOf("") }
    var editSelectedCatId by remember { mutableStateOf<Int?>(null) }
    var editProductPrice by remember { mutableStateOf("") }
    var editProductStock by remember { mutableStateOf("") }
    var editProductDesc by remember { mutableStateOf("") }
    var editProductFoto by remember { mutableStateOf("") }

    val imagePickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val localPath = saveUriToInternalStorage(context, it)
            if (localPath != null) {
                newProductFoto = localPath
                Toast.makeText(context, "Foto berhasil dipilih!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Gagal mengunggah foto!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val editImagePickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val localPath = saveUriToInternalStorage(context, it)
            if (localPath != null) {
                editProductFoto = localPath
                Toast.makeText(context, "Foto berhasil dipilih!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Gagal mengunggah foto!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    var newCategoryName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { showAddProductDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = RedGeprek),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1.5f)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Tambah Menu")
            }

            Button(
                onClick = { showCategoryDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = YellowSigma),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Kategori", color = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(text = "Semua Menu (${menuItems.size})", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(menuItems) { menu ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Food Icon representation
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(12.dp))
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
                                Icon(
                                    imageVector = if (menu.kategoriId == 4) Icons.Rounded.LocalCafe else Icons.Rounded.Restaurant,
                                    contentDescription = null,
                                    tint = RedGeprek
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = menu.nama, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(text = "Harga: Rp ${formatRupiah(menu.harga)} • Stok: ${menu.stok}", fontSize = 12.sp, color = TextSecondary)
                        }

                        // Edit product trigger
                        IconButton(onClick = {
                            editingMenuItem = menu
                            editProductName = menu.nama
                            editSelectedCatId = menu.kategoriId
                            editProductPrice = menu.harga.toInt().toString()
                            editProductStock = menu.stok.toString()
                            editProductDesc = menu.deskripsi
                            editProductFoto = menu.foto
                            showEditProductDialog = true
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = YellowSigma)
                        }

                        // Delete product trigger
                        IconButton(onClick = { viewModel.deleteMenuItem(menu) }) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color.LightGray)
                        }
                    }
                }
            }
        }
    }

    // ADD MENU PRODUCT DIALOG
    if (showAddProductDialog) {
        AlertDialog(
            onDismissRequest = { showAddProductDialog = false },
            title = { Text("Tambah Menu Geprek") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = newProductName,
                        onValueChange = { newProductName = it },
                        label = { Text("Nama Menu") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Simple category selector buttons
                    Text(text = "Pilih Kategori", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            val selected = selectedCatId == cat.id
                            FilterChip(
                                selected = selected,
                                onClick = { selectedCatId = cat.id },
                                label = { Text(cat.nama) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RedGeprek,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = newProductPrice,
                        onValueChange = { newProductPrice = it },
                        label = { Text("Harga (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = newProductStock,
                        onValueChange = { newProductStock = it },
                        label = { Text("Stok Unit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = newProductDesc,
                        onValueChange = { newProductDesc = it },
                        label = { Text("Deskripsi Singkat") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(text = "Foto Menu", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.LightGray.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clickable { imagePickerLauncher.launch("image/*") },
                        border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.3f))
                    ) {
                        if (newProductFoto.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = RedGeprek, modifier = Modifier.size(40.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Pilih Foto dari Galeri", fontSize = 12.sp, color = TextSecondary)
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxSize()) {
                                androidx.compose.foundation.Image(
                                    painter = coil.compose.rememberAsyncImagePainter(model = java.io.File(newProductFoto)),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Ubah Foto", color = Color.White, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val priceVal = newProductPrice.toDoubleOrNull()
                        val stockVal = newProductStock.toIntOrNull()
                        if (newProductName.isEmpty() || selectedCatId == null || priceVal == null || stockVal == null) {
                            Toast.makeText(context, "Silakan lengkapi formulir!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        viewModel.addMenuItem(
                            nama = newProductName,
                            kategoriId = selectedCatId!!,
                            harga = priceVal,
                            stok = stockVal,
                            deskripsi = newProductDesc,
                            foto = if (newProductFoto.isNotEmpty()) newProductFoto else "ic_launcher_foreground"
                        )

                        // Clear forms
                        newProductName = ""
                        selectedCatId = null
                        newProductPrice = ""
                        newProductStock = ""
                        newProductDesc = ""
                        newProductFoto = ""
                        showAddProductDialog = false
                        Toast.makeText(context, "Menu baru berhasil disimpan!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedGeprek)
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddProductDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // EDIT MENU PRODUCT DIALOG
    if (showEditProductDialog && editingMenuItem != null) {
        AlertDialog(
            onDismissRequest = { showEditProductDialog = false },
            title = { Text("Edit Menu Geprek") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = editProductName,
                        onValueChange = { editProductName = it },
                        label = { Text("Nama Menu") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Simple category selector buttons
                    Text(text = "Pilih Kategori", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            val selected = editSelectedCatId == cat.id
                            FilterChip(
                                selected = selected,
                                onClick = { editSelectedCatId = cat.id },
                                label = { Text(cat.nama) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RedGeprek,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = editProductPrice,
                        onValueChange = { editProductPrice = it },
                        label = { Text("Harga (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = editProductStock,
                        onValueChange = { editProductStock = it },
                        label = { Text("Stok Unit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = editProductDesc,
                        onValueChange = { editProductDesc = it },
                        label = { Text("Deskripsi Singkat") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(text = "Foto Menu", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.LightGray.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clickable { editImagePickerLauncher.launch("image/*") },
                        border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.3f))
                    ) {
                        if (editProductFoto.isEmpty() || editProductFoto == "ic_launcher_foreground") {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = RedGeprek, modifier = Modifier.size(40.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Pilih Foto dari Galeri", fontSize = 12.sp, color = TextSecondary)
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxSize()) {
                                androidx.compose.foundation.Image(
                                    painter = coil.compose.rememberAsyncImagePainter(model = java.io.File(editProductFoto)),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Ubah Foto", color = Color.White, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val priceVal = editProductPrice.toDoubleOrNull()
                        val stockVal = editProductStock.toIntOrNull()
                        if (editProductName.isEmpty() || editSelectedCatId == null || priceVal == null || stockVal == null) {
                            Toast.makeText(context, "Silakan lengkapi formulir!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        viewModel.updateMenuItem(
                            editingMenuItem!!.copy(
                                nama = editProductName,
                                kategoriId = editSelectedCatId!!,
                                harga = priceVal,
                                stok = stockVal,
                                deskripsi = editProductDesc,
                                foto = editProductFoto
                            )
                        )

                        showEditProductDialog = false
                        editingMenuItem = null
                        Toast.makeText(context, "Menu berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedGeprek)
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showEditProductDialog = false
                    editingMenuItem = null
                }) {
                    Text("Batal")
                }
            }
        )
    }

    // MANAGE CATEGORIES DIALOG
    if (showCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showCategoryDialog = false },
            title = { Text("Kelola Kategori") },
            text = {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newCategoryName,
                            onValueChange = { newCategoryName = it },
                            label = { Text("Nama Kategori") },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (newCategoryName.isNotEmpty()) {
                                    viewModel.addCategory(newCategoryName)
                                    newCategoryName = ""
                                    Toast.makeText(context, "Kategori ditambah!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RedGeprek)
                        ) {
                            Text("Add")
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    LazyColumn(modifier = Modifier.height(200.dp)) {
                        items(categories) { cat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = cat.nama, fontWeight = FontWeight.SemiBold)
                                IconButton(onClick = { viewModel.deleteCategory(cat) }) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color.LightGray)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showCategoryDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = RedGeprek)) {
                    Text("Selesai")
                }
            }
        )
    }
}

@Composable
fun AdminFinanceTab(viewModel: GeprekViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reportState by viewModel.adminReportState.collectAsState()
    val expenses by viewModel.allExpenses.collectAsState()

    var showExpenseDialog by remember { mutableStateOf(false) }
    var expenseName by remember { mutableStateOf("") }
    var expenseNominal by remember { mutableStateOf("") }

    var isExporting by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Financial cards summary
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(text = "Neraca Laba Rugi UMKM 🏦", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = "Total Pemasukan (Omset)", color = TextSecondary, fontSize = 14.sp)
                        Text(text = "Rp ${formatRupiah(reportState.totalRevenue)}", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = "Total Pengeluaran (Beban)", color = TextSecondary, fontSize = 14.sp)
                        Text(text = "Rp ${formatRupiah(reportState.totalExpenses)}", color = Color.Red, fontWeight = FontWeight.Bold)
                    }
                    Divider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = "Laba Bersih Toko", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(text = "Rp ${formatRupiah(reportState.netProfit)}", color = GreenSuccess, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    }
                }
            }
        }

        // Export Triggers
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Unduh Laporan Keuangan", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(12.dp))

                    if (isExporting) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            CircularProgressIndicator(color = RedGeprek, modifier = Modifier.size(24.dp))
                            Text(text = "Menyusun file laporan PDF/Excel...", fontSize = 11.sp, color = TextSecondary)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        isExporting = true
                                        delay(1500)
                                        isExporting = false
                                        Toast.makeText(context, "Laporan_Keuangan.pdf berhasil diexport ke Download!", Toast.LENGTH_LONG).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RedGeprek),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Ekspor PDF")
                            }

                            Button(
                                onClick = {
                                    scope.launch {
                                        isExporting = true
                                        delay(1500)
                                        isExporting = false
                                        Toast.makeText(context, "Laporan_Sigma.xlsx berhasil diexport!", Toast.LENGTH_LONG).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GreenSuccess),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.GridOn, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Ekspor Excel")
                            }
                        }
                    }
                }
            }
        }

        // Expense Addition trigger
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Catatan Pengeluaran Beban",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { showExpenseDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = RedGeprek),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tambah", fontSize = 12.sp)
                }
            }
        }

        if (expenses.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Belum ada beban pengeluaran tercatat.", modifier = Modifier.padding(16.dp), color = TextSecondary)
                }
            }
        } else {
            items(expenses) { exp ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = exp.nama, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(text = formatTimestamp(exp.tanggal), fontSize = 11.sp, color = TextSecondary)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "Rp ${formatRupiah(exp.nominal)}", color = Color.Red, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            IconButton(onClick = { viewModel.deleteExpense(exp) }) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = Color.LightGray)
                            }
                        }
                    }
                }
            }
        }
    }

    // ADD EXPENSE DIALOG
    if (showExpenseDialog) {
        AlertDialog(
            onDismissRequest = { showExpenseDialog = false },
            title = { Text("Tambah Pengeluaran Beban") },
            text = {
                Column {
                    OutlinedTextField(
                        value = expenseName,
                        onValueChange = { expenseName = it },
                        label = { Text("Nama Pengeluaran") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = expenseNominal,
                        onValueChange = { expenseNominal = it },
                        label = { Text("Nominal Pengeluaran (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val nominalVal = expenseNominal.toDoubleOrNull()
                        if (expenseName.isEmpty() || nominalVal == null) {
                            Toast.makeText(context, "Silakan masukkan data valid!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        viewModel.addExpense(expenseName, nominalVal)
                        expenseName = ""
                        expenseNominal = ""
                        showExpenseDialog = false
                        Toast.makeText(context, "Pengeluaran beban berhasil dicatat!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedGeprek)
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExpenseDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun AdminSettingsTab(viewModel: GeprekViewModel) {
    var showUserManagement by remember { mutableStateOf(false) }

    if (showUserManagement) {
        UserManagementScreen(
            viewModel = viewModel,
            onBack = { showUserManagement = false }
        )
        return
    }

    val context = LocalContext.current
    val storeSettings by viewModel.storeSettings.collectAsState()

    var name by remember { mutableStateOf(storeSettings.nama) }
    var jam by remember { mutableStateOf(storeSettings.jamOperasional) }
    var address by remember { mutableStateOf(storeSettings.alamat) }
    var wa by remember { mutableStateOf(storeSettings.wa) }
    var rek by remember { mutableStateOf(storeSettings.rekening) }

    var broadcastTitle by remember { mutableStateOf("") }
    var broadcastBody by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text(text = "Pengaturan Outlet Toko 🏪", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextPrimary)
        Spacer(modifier = Modifier.height(16.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Outlet UMKM") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = jam,
                    onValueChange = { jam = it },
                    label = { Text("Jam Operasional") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Alamat Outlet") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = wa,
                    onValueChange = { wa = it },
                    label = { Text("No WhatsApp Toko") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = rek,
                    onValueChange = { rek = it },
                    label = { Text("Nomor Rekening Pembayaran") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        viewModel.updateStoreSettings(name, jam, address, wa, rek)
                        Toast.makeText(context, "Profil outlet tersimpan!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedGeprek),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Simpan Profil Toko", color = Color.White)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Broadcast notifications
        Text(text = "Kirim Broadcast Notifikasi Promo 📢", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
        Spacer(modifier = Modifier.height(12.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                OutlinedTextField(
                    value = broadcastTitle,
                    onValueChange = { broadcastTitle = it },
                    label = { Text("Judul Pengumuman") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = broadcastBody,
                    onValueChange = { broadcastBody = it },
                    label = { Text("Isi Pesan Notifikasi") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (broadcastTitle.isEmpty() || broadcastBody.isEmpty()) {
                            Toast.makeText(context, "Lengkapi pesan broadcast!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        viewModel.broadcastNotification(broadcastTitle, broadcastBody)
                        broadcastTitle = ""
                        broadcastBody = ""
                        Toast.makeText(context, "Notifikasi disiarkan ke seluruh pelanggan!", Toast.LENGTH_LONG).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = YellowSigma),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Kirim Broadcast", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // User Management Button Card
        Text(text = "Manajemen Akun Pengguna 👥", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
        Spacer(modifier = Modifier.height(12.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Kelola data pelanggan dan admin (Tambah, Lihat, Ubah, Hapus akun).",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { showUserManagement = true },
                    colors = ButtonDefaults.buttonColors(containerColor = RedGeprek),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.People, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Buka Manajemen User", color = Color.White, fontWeight = FontWeight.Bold)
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
                    text = "Hubungkan beberapa HP (Pelanggan/Kasir/Admin) agar data pesanan & menu tersinkronisasi secara real-time. Sekarang mendukung sinkronisasi cloud lewat internet (tanpa perlu Wi-Fi yang sama)!",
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
                                    "Host Server Aktif! Hubungkan perangkat pelanggan ke jaringan Wi-Fi yang sama, kemudian masukkan alamat IP berikut pada perangkat tersebut:",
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
                            text = "Update: " + java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date(lastSync)),
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(text = "Integrasi Cloud Database Supabase ⚡", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
        Spacer(modifier = Modifier.height(12.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                val isConfigured = com.example.data.SupabaseManager.isConfigured()
                var isUploading by remember { mutableStateOf(false) }

                Text(
                    text = "Aplikasi Geprek Sigma mendukung pencadangan dan sinkronisasi data cloud real-time menggunakan Supabase Database.",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Status Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isConfigured) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(12.dp)
                ) {
                    Icon(
                        imageVector = if (isConfigured) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (isConfigured) Color(0xFF2E7D32) else Color(0xFFD32F2F),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isConfigured) "Terhubung ke Supabase Cloud" else "Supabase Belum Dikonfigurasi",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (isConfigured) Color(0xFF1B5E20) else Color(0xFFC62828)
                        )
                        Text(
                            text = if (isConfigured) "Data baru akan disinkronkan otomatis." else "Silakan atur variabel di panel Secrets.",
                            fontSize = 11.sp,
                            color = if (isConfigured) Color(0xFF2E7D32) else Color(0xFFD32F2F)
                        )
                    }
                }

                if (isConfigured) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Gunakan tombol di bawah untuk mengunggah seluruh data lokal yang ada di HP ini ke database Supabase Anda yang kosong:",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            isUploading = true
                            viewModel.exportLocalDataToSupabase { success, message ->
                                isUploading = false
                                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                            }
                        },
                        enabled = !isUploading,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3ECF8E)), // Supabase green
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isUploading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Mengunggah data...", color = Color.White, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Unggah Semua Data Lokal ke Supabase", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

fun saveUriToInternalStorage(context: android.content.Context, uri: android.net.Uri): String? {
    return try {
        val contentResolver = context.contentResolver
        val inputStream = contentResolver.openInputStream(uri) ?: return null
        val directory = java.io.File(context.filesDir, "menu_images")
        if (!directory.exists()) {
            directory.mkdirs()
        }
        val file = java.io.File(directory, "menu_img_${System.currentTimeMillis()}.jpg")
        val outputStream = java.io.FileOutputStream(file)
        inputStream.use { input ->
            outputStream.use { output ->
                input.copyTo(output)
            }
        }
        file.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

@Composable
fun UserManagementScreen(viewModel: GeprekViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val users by viewModel.allUsers.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    
    var searchQuery by remember { mutableStateOf("") }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var selectedUserForEdit by remember { mutableStateOf<User?>(null) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var selectedUserForDelete by remember { mutableStateOf<User?>(null) }

    val filteredUsers = remember(users, searchQuery) {
        users.filter { 
            it.nama.contains(searchQuery, ignoreCase = true) || 
            it.username.contains(searchQuery, ignoreCase = true) ||
            it.email.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        // Header with Back Button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextPrimary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Kelola Akun Pengguna",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    selectedUserForEdit = null
                    showAddEditDialog = true
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah User", tint = RedGeprek)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Cari nama, username atau email...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Hapus", tint = Color.Gray)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RedGeprek,
                unfocusedBorderColor = Color.LightGray
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        // User List
        if (filteredUsers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Tidak ada pengguna ditemukan.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filteredUsers) { user ->
                    UserRowCard(
                        user = user,
                        isSelf = currentUser?.id == user.id,
                        onEdit = {
                            selectedUserForEdit = user
                            showAddEditDialog = true
                        },
                        onDelete = {
                            selectedUserForDelete = user
                            showDeleteConfirmDialog = true
                        }
                    )
                }
            }
        }
    }

    // Dialogs
    if (showAddEditDialog) {
        AddEditUserDialog(
            user = selectedUserForEdit,
            allUsers = users,
            onDismiss = { showAddEditDialog = false },
            onConfirm = { newUser ->
                if (selectedUserForEdit == null) {
                    viewModel.createUser(newUser) {
                        Toast.makeText(context, "User berhasil ditambahkan!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    viewModel.updateUser(newUser) {
                        Toast.makeText(context, "User berhasil diupdate!", Toast.LENGTH_SHORT).show()
                    }
                }
                showAddEditDialog = false
            }
        )
    }

    if (showDeleteConfirmDialog && selectedUserForDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Hapus Akun Pengguna") },
            text = { Text("Apakah Anda yakin ingin menghapus akun ${selectedUserForDelete?.nama}? Tindakan ini tidak dapat dibatalkan.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedUserForDelete?.let {
                            viewModel.deleteUser(it) {
                                Toast.makeText(context, "User berhasil dihapus!", Toast.LENGTH_SHORT).show()
                            }
                        }
                        showDeleteConfirmDialog = false
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun UserRowCard(
    user: User,
    isSelf: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = user.nama,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = TextPrimary
                        )
                        if (isSelf) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(RedGeprek.copy(alpha = 0.15f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("Anda", color = RedGeprek, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text(
                        text = "@${user.username}",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Role Badge
                val isRoleAdmin = user.role.uppercase() == "ADMIN"
                val badgeBg = if (isRoleAdmin) RedGeprek.copy(alpha = 0.12f) else Color.Gray.copy(alpha = 0.12f)
                val badgeColor = if (isRoleAdmin) RedGeprek else TextSecondary
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeBg)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = user.role,
                        color = badgeColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Email, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = user.email.ifEmpty { "-" }, fontSize = 13.sp, color = TextPrimary)
            }

            if (user.noHp.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Phone, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = user.noHp, fontSize = 13.sp, color = TextPrimary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.Gray, modifier = Modifier.size(20.dp))
                }
                if (!isSelf) {
                    Spacer(modifier = Modifier.width(12.dp))
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun AddEditUserDialog(
    user: User?,
    allUsers: List<User>,
    onDismiss: () -> Unit,
    onConfirm: (User) -> Unit
) {
    var nama by remember { mutableStateOf(user?.nama ?: "") }
    var username by remember { mutableStateOf(user?.username ?: "") }
    var email by remember { mutableStateOf(user?.email ?: "") }
    var password by remember { mutableStateOf(user?.password ?: "") }
    var noHp by remember { mutableStateOf(user?.noHp ?: "") }
    var alamat by remember { mutableStateOf(user?.alamat ?: "") }
    var role by remember { mutableStateOf(user?.role ?: "PELANGGAN") }

    var errorText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = if (user == null) "Tambah Pengguna Baru" else "Edit Pengguna") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (errorText.isNotEmpty()) {
                    Text(text = errorText, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it },
                    label = { Text("Nama Lengkap") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it.trim().lowercase() },
                    label = { Text("Username") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.trim() },
                    label = { Text("Email") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = noHp,
                    onValueChange = { noHp = it },
                    label = { Text("Nomor HP") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = alamat,
                    onValueChange = { alamat = it },
                    label = { Text("Alamat") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 3
                )

                // Role Dropdown / Radio selection
                Text("Role Pengguna", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = role == "PELANGGAN",
                            onClick = { role = "PELANGGAN" }
                        )
                        Text("Pelanggan", modifier = Modifier.clickable { role = "PELANGGAN" })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = role == "ADMIN",
                            onClick = { role = "ADMIN" }
                        )
                        Text("Admin", modifier = Modifier.clickable { role = "ADMIN" })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nama.isBlank() || username.isBlank() || email.isBlank() || password.isBlank()) {
                        errorText = "Lengkapi nama, username, email, dan password!"
                        return@Button
                    }
                    // Check duplicate username
                    val duplicateUsername = allUsers.any { it.username.equals(username, ignoreCase = true) && it.id != (user?.id ?: -1) }
                    if (duplicateUsername) {
                        errorText = "Username sudah digunakan!"
                        return@Button
                    }
                    // Check duplicate email
                    val duplicateEmail = allUsers.any { it.email.equals(email, ignoreCase = true) && it.id != (user?.id ?: -1) }
                    if (duplicateEmail) {
                        errorText = "Email sudah digunakan!"
                        return@Button
                    }

                    val updatedUser = User(
                        id = user?.id ?: 0,
                        nama = nama,
                        username = username,
                        email = email,
                        password = password,
                        role = role,
                        noHp = noHp,
                        alamat = alamat,
                        foto = user?.foto ?: ""
                    )
                    onConfirm(updatedUser)
                },
                colors = ButtonDefaults.buttonColors(containerColor = RedGeprek)
            ) {
                Text("Simpan", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

