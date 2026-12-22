package com.example.phyulay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private data class VariantInput(
    val size: String = "",
    val color: String = "",
    val stock: String = ""
)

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

    var showAddForm by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var restockGroup by remember { mutableStateOf<Pair<String, List<Product>>?>(null) }

    val filtered = products.filter {
        search.isBlank() ||
            it.itemCode.contains(search, true) ||
            it.categoryName.contains(search, true) ||
            it.size.contains(search, true) ||
            it.color.contains(search, true)
    }

    // Item Code တူတာတွေကို အုပ်စုဖွဲ့ခြင်း
    val grouped = filtered
        .groupBy { it.itemCode }
        .toList()
        .sortedBy { it.first }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Item Code / အမျိုးအစား / Size / Color ရှာရန်") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = GoldDark) },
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
                            variants = items.sortedWith(compareBy({ it.size }, { it.color })),
                            isOwner = isOwner,
                            onEdit = { target ->
                                editingProduct = target
                            },
                            onRestock = {
                                restockGroup = code to items.sortedWith(compareBy({ it.size }, { it.color }))
                            }
                        )
                    }
                }
            }
        }

        if (isOwner) {
            FloatingActionButton(
                onClick = { showAddForm = true },
                containerColor = Navy,
                contentColor = Gold,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "ထည့်")
            }
        }
    }

    // Add New Product (Multi-Variant) Sheet
    if (showAddForm) {
        AddProductFormSheet(
            existingProducts = products,
            shopId = shopId,
            db = db,
            onDismiss = { showAddForm = false }
        )
    }

    // Edit Single Variant Sheet
    val editTarget = editingProduct
    if (editTarget != null) {
        EditVariantSheet(
            initial = editTarget,
            shopId = shopId,
            db = db,
            onDismiss = { editingProduct = null }
        )
    }

    // Restock Group Sheet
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
    val first = variants.firstOrNull()
    val categoryName = first?.categoryName ?: ""
    val price = first?.price ?: 0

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
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            itemCode,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Navy
                        )
                        if (categoryName.isNotBlank()) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(GoldSoft)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    categoryName,
                                    color = GoldDark,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                    Text(
                        "$price Ks",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp)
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
                "SIZE / COLOR အလိုက် ကျန်ရှိ STOCK",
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
                    val colorText = if (v.color.isNotBlank()) " • ${v.color}" else ""
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Size ${v.size}$colorText",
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
private fun AddProductFormSheet(
    existingProducts: List<Product>,
    shopId: String,
    db: FirebaseFirestore,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var prefix by remember { mutableStateOf("M") }
    var codeSuffix by remember { mutableStateOf("") }
    var categoryName by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }

    val variants = remember {
        mutableStateListOf(VariantInput(size = "42", color = "", stock = "10"))
    }
    var saving by remember { mutableStateOf(false) }

    val fullCode = prefix + codeSuffix.trim()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                "Stock ဖြည့်မည် / ပစ္စည်းအသစ်",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Navy
            )

            Spacer(Modifier.height(14.dp))
            Text(
                "၁။ အမျိုးအစား ရွေးပါ",
                style = MaterialTheme.typography.labelMedium,
                color = Muted,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Triple("M", "ကျားဝတ်", "M"),
                    Triple("W", "မဝတ်", "W"),
                    Triple("C", "ကလေးဝတ်", "C")
                ).forEach { (p, label, _) ->
                    val selected = prefix == p
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (selected) Navy else SurfaceWhite)
                            .border(
                                1.5.dp,
                                if (selected) Navy else LineGray,
                                RoundedCornerShape(13.dp)
                            )
                            .clickable { prefix = p }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (selected) Gold2 else Color(0xFFE2E8F0))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                p,
                                color = if (selected) EspressoDark else Navy,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            label,
                            color = if (selected) GoldLight else Muted,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "၂။ Item Code နှင့် အမျိုးအစားနာမည်",
                style = MaterialTheme.typography.labelMedium,
                color = Muted,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))

            // Prefix + Suffix Input
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceWhite)
                    .border(1.5.dp, LineGray, RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(Navy)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        prefix,
                        color = Gold,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                OutlinedTextField(
                    value = codeSuffix,
                    onValueChange = { codeSuffix = it.trim() },
                    placeholder = { Text("ဥပမာ — 00012 သို့မဟုတ် 12") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = categoryName,
                onValueChange = { categoryName = it },
                label = { Text("အမျိုးအစားနာမည် (ဥပမာ — Lofa)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = price,
                onValueChange = { price = it.filter { c -> c.isDigit() } },
                label = { Text("ဈေးနှုန်း (Ks)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))
            Text(
                "၃။ Size / Color / အရေအတွက်",
                style = MaterialTheme.typography.labelMedium,
                color = Muted,
                fontWeight = FontWeight.Bold
           )
            Spacer(Modifier.height(8.dp))

            variants.forEachIndexed { index, v ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, LineGray),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Variant ${index + 1}",
                                fontWeight = FontWeight.ExtraBold,
                                color = GoldDark,
                                style = MaterialTheme.typography.labelMedium
                            )
                            if (variants.size > 1) {
                                Text(
                                    "ဖျက်မည်",
                                    color = Rose,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.clickable { variants.removeAt(index) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = v.size,
                                onValueChange = { variants[index] = v.copy(size = it.filter { c -> c.isDigit() }) },
                                label = { Text("Size") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = v.color,
                                onValueChange = { variants[index] = v.copy(color = it) },
                                label = { Text("Color") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = v.stock,
                            onValueChange = { variants[index] = v.copy(stock = it.filter { c -> c.isDigit() }) },
                            label = { Text("ထည့်မည့် အရေအတွက် (Stock)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFFECFDF5),
                                unfocusedContainerColor = Color(0xFFECFDF5)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Add another variant
            OutlinedButton(
                onClick = { variants.add(VariantInput(size = "", color = "", stock = "5")) },
                border = BorderStroke(1.5.dp, Gold2),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xFFFFFBEB),
                    contentColor = Navy
                ),
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("အခြား Size / Color ထပ်ထည့်မည်", fontWeight = FontWeight.ExtraBold)
            }

            Spacer(Modifier.height(16.dp))
            Button(
                enabled = !saving &&
                    codeSuffix.isNotBlank() &&
                    categoryName.isNotBlank() &&
                    (price.toIntOrNull() ?: 0) > 0 &&
                    variants.all {
                        it.size.isNotBlank() && (it.stock.toIntOrNull() ?: 0) > 0
                    },
                onClick = {
                    saving = true
                    scope.launch {
                        try {
                            val col = db.collection("shops").document(shopId).collection("products")
                            val pVal = price.toIntOrNull() ?: 0
                            val catName = categoryName.trim()
                            val finalCode = fullCode.uppercase()

                            val batch = db.batch()
                            variants.forEach { v ->
                                val sz = v.size.trim()
                                val cl = v.color.trim()
                                val qty = v.stock.toIntOrNull() ?: 0

                                // တူပြီးသား (Item Code + Size + Color) ရှိမရှိ စစ်ဆေး
                                val existing = existingProducts.firstOrNull {
                                    it.itemCode.equals(finalCode, true) &&
                                        it.size == sz &&
                                        it.color.equals(cl, true)
                                }
                                if (existing != null) {
                                    batch.update(
                                        col.document(existing.id),
                                        mapOf(
                                            "stock" to existing.stock + qty,
                                            "price" to pVal,
                                            "categoryName" to catName
                                        )
                                    )
                                } else {
                                    val ref = col.document()
                                    batch.set(
                                        ref,
                                        Product(
                                            itemCode = finalCode,
                                            categoryName = catName,
                                            price = pVal,
                                            size = sz,
                                            color = cl,
                                            stock = qty,
                                            typePrefix = prefix
                                        )
                                    )
                                }
                            }
                            batch.commit().await()
                            onDismiss()
                        } finally {
                            saving = false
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
                if (saving) {
                    CircularProgressIndicator(
                        color = EspressoDark,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        "Stock သိမ်းဆည်းမည်",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = MaterialTheme.typography.titleMedium.fontSize
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditVariantSheet(
    initial: Product,
    shopId: String,
    db: FirebaseFirestore,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var categoryName by remember { mutableStateOf(initial.categoryName) }
    var price by remember { mutableStateOf(initial.price.toString()) }
    var size by remember { mutableStateOf(initial.size) }
    var color by remember { mutableStateOf(initial.color) }
    var stock by remember { mutableStateOf(initial.stock) }
    var saving by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                "ပစ္စည်း ပြင်ဆင်ရန်",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Navy
            )
            Text(
                "Item Code: ${initial.itemCode}",
                style = MaterialTheme.typography.bodyMedium,
                color = GoldDark,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = categoryName,
                onValueChange = { categoryName = it },
                label = { Text("အမျိုးအစားနာမည်") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = price,
                onValueChange = { price = it.filter { c -> c.isDigit() } },
                label = { Text("ဈေးနှုန်း (Ks)") },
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
                    value = color,
                    onValueChange = { color = it },
                    label = { Text("Color") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "လက်ရှိ Stock အရေအတွက်",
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
                ) { Text("−", fontWeight = FontWeight.ExtraBold) }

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
                ) { Text("+", fontWeight = FontWeight.ExtraBold) }
            }

            Spacer(Modifier.height(18.dp))
            Button(
                enabled = !saving && categoryName.isNotBlank() && size.isNotBlank() && (price.toIntOrNull() ?: 0) > 0,
                onClick = {
                    saving = true
                    scope.launch {
                        try {
                            db.collection("shops").document(shopId)
                                .collection("products").document(initial.id)
                                .set(
                                    initial.copy(
                                        categoryName = categoryName.trim(),
                                        price = price.toIntOrNull() ?: initial.price,
                                        size = size.trim(),
                                        color = color.trim(),
                                        stock = stock
                                    )
                                ).await()
                            onDismiss()
                        } finally {
                            saving = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Gold2, contentColor = EspressoDark),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("သိမ်းဆည်းမည်", fontWeight = FontWeight.ExtraBold)
            }

            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = {
                    scope.launch {
                        db.collection("shops").document(shopId)
                            .collection("products").document(initial.id)
                            .delete().await()
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = null, tint = Rose, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("ဒီ Size / Color ကို ဖျက်မည်", color = Rose, fontWeight = FontWeight.Bold)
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
    var newColor by remember { mutableStateOf("") }
    var newQty by remember { mutableStateOf("") }
    var processing by remember { mutableStateOf(false) }

    val first = variants.firstOrNull()
    val categoryName = first?.categoryName ?: ""
    val price = first?.price ?: 0
    val prefix = first?.typePrefix ?: "M"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                "Stock ဖြည့်မည်",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Navy
            )
            Text(
                "Item Code: $itemCode${if (categoryName.isNotBlank()) " • $categoryName" else ""} • $price Ks",
                style = MaterialTheme.typography.bodyMedium,
                color = Muted
            )

            Spacer(Modifier.height(14.dp))
            Text(
                "Size / Color တစ်ခုချင်းစီ ထပ်တိုးမည့် အရေအတွက်",
                style = MaterialTheme.typography.labelMedium,
                color = Muted,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))

            variants.forEach { v ->
                val add = addMap[v.id] ?: 0
                val colorStr = if (v.color.isNotBlank()) " • ${v.color}" else ""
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
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Size ${v.size}$colorStr",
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

            // New Size/Color Variant
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFFFBEB))
                    .border(1.dp, Gold2.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Text(
                    "+ Size / Color အသစ် ထပ်ထည့်လိုပါက",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newSize,
                        onValueChange = { newSize = it.filter { c -> c.isDigit() } },
                        placeholder = { Text("Size") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newColor,
                        onValueChange = { newColor = it },
                        placeholder = { Text("Color") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newQty,
                    onValueChange = { newQty = it.filter { c -> c.isDigit() } },
                    placeholder = { Text("အရေအတွက် (Stock)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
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
                            val nc = newColor.trim()
                            val nq = newQty.toIntOrNull() ?: 0
                            if (ns.isNotBlank() && nq > 0) {
                                val existing = variants.firstOrNull {
                                    it.size == ns && it.color.equals(nc, true)
                                }
                                if (existing != null) {
                                    batch.update(
                                        col.document(existing.id),
                                        "stock",
                                        FieldValue.increment(nq.toLong())
                                    )
                                } else {
                                    val newRef = col.document()
                                    batch.set(
                                        newRef,
                                        Product(
                                            itemCode = itemCode,
                                            categoryName = categoryName,
                                            price = price,
                                            size = ns,
                                            color = nc,
                                            stock = nq,
                                            typePrefix = prefix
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
