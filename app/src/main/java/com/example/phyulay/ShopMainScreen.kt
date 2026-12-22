package com.example.phyulay

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopMainScreen(profile: UserProfile, onLogout: () -> Unit) {
    val db = remember { FirebaseFirestore.getInstance() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shopId = profile.shopId
    val isOwner = profile.role == "owner"

    var selectedTab by remember { mutableIntStateOf(if (isOwner) 0 else 1) }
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
                    Text(
                        if (isOwner) "Phyu Lay (ဆိုင်ရှင်)"
                        else "Phyu Lay (ဝန်ထမ်း)"
                    )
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
                        icon = { Text("📦") },
                        label = { Text("ပစ္စည်းများ") }
                    )
                }
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Text("🛒") },
                    label = { Text("အရောင်းတင်") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Text("🧾") },
                    label = { Text("မှတ်တမ်း") }
                )
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (selectedTab) {
                0 -> ProductsTab(shopId, products, db, isOwner)
                1 -> PosTab(shopId, products, db, scope, context)
                2 -> SalesHistoryTab(sales)
            }
        }
    }
}
