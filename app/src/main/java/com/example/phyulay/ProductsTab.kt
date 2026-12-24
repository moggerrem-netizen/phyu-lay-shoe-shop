package com.example.phyulay

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private data class VariantInput(
    val size: String = "",
    val color: String = "",
    val stock: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsTab(
    shopId: String,
    products: List<Product>,
    db: FirebaseFirestore,
    isOwner: Boolean
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var showAdd by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var restockGroup by remember { mutableStateOf<Pair<String, List<Product>>?>(null) }

    val filtered = products.filter {
        val okSearch = search.isBlank() ||
            it.itemCode.contains(search, true) ||
            it.categoryName.contains(search, true) ||
            it.size.contains(search, true) ||
            it.color.contains(search, true)
        val okFilter = filter == "all" || it.typePrefix == filter
        okSearch && okFilter
    }

    val grouped = filtered.groupBy { it.itemCode }.toList().sortedBy { it.first }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                CompactSearchBox(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = "Search code, category, size, color",
                    leadingIcon = Icons.Rounded.Search
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterPill("All", filter == "all") { filter = "all" }
                FilterPill("Men (M)", filter == "M") { filter = "M" }
                FilterPill("Women (W)", filter == "W") { filter = "W" }
                FilterPill("Kids (C)", filter == "C") { filter = "C" }
            }

            if (grouped.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(56.dp).clip(RoundedCornerShape(50)).background(SurfaceAlt),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = PrimaryText, modifier = Modifier.size(26.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("No products found", color = PrimaryText, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("Tap + to add new stock", color = Muted, fontSize = 11.5.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 90.dp)
                ) {
                    items(grouped, key = { it.first }) { (code, items) ->
                        ProductGroupCard(
                            itemCode = code,
                            variants = items.sortedWith(compareBy({ it.size }, { it.color })),
                            isOwner = isOwner,
                            onEdit = { editingProduct = it },
                            onRestock = { restockGroup = code to items }
                        )
                    }
                }
            }
        }

        if (isOwner) {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = Navy,
                contentColor = Gold,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add")
            }
        }
    }

    if (showAdd) {
        AddProductSheet(
            existingProducts = products,
            shopId = shopId,
            db = db,
            onDismiss = { showAdd = false }
        )
    }

    val editTarget = editingProduct
    if (editTarget != null) {
        EditProductSheet(
            initial = editTarget,
            shopId = shopId,
            db = db,
            onDismiss = { editingProduct = null }
        )
    }

    val restock = restockGroup
    if (restock != null) {
        RestockSheet(
            itemCode = restock.first,
            variants = restock.second,
            shopId = shopId,
            db = db,
            onDismiss = { restockGroup = null }
        )
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) Navy else SurfaceWhite
    val fg = if (selected) Gold2 else Muted
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(1.dp, if (selected) Navy else LineGray, RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(label, color = fg, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

@Composable
private fun ProductGroupCard(
    itemCode: String,
    variants: List<Product>,
    isOwner: Boolean,
    onEdit: (Product) -> Unit,
    onRestock: () -> Unit
) {
    val first = variants.firstOrNull() ?: return
    val totalStock = variants.sumOf { it.stock }

    NeatCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(itemCode, fontWeight = FontWeight.ExtraBold, color = PrimaryText, fontSize = 15.sp)
                    if (first.categoryName.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(GoldSoft)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(first.categoryName, color = GoldDark, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    "Buy: ${formatKs(first.cost)} · Sell: ${formatKs(first.price)}",
                    color = Muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Box(
                modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(SurfaceAlt)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("Total $totalStock", color = PrimaryText, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        Spacer(Modifier.height(11.dp))

        variants.forEach { v ->
            val bgFg = when {
                v.stock <= 2 -> Color(0xFFFFE4E6) to Color(0xFFBE123C)
                v.stock <= 5 -> Color(0xFFFEF3C7) to Color(0xFFB45309)
                else -> Color(0xFFDCFCE7) to Color(0xFF15803D)
            }
            val colorText = if (v.color.isNotBlank()) " · ${v.color}" else ""
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(bgFg.first)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Size ${v.size}$colorText", color = bgFg.second, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Text("${v.stock} pcs", color = bgFg.second, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        if (isOwner) {
            Spacer(Modifier.height(11.dp))
            HorizontalDivider(color = LineGray)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onRestock,
                    colors = ButtonDefaults.buttonColors(containerColor = Navy, contentColor = Gold),
                    shape = RoundedCornerShape(11.dp),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Add Stock", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { onEdit(first) },
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceAlt, contentColor = PrimaryText),
                    border = BorderStroke(1.dp, LineGray),
                    shape = RoundedCornerShape(11.dp),
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddProductSheet(
    existingProducts: List<Product>,
    shopId: String,
    db: FirebaseFirestore,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var prefix by remember { mutableStateOf("M") }
    var suffix by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    val variants = remember { mutableStateListOf(VariantInput(size = "", color = "", stock = "")) }
    var saving by remember { mutableStateOf(false) }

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
                .padding(bottom = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("Add Stock / New Item", fontWeight = FontWeight.ExtraBold, color = PrimaryText, fontSize = 17.sp)
            Spacer(Modifier.height(4.dp))
            Text("Select type and enter item details", color = Muted, fontSize = 11.5.sp)

            Spacer(Modifier.height(14.dp))
            Text("Type", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("M" to "Men", "W" to "Women", "C" to "Kids").forEach { (p, lbl) ->
                    val sel = prefix == p
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (sel) Navy else SurfaceWhite)
                            .border(1.5.dp, if (sel) Navy else LineGray, RoundedCornerShape(13.dp))
                            .clickable { prefix = p }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(7.dp))
                                .background(if (sel) Gold2 else SurfaceAlt)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(p, color = if (sel) EspressoDark else PrimaryText, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(lbl, color = if (sel) Gold2 else Muted, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("Item Code & Category", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(11.dp)).background(Navy)
                        .padding(horizontal = 13.dp, vertical = 12.dp)
                ) {
                    Text(prefix, color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                }
                OutlinedTextField(
                    value = suffix,
                    onValueChange = { suffix = it.trim() },
                    label = { Text("Code Number", fontSize = 11.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(9.dp))
            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("Category Name", fontSize = 11.sp) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = cost,
                    onValueChange = { cost = it.filter { c -> c.isDigit() } },
                    label = { Text("Buy Price (Cost)", fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it.filter { c -> c.isDigit() } },
                    label = { Text("Sell Price", fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(14.dp))
            Text("Variants", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))

            variants.forEachIndexed { idx, v ->
                NeatCard(modifier = Modifier.padding(bottom = 9.dp), contentPadding = PaddingValues(11.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Variant ${idx + 1}", color = GoldDark, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                        if (variants.size > 1) {
                            Box(
                                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFFFFE4E6)).clickable { variants.removeAt(idx) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = Rose, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = v.size,
                            onValueChange = { variants[idx] = v.copy(size = it) },
                            label = { Text("Size", fontSize = 11.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = v.color,
                            onValueChange = { variants[idx] = v.copy(color = it) },
                            label = { Text("Color", fontSize = 11.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = v.stock,
                        onValueChange = { variants[idx] = v.copy(stock = it.filter { c -> c.isDigit() }) },
                        label = { Text("Stock Qty", fontSize = 11.sp) },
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

            OutlinedButton(
                onClick = { variants.add(VariantInput()) },
                border = BorderStroke(1.5.dp, Gold2),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFFFFFBEB), contentColor = PrimaryText),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Add Another Variant", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }

            Spacer(Modifier.height(14.dp))
            Button(
                enabled = !saving &&
                    suffix.isNotBlank() &&
                    category.isNotBlank() &&
                    (price.toIntOrNull() ?: 0) > 0 &&
                    (cost.toIntOrNull() ?: 0) > 0 &&
                    variants.any { it.size.isNotBlank() && it.color.isNotBlank() && (it.stock.toIntOrNull() ?: 0) > 0 },
                onClick = {
                    saving = true
                    scope.launch {
                        try {
                            val code = (prefix + suffix).uppercase()
                            val costVal = cost.toIntOrNull() ?: 0
                            val priceVal = price.toIntOrNull() ?: 0
                            val catName = category.trim()
                            val validVariants = variants.filter {
                                it.size.isNotBlank() && it.color.isNotBlank() && (it.stock.toIntOrNull() ?: 0) > 0
                            }

                            val batch = db.batch()
                            val col = db.collection("shops").document(shopId).collection("products")
                            val logCol = db.collection("shops").document(shopId).collection("stockLogs")

                            validVariants.forEach { vi ->
                                val sz = vi.size.trim()
                                val cl = vi.color.trim()
                                val qty = vi.stock.toIntOrNull() ?: 0

                                val existing = existingProducts.firstOrNull {
                                    it.itemCode.equals(code, true) && it.size == sz && it.color.equals(cl, true)
                                }
                                if (existing != null) {
                                    batch.update(
                                        col.document(existing.id),
                                        mapOf(
                                            "stock" to existing.stock + qty,
                                            "cost" to costVal,
                                            "price" to priceVal,
                                            "categoryName" to catName,
                                            "typePrefix" to prefix
                                        )
                                    )
                                    batch.set(
                                        logCol.document(),
                                        StockLog(
                                            type = "RESTOCK",
                                            itemCode = code,
                                            categoryName = catName,
                                            size = sz,
                                            color = cl,
                                            qty = qty,
                                            cost = costVal,
                                            price = priceVal,
                                            timestamp = System.currentTimeMillis()
                                        )
                                    )
                                } else {
                                    val ref = col.document()
                                    batch.set(
                                        ref,
                                        Product(
                                            itemCode = code,
                                            categoryName = catName,
                                            cost = costVal,
                                            price = priceVal,
                                            size = sz,
                                            color = cl,
                                            stock = qty,
                                            typePrefix = prefix
                                        )
                                    )
                                    batch.set(
                                        logCol.document(),
                                        StockLog(
                                            type = "NEW",
                                            itemCode = code,
                                            categoryName = catName,
                                            size = sz,
                                            color = cl,
                                            qty = qty,
                                            cost = costVal,
                                            price = priceVal,
                                            timestamp = System.currentTimeMillis()
                                        )
                                    )
                                }
                            }
                            batch.commit().await()
                            Toast.makeText(context, "Saved — $code", Toast.LENGTH_LONG).show()
                            onDismiss()
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                        } finally {
                            saving = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Gold2, contentColor = EspressoDark),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                if (saving) CircularProgressIndicator(color = EspressoDark, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                else Text("Save Stock", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProductSheet(
    initial: Product,
    shopId: String,
    db: FirebaseFirestore,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var category by remember { mutableStateOf(initial.categoryName) }
    var cost by remember { mutableStateOf(initial.cost.toString()) }
    var price by remember { mutableStateOf(initial.price.toString()) }
    var saving by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }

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
                .padding(bottom = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("Edit Product", fontWeight = FontWeight.ExtraBold, color = PrimaryText, fontSize = 17.sp)
            Spacer(Modifier.height(3.dp))
            Text("Item Code: ${initial.itemCode}", color = Muted, fontSize = 11.5.sp)

            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("Category Name", fontSize = 11.sp) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = cost,
                    onValueChange = { cost = it.filter { c -> c.isDigit() } },
                    label = { Text("Buy Price (Cost)", fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it.filter { c -> c.isDigit() } },
                    label = { Text("Sell Price", fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(16.dp))
            Button(
                enabled = !saving && category.isNotBlank() && (price.toIntOrNull() ?: 0) > 0 && (cost.toIntOrNull() ?: 0) > 0,
                onClick = {
                    saving = true
                    scope.launch {
                        try {
                            val col = db.collection("shops").document(shopId).collection("products")
                            val costVal = cost.toIntOrNull() ?: 0
                            val priceVal = price.toIntOrNull() ?: 0
                            val catName = category.trim()
                            val snap = col.whereEqualTo("itemCode", initial.itemCode).get().await()
                            val batch = db.batch()
                            snap.documents.forEach { doc ->
                                batch.update(doc.reference, mapOf(
                                    "categoryName" to catName,
                                    "cost" to costVal,
                                    "price" to priceVal
                                ))
                            }
                            batch.commit().await()
                            Toast.makeText(context, "Updated", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                        } finally {
                            saving = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Gold2, contentColor = EspressoDark),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Save Changes", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }

            Spacer(Modifier.height(9.dp))
            Button(
                onClick = { askDelete = true },
                colors = ButtonDefaults.buttonColors(containerColor = Rose, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(44.dp)
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Delete Product", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
            }
        }
    }

    if (askDelete) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Delete product?", fontWeight = FontWeight.ExtraBold, color = PrimaryText) },
            text = { Text("${initial.itemCode} · ${initial.categoryName} and all variants will be removed.", color = Muted, fontSize = 12.sp) },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { askDelete = false }, shape = RoundedCornerShape(12.dp)) {
                        Text("Cancel", color = PrimaryText, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            askDelete = false
                            scope.launch {
                                try {
                                    val col = db.collection("shops").document(shopId).collection("products")
                                    val snap = col.whereEqualTo("itemCode", initial.itemCode).get().await()
                                    val batch = db.batch()
                                    snap.documents.forEach { batch.delete(it.reference) }
                                    batch.commit().await()
                                    Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Rose, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Delete", fontWeight = FontWeight.ExtraBold) }
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RestockSheet(
    itemCode: String,
    variants: List<Product>,
    shopId: String,
    db: FirebaseFirestore,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val adds = remember { mutableStateMapOf<String, Int>() }
    var newSize by remember { mutableStateOf("") }
    var newColor by remember { mutableStateOf("") }
    var newQty by remember { mutableStateOf("") }
    var buyPrice by remember { mutableStateOf((variants.firstOrNull()?.cost ?: 0).toString()) }
    var saving by remember { mutableStateOf(false) }

    val first = variants.firstOrNull() ?: return
    val categoryName = first.categoryName
    val price = first.price
    val prefix = first.typePrefix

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
                .padding(bottom = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("Add Stock", fontWeight = FontWeight.ExtraBold, color = PrimaryText, fontSize = 17.sp)
            Spacer(Modifier.height(3.dp))
            Text(
                "$itemCode · $categoryName · Buy ${formatKs(first.cost)} / Sell ${formatKs(price)}",
                color = Muted,
                fontSize = 11.5.sp
            )

            Spacer(Modifier.height(14.dp))
            variants.forEach { v ->
                val add = adds[v.id] ?: 0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Cream)
                        .border(1.dp, LineGray, RoundedCornerShape(13.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Size ${v.size} · ${v.color}", fontWeight = FontWeight.ExtraBold, color = PrimaryText, fontSize = 12.5.sp)
                        Text("Current: ${v.stock}", color = Muted, fontSize = 10.5.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        OutlinedButton(
                            onClick = { adds[v.id] = (add - 1).coerceAtLeast(0) },
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(32.dp)
                        ) { Text("−", fontWeight = FontWeight.ExtraBold, color = PrimaryText) }

                        Text("+$add", fontWeight = FontWeight.ExtraBold, color = Emerald, fontSize = 13.5.sp,
                            modifier = Modifier.width(34.dp), textAlign = TextAlign.Center)

                        Button(
                            onClick = { adds[v.id] = add + 1 },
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
                    .border(1.dp, Gold2.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Text("+ Add New Size / Color", color = PrimaryText, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newSize, onValueChange = { newSize = it },
                        label = { Text("Size", fontSize = 11.sp) }, singleLine = true,
                        shape = RoundedCornerShape(11.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceWhite, unfocusedContainerColor = SurfaceWhite
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newColor, onValueChange = { newColor = it },
                        label = { Text("Color", fontSize = 11.sp) }, singleLine = true,
                        shape = RoundedCornerShape(11.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceWhite, unfocusedContainerColor = SurfaceWhite
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newQty, onValueChange = { newQty = it.filter { c -> c.isDigit() } },
                        label = { Text("Qty", fontSize = 11.sp) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(11.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceWhite, unfocusedContainerColor = SurfaceWhite
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = buyPrice, onValueChange = { buyPrice = it.filter { c -> c.isDigit() } },
                        label = { Text("Buy Price", fontSize = 11.sp) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(11.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceWhite, unfocusedContainerColor = SurfaceWhite
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Button(
                enabled = !saving,
                onClick = {
                    saving = true
                    scope.launch {
                        try {
                            val batch = db.batch()
                            val col = db.collection("shops").document(shopId).collection("products")
                            val logCol = db.collection("shops").document(shopId).collection("stockLogs")
                            val buyVal = buyPrice.toIntOrNull() ?: first.cost
                            var changed = false

                            adds.forEach { (pid, qty) ->
                                if (qty > 0) {
                                    val v = variants.firstOrNull { it.id == pid }
                                    if (v != null) {
                                        batch.update(col.document(pid), "stock", FieldValue.increment(qty.toLong()))
                                        batch.set(
                                            logCol.document(),
                                            StockLog(
                                                type = "RESTOCK",
                                                itemCode = itemCode,
                                                categoryName = categoryName,
                                                size = v.size,
                                                color = v.color,
                                                qty = qty,
                                                cost = buyVal,
                                                price = price,
                                                timestamp = System.currentTimeMillis()
                                            )
                                        )
                                        changed = true
                                    }
                                }
                            }

                            val ns = newSize.trim()
                            val nc = newColor.trim()
                            val nq = newQty.toIntOrNull() ?: 0
                            if (ns.isNotBlank() && nc.isNotBlank() && nq > 0) {
                                val existing = variants.firstOrNull { it.size == ns && it.color.equals(nc, true) }
                                if (existing != null) {
                                    batch.update(col.document(existing.id), "stock", FieldValue.increment(nq.toLong()))
                                } else {
                                    val newRef = col.document()
                                    batch.set(
                                        newRef,
                                        Product(
                                            itemCode = itemCode,
                                            categoryName = categoryName,
                                            cost = buyVal,
                                            price = price,
                                            size = ns,
                                            color = nc,
                                            stock = nq,
                                            typePrefix = prefix
                                        )
                                    )
                                }
                                batch.set(
                                    logCol.document(),
                                    StockLog(
                                        type = "RESTOCK",
                                        itemCode = itemCode,
                                        categoryName = categoryName,
                                        size = ns,
                                        color = nc,
                                        qty = nq,
                                        cost = buyVal,
                                        price = price,
                                        timestamp = System.currentTimeMillis()
                                    )
                                )
                                changed = true
                            }

                            if (!changed) {
                                Toast.makeText(context, "No quantity added", Toast.LENGTH_SHORT).show()
                                saving = false
                                return@launch
                            }
                            batch.commit().await()
                            Toast.makeText(context, "Stock updated", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                        } finally {
                            saving = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Gold2, contentColor = EspressoDark),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                if (saving) CircularProgressIndicator(color = EspressoDark, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                else Text("Save Stock", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }
        }
    }
}
