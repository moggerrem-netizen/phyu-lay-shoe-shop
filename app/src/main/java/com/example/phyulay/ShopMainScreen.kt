package com.example.phyulay

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopMainScreen(
    profile: UserProfile,
    widthClass: WindowWidthSizeClass,
    themeMode: ThemeMode,
    onCycleTheme: () -> Unit,
    onLogout: () -> Unit
) { ... }
    val db = remember { FirebaseFirestore.getInstance() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shopId = profile.shopId
    val isOwner = profile.role == "owner"
    val isTablet = widthClass != WindowWidthSizeClass.Compact

    // 0 Dashboard, 1 Products, 2 POS, 3 Stock Log, 4 Sales History
    var selectedTab by remember { mutableIntStateOf(0) }
    var showStaff by remember { mutableStateOf(false) }
    var askLogout by remember { mutableStateOf(false) }
    var showCalendar by remember { mutableStateOf(false) }
    var showProfit by remember { mutableStateOf(false) }

    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    var sales by remember { mutableStateOf<List<Sale>>(emptyList()) }
    var stockLogs by remember { mutableStateOf<List<StockLog>>(emptyList()) }

    DisposableEffect(shopId) {
        val prodReg: ListenerRegistration = db.collection("shops")
            .document(shopId).collection("products")
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    products = snap.documents.map { doc ->
                        doc.toObject(Product::class.java)?.copy(id = doc.id)
                            ?: Product(id = doc.id)
                    }.sortedBy { it.itemCode }
                }
            }

        val salesReg: ListenerRegistration = db.collection("shops")
            .document(shopId).collection("sales")
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    sales = snap.documents.map { doc ->
                        doc.toObject(Sale::class.java)?.copy(id = doc.id)
                            ?: Sale(id = doc.id)
                    }.sortedByDescending { it.timestamp }
                }
            }

        val logReg: ListenerRegistration = db.collection("shops")
            .document(shopId).collection("stockLogs")
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    stockLogs = snap.documents.map { doc ->
                        doc.toObject(StockLog::class.java)?.copy(id = doc.id)
                            ?: StockLog(id = doc.id)
                    }.sortedByDescending { it.timestamp }
                }
            }

        onDispose {
            prodReg.remove()
            salesReg.remove()
            logReg.remove()
        }
    }

    BackHandler(enabled = showStaff) { showStaff = false }
    BackHandler(enabled = !showStaff && showCalendar) { showCalendar = false }
    BackHandler(enabled = !showStaff && !showCalendar && selectedTab != 0) {
        selectedTab = 0
    }

    if (showStaff && isOwner) {
        StaffManagementScreen(
            shopId = shopId,
            onBack = { showStaff = false }
        )
        return
    }

    if (showCalendar) {
        CalendarScreen(
            sales = sales,
            onBack = { showCalendar = false }
        )
        return
    }

    val titles = listOf(
        "Phyu Lay · Owner" to "BKK Fashion · Pyinmana",
        "Products" to "Stock & pricing",
        "POS · Sell" to "Select items & checkout",
        "Stock Log" to "Restock timestamps & pricing",
        "Sales History" to "All receipts"
    )
    val currentTitle = titles.getOrElse(selectedTab) { titles[0] }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        containerColor = Cream,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (!isTablet) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Navy)
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = currentTitle.first,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = currentTitle.second,
                                color = Color(0xFF94A3B8),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable { onCycleTheme() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Palette, contentDescription = "Theme", tint = Gold2, modifier = Modifier.size(17.dp))
                            }
                            if (isOwner) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .clickable { showStaff = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = "Staff", tint = Gold2, modifier = Modifier.size(17.dp))
                                }
                            }
                            Text(
                                text = "Logout",
                                color = AccentAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { askLogout = true }
                                    .padding(horizontal = 5.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (!isTablet) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceWhite)
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(color = LineGray, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DockItem(Icons.Rounded.Assessment, "Dashboard", selectedTab == 0) { selectedTab = 0 }
                        DockItem(Icons.Rounded.Inventory2, "Products", selectedTab == 1) { selectedTab = 1 }
                        DockItem(Icons.Rounded.PointOfSale, "POS", selectedTab == 2) { selectedTab = 2 }
                        DockItem(Icons.Rounded.History, "Stock Log", selectedTab == 3) { selectedTab = 3 }
                    }
                }
            }
        }
    ) { padding ->
        Row(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .consumeWindowInsets(padding)
        ) {
            // TABLET SIDEBAR
            if (isTablet) {
                Column(
                    modifier = Modifier
                        .width(204.dp)
                        .fillMaxHeight()
                        .background(Navy)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .padding(bottom = 14.dp)
                    ) {
                        Text("Phyu Lay", color = Gold2, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("BKK Fashion · Pyinmana", color = Color(0xFF94A3B8), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        SideItem(Icons.Rounded.Assessment, "Dashboard", selectedTab == 0) { selectedTab = 0 }
                        SideItem(Icons.Rounded.Inventory2, "Products", selectedTab == 1) { selectedTab = 1 }
                        SideItem(Icons.Rounded.PointOfSale, "POS", selectedTab == 2) { selectedTab = 2 }
                        SideItem(Icons.Rounded.History, "Stock Log", selectedTab == 3) { selectedTab = 3 }
                        SideItem(Icons.Rounded.ReceiptLong, "Sales History", selectedTab == 4) { selectedTab = 4 }
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SideButton("Theme · ${themeMode.name}", onClick = onCycleTheme)
                        if (isOwner) SideButton("Staff Accounts") { showStaff = true }
                        SideButton("Logout", danger = true) { askLogout = true }
                    }
                }
            }

            // MAIN CONTENT
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight().background(Cream)
            ) {
                if (isTablet) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceWhite)
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(currentTitle.first, color = PrimaryText, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                            Text(currentTitle.second, color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SurfaceAlt)
                                    .clickable { onCycleTheme() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Palette, contentDescription = "Theme", tint = PrimaryText, modifier = Modifier.size(18.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Gold.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(if (isOwner) "Owner" else "Staff", color = AccentAmber, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                    HorizontalDivider(color = LineGray)
                }

                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (selectedTab) {
                        0 -> DashboardTab(
                            sales = sales,
                            products = products,
                            isTablet = isTablet,
                            onOpenProfit = { showProfit = true },
                            onOpenCalendar = { showCalendar = true },
                            onOpenStockLog = { selectedTab = 3 },
                            onOpenHistory = { selectedTab = 4 },
                            onOpenPOS = { selectedTab = 2 },
                            onOpenProducts = { selectedTab = 1 }
                        )
                        1 -> ProductsTab(shopId, products, db, isOwner)
                        2 -> PosTab(shopId, products, db, scope, context)
                        3 -> StockLogTab(logs = stockLogs, isTablet = isTablet)
                        4 -> SalesHistoryScreen(
                            sales = sales,
                            shopId = shopId,
                            isOwner = isOwner,
                            embedded = true,
                            onBack = { selectedTab = 0 }
                        )
                    }
                }
            }
        }
    }

    if (showProfit) {
        ProfitSummaryDialog(sales = sales, onDismiss = { showProfit = false })
    }

    if (askLogout) {
        AlertDialog(
            onDismissRequest = { askLogout = false },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Log out?", fontWeight = FontWeight.ExtraBold, color = PrimaryText) },
            text = { Text("You will return to the login screen.", color = Muted, fontSize = 12.sp) },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { askLogout = false }, shape = RoundedCornerShape(12.dp)) {
                        Text("Cancel", color = PrimaryText, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            askLogout = false
                            onLogout()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Rose, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Logout", fontWeight = FontWeight.ExtraBold) }
                }
            }
        )
    }
}

