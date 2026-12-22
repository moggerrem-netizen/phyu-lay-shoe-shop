package com.example.phyulay

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

// ---------------- Models ----------------
data class UserProfile(
    val uid: String = "",
    val email: String = "",
    val role: String = "staff",
    val shopId: String = ""
)

data class Product(
    val id: String = "",
    val name: String = "",
    val price: Int = 0,
    val size: String = "",
    val stock: Int = 0
)

data class SaleItem(
    val productId: String = "",
    val name: String = "",
    val size: String = "",
    val price: Int = 0,
    val qty: Int = 0
)

data class Sale(
    val id: String = "",
    val receiptNo: String = "",
    val items: List<SaleItem> = emptyList(),
    val subtotal: Int = 0,
    val discountType: String = "none", // "none", "percent", "amount"
    val discountValue: Int = 0,
    val discountAmount: Int = 0,
    val total: Int = 0,
    val paid: Int = 0,
    val change: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

// ---------------- Main Activity ----------------
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { AuthFlow() } }
    }
}

@Composable
fun AuthFlow() {
    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }
    val scope = rememberCoroutineScope()

    var user by remember { mutableStateOf(auth.currentUser) }
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(user) {
        val u = user
        if (u != null) {
            loading = true
            try {
                val doc = db.collection("users").document(u.uid).get().await()
                profile = doc.toObject(UserProfile::class.java)
                    ?: UserProfile(u.uid, u.email ?: "", "staff", "")
            } catch (e: Exception) {
                error = e.message
            }
            loading = false
        } else {
            profile = null
        }
    }

    when {
        loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        user == null -> AuthScreen(
            onDone = { user = auth.currentUser },
            auth = auth, db = db, scope = scope,
            error = error, setError = { error = it }
        )
        else -> {
            val p = profile
            if (p == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                ShopMainScreen(profile = p, onLogout = {
                    auth.signOut(); user = null
                })
            }
        }
    }
}

// ---------------- Auth Screen ----------------
@Composable
fun AuthScreen(
    onDone: () -> Unit,
    auth: FirebaseAuth,
    db: FirebaseFirestore,
    scope: kotlinx.coroutines.CoroutineScope,
    error: String?,
    setError: (String?) -> Unit
) {
    var isRegister by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("staff") }
    var shopId by remember { mutableStateOf("") }
    var shopName by remember { mutableStateOf("Phyu Lay") }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            if (isRegister) "Phyu Lay — အကောင့်ဖွင့်" else "Phyu Lay — Login",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = email, onValueChange = { email = it.trim() },
            label = { Text("Email") }, singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            label = { Text("Password") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        if (isRegister) {
            Spacer(Modifier.height(12.dp))
            Text("အခန်းကဏ္ဍ ရွေးပါ")
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = role == "owner", onClick = { role = "owner" })
                Text("ဆိုင်ရှင်")
                Spacer(Modifier.width(12.dp))
                RadioButton(selected = role == "staff", onClick = { role = "staff" })
                Text("ဝန်ထမ်း")
            }
            if (role == "owner") {
                OutlinedTextField(
                    value = shopName, onValueChange = { shopName = it },
                    label = { Text("ဆိုင်နာမည်") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                OutlinedTextField(
                    value = shopId, onValueChange = { shopId = it.trim() },
                    label = { Text("Shop ID") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                setError(null)
                scope.launch {
                    try {
                        if (isRegister) {
                            val result = auth.createUserWithEmailAndPassword(email, password).await()
                            val uid = result.user?.uid ?: return@launch
                            if (role == "owner") {
                                val shopRef = db.collection("shops").document()
                                val sid = shopRef.id
                                db.collection("users").document(uid).set(
                                    UserProfile(uid, email, "owner", sid)
                                ).await()
                                shopRef.set(mapOf("name" to shopName, "ownerUid" to uid)).await()
                            } else {
                                if (shopId.isBlank()) { setError("Shop ID ထည့်ပါ"); return@launch }
                                val shop = db.collection("shops").document(shopId).get().await()
                                if (!shop.exists()) { setError("Shop ID မမှန်ပါ"); return@launch }
                                db.collection("users").document(uid).set(
                                    UserProfile(uid, email, "staff", shopId)
                                ).await()
                            }
                        } else {
                            auth.signInWithEmailAndPassword(email, password).await()
                        }
                        onDone()
                    } catch (e: Exception) {
                        setError(e.message ?: "Error")
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (isRegister) "အကောင့်ဖွင့်" else "Login") }

        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { isRegister = !isRegister; setError(null) }) {
            Text(if (isRegister) "အကောင့်ရှိပြီးသားလား? Login" else "Register လုပ်မည်")
        }
    }
}

// ---------------- Main Shop Screen ----------------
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

    // Real-time listeners
    DisposableEffect(shopId) {
        val prodReg: ListenerRegistration = db.collection("shops")
            .document(shopId).collection("products")
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    products = snap.toObjects(Product::class.java).sortedBy { it.name }
                }
            }
        val salesReg: ListenerRegistration = db.collection("shops")
            .document(shopId).collection("sales")
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    sales = snap.toObjects(Sale::class.java).sortedByDescending { it.timestamp }
                }
            }
        onDispose { prodReg.remove(); salesReg.remove() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Phyu Lay (${if (isOwner) "ဆိုင်ရှင်" else "ဝန်ထမ်း"})") },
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

// ---------------- Products Tab (Owner Manage / Staff View) ----------------
@Composable
fun ProductsTab(
    shopId: String,
    products: List<Product>,
    db: FirebaseFirestore,
    isOwner: Boolean
) {
    val scope = rememberCoroutineScope()
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Product?>(null) }

    Box(Modifier.fillMaxSize()) {
        if (products.isEmpty()) {
            Text("ပစ္စည်းမရှိသေးပါ", modifier = Modifier.align(Alignment.Center))
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(products, key = { it.id }) { p ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable(enabled = isOwner) {
                        editing = p; showDialog = true
                    }
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.name, fontWeight = FontWeight.Bold)
                            Text("Size: ${p.size} • ${p.price} Ks")
                            Text(
                                "Stock: ${p.stock}",
                                color = if (p.stock <= 2) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                        if (isOwner) Text("✏️")
                    }
                }
            }
        }

        if (isOwner) {
            FloatingActionButton(
                onClick = { editing = null; showDialog = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            ) { Text("+") }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf(editing?.name ?: "") }
        var price by remember { mutableStateOf(editing?.price?.toString() ?: "") }
        var size by remember { mutableStateOf(editing?.size ?: "") }
        var stock by remember { mutableStateOf(editing?.stock?.toString() ?: "0") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editing == null) "ပစ္စည်းအသစ်" else "ပြင်ဆင်ရန်") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("အမည်") }, singleLine = true)
                    OutlinedTextField(price, { price = it.filter { c -> c.isDigit() } }, label = { Text("ဈေးနှုန်း") }, singleLine = true)
                    OutlinedTextField(size, { size = it }, label = { Text("Size") }, singleLine = true)
                    OutlinedTextField(stock, { stock = it.filter { c -> c.isDigit() } }, label = { Text("အရေအတွက် (Stock)") }, singleLine = true)
                    if (editing != null) {
                        TextButton(onClick = {
                            scope.launch {
                                db.collection("shops").document(shopId)
                                    .collection("products").document(editing!!.id).delete().await()
                                showDialog = false
                            }
                        }) { Text("ဖျက်မည်", color = MaterialTheme.colorScheme.error) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = price.toIntOrNull() ?: 0
                    val s = stock.toIntOrNull() ?: 0
                    if (name.isNotBlank() && p > 0) {
                        scope.launch {
                            val col = db.collection("shops").document(shopId).collection("products")
                            if (editing == null) {
                                col.add(Product(name = name.trim(), price = p, size = size.trim(), stock = s)).await()
                            } else {
                                col.document(editing!!.id).set(
                                    editing!!.copy(name = name.trim(), price = p, size = size.trim(), stock = s)
                                ).await()
                            }
                            showDialog = false
                        }
                    }
                }) { Text("သိမ်း") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("ပယ်ဖျက်") } }
        )
    }
}

