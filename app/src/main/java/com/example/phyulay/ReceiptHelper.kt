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
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object ReceiptHelper {

    // ===== ဆိုင်လိပ်စာနှင့် ဖုန်းနံပါတ် =====
    private const val SHOP_ADDRESS = "ပေ 80 လမ်း, စိုး ပိုက်ဆိုင်အနီး, pyinmana"
    private const val SHOP_PHONE = "09891811115"

    private val fmt = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.US)

    fun buildReceiptBitmap(sale: Sale): Bitmap {
        val width = 720
        val height = 1140 + sale.items.size * 58
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 25f
            typeface = Typeface.DEFAULT
        }
        val bold = Paint(paint).apply {
            typeface = Typeface.DEFAULT_BOLD
            textSize = 27f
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
        y += 34f
        canvas.drawText("BKK Fashion", width / 2f, y, Paint(paint).apply {
            textAlign = Paint.Align.CENTER
            textSize = 22f
        })
        y += 28f
        canvas.drawText(SHOP_ADDRESS, width / 2f, y, Paint(paint).apply {
            textAlign = Paint.Align.CENTER
            textSize = 19f
        })
        y += 26f
        canvas.drawText("Tel: $SHOP_PHONE", width / 2f, y, Paint(paint).apply {
            textAlign = Paint.Align.CENTER
            textSize = 19f
        })
        y += 36f
        canvas.drawText("----------------------------------------------", 30f, y, paint)
        y += 38f

        canvas.drawText("Ref No: ${sale.receiptNo}", 30f, y, paint)
        y += 34f
        canvas.drawText("Date: ${fmt.format(Date(sale.timestamp))}", 30f, y, paint)
        y += 34f
        val payText = if (sale.paymentRef.isNotBlank())
            "${sale.paymentMethod} (Ref ${sale.paymentRef})"
        else sale.paymentMethod
        canvas.drawText("Payment: $payText", 30f, y, paint)
        y += 34f

        canvas.drawText("----------------------------------------------", 30f, y, paint)
        y += 40f

        sale.items.forEach { item ->
            val label = item.displayLabel()
            canvas.drawText(label, 30f, y, bold)
            canvas.drawText("${formatNum(item.price * item.qty)} Ks", width - 30f, y, rightBold)
            y += 52f
        }

        canvas.drawText("----------------------------------------------", 30f, y, paint)
        y += 40f

        canvas.drawText("Subtotal", 30f, y, paint)
        canvas.drawText("${formatNum(sale.subtotal)} Ks", width - 30f, y, right)
        y += 36f

        if (sale.discountAmount > 0) {
            canvas.drawText("Discount", 30f, y, paint)
            canvas.drawText("-${formatNum(sale.discountAmount)} Ks", width - 30f, y, right)
            y += 36f
        }

        canvas.drawText("Total", 30f, y, bold)
        canvas.drawText("${formatNum(sale.total)} Ks", width - 30f, y, rightBold)
        y += 38f

        canvas.drawText("Paid", 30f, y, paint)
        canvas.drawText("${formatNum(sale.paid)} Ks", width - 30f, y, right)
        y += 36f

        canvas.drawText("Change", 30f, y, paint)
        canvas.drawText("${formatNum(sale.change)} Ks", width - 30f, y, right)
        y += 50f

        canvas.drawText("Thank You", width / 2f, y, center)
        return bmp
    }

    suspend fun saveReceiptToGallery(
        context: Context,
        sale: Sale
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val fileName = "receipt_${sale.receiptNo}.png"
            val bmp = buildReceiptBitmap(sale)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/PhyuLay"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values
                ) ?: return@withContext Result.failure(Exception("Cannot create gallery entry"))

                context.contentResolver.openOutputStream(uri)?.use { os ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, os)
                    os.flush()
                } ?: return@withContext Result.failure(Exception("Cannot write image"))

                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)

                Result.success("Pictures/PhyuLay/$fileName")
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "PhyuLay"
                )
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { os ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, os)
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(file.absolutePath),
                    arrayOf("image/png"),
                    null
                )
                Result.success("Pictures/PhyuLay/$fileName")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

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
                    val isBlack = Color.red(pixel) < 128 &&
                        Color.green(pixel) < 128 &&
                        Color.blue(pixel) < 128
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
            Result.success("Printed")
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
