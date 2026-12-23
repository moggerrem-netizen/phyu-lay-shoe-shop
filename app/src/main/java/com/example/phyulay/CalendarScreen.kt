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

private val CalBg = Color(0xFF090D16)
private val CalCard = Color(0xFF1E293B)
private val CalItem = Color(0xFF111827)
private val CalBlue = Color(0xFF3B82F6)

@Composable
fun CalendarScreen(
    sales: List<Sale>,
    onBack: () -> Unit
) {
    // 2026 Dec ကနေ စမည်
    var calYear by remember { mutableIntStateOf(2026) }
    var calMonth by remember { mutableIntStateOf(11) } // 0 = Jan, 11 = Dec
    var selectedDay by remember { mutableIntStateOf(22) }
    var selectedSale by remember { mutableStateOf<Sale?>(null) }

    val dayKeyFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.US) }
    val monthNames = remember {
        listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    }

    // ရက်အလိုက် ရောင်းအား အုပ်စုဖွဲ့ခြင်း
    val salesByDay = remember(sales) {
        sales.groupBy { dayKeyFmt.format(Date(it.timestamp)) }
    }

    val daysInMonth = remember(calYear, calMonth) {
        Calendar.getInstance().apply {
            set(calYear, calMonth + 1, 0)
        }.get(Calendar.DAY_OF_MONTH)
    }

    val monthOffset = remember(calYear, calMonth) {
        val firstDow = Calendar.getInstance().apply {
            set(calYear, calMonth, 1)
        }.get(Calendar.DAY_OF_WEEK) // Sunday = 1, Monday = 2...
        (firstDow + 5) % 7 // Monday = 0
    }

    val selectedKey = String.format(
        Locale.US, "%04d-%02d-%02d", calYear, calMonth + 1, selectedDay
    )
    val selectedSales = salesByDay[selectedKey] ?: emptyList()

    val monthSales = remember(sales, calYear, calMonth) {
        sales.filter {
            val d = Date(it.timestamp)
            val c = Calendar.getInstance().apply { time = d }
            c.get(Calendar.YEAR) == calYear && c.get(Calendar.MONTH) == calMonth
        }
    }
    val monthTotal = monthSales.sumOf { it.total }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CalBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
    ) {
        // Header: Back + 2026/12 + Prev/Next
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                ) {
                    Icon(
                        Icons.Rounded.ArrowBack,
                        contentDescription = "နောက်သို့",
                        tint = GoldLight,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        String.format(Locale.US, "%d/%02d", calYear, calMonth + 1),
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        "ယခုလ စုစုပေါင်း — ${formatKs(monthTotal)}",
                        color = GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = {
                        if (calMonth == 0) {
                            calMonth = 11
                            calYear--
                        } else {
                            calMonth--
                        }
                        selectedDay = 1
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Gold2.copy(alpha = 0.15f))
                        .border(
                            1.dp,
                            Gold2.copy(alpha = 0.45f),
                            RoundedCornerShape(10.dp)
                        )
                ) {
                    Icon(
                        Icons.Rounded.ChevronLeft,
                        contentDescription = "ယခင်လ",
                        tint = GoldLight
                    )
                }
                IconButton(
                    onClick = {
                        if (calMonth == 11) {
                            calMonth = 0
                            calYear++
                        } else {
                            calMonth++
                        }
                        selectedDay = 1
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Gold2.copy(alpha = 0.15f))
                        .border(
                            1.dp,
                            Gold2.copy(alpha = 0.45f),
                            RoundedCornerShape(10.dp)
                        )
                ) {
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = "နောက်လ",
                        tint = GoldLight
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Weekday headers (MON - SUN)
        Row(Modifier.fillMaxWidth()) {
            listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEach { w ->
                Text(
                    w,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Days Grid
        val totalCells = monthOffset + daysInMonth
        val rows = (totalCells + 6) / 7

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (c in 0..6) {
                        val cellIndex = r * 7 + c
                        val dayNum = cellIndex - monthOffset + 1
                        if (dayNum in 1..daysInMonth) {
                            val key = String.format(
                                Locale.US, "%04d-%02d-%02d",
                                calYear, calMonth + 1, dayNum
                            )
                            val rec = salesByDay[key]
                            val dayTotal = rec?.sumOf { it.total } ?: 0
                            val isSelected = dayNum == selectedDay
                            val isToday = (calYear == 2026 && calMonth == 11 && dayNum == 22)
                            val valText = if (rec != null && rec.isNotEmpty()) {
                                if (dayTotal >= 1000) "${dayTotal / 1000}K" else "$dayTotal"
                            } else "-"

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) CalBlue
                                        else Color.White.copy(alpha = 0.04f)
                                    )
                                    .border(
                                        1.5.dp,
                                        when {
                                            isSelected -> Color(0xFF93C5FD)
                                            isToday -> Gold.copy(alpha = 0.55f)
                                            else -> Color.Transparent
                                        },
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedDay = dayNum },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "$dayNum",
                                        color = if (isSelected) Color.White else Color(0xFFE2E8F0),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        valText,
                                        color = when {
                                            isSelected -> Color(0xFFE0F2FE)
                                            rec != null && rec.isNotEmpty() -> GoldLight
                                            else -> Color(0xFF64748B)
                                        },
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            Spacer(Modifier.weight(1f).height(54.dp))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Selected Day Summary Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(CalCard)
                .border(
                    1.5.dp,
                    Gold2.copy(alpha = 0.35f),
                    RoundedCornerShape(18.dp)
                )
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "$selectedDay ${monthNames[calMonth]} $calYear",
                    color = GoldLight,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
                Text(
                    "စာရင်း ${selectedSales.size} ခု",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                formatKs(selectedSales.sumOf { it.total }),
                color = Emerald,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp
            )
        }

        Spacer(Modifier.height(10.dp))

        // Sales list for selected day
        if (selectedSales.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("ဒီနေ့ ရောင်းအား မရှိပါ", color = Color(0xFF64748B), fontSize = 12.sp)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                selectedSales.forEach { s ->
                    val payStr = if (s.paymentRef.isNotBlank())
                        "${s.paymentMethod} (${s.paymentRef})"
                    else s.paymentMethod
                    val itemsStr = s.items.joinToString(", ") { it.displayLabel() }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(CalItem)
                            .border(
                                1.dp,
                                Color.White.copy(alpha = 0.08f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { selectedSale = s }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                s.receiptNo,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                "$payStr • $itemsStr",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            Text(
                                timeFmt.format(Date(s.timestamp)),
                                color = Color(0xFF64748B),
                                fontSize = 10.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        Text(
                            "+ ${formatNum(s.total)} Ks",
                            color = GoldLight,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
    }

    // Receipt dialog when a sale is clicked
    val sel = selectedSale
    if (sel != null) {
        ReceiptDialog(sale = sel, onDismiss = { selectedSale = null })
    }
}
