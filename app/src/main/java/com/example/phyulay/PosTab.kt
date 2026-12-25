package com.example.phyulay

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosTab(
    shopId: String,
    products: List<Product>,
    db: FirebaseFirestore,
    scope: kotlinx.coroutines.CoroutineScope,
    context: Context
) { ... }
    val cart = remember { mutableStateListOf<SaleItem>() }
    var search by remember { mutableStateOf("") }
    var pickerItemCode by remember { mutableStateOf<String?>(null) }
    var pickerSize by remember { mutableStateOf("") }
    var pickerColor by remember { mutableStateOf("") }
    var pickerQty by remember { mutableIntStateOf(1) }
    var showCheckout by remember { mutableStateOf(false) }
    var lastSale by remember { mutableStateOf<Sale?>(null) }

    fun cartQty(variantId: String): Int = cart.firstOrNull { it.productId == variantId }?.qty ?: 0
    fun available(v: Product): Int = (v.stock - cartQty(v.id)).coerceAtLeast(0)

    fun addToCartInternal(v: Product, qty: Int) {
        val idx = cart.indexOfFirst { it.productId == v.id }
        if (idx >= 0) {
            cart[idx] = cart[idx].copy(qty = cart[idx].qty + qty)
        } else {
            cart.add(
                SaleItem(
                    productId = v.id,
                    itemCode = v.itemCode,
                    categoryName = v.categoryName,
                    size = v.size,
                    color = v.color,
                    cost = v.cost,
                    price = v.price,
                    qty = qty
                )
            )
        }
    }

    fun cartStep(variantId: String, delta: Int) {
        val idx = cart.indexOfFirst { it.productId == variantId }
        if (idx < 0) return
        val item = cart[idx]
        if (delta > 0) {
            val v = products.firstOrNull { it.id == variantId } ?: return
            if (available(v) <= 0) return
            cart[idx] = item.copy(qty = item.qty + 1)
        } else {
            if (item.qty <= 1) cart.removeAt(idx)
            else cart[idx] = item.copy(qty = item.qty - 1)
        }
    }

    val filtered = products.filter {
        search.isBlank() ||
            it.itemCode.contains(search, true) ||
            it.categoryName.contains(search, true) ||
            it.size.contains(search, true) ||
            it.color.contains(search, true)
    }
    val grouped = filtered.groupBy { it.itemCode }.toList().sortedBy { it.first }

    val totalQty = cart.sumOf { it.qty }
    val totalKs = cart.sumOf { it.price * it.qty }

    BoxWithConstraints(Modifier.fillMaxSize().background(Cream)) {
        val isTablet = maxWidth >= 600.dp

        if (isTablet) {
            Row(Modifier.fillMaxSize().padding(18.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                // LEFT: Search + Products (2 columns)
                Column(Modifier.weight(1.55f).fillMaxHeight()) {
                    CompactSearchBox(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = "Search code, category, size",
                        leadingIcon = Icons.Rounded.Search
                    )
                    Spacer(Modifier.height(12.dp))
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        if (grouped.isEmpty()) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                                    Text("No products found", color = Muted)
                                }
                            }
                        } else {
                            items(grouped, key = { it.first }) { (code, items) ->
                                val first = items.first()
                                val totalAvail = items.sumOf { available(it) }
                                NeatCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("CODE: $code", color = GoldDark, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                            Text(first.categoryName, color = PrimaryText, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold)
                                            Text("Available: $totalAvail", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            Text(formatKs(first.price), color = PrimaryText, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                        Button(
                                            onClick = {
                                                val sizes = items.map { it.size }.distinct()
                                                val firstSize = sizes.firstOrNull { sz ->
                                                    items.filter { it.size == sz }.any { available(it) > 0 }
                                                } ?: sizes.firstOrNull() ?: ""
                                                val colorsForSize = items.filter { it.size == firstSize }
                                                val firstColor = colorsForSize.firstOrNull { available(it) > 0 }?.color
                                                    ?: colorsForSize.firstOrNull()?.color ?: ""
                                                pickerItemCode = code
                                                pickerSize = firstSize
                                                pickerColor = firstColor
                                                pickerQty = 1
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Navy, contentColor = Gold),
                                            shape = RoundedCornerShape(11.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Add", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // RIGHT: Cart Panel
                NeatCard(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Cart", color = PrimaryText, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${cart.size} items", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = LineGray)
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (cart.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Cart is empty", color = Muted, fontSize = 12.sp)
                            }
                        } else {
                            cart.toList().forEach { c ->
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
                                        Text(c.displayLabel(), color = PrimaryText, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                        Text("${formatNum(c.price)} × ${c.qty}", color = Muted, fontSize = 10.5.sp)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier.size(26.dp).clip(RoundedCornerShape(8.dp))
                                                .background(SurfaceWhite).border(1.dp, LineGray, RoundedCornerShape(8.dp))
                                                .clickable { cartStep(c.productId, -1) },
                                            contentAlignment = Alignment.Center
                                        ) { Text("−", color = PrimaryText, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold) }
                                        Text("${c.qty}", color = PrimaryText, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(20.dp), textAlign = TextAlign.Center)
                                        Box(
                                            modifier = Modifier.size(26.dp).clip(RoundedCornerShape(8.dp))
                                                .background(Navy).clickable { cartStep(c.productId, 1) },
                                            contentAlignment = Alignment.Center
                                        ) { Text("+", color = Gold, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold) }
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = LineGray)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Subtotal", color = Muted, fontSize = 12.sp)
                        Text(formatKs(totalKs), color = PrimaryText, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        enabled = totalQty > 0,
                        onClick = { showCheckout = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Gold2, contentColor = EspressoDark),
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Checkout ›", fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                    }
                }
            }
        } else {
            // PHONE LAYOUT
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    CompactSearchBox(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = "Search code, category, size",
                        leadingIcon = Icons.Rounded.Search
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    if (grouped.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                                Text("No products found", color = Muted)
                            }
                        }
                    } else {
                        items(grouped, key = { it.first }) { (code, items) ->
                            val first = items.first()
                            val totalAvail = items.sumOf { available(it) }
                            NeatCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("CODE: $code", color = GoldDark, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(first.categoryName, color = PrimaryText, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                        Text("Available: $totalAvail", color = Muted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                        Text(formatKs(first.price), color = PrimaryText, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Button(
                                        onClick = {
                                            val sizes = items.map { it.size }.distinct()
                                            val firstSize = sizes.firstOrNull { sz ->
                                                items.filter { it.size == sz }.any { available(it) > 0 }
                                            } ?: sizes.firstOrNull() ?: ""
                                            val colorsForSize = items.filter { it.size == firstSize }
                                            val firstColor = colorsForSize.firstOrNull { available(it) > 0 }?.color
                                                ?: colorsForSize.firstOrNull()?.color ?: ""
                                            pickerItemCode = code
                                            pickerSize = firstSize
                                            pickerColor = firstColor
                                            pickerQty = 1
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Navy, contentColor = Gold),
                                        shape = RoundedCornerShape(11.dp),
                                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                if (cart.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurfaceWhite)
                            .border(1.dp, LineGray, RoundedCornerShape(16.dp))
                            .padding(horizontal = 13.dp, vertical = 11.dp)
                    ) {
                        Text("IN CART", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.4.sp)
                        Spacer(Modifier.height(6.dp))
                        cart.forEach { c ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(c.displayLabel(), color = PrimaryText, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text(formatKs(c.price * c.qty), color = PrimaryText, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Navy)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Cart ($totalQty)", color = Color(0xFF94A3B8), fontSize = 10.5.sp)
                        Text(formatKs(totalKs), color = Gold, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Button(
                        enabled = totalQty > 0,
                        onClick = { showCheckout = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold2,
                            contentColor = EspressoDark,
                            disabledContainerColor = Color(0xFF334155),
                            disabledContentColor = Muted
                        ),
                        shape = RoundedCornerShape(13.dp)
                    ) {
                        Text("Checkout", fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
    }

    // ===== PICKER MODAL (KEEP OPEN) =====
    val pickCode = pickerItemCode
    if (pickCode != null) {
        val variants = products.filter { it.itemCode == pickCode }
        val uniqueSizes = variants.map { it.size }.distinct()
        val colorsForSize = variants.filter { it.size == pickerSize }
        val currentVariant = variants.firstOrNull { it.size == pickerSize && it.color == pickerColor }

        fun sizeAvailable(sz: String): Int =
            variants.filter { it.size == sz }.sumOf { available(it) }

        ModalBottomSheet(
            onDismissRequest = { pickerItemCode = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                val first = variants.firstOrNull()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(first?.categoryName ?: "", color = PrimaryText, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        Text("CODE: $pickCode · ${formatKs(first?.price ?: 0)}", color = Muted, fontSize = 11.5.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(SurfaceAlt)
                            .border(1.dp, LineGray, RoundedCornerShape(10.dp))
                            .clickable { pickerItemCode = null }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text("Close", color = PrimaryText, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("1. Select Size", color = PrimaryText, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text("xN = available", color = Muted, fontSize = 10.5.sp)
                }
                Spacer(Modifier.height(8.dp))

                uniqueSizes.chunked(4).forEach { rowSizes ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowSizes.forEach { sz ->
                            val tot = sizeAvailable(sz)
                            val isSel = sz == pickerSize
                            val out = tot <= 0
                            val badgeBg = when {
                                out -> Color(0xFFE2E8F0)
                                tot <= 2 -> Color(0xFFFFE4E6)
                                tot <= 5 -> Color(0xFFFEF3C7)
                                else -> Color(0xFFDCFCE7)
                            }
                            val badgeFg = when {
                                out -> Muted
                                tot <= 2 -> Color(0xFFBE123C)
                                tot <= 5 -> Color(0xFFB45309)
                                else -> Color(0xFF15803D)
                            }
                            Box(Modifier.weight(1f)) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSel) Navy else if (out) SurfaceAlt else Cream)
                                        .border(1.5.dp, if (isSel) Navy else LineGray, RoundedCornerShape(12.dp))
                                        .clickable(enabled = !out) {
                                            pickerSize = sz
                                            val cs = variants.filter { it.size == sz }
                                            pickerColor = cs.firstOrNull { available(it) > 0 }?.color ?: cs.firstOrNull()?.color ?: ""
                                            pickerQty = 1
                                        }
                                        .padding(vertical = 11.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        sz,
                                        color = if (isSel) Gold2 else if (out) Muted else PrimaryText,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 4.dp, y = (-7).dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(badgeBg)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("x$tot", color = badgeFg, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                        repeat(4 - rowSizes.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("2. Select Color", color = PrimaryText, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text("(Size $pickerSize)", color = Muted, fontSize = 10.5.sp)
                }
                Spacer(Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Cream)
                        .border(1.dp, LineGray, RoundedCornerShape(14.dp))
                        .padding(11.dp)
                ) {
                    colorsForSize.chunked(3).forEach { rowColors ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowColors.forEach { v ->
                                val av = available(v)
                                val isSel = v.color == pickerColor
                                val out = av <= 0
                                val bg = if (isSel) Navy else if (out) SurfaceAlt else SurfaceWhite
                                val fg = if (isSel) Gold2 else if (out) Muted else PrimaryText
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(bg)
                                        .border(1.5.dp, if (isSel) Navy else LineGray, RoundedCornerShape(11.dp))
                                        .clickable(enabled = !out) {
                                            pickerColor = v.color
                                            pickerQty = 1
                                        }
                                        .padding(horizontal = 11.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(v.color, color = fg, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (isSel) Gold2.copy(alpha = 0.3f) else if (out) Color(0xFFE2E8F0) else Color(0xFFDCFCE7))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text("x$av", color = if (isSel) Gold2 else if (out) Muted else Color(0xFF15803D), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                            repeat(3 - rowColors.size) { Spacer(Modifier.weight(1f)) }
                        }
                        Spacer(Modifier.height(7.dp))
                    }
                }

                Spacer(Modifier.height(12.dp))
                val curAvail = if (currentVariant != null) available(currentVariant) else 0
                val clampedQty = pickerQty.coerceIn(1, curAvail.coerceAtLeast(1))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Cream)
                        .border(1.dp, LineGray, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Size $pickerSize · $pickerColor", color = PrimaryText, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        Text(if (curAvail > 0) "Available — $curAvail" else "Out of stock", color = Muted, fontSize = 10.5.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Box(
                            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp))
                                .background(SurfaceWhite).border(1.dp, LineGray, RoundedCornerShape(10.dp))
                                .clickable { if (pickerQty > 1) pickerQty -= 1 },
                            contentAlignment = Alignment.Center
                        ) { Text("−", color = PrimaryText, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold) }
                        Text("$clampedQty", color = PrimaryText, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
                        Box(
                            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp))
                                .background(Navy).clickable { if (pickerQty < curAvail) pickerQty += 1 },
                            contentAlignment = Alignment.Center
                        ) { Text("+", color = Gold, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold) }
                    }
                }

                Spacer(Modifier.height(11.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFFFFFBEB))
                        .border(1.dp, Gold2.copy(alpha = 0.45f), RoundedCornerShape(13.dp))
                        .padding(horizontal = 13.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("In Cart — $totalQty", color = PrimaryText, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    Text(formatKs(totalKs), color = GoldDark, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }

                Spacer(Modifier.height(12.dp))
                val pricePer = first?.price ?: 0
                Button(
                    enabled = curAvail > 0 && clampedQty > 0,
                    onClick = {
                        if (currentVariant == null) return@Button
                        val av = available(currentVariant)
                        if (av <= 0) return@Button
                        val useQty = clampedQty.coerceAtMost(av)
                        addToCartInternal(currentVariant, useQty)
                        pickerQty = 1
                        if (available(currentVariant) <= 0) {
                            val alt = colorsForSize.firstOrNull { available(it) > 0 }
                            if (alt != null) pickerColor = alt.color
                        }
                        // Keep modal open
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold2, contentColor = EspressoDark),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text(
                        if (curAvail <= 0) "Selected variant is out of stock"
                        else "Add to Receipt (${formatKs(pricePer * clampedQty)})",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }

    if (showCheckout) {
        CheckoutSheet(
            cart = cart,
            products = products,
            onDismiss = { showCheckout = false },
            onStep = { vid, delta -> cartStep(vid, delta) },
            shopId = shopId,
            db = db,
            scope = scope,
            context = context,
            onSuccess = { sale ->
                cart.clear()
                showCheckout = false
                lastSale = sale
            }
        )
    }

    val doneSale = lastSale
    if (doneSale != null) {
        ReceiptDialog(sale = doneSale, onDismiss = { lastSale = null })
    }
}
