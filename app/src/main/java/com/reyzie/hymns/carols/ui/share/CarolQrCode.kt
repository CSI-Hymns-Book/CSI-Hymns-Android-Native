package com.reyzie.hymns.carols.ui.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.IOException

private const val QR_PIXELS = 1024
private const val QR_QUIET_ZONE = 3

/** [text] drawn as a black-on-white QR code; black on white scans best, whatever the app theme. */
fun carolQrBitmap(text: String): Bitmap {
    val hints = mapOf(
        EncodeHintType.MARGIN to QR_QUIET_ZONE,
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
    )
    val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, QR_PIXELS, QR_PIXELS, hints)
    val pixels = IntArray(matrix.width * matrix.height) { index ->
        val dark = matrix.get(index % matrix.width, index / matrix.width)
        if (dark) android.graphics.Color.BLACK else android.graphics.Color.WHITE
    }
    return Bitmap.createBitmap(pixels, matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
}

fun shareCarolLink(context: Context, title: String, url: String) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, title)
        .putExtra(Intent.EXTRA_TEXT, "$title\n$url")
    context.startActivity(Intent.createChooser(send, "Share carols"))
}

/** Shares the QR picture, for printing or sending to a group. */
fun shareCarolQrImage(context: Context, title: String, url: String, qr: Bitmap) {
    try {
        val file = File(context.cacheDir, "carol-qr.png")
        file.outputStream().use { qr.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_TEXT, "$title\n$url")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = android.content.ClipData.newRawUri(title, uri)
        context.startActivity(Intent.createChooser(send, "Share QR code").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    } catch (e: IOException) {
        Log.e("CarolShare", "could not save the QR image", e)
        Toast.makeText(context, "Couldn't create the QR image. Please try again.", Toast.LENGTH_SHORT).show()
    }
}
