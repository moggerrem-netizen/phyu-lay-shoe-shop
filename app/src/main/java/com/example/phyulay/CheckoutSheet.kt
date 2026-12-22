package com.example.phyulay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutSheet(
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
            Text("ငွေရှင်းမည်", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Navy)
            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Cream).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                cart.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.displayLabel(), fontWeight = FontWeight.Bold, color = Navy, style = MaterialTheme.typography.bodySmall)
                            Text("${item.price} × ${item.qty} = ${item.price * item.qty} Ks", style = MaterialTheme.typography.labelSmall, color = Muted)
                        }
                        IconButton(onClick = { onDecrease(item.productId) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Remove, contentDescription = null, tint = Navy, modifier = Modifier.size(16.dp))
                        }
                        Text("${item.qty}", fontWeight = FontWeight.Bold, color = Navy, modifier = Modifier.width(20.dp), textAlign = TextAlign.Center)
                        IconButton(onClick = { onIncrease(item.productId) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = Navy, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("ငွေပေးချေမှုပုံစံ", fontWeight = FontWeight.ExtraBold, color = Navy, style = MaterialTheme.typography.labelLarge)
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
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Navy, selectedLabelColor = Gold)
                    )
                }
            }

            if (paymentMethod == "KPay" || paymentMethod == "WavePay") {
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFFBEB))
                        .border(1.dp, Gold2.copy(alpha = 0.55f), RoundedCornerShape(12.dp)).padding(10.dp)
                ) {
                    Text("လုပ်ငန်းစဉ်အမှတ် (နောက်ဆုံး ၅ လုံး)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Navy)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = paymentRef,
                        onValueChange = { paymentRef = it.filter { c -> c.isDigit() }.take(5) },
                        placeholder = { Text("ဥပမာ - 48291") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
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
            Text("Discount", fontWeight = FontWeight.ExtraBold, color = Navy, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = discountMode == "amount", onClick = { discountMode = "amount" }, label = { Text("Ks", fontWeight = FontWeight.Bold) })
                FilterChip(selected = discountMode == "percent", onClick = { discountMode = "percent" }, label = { Text("%", fontWeight = FontWeight.Bold) })
                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it.filter { c -> c.isDigit() } },
                    placeholder = { Text(if (discountMode == "percent") "%" else "Ks") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Cream)
                    .border(1.dp, LineGray, RoundedCornerShape(14.dp)).padding(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("စုစုပေါင်း", color = Muted)
                    Text("$subtotal Ks", color = Navy, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("လျှော့စျေး", color = Muted)
                    Text("-$discountAmount Ks", color = Rose)
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = LineGray)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("ကျသင့်ငွေ", fontWeight = FontWeight.ExtraBold, color = Navy)
                    Text("$netTotal Ks", fontWeight = FontWeight.ExtraBold, color = GoldDark)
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
                    Text("ပြန်အမ်းငွေ: $change Ks", fontWeight = FontWeight.Bold, color = Emerald)
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                enabled = canConfirm,
                onClick = { onConfirm(paymentMethod, paymentRef, discountMode, discountVal, paidText) },
                colors = ButtonDefaults.buttonColors(containerColor = Gold2, contentColor = EspressoDark),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (processing) {
                    CircularProgressIndicator(color = EspressoDark, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                } else {
                    Text("ဘောက်ချာထုတ်ပြီး ငွေရှင်းမည်", fontWeight = FontWeight.ExtraBold, fontSize = MaterialTheme.typography.titleMedium.fontSize)
                }
            }
        }
    }
}