// ---------------- POS Tab (Sales + Discount + Checkout) ----------------
@Composable
fun PosTab(
    shopId: String,
    products: List<Product>,
    db: FirebaseFirestore,
    scope: kotlinx.coroutines.CoroutineScope,
    context: android.content.Context
) {
    val cart = remember { mutableStateListOf<SaleItem>() }
    var discountMode by remember { mutableStateOf("amount") } // "amount" or "percent"
    var discountText by remember { mutableStateOf("") }
    var paidText by remember { mutableStateOf("") }
    var lastSale by remember { mutableStateOf<Sale?>(null) }
    var processing by remember { mutableStateOf(false) }

    val subtotal = cart.sumOf { it.price * it.qty }
    val discountVal = discountText.toIntOrNull() ?: 0
    val discountAmount = when (discountMode) {
        "percent" -> (subtotal * discountVal / 100).coerceIn(0, subtotal)
        else -> discountVal.coerceIn(0, subtotal)
    }
    val netTotal = subtotal - discountAmount
    val paid = paidText.toIntOrNull() ?: netTotal
    val change = (paid - netTotal).coerceAtLeast(0)

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text("ပစ္စည်းရွေးပါ", fontWeight = FontWeight.Bold)
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(products, key = { it.id }) { p ->
                val inCart = cart.firstOrNull { it.productId == p.id }?.qty ?: 0
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(p.name, fontWeight = FontWeight.Bold)
                            Text("Size ${p.size} • ${p.price} Ks • Stock ${p.stock}")
                        }
                        Button(
                            enabled = p.stock > inCart,
                            onClick = {
                                val idx = cart.indexOfFirst { it.productId == p.id }
                                if (idx >= 0) {
                                    cart[idx] = cart[idx].copy(qty = cart[idx].qty + 1)
                                } else {
                                    cart.add(SaleItem(p.id, p.name, p.size, p.price, 1))
                                }
                            }
                        ) { Text("ထည့်") }
                    }
                }
            }
        }

        HorizontalDivider(Modifier.padding(vertical = 6.dp))

        // Cart Summary & Discount
        Column(Modifier.verticalScroll(rememberScrollState())) {
            if (cart.isNotEmpty()) {
                Text("Cart (${cart.sumOf { it.qty }} ခု)", fontWeight = FontWeight.Bold)
                cart.forEach { item ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${item.name} (${item.size}) x${item.qty}", modifier = Modifier.weight(1f))
                        Text("${item.price * item.qty} Ks")
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Discount: ")
                FilterChip(
                    selected = discountMode == "amount",
                    onClick = { discountMode = "amount" },
                    label = { Text("Ks") }
                )
                Spacer(Modifier.width(6.dp))
                FilterChip(
                    selected = discountMode == "percent",
                    onClick = { discountMode = "percent" },
                    label = { Text("%") }
                )
                Spacer(Modifier.width(8.dp)
