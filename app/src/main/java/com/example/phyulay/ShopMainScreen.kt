package com.example.phyulay

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.ReceiptLong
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
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    var showStaffScreen by remember { mutableStateOf(false) }
    var askLogout by remember { mutableStateOf(false) }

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

    if (showStaffScreen && isOwner) {
        StaffManagementScreen(
            shopId = shopId,
            onBack = { showStaffScreen = false }
        )
        return
    }

    if (showCalendarFromDashboard) {
        CalendarScreen(
            sales = sales,
            onBack = { showCalendarFromDashboard = false }
        )
        return
    }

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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Navy)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isOwner) "Phyu Lay • ဆိုင်ရှင်" else "Phyu Lay • ဝန်ထမ်း",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isOwner) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable { showStaffScreen = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.PersonAdd,
                                    contentDescription = "ဝန်ထမ်းများ",
                                    tint = GoldLight,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = "Logout",
                            color = Gold,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { askLogout = true }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        },
        bottomBar = {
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
                    if (isOwner) {
                        NeatBottomNavItem(
                            selected = selectedTab == 0,
                            icon = Icons.Rounded.Assessment,
                            label = "Dashboard",
                            onClick = { selectedTab = 0 }
                        )
                        NeatBottomNavItem(
                            selected = selectedTab == 1,
                            icon = Icons.Rounded.Inventory2,
                            label = "ပစ္စည်းများ",
                            onClick = { selectedTab = 1 }
                        )
                    }
                    NeatBottomNavItem(
                        selected = selectedTab == 2,
                        icon = Icons.Rounded.PointOfSale,
                        label = "အရောင်းတင်",
                        onClick = { selectedTab = 2 }
                    )
                    NeatBottomNavItem(
                        selected = selectedTab == 3,
                        icon = Icons.Rounded.ReceiptLong,
                        label = "စာရင်း",
                        onClick = { selectedTab = 3 }
                    )
                }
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
                    onBack = { selectedTab = if (isOwner) 0 else 2 }
                )
            }
        }
    }

    if (askLogout) {
        AlertDialog(
            onDismissRequest = { askLogout = false },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text("Logout လုပ်မည်လား?", fontWeight = FontWeight.ExtraBold, color = Navy)
            },
            text = {
                Text(
                    "အကောင့်ထဲမှ ထွက်ပြီး Login မျက်နှာပြင်သို့ ပြန်သွားပါမည်။",
                    color = Muted,
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { askLogout = false },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("မထွက်တော့ပါ", color = Navy, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            askLogout = false
                            onLogout()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Rose,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Logout", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        )
    }
}

@Composable
fun DashboardTab(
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

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        // 1. Today Sales
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(Navy2, Navy)))
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Column {
                    Text(
                        "ယနေ့ အရောင်းအား",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        formatKs(todayTotal),
                        color = Gold,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // 2. Month Sales (Calendar)
        item {
            NeatCard(
                modifier = Modifier.clickable { onOpenCalendar() },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "ယခုလ အရောင်းအား",
                            color = Muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            formatKs(monthTotal),
                            color = Navy,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Calendar ကြည့်ရန် နှိပ်ပါ",
                            color = GoldDark,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = Muted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // 3. History Card
        item {
            NeatCard(
                modifier = Modifier.clickable { onOpenHistory() },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Navy),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = Gold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "စာရင်း",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Navy
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "အရောင်းမှတ်တမ်းအားလုံး ကြည့်ရန်",
                            fontSize = 11.sp,
                            color = Muted
                        )
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = Muted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
