package com.example.phyulay

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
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

    // ဘောက်ချာ Bitmap ဆွဲခြင်း
    fun buildReceiptBitmap(sale: Sale): Bitmap {
        val width = 720
        val height = 980 + sale.items.size * 55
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
        val titlePaint = Paint(bold).apply {
            textAlign = Paint.Align.CENTER
            textSize = 36f
        }
        val center = Paint(paint).apply { textAlign = Paint.Align.CENTER }
        val right = Paint(paint).apply { textAlign = Paint.Align.RIGHT }
        val rightBold = Paint(bold).apply { textAlign = Paint.Align.RIGHT }

        var y = 56f
        canvas.drawText("PHYU LAY", width / 2f, y, titlePaint)
        y += 36f
        canvas.drawText("BKK Fashion", width / 2f, y, Paint(paint).apply {
            textAlign = Paint.Align.CENTER
            textSize = 22f
        })
        y += 40f
        canvas.drawText("----------------------------------------------", 30f, y, paint)
        y += 40f

        canvas.drawText("Ref No: ${sale.receiptNo}", 30f, y, paint)
        y += 36f
        canvas.drawText("Date: ${fmt.format(Date(sale.timestamp))}", 30f, y, paint)
        y += 36f

        val payText = if (sale.paymentRef.isNotBlank())
            "${sale.paymentMethod} (Ref ${sale.paymentRef})"
        else sale.paymentMethod
        canvas.drawText("Payment: $payText", 30f, y, paint)
        y += 34f

        canvas.drawText("----------------------------------------------", 30f, y, paint)
        y += 42f

        sale.items.forEach { item ->
            canvas.drawText("${item.itemCode} (Size ${item.size}) x${item.qty}", 30f, y, bold)
            canvas.drawText("${item.price * item.qty} Ks", width - 30f, y, rightBold)
            y += 48f
        }

        canvas.drawText("----------------------------------------------", 30f, y, paint)
        y += 42f

        canvas.drawText("စုစုပေါင်း", 30f, y, paint)
        canvas.drawText("${sale.subtotal} Ks", width - 30f, y, right)
        y += 38f

        if (sale.discountAmount > 0) {
            canvas.drawText("လျှော့စျေး", 30f, y, paint)
            canvas.drawText("-${sale.discountAmount} Ks", width - 30f, y, right)
            y += 38f
        }

        canvas.drawText("ကျသင့်ငွေ", 30f, y, bold)
        canvas.drawText("${sale.total} Ks", width - 30f, y, rightBold)
        y += 40f

        canvas.drawText("ရှင်းပြီးငွေ", 30f, y, paint)
        canvas.drawText("${sale.paid} Ks", width - 30f, y, right)
        y += 38f

        canvas.drawText("ပြန်အမ်းငွေ", 30f, y, paint)
        canvas.drawText("${sale.change} Ks", width - 30f, y, right)
        y += 52f

        canvas.drawText("Thank You", width / 2f, y, center)
        return bmp
    }

    private fun buildPdfBytes(sale: Sale): ByteArray {
        val bmp = buildReceiptBitmap(sale)
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, 1).create()
        val page = pdf.startPage(pageInfo)
        page.canvas.drawBitmap(bmp, 0f, 0f, null)
        pdf.finishPage(page)

        val out = ByteArrayOutputStream()
        pdf.writeTo(out)
        pdf.close()
        return out.toByteArray()
    }

    // ဖုန်းထဲ Downloads/PhyuLay သို့ တိုက်ရိုက်သိမ်းခြင်း
    suspend fun saveReceiptToDownloads(
        context: Context,
        sale: Sale
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val fileName = "receipt_${sale.receiptNo}.pdf"
            val bytes = buildPdfBytes(sale)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS + "/PhyuLay"
                    )
                }
                val uri = context.contentResolver.insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    values
                ) ?: return@withContext Result.failure(Exception("Downloads ဖန်တီး၍မရပါ"))

                context.contentResolver.openOutputStream(uri)?.use { os ->
                    os.write(bytes)
                    os.flush()
                } ?: return@withContext Result.failure(Exception("ဖိုင်ရေး၍မရပါ"))

                Result.success("Downloads/PhyuLay/$fileName")
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "PhyuLay"
                )
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { it.write(bytes) }
                Result.success("Downloads/PhyuLay/$fileName")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Bluetooth Thermal Printer သို့ ESC/POS Bitmap ပို့ခြင်း
    suspend fun printToBluetooth(
        sale: Sale,
        device: BluetoothDevice
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val uuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
            val socket: BluetoothSocket = device.createRfcommSocketToServiceRecord(uuid)
            socket.connect()

            val out = socket.outputStream
            out.write(byteArrayOf(0x1B, 0x40))

            val full = buildReceiptBitmap(sale)
            val targetW = 384
            val scale = targetW.toFloat() / full.width
            val targetH = (full.height * scale).toInt()
            val scaled = Bitmap.createScaledBitmap(full, targetW, targetH, true)

            val widthBytes = (targetW + 7) / 8
            val data = ByteArray(widthBytes * targetH)
            for (y in 0 until targetH) {
                for (x in 0 until targetW) {
                    val pixel = scaled.getPixel(x, y)
                    val isBlack = Color.red(pixel) < 128 && Color.green(pixel) < 128 && Color.blue(pixel) < 128
                    if (isBlack) {
                        data[y * widthBytes + x / 8] =
                            (data[y * widthBytes + x / 8].toInt() or (0x80 shr (x % 8))).toByte()
                    }
                }
            }

            out.write(byteArrayOf(0x1D, 0x76, 0x30, 0x00))
            out.write(byteArrayOf((widthBytes and 0xFF).toByte(), ((widthBytes shr 8) and 0xFF).toByte()))
            out.write(byteArrayOf((targetH and 0xFF).toByte(), ((targetH shr 8) and 0xFF).toByte()))
            out.write(data)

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
