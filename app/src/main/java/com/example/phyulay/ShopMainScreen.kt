package com.example.phyulay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopMainScreen(profile: UserProfile, onLogout: () -> Unit) {
    val db = remember { FirebaseFirestore.getInstance() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shopId = profile.shopId
    val isOwner = profile.role == "owner"

    var selectedTab by remember { mutableIntStateOf(if (isOwner) 0 else 2) }
    var showHistoryFromDashboard by remember { mutableStateOf(false) }
    var showCalendarFromDashboard by remember { mutableStateOf(false) }

    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    var sales by remember { mutableStateOf<List<Sale>>(emptyList()) }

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
        onDispose {
            prodReg.remove()
            salesReg.remove()
        }
    }

    // Dashboard မှ Calendar သို့
    if (showCalendarFromDashboard) {
        CalendarScreen(
            sales = sales,
            onBack = { showCalendarFromDashboard = false }
        )
        return
    }

    // Dashboard မှ စာရင်း သို့
    if (showHistoryFromDashboard) {
        SalesHistoryScreen(
            sales = sales,
            shopId = shopId,
            isOwner = isOwner,
            onBack = { showHistoryFromDashboard = false }
        )
        return
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        containerColor = Cream,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Navy,
                    titleContentColor = Color.White,
                    actionIconContentColor = Gold
                ),
                title = {
                    Text(
                        if (isOwner) "Phyu Lay • ဆိုင်ရှင်" else "Phyu Lay • ဝန်ထမ်း",
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    TextButton(onClick = onLogout) {
                        Text("Logout", color = Gold, fontWeight = FontWeight.Bold)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceWhite,
                windowInsets = NavigationBarDefaults.windowInsets
            ) {
                if (isOwner) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Rounded.Assessment, contentDescription = null) },
                        label = { Text("Dashboard") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Gold,
                            selectedTextColor = Navy,
                            indicatorColor = Navy,
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted
                        )
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Rounded.Inventory2, contentDescription = null) },
                        label = { Text("ပစ္စည်းများ") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Gold,
                            selectedTextColor = Navy,
                            indicatorColor = Navy,
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted
                        )
                    )
                }
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.PointOfSale, contentDescription = null) },
                    label = { Text("အရောင်းတင်") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Gold,
                        selectedTextColor = Navy,
                        indicatorColor = Navy,
                        unselectedIconColor = Muted,
                        unselectedTextColor = Muted
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null) },
                    label = { Text("စာရင်း") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Gold,
                        selectedTextColor = Navy,
                        indicatorColor = Navy,
                        unselectedIconColor = Muted,
                        unselectedTextColor = Muted
                    )
                )
            }
        }
    ) { padding ->
        Box(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .consumeWindowInsets(padding)
        ) {
            when (selectedTab) {
                0 -> DashboardTab(
                    products = products,
                    sales = sales,
                    onOpenHistory = { showHistoryFromDashboard = true },
                    onOpenCalendar = { showCalendarFromDashboard = true }
                )
                1 -> ProductsTab(shopId, products, db, isOwner)
                2 -> PosTab(shopId, products, db, scope, context)
                3 -> SalesHistoryScreen(
                    sales = sales,
                    shopId = shopId,
                    isOwner = isOwner,
                    onBack = { selectedTab = 0 }
                )
            }
        }
    }
}

@Composable
fun DashboardTab(
    products: List<Product>,
    sales: List<Sale>,
    onOpenHistory: () -> Unit,
    onOpenCalendar: () -> Unit
) {
    val todayFmt = remember { SimpleDateFormat("yyyyMMdd", Locale.US) }
    val today = todayFmt.format(Date())
    val monthFmt = remember { SimpleDateFormat("yyyyMM", Locale.US) }
    val month = monthFmt.format(Date())

    val todayTotal = sales.filter { todayFmt.format(Date(it.timestamp)) == today }.sumOf { it.total }
    val monthTotal = sales.filter { monthFmt.format(Date(it.timestamp)) == month }.sumOf { it.total }

    val lowStock = products.filter { it.stock <= 2 }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ယနေ့ အရောင်းအား
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Navy2, Navy)))
                    .padding(18.dp)
            ) {
                Column {
                    Text(
                        "ယနေ့ အရောင်းအား",
                        color = Color(0xFF94A3B8),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "$todayTotal Ks",
                        color = Gold,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        // ယခုလ အရောင်းအား (နှိပ်ရင် Calendar)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, LineGray),
                modifier = Modifier.fillMaxWidth().clickable { onOpenCalendar() }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("ယခုလ အရောင်းအား", style = MaterialTheme.typography.bodySmall, color = Muted)
                        Text(
                            "$monthTotal Ks",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Navy,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        Text(
                            "Calendar ကြည့်ရန် နှိပ်ပါ",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldDark,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = Muted
                    )
                }
            }
        }

        // စာရင်း ကတ်
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, LineGray),
                modifier = Modifier.fillMaxWidth().clickable { onOpenHistory() }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Navy),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = Gold
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "စာရင်း",
                            fontWeight = FontWeight.ExtraBold,
                            color = Navy,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "အရောင်းမှတ်တမ်းအားလုံး ကြည့်ရန်",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted
                        )
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = Muted
                    )
                }
            }
        }

        // Low Stock Alert
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(
                    Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = Rose,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Stock နည်းနေသော ပစ္စည်းများ",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
            }
        }

        if (lowStock.isEmpty()) {
            item {
                Text(
                    "Stock နည်းနေတဲ့ ပစ္စည်း မရှိပါ",
                    color = Emerald,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            items(lowStock, key = { it.id }) { p ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFFECDD3)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val title = p.categoryName.ifBlank { p.itemCode }
                            val colorStr = if (p.color.isNotBlank()) " • ${p.color}" else ""
                            Text(
                                "$title — Size ${p.size}$colorStr",
                                fontWeight = FontWeight.Bold,
                                color = Navy
                            )
                            Text(
                                "${p.stock} ခုသာ",
                                color = Rose,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFFFE4E6))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.25f)
                                    .height(6.dp)
                                    .background(Rose)
                            )
                        }
                    }
                }
            }
        }
    }
}
