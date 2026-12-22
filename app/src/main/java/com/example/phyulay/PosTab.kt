package com.example.phyulay

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
    var showCheckout by remember { mutableStateOf(false) }
    var lastSale by remember { mutableStateOf<Sale?>(null) }
    var processing by remember { mutableStateOf(false) }

    fun addProduct(p: Product) {
        val inCart = cart.firstOrNull { it.productId == p.id }?.qty ?: 0
        if (p.stock <= inCart) return
        val idx = cart.indexOfFirst { it.productId == p.id }
        if (idx >= 0) {
            cart[idx] = cart[idx].copy(qty = cart[idx].qty + 1)
        } else {
            cart.add(
                SaleItem(
                    productId = p.id,
                    itemCode = p.itemCode,
                    categoryName = p.categoryName,
                    size = p.size,
                    color = p.color,
                    price = p.price,
                    qty = 1
                )
            )
        }
    }

    fun decreaseProduct(productId: String) {
        val idx = cart.indexOfFirst { it.productId == productId }
        if (idx >= 0) {
            if (cart[idx].qty > 1) {
                cart[idx] = cart[idx].copy(qty = cart[idx].qty - 1)
            } else {
                cart.removeAt(idx)
            }
        }
    }

    // Item Code / Category Name / Size / Color နဲ့ ရှာဖွေခြင်း
    val filtered = products.filter {
        search.isBlank() ||
            it.itemCode.contains(search, true) ||
            it.categoryName.contains(search, true) ||
            it.size.contains(search, true) ||
            it.color.contains(search, true)
    }.sortedWith(compareBy({ it.itemCode }, { it.size }, { it.color }))

    val totalQty = cart.sumOf { it.qty }
    val totalKs = cart.sumOf { it.price * it.qty }

    Column(Modifier.fillMaxSize().background(Cream)) {
        // Search Input
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Item Code ရိုက်ထည့်ပါ / အမျိုးအစား / Size ရှာရန်") },
            leadingIcon = {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = GoldDark
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceWhite,
                unfocusedContainerColor = SurfaceWhite,
                focusedBorderColor = Gold,
                unfocusedBorderColor = LineGray
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        )

        // Product List
        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    Box(
                        Modifier.fillMaxWidth().padding(top = 60.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("ပစ္စည်း မတွေ့ပါ", color = Muted)
                    }
                }
            } else {
                items(filtered, key = { it.id }) { p ->
                    val qty = cart.firstOrNull { it.productId == p.id }?.qty ?: 0
                    val outOfStock = p.stock <= 0
                    val title = p.categoryName.ifBlank { p.itemCode }
                    val colorText = if (p.color.isNotBlank()) " • ${p.color}" else ""

                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, LineGray),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    title,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Navy,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "size-${p.size}$colorText",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Navy
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "Code: ${p.itemCode} • Stock ${p.stock}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (outOfStock) Rose else Muted
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    "${p.price} Ks",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = GoldDark
                                )
                            }

                            if (qty == 0) {
                                Button(
                                    enabled = !outOfStock,
                                    onClick = { addProduct(p) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Navy,
                                        contentColor = Gold,
                                        disabledContainerColor = Color(0xFFE2E8F0),
                                        disabledContentColor = Muted
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "ထည့်",
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFF1F5F9))
                                        .padding(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    IconButton(
                                        onClick = { decreaseProduct(p.id) },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(SurfaceWhite)
                                            .border(1.dp, LineGray, RoundedCornerShape(9.dp))
                                    ) {
                                        Icon(
                                            Icons.Rounded.Remove,
                                            contentDescription = "လျှော့",
                                            tint = Navy,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }

                                    Text(
                                        "$qty",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Navy,
                                        modifier = Modifier.width(22.dp),
                                        textAlign = TextAlign.Center
                                    )

                                    IconButton(
                                        enabled = p.stock > qty,
                                        onClick = { addProduct(p) },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(Navy)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Add,
                                            contentDescription = "တိုး",
                                            tint = Gold,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Cart Bar
        if (totalQty > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Navy)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "Cart ($totalQty ခု)",
                        color = Color(0xFF94A3B8),
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        "$totalKs Ks",
                        color = Gold,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Button(
                    onClick = { showCheckout = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold2,
                        contentColor = EspressoDark
                    ),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    Text("ငွေရှင်းမည်", fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    // Checkout Bottom Sheet
    if (showCheckout) {
        CheckoutSheet(
            cart = cart,
            onDismiss = { showCheckout = false },
            onDecrease = { pid -> decreaseProduct(pid) },
            onIncrease = { pid ->
                val prod = products.firstOrNull { it.id == pid }
                if (prod != null) addProduct(prod)
            },
            processing = processing,
            onConfirm = { method, ref, discMode, discVal, paidText ->
                processing = true
                scope.launch {
                    try {
                        val subtotal = cart.sumOf { it.price * it.qty }
                        val discountAmount = when (discMode) {
                            "percent" -> (subtotal * discVal / 100).coerceIn(0, subtotal)
                            else -> discVal.coerceIn(0, subtotal)
                        }
                        val netTotal = subtotal - discountAmount
                        val paid = if (method == "Cash") {
                            paidText.toIntOrNull() ?: netTotal
                        } else netTotal
                        val change = (paid - netTotal).coerceAtLeast(0)

                        val saleRef = db.collection("shops")
                            .document(shopId).collection("sales").document()
                        val datePart = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                        val receiptNo = "PL-$datePart-${Random.nextInt(1000, 9999)}"

                        val sale = Sale(
                            id = saleRef.id,
                            receiptNo = receiptNo,
                            items = cart.toList(),
                            subtotal = subtotal,
                            discountType = if (discVal > 0) discMode else "none",
                            discountValue = discVal,
                            discountAmount = discountAmount,
                            total = netTotal,
                            paid = paid,
                            change = change,
                            paymentMethod = method,
                            paymentRef = if (method == "Cash") "" else ref,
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
                        showCheckout = false
                        lastSale = sale
                    } catch (e: Exception) {
                        Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                    processing = false
                }
            }
        )
    }

    val doneSale = lastSale
    if (doneSale != null) {
        ReceiptDialog(sale = doneSale, onDismiss = { lastSale = null })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutSheet(
    cart: List<SaleItem>,
    onDismiss: () -> Unit,
    onDecrease: (String) -> Unit,
    onIncrease: (String) -> Unit,
    processing: Boolean,
    onConfirm: (method: String, ref: String, discMode: String, discVal: Int, paidText: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var paymentMethod by remember { mutableStateOf("Cash") }
    var paymentRef by remember { mutableStateOf("") }
    var discountMode by remember { mutableStateOf("amount") }
    var discountText by remember { mutableStateOf("") }
    var paidText by remember { mutableStateOf("") }

    val subtotal = cart.sumOf { it.price * it.qty }
    val discountVal = discountText.toIntOrNull() ?: 0
    val discountAmount = when (discountMode) {
        "percent" -> (subtotal * discountVal / 100).coerceIn(0, subtotal)
        else -> discountVal.coerceIn(0, subtotal)
    }
    val netTotal = subtotal - discountAmount
    val paid = paidText.toIntOrNull() ?: netTotal
    val change = (paid - netTotal).coerceAtLeast(0)

    val canConfirm = cart.isNotEmpty() && !processing &&
        (paymentMethod == "Cash" || paymentRef.length == 5)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 22.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                "ငွေရှင်းမည်",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Navy
            )

            Spacer(Modifier.height(10.dp))

            // Cart items compact list (Category Name + Size + Color ပြမည်)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Cream)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                cart.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                item.displayLabel(),
                                fontWeight = FontWeight.Bold,
                                color = Navy,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                "${item.price} × ${item.qty} = ${item.price * item.qty} Ks",
                                style = MaterialTheme.typography.labelSmall,
                                color = Muted
                            )
                        }
                     
