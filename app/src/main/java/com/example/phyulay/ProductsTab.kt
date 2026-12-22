package com.example.phyulay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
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
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductsTab(
    shopId: String,
    products: List<Product>,
    db: FirebaseFirestore,
    isOwner: Boolean
) {
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }

    var showForm by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }

    var restockGroup by remember { mutableStateOf<Pair<String, List<Product>>?>(null) }

    val filtered = products.filter {
        search.isBlank() ||
            it.itemCode.contains(search, true) ||
            it.size.contains(search, true)
    }

    val grouped = filtered
        .groupBy { it.itemCode }
        .toList()
        .sortedBy { it.first }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Item Code / Size ရှာရန်") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceWhite,
                    unfocusedContainerColor = SurfaceWhite,
                    focusedBorderColor = Gold,
                    unfocusedBorderColor = LineGray
                ),
                modifier = Modifier.fillMaxWidth().padding(14.dp)
            )

            if (grouped.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Rounded.Inventory2,
                            contentDescription = null,
                            tint = Muted,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("ပစ္စည်းမရှိသေးပါ", color = Muted)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 90.dp)
                ) {
                    items(grouped, key = { it.first }) { (code, items) ->
                        GroupedProductCard(
                            itemCode = code,
                            variants = items.sortedBy { it.size },
                            isOwner = isOwner,
                            onEdit = { target ->
                                editingProduct = target
                                showForm = true
                            },
                            onRestock = {
                                restockGroup = code to items.sortedBy { it.size }
                            }
                        )
                    }
                }
            }
        }

        if (isOwner) {
            FloatingActionButton(
                onClick = {
                    editingProduct = null
                    showForm = true
                },
                containerColor = Navy,
                contentColor = Gold,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "ထည့်")
            }
        }
    }

    if (showForm) {
        ProductFormSheet(
            initial = editingProduct,
            onDismiss = {
                showForm = false
                editingProduct = null
            },
            onDelete = editingProduct?.let { cur ->
                {
                    scope.launch {
                        db.collection("shops").document(shopId)
                            .collection("products").document(cur.id).delete().await()
                        showForm = false
                        editingProduct = null
                    }
                }
            },
            onSave = { itemCode, price, size, stock ->
                scope.launch {
                    val col = db.collection("shops").document(shopId).collection("products")
                    val cur = editingProduct
                    if (cur == null) {
                        val existing = products.firstOrNull {
                            it.itemCode.equals(itemCode, true) && it.size == size
                        }
                        if (existing != null) {
                            col.document(existing.id).update(
                                "stock", existing.stock + stock,
                                "price", price
                            ).await()
                        } else {
                            col.add(
                                Product(
                                    itemCode = itemCode,
                                    price = price,
                                    size = size,
                                    stock = stock
                                )
                            ).await()
                        }
                    } else {
                        col.document(cur.id).set(
                            cur.copy(
                                itemCode = itemCode,
                                price = price,
                                size = size,
                                stock = stock
                            )
                        ).await()
                    }
                    showForm = false
                    editingProduct = null
                }
            }
        )
    }

    val group = restockGroup
    if (group != null) {
        RestockGroupSheet(
            itemCode = group.first,
            variants = group.second,
            shopId = shopId,
            db = db,
            onDismiss = { restockGroup = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupedProductCard(
    itemCode: String,
    variants: List<Product>,
    isOwner: Boolean,
    onEdit: (Product) -> Unit,
    onRestock: () -> Unit
) {
    val totalStock = variants.sumOf { it.stock }
    val price = variants.firstOrNull()?.price ?: 0

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, LineGray),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        itemCode,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Navy
                    )
                    Text(
                        "$price Ks",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFE2E8F0))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        "စုစုပေါင်း $totalStock ခု",
                        color = Navy,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "SIZE အလိုက် ကျန်ရှိ STOCK",
                style = MaterialTheme.typography.labelSmall,
                color = Muted,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                variants.forEach { v ->
                    val (bg, fg) = when {
                        v.stock <= 2 -> Color(0xFFFFE4E6) to Color(0xFFBE123C)
                        v.stock <= 5 -> Color(0xFFFEF3C7) to Color(0xFFB45309)
                        else -> Color(0xFFD1FAE5) to Color(0xFF047857)
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Size ${v.size}",
                            color = fg,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            " : ${v.stock} ခု",
                            color = fg,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            if (isOwner) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = LineGray, thickness = 1.dp)
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRestock,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Navy,
                            contentColor = Gold
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Stock ဖြည့်မည်", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { onEdit(variants.first()) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFFF1F5F9),
                            contentColor = Navy
                        ),
                        border = BorderStroke(1.dp, LineGray),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("ပြင်", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RestockGroupSheet(
    itemCode: String,
    variants: List<Product>,
    shopId: String,
    db: FirebaseFirestore,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val addMap = remember { mutableStateMapOf<String, Int>() }
    var newSize by remember { mutableStateOf("") }
    var newSizeQty by remember { mutableStateOf("") }
    var processing by remember { mutableStateOf(false) }

    val price = variants.firstOrNull()?.price ?: 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                "Stock ဖြည့်မည်",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Navy
            )
            Text(
                "Item Code: $itemCode • $price Ks",
                style = MaterialTheme.typography.bodyMedium,
                color = Muted
            )

            Spacer(Modifier.height(14.dp))
            Text(
                "Size တစ်ခုချင်းစီ ထပ်တိုးမည့် အရေအတွက်",
                style = MaterialTheme.typography.labelMedium,
                color = Muted,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))

            variants.forEach { v ->
                val add = addMap[v.id] ?: 0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Cream)
                        .border(1.dp, LineGray, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "Size ${v.size}",
                            fontWeight = FontWeight.ExtraBold,
                            color = Navy
                        )
                        Text(
                            "လက်ရှိ: ${v.stock} ခု",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { addMap[v.id] = (add - 1).coerceAtLeast(0) },
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(32.dp)
                        ) { Text("−", fontWeight = FontWeight.ExtraBold, color = Navy) }

                        Text(
                            "+$add",
                            fontWeight = FontWeight.ExtraBold,
                            color = Emerald,
                            modifier = Modifier.width(34.dp),
                            textAlign = TextAlign.Center
                        )

                        Button(
                            onClick = { addMap[v.id] = add + 1 },
                            colors = ButtonDefaults.buttonColors(containerColor = Navy, contentColor = Gold),
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(32.dp)
                        ) { Text("+", fontWeight = FontWeight.ExtraBold) }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFFFBEB))
                    .border(1.dp, Gold2.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Text(
                    "+ Size အသစ် ထပ်ထည့်လိုပါက",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newSize,
                        onValueChange = { newSize = it.filter { c -> c.isDigit() } },
                        placeholder = { Text("Size (ဥပမာ 43)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newSizeQty,
                        onValueChange = { newSizeQty = it.filter { c -> c.isDigit() } },
                        placeholder = { Text("အရေအတွက်") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                enabled = !processing,
                onClick = {
                    processing = true
                    scope.launch {
                        try {
                            val batch = db.batch()
                            val col = db.collection("shops").document(shopId).collection("products")
                            addMap.forEach { (pid, qty) ->
                                if (qty > 0) {
                                    batch.update(col.document(pid), "stock", FieldValue.increment(qty.toLong()))
                                }
                            }
                            val ns = newSize.trim()
                            val nq = newSizeQty.toIntOrNull() ?: 0
                            if (ns.isNotBlank() && nq > 0) {
                                val existing = variants.firstOrNull { it.size == ns }
                                if (existing != null) {
                                    batch.update(col.document(existing.id), "stock", FieldValue.increment(nq.toLong()))
                                } else {
                                    val newRef = col.document()
                                    batch.set(
                                        newRef,
                                        Product(
                                            itemCode = itemCode,
                                            price = price,
                                            size = ns,
                                            stock = nq
                                        )
                                    )
                                }
                            }
                            batch.commit().await()
                        } finally {
                            processing = false
                            onDismiss()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Gold2, contentColor = EspressoDark),
                shape = RoundedCornerShape(15.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(
                    if (processing) "သိမ်းနေသည်..." else "အားလုံး Stock ဖြည့်မည်",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = MaterialTheme.typography.titleMedium.fontSize
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductFormSheet(
    initial: Product?,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onSave: (itemCode: String, price: Int, size: String, stock: Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var itemCode by remember { mutableStateOf(initial?.itemCode ?: "") }
    var price by remember { mutableStateOf(initial?.price?.toString() ?: "") }
    var size by remember { mutableStateOf(initial?.size ?: "") }
    var stock by remember { mutableStateOf(initial?.stock ?: 0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                if (initial == null) "ပစ္စည်းအသစ်ထည့်ရန်" else "ပစ္စည်းပြင်ဆင်ရန်",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Navy
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = itemCode,
                onValueChange = { itemCode = it.trim() },
                label = { Text("Item Code (ဥပမာ - NK-001)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = size,
                    onValueChange = { size = it.filter { c -> c.isDigit() } },
                    label = { Text("Size") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it.filter { c -> c.isDigit() } },
                    label = { Text("ဈေးနှုန်း (Ks)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.4f)
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                if (initial == null) "စတင် Stock အရေအတွက်" else "လက်ရှိ Stock အရေအတွက်",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Navy
            )
            Spacer(Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { if (stock > 0) stock-- },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) { Text("−", fontWeight = FontWeight.ExtraBold, fontSize = MaterialTheme.typography.titleLarge.fontSize) }

                OutlinedTextField(
                    value = stock.toString(),
                    onValueChange = { stock = it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )

                OutlinedButton(
                    onClick = { stock++ },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) { Text("+", fontWeight = FontWeight.ExtraBold, fontSize = MaterialTheme.typography.titleLarge.fontSize) }
            }

            Spacer(Modifier.height(18.dp))
            Button(
                enabled = itemCode.isNotBlank() && size.isNotBlank() && (price.toIntOrNull() ?: 0) > 0,
                onClick = {
                    val p = price.toIntOrNull() ?: 0
                    onSave(itemCode, p, size, stock)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Gold2, contentColor = EspressoDark),
                shape = RoundedCornerShape(15.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(
                    "သိမ်းဆည်းမည်",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = MaterialTheme.typography.titleMedium.fontSize
                )
            }

            if (onDelete != null) {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ဒီ Size ကို ဖျက်မည်", color = Rose, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
