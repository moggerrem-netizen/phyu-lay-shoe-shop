package com.example.phyulay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun CalendarScreen(
    sales: List<Sale>,
    onBack: () -> Unit
) {
    var calYear by remember { mutableIntStateOf(2026) }
    var calMonth by remember { mutableIntStateOf(11) } // 0 = Jan, 11 = Dec
    var selectedDay by remember { mutableIntStateOf(24) }
    var selectedSale by remember { mutableStateOf<Sale?>(null) }

    val dayKeyFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.US) }
    val monthNames = remember { listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec") }

    val salesByDay = remember(sales) { sales.groupBy { dayKeyFmt.format(Date(it.timestamp)) } }

    val daysInMonth = remember(calYear, calMonth) {
        Calendar.getInstance().apply { set(calYear, calMonth + 1, 0) }.get(Calendar.DAY_OF_MONTH)
    }
    val monthOffset = remember(calYear, calMonth) {
        val firstDow = Calendar.getInstance().apply { set(calYear, calMonth, 1) }.get(Calendar.DAY_OF_WEEK)
        (firstDow + 5) % 7
    }

    val selectedKey = String.format(Locale.US, "%04d-%02d-%02d", calYear, calMonth + 1, selectedDay)
    val selectedSales = salesByDay[selectedKey] ?: emptyList()

    val monthSales = remember(sales, calYear, calMonth) {
        sales.filter {
            val c = Calendar.getInstance().apply { time = Date(it.timestamp) }
            c.get(Calendar.YEAR) == calYear && c.get(Calendar.MONTH) == calMonth
        }
    }
    val monthTotal = monthSales.sumOf { it.total }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Navy)
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.08f))
                ) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = Gold2, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        String.format(Locale.US, "%d/%02d", calYear, calMonth + 1),
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text("Month Total: ${formatKs(monthTotal)}", color = Gold2, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = {
                        if (calMonth == 0) { calMonth = 11; calYear-- } else calMonth--
                        selectedDay = 1
                    },
                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(9.dp))
                        .background(Color.White.copy(alpha = 0.08f)).border(1.dp, Gold2.copy(alpha = 0.4f), RoundedCornerShape(9.dp))
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Prev", tint = Gold2, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = {
                        if (calMonth == 11) { calMonth = 0; calYear++ } else calMonth++
                        selectedDay = 1
                    },
                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(9.dp))
                        .background(Color.White.copy(alpha = 0.08f)).border(1.dp, Gold2.copy(alpha = 0.4f), RoundedCornerShape(9.dp))
                ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next", tint = Gold2, modifier = Modifier.size(18.dp))
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(14.dp)
        ) {
            Row(Modifier.fillMaxWidth()) {
                listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEach { w ->
                    Text(w, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, color = Muted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(8.dp))

            val totalCells = monthOffset + daysInMonth
            val rows = (totalCells + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0 until rows) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (c in 0..6) {
                            val dayNum = r * 7 + c - monthOffset + 1
                            if (dayNum in 1..daysInMonth) {
                                val key = String.format(Locale.US, "%04d-%02d-%02d", calYear, calMonth + 1, dayNum)
                                val rec = salesByDay[key]
                                val dayTotal = rec?.sumOf { it.total } ?: 0
                                val isSelected = dayNum == selectedDay
                                val isToday = (calYear == 2026 && calMonth == 11 && dayNum == 24)
                                val valText = if (rec != null && rec.isNotEmpty()) {
                                    if (dayTotal >= 1000) "${dayTotal / 1000}K" else "$dayTotal"
                                } else "-"

                                Box(
                                    modifier = Modifier
                                        .weight(1f).height(52.dp).clip(RoundedCornerShape(12.dp))
                                        .background(
                                            when {
                                                isSelected -> AccentBlue
                                                rec != null && rec.isNotEmpty() -> Gold.copy(alpha = 0.08f)
                                                else -> SurfaceWhite
                                            }
                                        )
                                        .border(
                                            1.5.dp,
                                            when {
                                                isSelected -> Color(0xFF93C5FD)
                                                rec != null && rec.isNotEmpty() -> Gold.copy(alpha = 0.45f)
                                                isToday -> Gold.copy(alpha = 0.55f)
                                                else -> LineGray
                                            },
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedDay = dayNum },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("$dayNum", color = if (isSelected) Color.White else PrimaryText, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(
                                            valText,
                                            color = when {
                                                isSelected -> Color(0xFFE0F2FE)
                                                rec != null && rec.isNotEmpty() -> GoldDark
                                                else -> Muted
                                            },
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            } else {
                                Spacer(Modifier.weight(1f).height(52.dp))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            NeatCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("$selectedDay ${monthNames[calMonth]} $calYear", color = GoldDark, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                    Text("${selectedSales.size} sales", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(4.dp))
                Text(formatKs(selectedSales.sumOf { it.total }), color = Emerald, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp)
            }

            Spacer(Modifier.height(10.dp))

            if (selectedSales.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(vertical = 18.dp), contentAlignment = Alignment.Center) {
                    Text("No sales on this day", color = Muted, fontSize = 12.sp)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    selectedSales.forEach { s ->
                        val payStr = if (s.paymentRef.isNotBlank()) "${s.paymentMethod} (${s.paymentRef})" else s.paymentMethod
                        val itemsStr = s.items.joinToString(", ") { it.displayLabel() }
                        NeatCard(
                            modifier = Modifier.fillMaxWidth().clickable { selectedSale = s },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(s.receiptNo, color = PrimaryText, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    Text("$payStr · $itemsStr", color = Muted, fontSize = 10.5.sp, maxLines = 2, modifier = Modifier.padding(top = 2.dp))
                                    Text(timeFmt.format(Date(s.timestamp)), color = Muted, fontSize = 9.5.sp, modifier = Modifier.padding(top = 2.dp))
                                }
                                Text("+ ${formatNum(s.total)} Ks", color = GoldDark, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    val sel = selectedSale
    if (sel != null) {
        ReceiptDialog(sale = sel, onDismiss = { selectedSale = null })
    }
}
