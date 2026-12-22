package com.example.phyulay

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object ReceiptHelper {

    private val fmt = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.US)

    // ဘောက်ချာကို Bitmap ပုံအဖြစ် ဆွဲထုတ်ခြင်း (Myanmar font ပါ ကောင်းကောင်းပေါ်)
    fun buildReceiptBitmap(sale: Sale): Bitmap {
        val width = 720
        val height = 900 + sale.items.size * 45
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 26f
            typeface = Typeface.DEFAULT
        }
        val bold = Paint(paint).apply {
            typeface = Typeface.DEFAULT_BOLD
            textSize = 30f
        }
        val center = Paint(paint).apply { textAlign = Paint.Align.CENTER }
        val right = Paint(paint).apply { textAlign = Paint.Align.RIGHT }

        var y = 50f
        canvas.drawText("Phyu Lay Shoe Shop", width / 2f, y, Paint(bold).apply { textAlign = Paint.Align.CENTER; textSize = 34f })
        y += 38f
        canvas.drawText("ဖိနပ်ဆိုင်", width / 2f, y, Paint(paint).apply { textAlign = Paint.Align.CENTER; textSize = 24f })
        y += 40f
        canvas.drawText("Ref No: ${sale.receiptNo}", 30f, y, paint)
        y += 34f
        canvas.drawText("Date: ${fmt.format(Date(sale.timestamp))}", 30f, y, paint)
        y += 34f
        canvas.drawText("Payment: ${sale.paymentMethod}", 30f, y, paint)
        y += 30f
        canvas.drawText("----------------------------------------------", 30f, y, paint)
        y += 40f

        sale.items.forEach { item ->
            canvas.drawText("${item.name} (${item.size})", 30f, y, bold)
            y += 32f
            canvas.drawText("   x${item.qty}  @ ${item.price} Ks", 30f, y, paint)
            canvas.drawText("${item.price * item.qty} Ks", width - 30f, y, right)
            y += 44f
        }

        canvas.drawText("----------------------------------------------", 30f, y, paint)
        y += 40f
        canvas.drawText("စုစုပေါင်း:", 30f, y, paint)
        canvas.drawText("${sale.subtotal} Ks", width - 30f, y, right)
        y += 36f

        if (sale.discountAmount > 0) {
            canvas.drawText("လျှော့စျေး:", 30f, y, paint)
            canvas.drawText("-${sale.discountAmount} Ks", width - 30f, y, right)
            y += 36f
        }

        canvas.drawText("ကျသင့်ငွေ:", 30f, y, bold)
        canvas.drawText("${sale.total} Ks", width - 30f, y, Paint(bold).apply { textAlign = Paint.Align.RIGHT })
        y += 38f

        canvas.drawText("ရှင်းပြီးငွေ:", 30f, y, paint)
        canvas.drawText("${sale.paid} Ks", width - 30f, y, right)
        y += 36f

        canvas.drawText("ပြန်အမ်းငွေ:", 30f, y, paint)
        canvas.drawText("${sale.change} Ks", width - 30f, y, right)
        y += 50f

        canvas.drawText("အဝယ်အတွက် ကျေးဇူးတင်ပါသည်", width / 2f, y, center)
        return bmp
    }

    // PDF ဖိုင်ထုတ်ခြင်း
    fun generateReceiptPdf(context: Context, sale: Sale): File {
        val bmp = buildReceiptBitmap(sale)
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, 1).create()
        val page = pdf.startPage(pageInfo)
        page.canvas.drawBitmap(bmp, 0f, 0f, null)
        pdf.finishPage(page)

        val dir = File(context.getExternalFilesDir(null), "receipts").apply { mkdirs() }
        val file = File(dir, "receipt_${sale.receiptNo}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    // PDF/Image ကို တခြားသူဆီ Share ပို့ခြင်း
    fun shareReceipt(context: Context, sale: Sale) {
        val file = generateReceiptPdf(context, sale)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "ဘောက်ချာ မျှဝေရန်"))
    }

    // Bluetooth Thermal Printer (58mm/80mm) သို့ ESC/POS Bitmap ပို့ခြင်း
    suspend fun printToBluetooth(
        context: Context,
        sale: Sale,
        device: BluetoothDevice
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val uuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
            val socket: BluetoothSocket = device.createRfcommSocketToServiceRecord(uuid)
            socket.connect()

            val out = socket.outputStream
            // ESC @ initialize
            out.write(byteArrayOf(0x1B, 0x40))

            // Bitmap ကို 384px (58mm) အတွက် ချုံ့
            val full = buildReceiptBitmap(sale)
            val targetW = 384
            val scale = targetW.toFloat() / full.width
            val targetH = (full.height * scale).toInt()
            val scaled = Bitmap.createScaledBitmap(full, targetW, targetH, true)

            // Convert bitmap to 1-bit raster
            val widthBytes = (targetW + 7) / 8
            val data = ByteArray(widthBytes * targetH)
            for (y in 0 until targetH) {
                for (x in 0 until targetW) {
                    val pixel = scaled.getPixel(x, y)
                    val isBlack = (Color.red(pixel) < 128 && Color.green(pixel) < 128 && Color.blue(pixel) < 128)
                    if (isBlack) {
                        data[y * widthBytes + x / 8] =
                            (data[y * widthBytes + x / 8].toInt() or (0x80 shr (x % 8))).toByte()
                    }
                }
            }

            // GS v 0 raster command
            out.write(byteArrayOf(0x1D, 0x76, 0x30, 0x00))
            out.write(byteArrayOf((widthBytes and 0xFF).toByte(), ((widthBytes shr 8) and 0xFF).toByte()))
            out.write(byteArrayOf((targetH and 0xFF).toByte(), ((targetH shr 8) and 0xFF).toByte()))
            out.write(data)

            // Feed & cut
            out.write(byteArrayOf(0x0A, 0x0A, 0x0A, 0x1D, 0x56, 0x00))
            out.flush()
            socket.close()
            Result.success("ပရင့်ထုတ်ပြီးပါပြီ")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getPairedPrinters(): List<BluetoothDevice> {
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: return emptyList()
        return try {
            adapter.bondedDevices?.toList() ?: emptyList()
        } catch (e: SecurityException) {
            emptyList()
        }
    }
}
