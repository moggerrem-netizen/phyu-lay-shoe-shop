package com.example.phyulay

import android.bluetooth.BluetoothDevice
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesHistoryScreen(
    sales: List<Sale>,
    shopId: String,
    isOwner: Boolean,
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
        Modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Navy)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Rounded.ArrowBack,
                    contentDescription = "နောက်သို့",
                    tint = Color.White
                )
            }
            Text(
                "စာရင်း",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.width(48.dp))
        }

        if (groupedByDate.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEEF2F7)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = Navy,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("စာရင်း မရှိသေးပါ", color = Navy, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "အရောင်းတင်ပြီးရင် ဒီမှာ ပေါ်လာပါမည်",
                        color = Muted,
                        fontSize = 11.5.sp
                    )
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().background(SurfaceWhite)) {
                groupedByDate.forEach { (dateLabel, daySales) ->
                    item(key = "date_$dateLabel") {
                        Text(
                            dateLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Navy,
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 14.dp,
                                bottom = 6.dp
                            )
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

    // Receipt Dialog
    val sel = selectedSale
    if (sel != null) {
        ReceiptDialog(sale = sel, onDismiss = { selectedSale = null })
    }

    // Owner Delete Confirmation Dialog
    val target = deleteTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { if (!deleting) deleteTarget = null },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(22.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFE4E6)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = Rose,
                        modifier = Modifier.size(28.dp)
                    )
                }
            },
            title = {
                Text(
                    "ဘောက်ချာ ဖျက်မည်လား?",
                    fontWeight = FontWeight.ExtraBold,
                    color = Navy,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "ဖျက်လိုက်ရင် ဒီဘောက်ချာထဲက ပစ္စည်းအရေအတွက်ကို Stock ထဲ ပြန်တိုးပေးပြီး ရောင်းအားစာရင်းကနေ ဖြုတ်ပစ်မည်။",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Cream)
                            .padding(10.dp)
                    ) {
                        Text(
                            "${target.receiptNo} • ${formatKs(target.total)}",
                            fontWeight = FontWeight.ExtraBold,
                            color = Navy,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        val payStr = if (target.paymentRef.isNotBlank())
                            "${target.paymentMethod} (${target.paymentRef})"
                        else target.paymentMethod
                        Text(
                            "$payStr • ${target.items.joinToString(", ") { it.displayLabel() }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                        Spacer(Modifier.height(7.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(GoldSoft)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                "ဆိုင်ရှင် ဖျက်ခွင့်ရှိသည်",
                                color = GoldDark,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        enabled = !deleting,
                        onClick = { deleteTarget = null },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("မဖျက်တော့ပါ", color = Navy, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        enabled = !deleting,
                        onClick = {
                            deleting = true
                            scope.launch {
                                try {
                                    val batch = db.batch()

                                    // ၁။ Sale document ဖျက်မည်
                                    val saleRef = db.collection("shops")
                                        .document(shopId).collection("sales")
                                        .document(target.id)
                                    batch.delete(saleRef)

                                    // ၂။ ပစ္စည်းအရေအတွက် Stock ထဲ ပြန်တိုးမည်
                                    target.items.forEach { item ->
                                        if (item.productId.isNotBlank()) {
                                            val prodRef = db.collection("shops")
                                                .document(shopId).collection("products")
                                                .document(item.productId)
                                            batch.update(
                                                prodRef,
                                                "stock",
                                                FieldValue.increment(item.qty.toLong())
                                            )
                                        }
                                    }
                                    batch.commit().await()

                                    Toast.makeText(
                                        context,
                                        "ဘောက်ချာ ဖျက်ပြီးပါပြီ — Stock ပြန်တိုးထားသည်",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    deleteTarget = null
                                } catch (e: Exception) {
                                    Toast.makeText(
                                        context,
                                        "Error: ${e.message}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } finally {
                                    deleting = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Rose,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (deleting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Text("ဘောက်ချာ ဖျက်မည်", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            },
            dismissButton = {}
        )
    }
}

@Composable
private fun TransactionRow(
    sale: Sale,
    timeText: String,
    isOwner: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val summaryItems = sale.items.joinToString(", ") { it.displayLabel() }
    val payInfo = if (sale.paymentRef.isNotBlank()) {
        "${sale.paymentMethod} (${sale.paymentRef})"
    } else sale.paymentMethod

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceWhite)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color(0xFFEEF2F6)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.PointOfSale,
                contentDescription = null,
                tint = Navy,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(Modifier.width(10.dp))

        Column(Modifier.weight(1f)) {
            Text(
                sale.receiptNo,
                fontWeight = FontWeight.Bold,
                color = Navy,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "$payInfo • $summaryItems",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        Spacer(Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                "+ ${formatNum(sale.total)} Ks",
                fontWeight = FontWeight.ExtraBold,
                color = Emerald,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                timeText,
                style = MaterialTheme.typography.labelSmall,
                color = Muted,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        // ဆိုင်ရှင် (Owner) ဖြစ်မှပဲ Delete ခလုတ်ပေါ်မည်
        if (isOwner) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFFE4E6))
                    .clickable { onDelete() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "ဖျက်မည်",
                    tint = Rose,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
    HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
}

@Composable
fun ReceiptDialog(sale: Sale, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fmt = remember { SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.US) }

    var showPrinters by remember { mutableStateOf(false) }
    var printers by remember { mutableStateOf<List<BluetoothDevice>>(emptyList()) }
    var printing by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Cream,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                "ဘောက်ချာ",
                fontWeight = FontWeight.ExtraBold,
                color = Navy
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Paper Receipt Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFFFDF9))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "PHYU LAY",
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Serif,
                        fontSize = 18.sp,
                        color = Navy
                    )
                    Text("BKK Fashion", style = MaterialTheme.typography.bodySmall, color = Muted)
                    Spacer(Modifier.height(8.dp))

                    Text(
                        "--------------------------------",
                        color = Muted,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Ref No:", style = MaterialTheme.typography.bodySmall, color = Muted)
                        Text(
                            sale.receiptNo,
                            style = MaterialTheme.typography.bodySmall,
                            color = Navy,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Date:", style = MaterialTheme.typography.bodySmall, color = Muted)
                        Text(
                            fmt.format(Date(sale.timestamp)),
                            style = MaterialTheme.typography.bodySmall,
                            color = Navy
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Payment:", style = MaterialTheme.typography.bodySmall, color = Muted)
                        val payText = if (sale.paymentRef.isNotBlank())
                            "${sale.paymentMethod} (${sale.paymentRef})"
                        else sale.paymentMethod
                        Text(payText, style = MaterialTheme.typography.bodySmall, color = Navy)
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        "--------------------------------",
                        color = Muted,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(6.dp))

                    // ပစ္စည်းစာရင်း (Category Name + Size + Color ပုံစံ)
                    sale.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                item.displayLabel(),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = Navy,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                formatNum(item.price * item.qty),
                                style = MaterialTheme.typography.bodySmall,
                                color = Navy,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        "--------------------------------",
                        color = Muted,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("စုစုပေါင်း", style = MaterialTheme.typography.bodySmall, color = Muted)
                        Text(formatKs(sale.subtotal), style = MaterialTheme.typography.bodySmall, color = Navy)
                    }
                    if (sale.discountAmount > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("လျှော့စျေး", style = MaterialTheme.typography.bodySmall, color = Muted)
                            Text("-${formatKs(sale.discountAmount)}", style = MaterialTheme.typography.bodySmall, color = Rose)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "ကျသင့်ငွေ",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Navy
                        )
                        Text(
                            formatKs(sale.total),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = GoldDark
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("ရှင်းပြီးငွေ", style = MaterialTheme.typography.bodySmall, color = Muted)
                        Text(formatKs(sale.paid), style = MaterialTheme.typography.bodySmall, color = Navy)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("ပြန်အမ်းငွေ", style = MaterialTheme.typography.bodySmall, color = Muted)
                        Text(formatKs(sale.change), style = MaterialTheme.typography.bodySmall, color = Navy)
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Thank You",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Button 1: ဖုန်းထဲသိမ်းမည် (Gold, full width) -> Gallery PNG
                Button(
                    enabled = !saving,
                    onClick = {
                        saving = true
                        scope.launch {
                            val res = ReceiptHelper.saveReceiptToGallery(context, sale)
                            saving = false
                            res.onSuccess { path ->
                                Toast.makeText(
                                    context,
                                    "Gallery ထဲ သိမ်းပြီးပါပြီ — $path",
                                    Toast.LENGTH_LONG
                                ).show()
                            }.onFailure { err ->
                                Toast.makeText(
                                    context,
                                    "Save Error: ${err.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold2,
                        contentColor = EspressoDark
                    ),
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    if (saving) {
                        CircularProgressIndicator(
                            color = EspressoDark,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            Icons.Rounded.SaveAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("ဖုန်းထဲသိမ်းမည်", fontWeight = FontWeight.ExtraBold)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Button 2: ပရင့်ထုတ်မည် (Navy + Gold, full width)
                Button(
                    onClick = {
                        printers = ReceiptHelper.getPairedPrinters()
                        if (printers.isEmpty()) {
                            Toast.makeText(
                                context,
                                "Bluetooth Printer မချိတ်ထားပါ။ Settings → Bluetooth မှ Printer ကို ချိတ်ပါ။",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            showPrinters = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Navy,
                        contentColor = Gold
                    ),
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(
                        Icons.Rounded.Print,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("ပရင့်ထုတ်မည်", fontWeight = FontWeight.ExtraBold)
                }

                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ပိတ်မည်", color = Muted, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {}
    )

    if (showPrinters) {
        AlertDialog(
            onDismissRequest = { showPrinters = false },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Printer ရွေးပါ", fontWeight = FontWeight.Bold, color = Navy) },
            text = {
                Column {
                    printers.forEach { dev ->
                        val name = try {
                            dev.name
                        } catch (e: SecurityException) {
                            "Unknown"
                        }
                        TextButton(
                            enabled = !printing,
                            onClick = {
                                printing = true
                                scope.launch {
                                    val res = ReceiptHelper.saveReceiptToGallery(context, sale)
                                    printing = false
                                    showPrinters = false
                                    Toast.makeText(
                                        context,
                                        res.getOrElse { "Error: ${it.message}" },
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(name, color = Navy, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrinters = false }) {
                    Text("ပိတ်", color = GoldDark, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
