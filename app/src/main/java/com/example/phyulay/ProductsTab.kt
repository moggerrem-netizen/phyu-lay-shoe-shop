package com.example.phyulay

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsTab(
    shopId: String,
    products: List<Product>,
    db: FirebaseFirestore,
    isOwner: Boolean
) {
    val scope = rememberCoroutineScope()
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Product?>(null) }
    var search by remember { mutableStateOf("") }

    val filtered = products.filter {
        search.isBlank() ||
            it.name.contains(search, true) ||
            it.size.contains(search, true) ||
            it.brand.contains(search, true) ||
            it.barcode.contains(search, true)
    }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("ပစ္စည်းရှာရန် (အမည်/Brand/Size/Barcode)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(12.dp)
        )

        Box(Modifier.fillMaxSize()) {
            if (filtered.isEmpty()) {
                Text(
                    "ပစ္စည်းမရှိသေးပါ",
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                items(filtered, key = { it.id }) { p ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable(enabled = isOwner) {
                            editing = p
                            showDialog = true
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${p.name} ${if (p.brand.isNotBlank()) "(${p.brand})" else ""}",
                                    fontWeight = FontWeight.Bold
                                )
                                Text("Size: ${p.size} • ${p.price} Ks")
                                if (p.barcode.isNotBlank()) {
                                    Text("Barcode: ${p.barcode}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(
                                    "Stock: ${p.stock}",
                                    color = if (p.stock <= 2)
                                        MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary
                                )
                            }
                            if (isOwner) {
                                Text("✏️")
                            }
                        }
                    }
                }
            }

            if (isOwner) {
                FloatingActionButton(
                    onClick = {
                        editing = null
                        showDialog = true
                    },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
                ) {
                    Text("+")
                }
            }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf(editing?.name ?: "") }
        var price by remember { mutableStateOf(editing?.price?.toString() ?: "") }
        var size by remember { mutableStateOf(editing?.size ?: "") }
        var stock by remember { mutableStateOf(editing?.stock?.toString() ?: "0") }
        var barcode by remember { mutableStateOf(editing?.barcode ?: "") }
        var brand by remember { mutableStateOf(editing?.brand ?: "") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = {
                Text(if (editing == null) "ပစ္စည်းအသစ်" else "ပြင်ဆင်ရန်")
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 450.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("အမည်") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text("Brand (မထည့်လည်းရ)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it.filter { c -> c.isDigit() } },
                        label = { Text("ဈေးနှုန်း") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = size,
                        onValueChange = { size = it },
                        label = { Text("Size") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = stock,
                        onValueChange = { stock = it.filter { c -> c.isDigit() } },
                        label = { Text("အရေအတွက် (Stock)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = barcode,
                        onValueChange = { barcode = it.trim() },
                        label = { Text("Barcode / QR (မထည့်လည်းရ)") },
                        singleLine = true
                    )
                    if (editing != null) {
                        val cur = editing!!
                        TextButton(onClick = {
                            scope.launch {
                                db.collection("shops").document(shopId)
                                    .collection("products")
                                    .document(cur.id).delete().await()
                                showDialog = false
                            }
                        }) {
                            Text("ဖျက်မည်", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = price.toIntOrNull() ?: 0
                    val s = stock.toIntOrNull() ?: 0
                    if (name.isNotBlank() && p > 0) {
                        scope.launch {
                            val col = db.collection("shops")
                                .document(shopId).collection("products")
                            val cur = editing
                            if (cur == null) {
                                col.add(
                                    Product(
                                        name = name.trim(),
                                        price = p,
                                        size = size.trim(),
                                        stock = s,
                                        barcode = barcode.trim(),
                                        brand = brand.trim()
                                    )
                                ).await()
                            } else {
                                col.document(cur.id).set(
                                    cur.copy(
                                        name = name.trim(),
                                        price = p,
                                        size = size.trim(),
                                        stock = s,
                                        barcode = barcode.trim(),
                                        brand = brand.trim()
                                    )
                                ).await()
                            }
                            showDialog = false
                        }
                    }
                }) {
                    Text("သိမ်း")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("ပယ်ဖျက်") }
            }
        )
    }
}
