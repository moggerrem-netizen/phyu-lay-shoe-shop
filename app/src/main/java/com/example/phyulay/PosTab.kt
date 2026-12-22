package com.example.phyulay

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosTab(
    shopId: String,
    products: List<Product>,
    db: FirebaseFirestore,
    scope: CoroutineScope,
    context: Context
) {
    val cart = remember { mutableStateListOf<SaleItem>() }
    var search by remember { mutableStateOf("") }
    var discountMode by remember { mutableStateOf("amount") }
    var discountText by remember { mutableStateOf("") }
    var paidText by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("Cash") }
    var lastSale by remember { mutableStateOf<Sale?>(null) }
    var processing by remember { mutableStateOf(false) }

    fun addProduct(p: Product) {
        val inCart = cart.firstOrNull { it.productId == p.id }?.qty ?: 0
        if (p.stock <= inCart) return
        val idx = cart.indexOfFirst { it.productId == p.id }
        if (idx >= 0) {
            cart[idx] = cart[idx].copy(qty = cart[idx].qty + 1)
        } else {
            cart.add(SaleItem(p.id, p.name, p.size, p.price, 1))
        }
    }

    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val code = result.contents
        if (!code.isNullOrBlank()) {
            val found = products.firstOrNull { it.barcode == code || it.id == code }
            if (found != null) {
                addProduct(found)
            } else {
                Toast.makeText(context, "Barcode မတွေ့ပါ: $code", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cameraPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scanLauncher.launch(ScanOptions().setPrompt("ပစ္စည်း Barcode ကို Scan ပါ"))
        }
    }

    val filtered = products.filter {
        search.isBlank() ||
            it.name.contains(search, true) ||
            it.size.contains(search, true) ||
            it.brand.contains(search, true) ||
            it.barcode.contains(search, true)
    }

    val subtotal = cart.sumOf { it.price * it.qty }
    val discountVal = discountText.toIntOrNull() ?: 0
    val discountAmount = when (discountMode) {
        "percent" -> (subtotal * discountVal / 100).coerceIn(0, subtotal)
        else -> discountVal.coerceIn(0, subtotal)
    }
    val netTotal = subtotal - discountAmount
    val paid = paidText.toIntOrNull() ?: netTotal
    val change = (paid - netTotal).coerceAtLeast(0)

    Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("ရှာဖွေရန် (အမည်/Size/Barcode)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                val hasPerm = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) {
                    scanLauncher.launch(ScanOptions().setPrompt("ပစ္စည်း Barcode ကို Scan ပါ"))
                } else {
                    cameraPermission.launch(Manifest.permission.CAMERA)
                }
            }) {
                Text("📷 Scan")
            }
        }

        Spacer(Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(filtered, key = { it.id }) { p ->
                val inCart = cart.firstOrNull { it.productId == p.id }?.qty ?: 0
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(p.name, fontWeight = FontWeight.Bold)
                            Text("${p.brand} ${p.size} • ${p.price} Ks • Stock ${p.stock}")
                        }
                        Button(
                            enabled = p.stock > inCart,
                            onClick = { addProduct(p) }
                        ) { Text("ထည့်") }
                    }
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

        Column(
            modifier = Modifier
                .heightIn(max = 310.dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (cart.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Cart (${cart.sumOf { it.qty }} ခု)", fontWeight = FontWeight.Bold)
                    TextButton(onClick = { cart.clear() }) { Text("ရှင်းမည်") }
                }

                cart.toList().forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("${item.name} (${item.size})", fontWeight = FontWeight.Bold)
                            Text("${item.price} x ${item.qty} = ${item.price * item.qty} Ks")
                        }
                        IconButton(onClick = {
                            val idx = cart.indexOfFirst { it.productId == item.productId }
                            if (idx >= 0) {
                                if (cart[idx].qty > 1) {
                                    cart[idx] = cart[idx].copy(qty = cart[idx].qty - 1)
                                } else {
                                    cart.removeAt(idx)
                                }
                            }
                        }) { Text("➖") }
                        IconButton(onClick = {
                            val prod = products.firstOrNull { it.id == item.productId }
                            if (prod != null) addProduct(prod)
                        }) { Text("➕") }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            Text("ငွေပေးချေမှုပုံစံ", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Cash", "KPay", "WavePay").forEach { m ->
                    FilterChip(
                        selected = paymentMethod == m,
                        onClick = { paymentMethod = m },
                        label = { Text(m) }
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Text("Discount", fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                Spacer(Modifier.width(8.dp))
                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it.filter { c -> c.isDigit() } },
                    label = { Text(if (discountMode == "percent") "%" else "Ks") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(4.dp))
            Text("စုစုပေါင်း: $subtotal Ks")
            Text("လျှော့စျေး: -$discountAmount Ks")
            Text(
                "ကျသင့်ငွေ: $netTotal Ks",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )

            OutlinedTextField(
                value = paidText,
                onValueChange = { paidText = it.filter { c -> c.isDigit() } },
                label = { Text("ရှင်းပြီးငွေ (Cash ဖြစ်လျှင်)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (paymentMethod == "Cash" && paidText.isNotBlank()) {
                Text("ပြန်အမ်းငွေ: $change Ks")
            }

            Spacer(Modifier.height(6.dp))
            Button(
                enabled = cart.isNotEmpty() && !processing,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    processing = true
                    scope.launch {
                        try {
                            val saleRef = db.collection("shops")
                                .document(shopId).collection("sales").document()
                            val datePart = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                            val receiptNo = "PL-$datePart-${(1000..9999).random()}"

                            val sale = Sale(
                                id = saleRef.id,
                                receiptNo = receiptNo,
                                items = cart.toList(),
                                subtotal = subtotal,
                                discountType = if (discountVal > 0) discountMode else "none",
                                discountValue = discountVal,
                                discountAmount = discountAmount,
                                total = netTotal,
                                paid = if (paymentMethod == "Cash") paid else netTotal,
                                change = if (paymentMethod == "Cash") change else 0,
                                paymentMethod = paymentMethod,
                                timestamp = System.currentTimeMillis()
                            )

                            val batch = db.batch()
                            batch.set(saleRef, sale)
                            cart.forEach { item ->
                                val prodRef = db.collection("shops")
                                    .document(shopId).collection("products")
                                    .document(item.productId)
                                batch.update(
                                    prodRef,
                                    "stock",
                                    FieldValue.increment(-item.qty.toLong())
                                )
                            }
                            batch.commit().await()

                            cart.clear()
                            discountText = ""
                            paidText = ""
                            lastSale = sale
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                        processing = false
                    }
                }
            ) {
                Text(if (processing) "ရှင်းနေသည်..." else "ဘောက်ချာထုတ်ပြီး ငွေရှင်းမည်")
            }
        }
    }

    val doneSale = lastSale
    if (doneSale != null) {
        ReceiptDialog(sale = doneSale, onDismiss = { lastSale = null })
    }
}
