package com.example.phyulay

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.clickable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutSheet(
    cart: List<SaleItem>,
    products: List<Product>,
    onDismiss: () -> Unit,
    onStep: (variantId: String, delta: Int) -> Unit,
    shopId: String,
    db: FirebaseFirestore,
    scope: CoroutineScope,
    context: Context,
    onSuccess: (Sale) -> Unit
) {
    var paymentMethod by remember { mutableStateOf("KPay") }
    var paymentRef by remember { mutableStateOf("") }
    var discountMode by remember { mutableStateOf("amount") }
    var discountText by remember { mutableStateOf("") }
    var paidText by remember { mutableStateOf("") }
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

    val canConfirm = cart.isNotEmpty() && !processing &&
        (paymentMethod == "Cash" || paymentRef.length == 5)

    ModalBottomSheet(
        onDismissRequest = { if (!processing) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("ငွေရှင်းမည်", color = Navy, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(3.dp))
                    Text("ပစ္စည်း — ${cart.sumOf { it.qty }} ခု", color = Muted, fontSize = 11.5.sp)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF1F5F9))
                        .border(1.dp, LineGray, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text("ပိတ်", color = Navy, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.clickable { if (!processing) onDismiss() })
                }
            }

            Spacer(Modifier.height(12.dp))

            // Cart items with -/+ steppers
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                cart.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(Cream)
                            .border(1.dp, LineGray, RoundedCornerShape(13.dp))
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${item.categoryName} size-${item.size} ${item.color}".trim(),
                                color = Navy,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "${formatNum(item.price)} × ${item.qty} = ${formatKs(item.price * item.qty)}",
                                color = Muted,
                                fontSize = 10.5.sp
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SurfaceWhite)
                                    .border(1.dp, LineGray, RoundedCornerShape(8.dp))
                                    .clickable { onStep(item.productId, -1) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("−", color = Navy, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Text(
                                "${item.qty}",
                                color = Navy,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.width(22.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Navy)
                                    .clickable { onStep(item.productId, 1) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("+", color = Gold, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Payment method
            Text("ငွေပေးချေမှုပုံစံ", color = Navy, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(7.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Cash", "KPay").forEach { m ->
                    val sel = paymentMethod == m
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (sel) Navy else SurfaceWhite)
                            .border(1.5.dp, if (sel) Navy else LineGray, RoundedCornerShape(11.dp))
                            .clickable {
                                paymentMethod = m
                                if (m == "Cash") paymentRef = ""
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            m,
                            color = if (sel) Gold else Muted,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            if (paymentMethod == "KPay") {
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFFFFFBEB))
                        .border(1.5.dp, Gold2, RoundedCornerShape(13.dp))
                        .padding(11.dp)
                ) {
                    Text(
                        "လုပ်ငန်းစဉ်အမှတ် (နောက်ဆုံး ၅ လုံး)",
                        color = Navy,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = paymentRef,
                        onValueChange = { paymentRef = it.filter { c -> c.isDigit() }.take(5) },
                        placeholder = { Text("ဥပမာ — 48291") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(11.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceWhite,
                            unfocusedContainerColor = SurfaceWhite,
                            focusedBorderColor = Gold2,
                            unfocusedBorderColor = LineGray
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Discount
            Text("Discount", color = Navy, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(7.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("amount" to "Ks", "percent" to "%").forEach { (mode, lbl) ->
                    val sel = discountMode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (sel) GoldLight else SurfaceWhite)
                            .border(1.5.dp, if (sel) Gold2 else LineGray, RoundedCornerShape(11.dp))
                            .clickable { discountMode = mode }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Text(
                            lbl,
                            color = if (sel) Navy else Muted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it.filter { c -> c.isDigit() } },
                    placeholder = { Text(if (discountMode == "percent") "%" else "Ks") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))

            // Summary card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Cream)
                    .border(1.dp, LineGray, RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("စုစုပေါင်း", color = Muted, fontSize = 12.sp)
                    Text(formatKs(subtotal), color = Navy, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("လျှော့စျေး", color = Muted, fontSize = 12.sp)
                    Text("-${formatKs(discountAmount)}", color = Rose, fontSize = 12.sp)
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = LineGray)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("ကျသင့်ငွေ", color = Navy, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text(formatKs(netTotal), color = GoldDark, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            if (paymentMethod == "Cash") {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = paidText,
                    onValueChange = { paidText = it.filter { c -> c.isDigit() } },
                    label = { Text("ရှင်းပြီးငွေ (မထည့်ရင် ကျသင့်ငွေအတိုင်း)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (paidText.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "ပြန်အမ်းငွေ: ${formatKs(change)}",
                        color = Emerald,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Button(
                enabled = canConfirm,
                onClick = {
                    processing = true
                    scope.launch {
                        try {
                            // Verify stock again (someone else might have bought)
                            var stockError: String? = null
                            cart.forEach { item ->
                                val prod = products.firstOrNull { it.id == item.productId }
                                if (prod == null) {
                                    stockError = "${item.categoryName} ကို ရှာမတွေ့ပါ"
                                } else if (prod.stock < item.qty) {
                                    stockError = "${item.categoryName} (Size ${item.size} ${item.color}) — လက်ကျန် ${prod.stock} ခုသာ ရှိပါသည်"
                                }
                            }
                            if (stockError != null) {
                                Toast.makeText(context, stockError, Toast.LENGTH_LONG).show()
                                processing = false
                                return@launch
                            }

                            val saleRef = db.collection("shops").document(shopId).collection("sales").document()
                            val datePart = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                            val receiptNo = "PL-$datePart-${(1000..9999).random()}"

                            val sale = Sale(
                                id = saleRef.id,
                                receiptNo = receiptNo,
                                items = cart.map {
                                    SaleItem(
                                        productId = it.productId,
                                        itemCode = it.itemCode,
                                        categoryName = it.categoryName,
                                        size = it.size,
                                        color = it.color,
                                        price = it.price,
                                        qty = it.qty
                                    )
                                },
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

                            Toast.makeText(context, "ငွေရှင်းပြီးပါပြီ — $receiptNo", Toast.LENGTH_LONG).show()
                            onSuccess(sale)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                        } finally {
                            processing = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold2,
                    contentColor = EspressoDark
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (processing) {
                    CircularProgressIndicator(color = EspressoDark, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                } else {
                    Text("ဘောက်ချာထုတ်ပြီး ငွေရှင်းမည်", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
            }
        }
    }
}
