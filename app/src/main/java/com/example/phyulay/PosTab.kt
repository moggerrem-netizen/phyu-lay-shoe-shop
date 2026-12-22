package com.example.phyulay

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
    var search by remember { mutableStateOf("") }
    var discountMode by remember { mutableStateOf("amount") }
    var discountText by remember { mutableStateOf("") }
    var paidText by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("Cash") }
    var paymentRef by remember { mutableStateOf("") }
    var lastSale by remember { mutableStateOf<Sale?>(null) }
    var processing by remember { mutableStateOf(false) }

    fun addProduct(p: Product) {
        val inCart = cart.firstOrNull { it.productId == p.id }?.qty ?: 0
        if (p.stock <= inCart) return
        val idx = cart.indexOfFirst { it.productId == p.id }
        if (idx >= 0) {
            cart[idx] = cart[idx].copy(qty = cart[idx].qty + 1)
        } else {
            cart.add(SaleItem(p.id, p.itemCode, p.size, p.price, 1))
        }
    }

    val filtered = products.filter {
        search.isBlank() ||
            it.itemCode.contains(search, true) ||
            it.size.contains(search, true)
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

    val canCheckout = cart.isNotEmpty() && !processing &&
        (paymentMethod == "Cash" || paymentRef.length == 5)

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Item Code / Size ရှာရန်") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceWhite,
                unfocusedContainerColor = SurfaceWhite,
                focusedBorderColor = Gold,
                unfocusedBorderColor = LineGray
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { p ->
                val inCart = cart.firstOrNull { it.productId == p.id }?.qty ?: 0
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, LineGray),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                p.itemCode,
                                fontWeight = FontWeight.ExtraBold,
                                color = Navy,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "Size ${p.size} • ${p.price} Ks • Stock ${p.stock}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted
                            )
                        }
                        Button(
                            enabled = p.stock > inCart,
                            onClick = { addProduct(p) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Navy,
                                contentColor = Gold
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ထည့်", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = LineGray)

        Column(
            modifier = Modifier
                .heightIn(max = 350.dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (cart.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Cart (${cart.sumOf { it.qty }} ခု)", fontWeight = FontWeight.Bold, color = Navy)
                    TextButton(onClick = { cart.clear() }) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = Rose)
                        Spacer(Modifier.width(4.dp))
                        Text("ရှင်းမည်", color = Rose)
                    }
                }

                cart.toList().forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${item.itemCode} (Size ${item.size})",
                                fontWeight = FontWeight.Bold,
                                color = Navy
                            )
                            Text(
                                "${item.price} × ${item.qty} = ${item.price * item.qty} Ks",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted
                            )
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
                        }) {
                            Icon(Icons.Rounded.Remove, contentDescription = null, tint = Navy)
                        }
                        IconButton(onClick = {
                            val prod = products.firstOrNull { it.id == item.productId }
                            if (prod != null) addProduct(prod)
                        }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = Navy)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            Text("ငွေပေးချေမှုပုံစံ", fontWeight = FontWeight.Bold, color = Navy)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Cash", "KPay", "WavePay").forEach { m ->
                    val selected = paymentMethod == m
                    FilterChip(
                        selected = selected,
                        onClick = {
                            paymentMethod = m
                            if (m == "Cash") paymentRef = ""
                        },
                        label = { Text(m, fontWeight = FontWeight.Bold) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (paymentMethod == "KPay" || paymentMethod == "WavePay") {
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFFFBEB))
                        .padding(10.dp)
                ) {
                    Text(
                        "လုပ်ငန်းစဉ်အမှတ် (နောက်ဆုံး ၅ လုံး)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Navy
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = paymentRef,
                        onValueChange = { paymentRef = it.filter { c -> c.isDigit() }.take(5) },
                        placeholder = { Text("ဥပမာ - 48291") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceWhite,
                            unfocusedContainerColor = SurfaceWhite,
                            focusedBorderColor = Gold2,
                            unfocusedBorderColor = LineGray
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "KPay / WavePay မှ ရရှိသော နောက်ဆုံးဂဏန်း ၅ လုံးကို ထည့်ပါ",
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("Discount", fontWeight = FontWeight.Bold, color = Navy)
            Spacer(Modifier.height(6.dp))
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
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(8.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, LineGray),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("စုစုပေါင်း", color = Muted)
                        Text("$subtotal Ks", color = Navy)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("လျှော့စျေး", color = Muted)
                        Text("-$discountAmount Ks", color = Rose)
                    }
                    HorizontalDivider(Modifier.padding(vertical = 6.dp), color = LineGray)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("ကျသင့်ငွေ", fontWeight = FontWeight.ExtraBold, color = Navy)
                        Text("$netTotal Ks", fontWeight = FontWeight.ExtraBold, color = GoldDark)
                    }
                }
            }

            if (paymentMethod == "Cash") {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = paidText,
                    onValueChange = { paidText = it.filter { c -> c.isDigit() } },
                    label = { Text("ရှင်းပြီးငွေ") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (paidText.isNotBlank()) {
                    Text(
                        "ပြန်အမ်းငွေ: $change Ks",
                        fontWeight = FontWeight.Bold,
                        color = Emerald,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Button(
                enabled = canCheckout,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Gold2, contentColor = EspressoDark),
                onClick = {
                    processing = true
                    scope.launch {
                        try {
                            val saleRef = db.collection("shops")
                                .document(shopId).collection("sales").document()
                            val datePart = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                            val receiptNo = "PL-$datePart-${Random.nextInt(1000, 9999)}"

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
                                paymentRef = if (paymentMethod == "Cash") "" else paymentRef,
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
                            paymentRef = ""
                            lastSale = sale
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                        processing = false
                    }
                }
            ) {
                Text(
                    if (processing) "ရှင်းနေသည်..." else "ဘောက်ချာထုတ်ပြီး ငွေရှင်းမည်",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = MaterialTheme.typography.titleMedium.fontSize
                )
            }
        }
    }

    val doneSale = lastSale
    if (doneSale != null) {
        ReceiptDialog(sale = doneSale, onDismiss = { lastSale = null })
    }
}
