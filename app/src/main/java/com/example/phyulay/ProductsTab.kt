package com.example.phyulay

import android.widget.Toast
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
                    placeholder = "Item Code / အမျိုးအစား / Size / Color",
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
                FilterPill("အားလုံး", filter == "all") { filter = "all" }
                FilterPill("ကျားဝတ် M", filter == "M") { filter = "M" }
                FilterPill("မဝတ် W", filter == "W") { filter = "W" }
                FilterPill("ကလေးဝတ် C", filter == "C") { filter = "C" }
            }

            if (grouped.isEmpty()) {
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(56.dp).clip(RoundedCornerShape(50)).background(Color(0xFFEEF2F7)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Inventory2,
                                contentDescription = null,
                                tint = Navy,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("ပစ္စည်း မရှိသေးပါ", color = Navy, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "ရှာဖွေမှုစာသားကို ပြောင်းကြည့်ပါ\nသို့မဟုတ် + နှိပ်ပြီး အသစ်ထည့်ပါ",
                            color = Muted,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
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
                Icon(Icons.Rounded.Add, contentDescription = "ထည့်")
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
    val fg = if (selected) GoldLight else Muted
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(1.dp, if (selected) Navy else LineGray, RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            label,
            color = fg,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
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
                    Text(
                        itemCode,
                        fontWeight = FontWeight.ExtraBold,
                        color = Navy,
                        fontSize = 15.sp
                    )
                    if (first.categoryName.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(GoldSoft)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                first.categoryName,
                                color = GoldDark,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    formatKs(first.price),
                    color = Muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFEEF2F7))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    "စုစုပေါင်း $totalStock ခု",
                    color = Navy,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Spacer(Modifier.height(11.dp))

        variants.forEach { v ->
            val bgFg = when {
                v.stock <= 0 -> Color(0xFFFFE4E6) to Color(0xFFBE123C)
                v.stock <= 2 -> Color(0xFFFFE4E6) to Color(0xFFBE123C)
                v.stock <= 5 -> Color(0xFFFEF3C7) to Color(0xFFB45309)
                else -> Color(0xFFDCFCE7) to Color(0xFF15803D)
            }
            val colorText = if (v.color.isNotBlank()) " • ${v.color}" else ""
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
                Text(
                    "Size ${v.size}$colorText",
                    color = bgFg.second,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${v.stock} ခု",
                    color = bgFg.second,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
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
                    Text("Stock ဖြည့်မည်", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { onEdit(first) },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFFF1F5F9),
                        contentColor = Navy
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, LineGray),
                    shape = RoundedCornerShape(11.dp),
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ပြင်", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

// ============= ADD PRODUCT SHEET =============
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
            Text("Stock ဖြည့်မည် / ပစ္စည်းအသစ်", fontWeight = FontWeight.ExtraBold, color = Navy, fontSize = 17.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "Item Code ရှေ့ဆုံးစာလုံးကို M / W / C ကြိုထည့်ထားပါမည်",
                color = Muted,
                fontSize = 11.5.sp
            )

            Spacer(Modifier.height(14.dp))
            Text("၁။ အမျိုးအစား ရွေးပါ", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("M" to "ကျားဝတ်", "W" to "မဝတ်", "C" to "ကလေးဝတ်").forEach { (p, lbl) ->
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
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (sel) Gold2 else Color(0xFFE6EAF0))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                p,
                                color = if (sel) EspressoDark else Navy,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            lbl,
                            color = if (sel) GoldLight else Muted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("၂။ Item Code နှင့် အမျိုးအစားနာမည်", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .background(Navy)
                        .padding(horizontal = 13.dp, vertical = 11.dp)
                ) {
                    Text(prefix, color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                }
                OutlinedTextField(
                    value = suffix,
                    onValueChange = { suffix = it.trim() },
                    placeholder = { Text("ဥပမာ — 00012") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("အမျိုးအစားနာမည်") },
                    singleLine = true,
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it.filter { c -> c.isDigit() } },
                    label = { Text("ဈေးနှုန်း") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(14.dp))
            Text("၃။ Size / Color / အရေအတွက်", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))

            variants.forEachIndexed { idx, v ->
                NeatCard(
                    modifier = Modifier.padding(bottom = 9.dp),
                    contentPadding = PaddingValues(11.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Variant ${idx + 1}",
                            color = GoldDark,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        )
                        if (variants.size > 1) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFFFFE4E6))
                                    .clickable { variants.removeAt(idx) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = null,
                                    tint = Rose,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = v.size,
                            onValueChange = { variants[idx] = v.copy(size = it) },
                            label = { Text("Size") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = v.color,
                            onValueChange = { variants[idx] = v.copy(color = it) },
                            label = { Text("Color") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = v.stock,
                        onValueChange = { variants[idx] = v.copy(stock = it.filter { c -> c.isDigit() }) },
                        label = { Text("Stock အရေအတွက်") },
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
                border = androidx.compose.foundation.BorderStroke(1.5.dp, Gold2),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xFFFFFBEB),
                    contentColor = Navy
                ),
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("အခြား Size / Color ထပ်ထည့်မည်", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
            }

            Spacer(Modifier.height(14.dp))
            Button(
                enabled = !saving &&
                    suffix.isNotBlank() &&
                    category.isNotBlank() &&
                    (price.toIntOrNull() ?: 0) > 0 &&
                    variants.any { it.size.isNotBlank() && it.color.isNotBlank() && (it.stock.toIntOrNull() ?: 0) > 0 },
                onClick = {
                    saving = true
                    scope.launch {
                        try {
                            val code = (prefix + suffix).uppercase()
                            val pVal = price.toIntOrNull() ?: 0
                            val catName = category.trim()
                            val validVariants = variants.filter {
                                it.size.isNotBlank() && it.color.isNotBlank() && (it.stock.toIntOrNull() ?: 0) > 0
                            }

                            val batch = db.batch()
                            val col = db.collection("shops").document(shopId).collection("products")

                            validVariants.forEach { vi ->
                                val sz = vi.size.trim()
                                val cl = vi.color.trim()
                                val qty = vi.stock.toIntOrNull() ?: 0

                                val existing = existingProducts.firstOrNull {
                                    it.itemCode.equals(code, true) &&
                                        it.size == sz &&
                                        it.color.equals(cl, true)
                                }
                                if (existing != null) {
                                    batch.update(
                                        col.document(existing.id),
                                        mapOf(
                                            "stock" to existing.stock + qty,
                                            "price" to pVal,
                                            "categoryName" to catName,
                                            "typePrefix" to prefix
                                        )
                                    )
                                } else {
                                    val ref = col.document()
                                    batch.set(
                                        ref,
                                        Product(
                                            itemCode = code,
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
                            Toast.makeText(context, "Stock သိမ်းဆည်းပြီးပါပြီ — $code", Toast.LENGTH_LONG).show()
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
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (saving) {
                    CircularProgressIndicator(color = EspressoDark, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                } else {
                    Text("Stock သိမ်းဆည်းမည်", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
            }
        }
    }
}

// ============= EDIT PRODUCT SHEET =============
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
            Text("ပစ္စည်း ပြင်ဆင်ရန်", fontWeight = FontWeight.ExtraBold, color = Navy, fontSize = 17.sp)
            Spacer(Modifier.height(4.dp))
            Text("Item Code: ${initial.itemCode}", color = Muted, fontSize = 11.5.sp)

            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("အမျိုးအစားနာမည်") },
                singleLine = true,
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(9.dp))
            OutlinedTextField(
                value = price,
                onValueChange = { price = it.filter { c -> c.isDigit() } },
                label = { Text("ဈေးနှုန်း (Ks)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))
            Text(
                "Stock အရေအတွက်ကို 'Stock ဖြည့်မည်' ခလုတ်နဲ့ပဲ ပြောင်းနိုင်ပါသည်။",
                color = Muted,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )

            Spacer(Modifier.height(16.dp))
            Button(
                enabled = !saving && category.isNotBlank() && (price.toIntOrNull() ?: 0) > 0,
                onClick = {
                    saving = true
                    scope.launch {
                        try {
                            val col = db.collection("shops").document(shopId).collection("products")
                            val pVal = price.toIntOrNull() ?: 0
                            val catName = category.trim()
                            // Update ALL variants of same itemCode
                            val allVariants = col.whereEqualTo("itemCode", initial.itemCode)
                            val snap = allVariants.get().await()
                            val batch = db.batch()
                            snap.documents.forEach { doc ->
                                batch.update(doc.reference, mapOf(
                                    "categoryName" to catName,
                                    "price" to pVal
                                ))
                            }
                            batch.commit().await()
                            Toast.makeText(context, "ပြင်ဆင်ချက် သိမ်းဆည်းပြီးပါပြီ", Toast.LENGTH_SHORT).show()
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
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("သိမ်းဆည်းမည်", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }

            Spacer(Modifier.height(9.dp))
            Button(
                onClick = { askDelete = true },
                colors = ButtonDefaults.buttonColors(containerColor = Rose, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("ပစ္စည်း ဖျက်မည်", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
            }
        }
    }

    if (askDelete) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(20.dp),
            title = { Text("ပစ္စည်း ဖျက်မည်လား?", fontWeight = FontWeight.ExtraBold, color = Navy) },
            text = {
                Column {
                    Text("${initial.itemCode} • ${initial.categoryName}", fontWeight = FontWeight.Bold, color = Navy)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Size/Color အားလုံး ဖျက်သွားမည်။ ဖျက်ပြီးရင် ပြန်မရနိုင်ပါ။",
                        color = Muted,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { askDelete = false }, shape = RoundedCornerShape(12.dp)) {
                        Text("မဖျက်တော့ပါ", color = Navy, fontWeight = FontWeight.Bold)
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
                                    Toast.makeText(context, "ပစ္စည်း ဖျက်ပြီးပါပြီ", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Rose, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("ဖျက်မည်", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        )
    }
}

// ============= RESTOCK SHEET =============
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
            Text("Stock ဖြည့်မည်", fontWeight = FontWeight.ExtraBold, color = Navy, fontSize = 17.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "Item Code: $itemCode • $categoryName • ${formatKs(price)}",
                color = Muted,
                fontSize = 11.5.sp
            )

            Spacer(Modifier.height(14.dp))
            Text(
                "Size / Color တစ်ခုချင်းစီ ထပ်တိုးမည့် အရေအတွက်",
                color = Muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(7.dp))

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
                        Text(
                            "Size ${v.size} • ${v.color}",
                            fontWeight = FontWeight.ExtraBold,
                            color = Navy,
                            fontSize = 12.5.sp
                        )
                        Text("လက်ရှိ: ${v.stock} ခု", color = Muted, fontSize = 10.5.sp)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        OutlinedButton(
                            onClick = { adds[v.id] = (add - 1).coerceAtLeast(0) },
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(32.dp)
                        ) { Text("−", fontWeight = FontWeight.ExtraBold, color = Navy) }

                        Text(
                            "+$add",
                            fontWeight = FontWeight.ExtraBold,
                            color = Emerald,
                            fontSize = 13.5.sp,
                            modifier = Modifier.width(34.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )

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
                Text("+ Size / Color အသစ် ထပ်ထည့်လိုပါက", color = Navy, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newSize,
                        onValueChange = { newSize = it },
                        placeholder = { Text("Size") },
                        singleLine = true,
                        shape = RoundedCornerShape(11.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceWhite,
                            unfocusedContainerColor = SurfaceWhite
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newColor,
                        onValueChange = { newColor = it },
                        placeholder = { Text("Color") },
                        singleLine = true,
                        shape = RoundedCornerShape(11.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceWhite,
                            unfocusedContainerColor = SurfaceWhite
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newQty,
                    onValueChange = { newQty = it.filter { c -> c.isDigit() } },
                    placeholder = { Text("အရေအတွက်") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(11.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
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

                            adds.forEach { (pid, qty) ->
                                if (qty > 0) {
                                    batch.update(col.document(pid), "stock", FieldValue.increment(qty.toLong()))
                                }
                            }

                            val ns = newSize.trim()
                            val nc = newColor.trim()
                            val nq = newQty.toIntOrNull() ?: 0
                            if (ns.isNotBlank() && nc.isNotBlank() && nq > 0) {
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
                            Toast.makeText(context, "Stock ဖြည့်ပြီးပါပြီ", Toast.LENGTH_SHORT).show()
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
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (saving) {
                    CircularProgressIndicator(color = EspressoDark, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                } else {
                    Text("အားလုံး Stock ဖြည့်မည်", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
            }
        }
    }
}
