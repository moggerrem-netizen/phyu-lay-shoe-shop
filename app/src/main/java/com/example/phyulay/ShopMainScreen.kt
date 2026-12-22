package com.example.phyulay

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Calendar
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
                    }.sortedBy { it.name }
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (isOwner) "Phyu Lay (ဆိုင်ရှင်)" else "Phyu Lay (ဝန်ထမ်း)")
                },
                actions = {
                    TextButton(onClick = onLogout) { Text("Logout") }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                if (isOwner) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Text("📊") },
                        label = { Text("Dashboard") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Text("📦") },
                        label = { Text("ပစ္စည်းများ") }
                    )
                }
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Text("🛒") },
                    label = { Text("အရောင်းတင်") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Text("🧾") },
                    label = { Text("မှတ်တမ်း") }
                )
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (selectedTab) {
                0 -> DashboardTab(products, sales)
                1 -> ProductsTab(shopId, products, db, isOwner)
                2 -> PosTab(shopId, products, db, scope, context)
                3 -> SalesHistoryTab(sales)
            }
        }
    }
}

@Composable
fun DashboardTab(products: List<Product>, sales: List<Sale>) {
    val todayFmt = remember { SimpleDateFormat("yyyyMMdd", Locale.US) }
    val today = todayFmt.format(Date())
    val monthFmt = remember { SimpleDateFormat("yyyyMM", Locale.US) }
    val month = monthFmt.format(Date())
    val displayFmt = remember { SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.US) }

    val todaySales = sales.filter { todayFmt.format(Date(it.timestamp)) == today }
    val monthSales = sales.filter { monthFmt.format(Date(it.timestamp)) == month }

    val todayTotal = todaySales.sumOf { it.total }
    val todayDiscount = todaySales.sumOf { it.discountAmount }
    val monthTotal = monthSales.sumOf { it.total }
    val lowStock = products.filter { it.stock <= 2 }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("📊 နေ့စဉ် အရောင်းအား", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(Modifier.weight(1f)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("ယနေ့ ရောင်းအား", style = MaterialTheme.typography.bodySmall)
                        Text("$todayTotal Ks", fontWeight = FontWeight.Bold)
                        Text("ဘောက်ချာ: ${todaySales.size} စောင်", style = MaterialTheme.typography.bodySmall)
                        Text("လျှော့စျေး: $todayDiscount Ks", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Card(Modifier.weight(1f)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("ယခုလ ရောင်းအား", style = MaterialTheme.typography.bodySmall)
                        Text("$monthTotal Ks", fontWeight = FontWeight.Bold)
                        Text("ဘောက်ချာ: ${monthSales.size} စောင်", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            Text("⚠️ Stock နည်းနေသော ပစ္စည်းများ", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }

        if (lowStock.isEmpty()) {
            item { Text("Stock နည်းနေတဲ့ ပစ္စည်း မရှိပါ", color = MaterialTheme.colorScheme.primary) }
        } else {
            items(lowStock, key = { it.id }) { p ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(p.name, fontWeight = FontWeight.Bold)
                            Text("Size ${p.size} • Stock ${p.stock}")
                        }
                        Text("${p.stock} ခု", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Text("🧾 မကြာသေးမီ ဘောက်ချာများ", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }

        if (sales.isEmpty()) {
            item { Text("အရောင်းမှတ်တမ်း မရှိသေးပါ") }
        } else {
            items(sales.take(5), key = { it.id }) { s ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp)) {
                        Text("${s.receiptNo} • ${s.total} Ks", fontWeight = FontWeight.Bold)
                        Text(displayFmt.format(Date(s.timestamp)), style = MaterialTheme.typography.bodySmall)
                        Text("Payment: ${s.paymentMethod}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