@Composable
private fun DockItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) Navy else Color.Transparent)
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = if (selected) AccentAmber else Muted, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.height(2.dp))
        Text(label, color = if (selected) PrimaryText else Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, lineHeight = 12.sp)
    }
}

@Composable
private fun SideItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) Gold.copy(alpha = 0.16f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) Gold2 else Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
        Text(label, color = if (selected) Gold2 else Color(0xFF94A3B8), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SideButton(label: String, danger: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(if (danger) Rose.copy(alpha = 0.1f) else Color.White.copy(alpha = 0.05f))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = if (danger) Rose else Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun DashboardTab(
    sales: List<Sale>,
    products: List<Product>,
    isTablet: Boolean,
    onOpenProfit: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenStockLog: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenPOS: () -> Unit,
    onOpenProducts: () -> Unit
) {
    val todayFmt = remember { SimpleDateFormat("yyyyMMdd", Locale.US) }
    val today = todayFmt.format(Date())
    val monthFmt = remember { SimpleDateFormat("yyyyMM", Locale.US) }
    val month = monthFmt.format(Date())

    val todayTotal = sales.filter { todayFmt.format(Date(it.timestamp)) == today }.sumOf { it.total }
    val monthTotal = sales.filter { monthFmt.format(Date(it.timestamp)) == month }.sumOf { it.total }
    val totalStock = products.sumOf { it.stock }

    val sparkTotals = remember(sales) {
        val cal = Calendar.getInstance()
        val list = mutableListOf<Int>()
        for (i in 6 downTo 0) {
            cal.time = Date()
            cal.add(Calendar.DAY_OF_YEAR, -i)
            val key = todayFmt.format(cal.time)
            list.add(sales.filter { todayFmt.format(Date(it.timestamp)) == key }.sumOf { it.total })
        }
        list
    }
    val maxSpark = (sparkTotals.maxOrNull() ?: 1).coerceAtLeast(1)

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Today Sales
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1D2A42), Navy, Color(0xFF0B1220))))
                .clickable { onOpenProfit() }
                .padding(18.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Today Sales", color = Color(0xFF94A3B8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Tap for Profit →", color = Gold2, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
                Text(formatKs(todayTotal), color = Gold2, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(34.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    sparkTotals.forEachIndexed { idx, v ->
                        val ratio = (v.toFloat() / maxSpark).coerceIn(0.1f, 1f)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(ratio)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (idx == 6) Gold else Color.White.copy(alpha = 0.12f))
                        )
                    }
                }
            }
        }

        // Month Sales
        NeatCard(
            modifier = Modifier.clickable { onOpenCalendar() },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("This Month Sales", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(formatKs(monthTotal), color = PrimaryText, fontSize = if (isTablet) 26.sp else 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Tap to view calendar →", color = GoldDark, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
            }
        }

        // Stock Log Card
        NeatCard(
            modifier = Modifier.clickable { onOpenStockLog() },
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Navy),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Stock Log", color = PrimaryText, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Check stock added timestamps", color = Muted, fontSize = 11.sp)
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
            }
        }

        // Sales History Card
        NeatCard(
            modifier = Modifier.clickable { onOpenHistory() },
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Navy),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Sales History", color = PrimaryText, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    Text("View all receipts", color = Muted, fontSize = 11.sp)
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
            }
        }

        // Quick tiles
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickTile(
                icon = Icons.Rounded.PointOfSale,
                title = "New Sale",
                subtitle = "Open POS",
                modifier = Modifier.weight(1f),
                onClick = onOpenPOS
            )
            QuickTile(
                icon = Icons.Rounded.Inventory2,
                title = "Stock",
                subtitle = "$totalStock items",
                modifier = Modifier.weight(1f),
                onClick = onOpenProducts
            )
        }
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    NeatCard(modifier = modifier.clickable { onClick() }, contentPadding = PaddingValues(13.dp)) {
        Box(
            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(SurfaceAlt),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = GoldDark, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(title, color = PrimaryText, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
        Text(subtitle, color = Muted, fontSize = 10.5.sp)
    }
}

@Composable
fun ProfitSummaryDialog(sales: List<Sale>, onDismiss: () -> Unit) {
    val todayFmt = remember { SimpleDateFormat("yyyyMMdd", Locale.US) }
    val today = todayFmt.format(Date())
    val todaySales = sales.filter { todayFmt.format(Date(it.timestamp)) == today }

    val revenue = todaySales.sumOf { it.total }
    val discount = todaySales.sumOf { it.discountAmount }
    val cogs = todaySales.sumOf { s -> s.items.sumOf { (it.cost * it.qty) } }
    val netProfit = revenue - cogs
    val margin = if (revenue > 0) (netProfit * 100f / revenue) else 0f

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Today's Profit Summary", fontWeight = FontWeight.ExtraBold, color = PrimaryText, fontSize = 15.sp)
                TextButton(onClick = onDismiss) { Text("Close", color = Muted, fontWeight = FontWeight.Bold) }
            }
        },
        text = {
            Column {
                ProfitRow("Revenue (after discount)", formatKs(revenue), PrimaryText)
                ProfitRow("Cost of Goods Sold", "-${formatKs(cogs)}", Muted)
                ProfitRow("Discount Given", formatKs(discount), Rose)
                HorizontalDivider(color = LineGray, modifier = Modifier.padding(vertical = 6.dp))
                ProfitRow("Net Profit", formatKs(netProfit), Emerald, bold = true)
                ProfitRow("Profit Margin", "${String.format(Locale.US, "%.1f", margin)}%", GoldDark, bold = true)
                Spacer(Modifier.height(8.dp))
                Text(
                    "${todaySales.size} sales today",
                    color = Muted,
                    fontSize = 10.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun ProfitRow(label: String, value: String, valueColor: Color, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Muted, fontSize = 12.sp)
        Text(
            value,
            color = valueColor,
            fontSize = if (bold) 14.sp else 12.5.sp,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Bold
        )
    }
}

@Composable
fun StockLogTab(logs: List<StockLog>, isTablet: Boolean) {
    var query by remember { mutableStateOf("") }
    val filtered = logs.filter {
        query.isBlank() ||
            it.itemCode.contains(query, true) ||
            it.categoryName.contains(query, true) ||
            it.type.contains(query, true)
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.US) }
    val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.US) }

    val grouped = filtered
        .groupBy { dateFmt.format(Date(it.timestamp)) }
        .toList()

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            CompactSearchBox(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search code, category, type...",
                leadingIcon = Icons.Rounded.Search
            )
        }
        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(50)).background(SurfaceAlt),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = PrimaryText, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("No stock logs found", color = Muted, fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                grouped.forEach { (dateLabel, dayLogs) ->
                    item(key = "logdate_$dateLabel") {
                        Text(
                            dateLabel,
                            color = Muted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(dayLogs, key = { it.id }) { log ->
                        NeatCard(contentPadding = PaddingValues(horizontal = 13.dp, vertical = 12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            timeFmt.format(Date(log.timestamp)),
                                            color = Muted,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        val tagBg = when (log.type) {
                                            "NEW" -> Color(0xFFDCFCE7)
                                            "RESTOCK" -> Color(0xFFFEF3C7)
                                            else -> Color(0xFFE0F2FE)
                                        }
                                        val tagFg = when (log.type) {
                                            "NEW" -> Color(0xFF15803D)
                                            "RESTOCK" -> Color(0xFFB45309)
                                            else -> Color(0xFF0369A1)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(tagBg)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(log.type, color = tagFg, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        "${log.itemCode} · ${log.categoryName}",
                                        color = PrimaryText,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        "Size ${log.size} · ${log.color} · Qty ${log.qty} · Buy ${formatNum(log.cost)} / Sell ${formatNum(log.price)}",
                                        color = Muted,
                                        fontSize = 10.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "+${log.qty}",
                                        color = GoldDark,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        formatKs(log.cost * log.qty),
                                        color = Muted,
                                        fontSize = 9.5.sp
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
