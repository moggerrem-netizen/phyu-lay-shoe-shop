package com.example.phyulay

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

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
    var discountMode by remember { mutableStateOf("amount") }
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

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Text("ပစ္စည်းရွေးပါ", fontWeight = FontWeight.Bold)
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(products, key = { it.id }) { p ->
                val inCart = cart.firstOrNull { it.productId == p.id }?.qty ?: 0
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(10.dp),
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
                        ) {
                            Text("ထည့်")
                        }
                    }
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

        Column(
            modifier = Modifier
                .heightIn(max = 300.dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (cart.isNotEmpty()) {
                Text(
                    "Cart (${cart.sumOf { it.qty }} ခု)",
                    fontWeight = FontWeight.Bold
                )
                cart.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "${item.name} (${item.size}) x${item.qty}",
                            modifier = Modifier.weight(1f)
                        )
                        Text("${item.price * item.qty} Ks")
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            Text("Discount ရွေးပါ")
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = discountMode == "amount",
                    onClick = { discountMode = "amount" },
                    label = { Text("ငွေပမာဏ") }
                )
                Spacer(Modifier.width(6.dp))
                FilterChip(
                    selected = discountMode == "percent",
                    onClick = { discountMode = "percent" },
                    label = { Text("ရာခိုင်နှုန်း %") }
                )
            }
            OutlinedTextField(
                value = discountText,
                onValueChange = { discountText = it.filter { c -> c.isDigit() } },
                label = { Text(if (discountMode == "percent") "Discount %" else "Discount Ks") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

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
                label = { Text("ရှင်းပြီးငွေ") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (paidText.isNotBlank()) {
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
                            val receiptNo = "PL-${Random.nextInt(100000, 999999)}"
                            val sale = Sale(
                                id = saleRef.id,
                                receiptNo = receiptNo,
                                items = cart.toList(),
                                subtotal = subtotal,
                                discountType = if (discountVal > 0) discountMode else "none",
                                discountValue = discountVal,
                                discountAmount = discountAmount,
                                total = netTotal,
                                paid = paid,
                                change = change,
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
                            Toast.makeText(
                                context,
                                "Error: ${e.message}",
                                Toast.LENGTH_LONG
                            ).show()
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
