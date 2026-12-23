@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesHistoryScreen(
    sales: List<Sale>,
    shopId: String,
    isOwner: Boolean,
    embedded: Boolean = false,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { FirebaseFirestore.getInstance() }

    var selectedSale by remember { mutableStateOf<Sale?>(null) }
    var deleteTarget by remember { mutableStateOf<Sale?>(null) }
    var deleting by remember { mutableStateOf(false) }

    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.US) }
    val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.US) }

    val groupedByDate = sales
        .groupBy { dateFmt.format(Date(it.timestamp)) }
        .toList()
        .sortedByDescending { it.first }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (embedded) Cream else Navy)
    ) {
        if (!embedded) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Navy)
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    "History",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(48.dp))
            }
        }

        Box(Modifier.weight(1f).background(if (groupedByDate.isEmpty()) Cream else SurfaceWhite)) {
            if (groupedByDate.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        Modifier.size(56.dp).clip(CircleShape).background(Color(0xFFEEF2F7)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = Navy, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("No sales yet", color = Navy, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("Completed sales will appear here", color = Muted, fontSize = 11.5.sp)
                }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    groupedByDate.forEach { (dateLabel, daySales) ->
                        item(key = "date_$dateLabel") {
                            Text(
                                dateLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Navy,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
                            )
                        }
                        items(daySales.size, key = { "sale_${daySales[it].id}" }) { idx ->
                            val s = daySales[idx]
                            TransactionRow(
                                sale = s,
                                timeText = timeFmt.format(Date(s.timestamp)),
                                isOwner = isOwner,
                                onClick = { selectedSale = s },
                                onDelete = { deleteTarget = s }
                            )
                        }
                    }
                }
            }
        }
    }

    // Receipt Dialog
    val sel = selectedSale
    if (sel != null) {
        ReceiptDialog(sale = sel, onDismiss = { selectedSale = null })
    }

    // Owner Delete Confirm Dialog
    val target = deleteTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { if (!deleting) deleteTarget = null },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(22.dp),
            icon = {
                Box(
                    modifier = Modifier.size(54.dp).clip(CircleShape).background(Color(0xFFFFE4E6)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = Rose, modifier = Modifier.size(28.dp))
                }
            },
            title = {
                Text("Delete Receipt?", fontWeight = FontWeight.ExtraBold, color = Navy, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Deleting this receipt will restore item quantities to stock and remove the sale.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Cream).padding(10.dp)
                    ) {
                        Text("${target.receiptNo} · ${formatKs(target.total)}", fontWeight = FontWeight.ExtraBold, color = Navy, style = MaterialTheme.typography.bodyMedium)
                        val payStr = if (target.paymentRef.isNotBlank()) "${target.paymentMethod} (${target.paymentRef})" else target.paymentMethod
                        Text("$payStr · ${target.items.joinToString(", ") { it.displayLabel() }}", style = MaterialTheme.typography.labelSmall, color = Muted, modifier = Modifier.padding(top = 3.dp))
                        Spacer(Modifier.height(7.dp))
                        Box(modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(GoldSoft).padding(horizontal = 8.dp, vertical = 3.dp)) {
                            Text("Owner only", color = GoldDark, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            },
            confirmButton = {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(enabled = !deleting, onClick = { deleteTarget = null }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                        Text("Cancel", color = Navy, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        enabled = !deleting,
                        onClick = {
                            deleting = true
                            scope.launch {
                                try {
                                    val batch = db.batch()
                                    val saleRef = db.collection("shops").document(shopId).collection("sales").document(target.id)
                                    batch.delete(saleRef)
                                    target.items.forEach { item ->
                                        if (item.productId.isNotBlank()) {
                                            val prodRef = db.collection("shops").document(shopId).collection("products").document(item.productId)
                                            batch.update(prodRef, "stock", FieldValue.increment(item.qty.toLong()))
                                        }
                                    }
                                    batch.commit().await()
                                    Toast.makeText(context, "Receipt deleted — stock restored", Toast.LENGTH_LONG).show()
                                    deleteTarget = null
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                                } finally {
                                    deleting = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Rose, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (deleting) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        else Text("Delete", fontWeight = FontWeight.ExtraBold)
                    }
                }
            },
            dismissButton = {}
        )
    }
}
