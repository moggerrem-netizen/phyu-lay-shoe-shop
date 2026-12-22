package com.example.phyulay

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SalesHistoryTab(sales: List<Sale>) {
    var selected by remember { mutableStateOf<Sale?>(null) }
    val fmt = remember { SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.US) }

    if (sales.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("အရောင်းမှတ်တမ်း မရှိသေးပါ")
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(sales, key = { it.id }) { s ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { selected = s }
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Receipt: ${s.receiptNo}", fontWeight = FontWeight.Bold)
                        Text("Date: ${fmt.format(Date(s.timestamp))}")
                        Text("Total: ${s.total} Ks (Discount: ${s.discountAmount} Ks)")
                    }
                }
            }
        }
    }

    val sel = selected
    if (sel != null) {
        ReceiptDialog(sale = sel, onDismiss = { selected = null })
    }
}

@Composable
fun ReceiptDialog(sale: Sale, onDismiss: () -> Unit) {
    val fmt = remember { SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.US) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ဘောက်ချာ") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Phyu Lay Shoe Shop",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "(ဆိုင်လိပ်စာ / ဖုန်းနံပါတ် နေရာလွတ်)",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Ref No: ${sale.receiptNo}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        fmt.format(Date(sale.timestamp)),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text("--------------------------------", textAlign = TextAlign.Center)
                sale.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "${item.name} (${item.size}) x${item.qty}",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "${item.price * item.qty}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Text("--------------------------------", textAlign = TextAlign.Center)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("စုစုပေါင်း")
                    Text("${sale.subtotal} Ks")
                }
                if (sale.discountAmount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("လျှော့စျေး")
                        Text("-${sale.discountAmount} Ks")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("ကျသင့်ငွေ", fontWeight = FontWeight.Bold)
                    Text("${sale.total} Ks", fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("ရှင်းပြီးငွေ")
                    Text("${sale.paid} Ks")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("ပြန်အမ်းငွေ")
                    Text("${sale.change} Ks")
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("ပိတ်မည်") }
        }
    )
}
