package rs.kg.pmf.bs4s.meadow.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object ImageUtils {

    /**
     * Kompresuje sliku na zadatu maksimalnu veličinu
     * @param context Android context
     * @param uri URI slike
     * @param maxSizeKB Maksimalna veličina u KB (default 500KB)
     * @return File kompresovane slike ili null
     */
    fun compressImage(context: Context, uri: Uri, maxSizeKB: Int = 500): File? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            var bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            // Resize ako je slika prevelika
            bitmap = resizeBitmap(bitmap, 1080) // Max width 1080px

            // Kompresija
            var quality = 90
            var outputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)

            // Smanjuj kvalitet dok veličina ne bude ispod limite
            while (outputStream.toByteArray().size / 1024 > maxSizeKB && quality > 10) {
                outputStream = ByteArrayOutputStream()
                quality -= 10
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
            }

            // Sačuvaj u privremeni fajl
            val tempFile = File(context.cacheDir, "compressed_${System.currentTimeMillis()}.jpg")
            val fos = FileOutputStream(tempFile)
            fos.write(outputStream.toByteArray())
            fos.flush()
            fos.close()

            Log.d("ImageUtils", "Slika kompresovana: ${tempFile.length() / 1024}KB sa kvalitetom $quality%")
            tempFile

        } catch (e: Exception) {
            Log.e("ImageUtils", "Greška pri kompresiji slike", e)
            null
        }
    }

    /**
     * Resize bitmap na maksimalnu širinu zadržavajući aspect ratio
     */
    private fun resizeBitmap(bitmap: Bitmap, maxWidth: Int): Bitmap {
        if (bitmap.width <= maxWidth) return bitmap

        val aspectRatio = bitmap.height.toFloat() / bitmap.width.toFloat()
        val targetHeight = (maxWidth * aspectRatio).toInt()

        return Bitmap.createScaledBitmap(bitmap, maxWidth, targetHeight, true)
    }

    /**
     * Provera da li je slika validna i ne prelazi maksimalnu veličinu
     */
    fun isValidImage(context: Context, uri: Uri, maxSizeMB: Int = 10): Boolean {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val sizeBytes = inputStream?.available() ?: 0
            inputStream?.close()

            val sizeMB = sizeBytes / (1024 * 1024)

            if (sizeMB > maxSizeMB) {
                Log.w("ImageUtils", "Slika je prevelika: ${sizeMB}MB (max: ${maxSizeMB}MB)")
                false
            } else {
                true
            }
        } catch (e: Exception) {
            Log.e("ImageUtils", "Greška pri proveri slike", e)
            false
        }
    }

    /**
     * Dobavi MIME type slike
     */
    fun getMimeType(context: Context, uri: Uri): String? {
        return context.contentResolver.getType(uri)
    }

    /**
     * Konvertuj URI u File sa kompresijom
     */
    fun uriToFileWithCompression(context: Context, uri: Uri, compress: Boolean = true): File? {
        return if (compress) {
            compressImage(context, uri)
        } else {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val tempFile = File(context.cacheDir, "upload_${System.currentTimeMillis()}.jpg")
                val outputStream = FileOutputStream(tempFile)

                inputStream?.use { input ->
                    outputStream.use { output ->
                        input.copyTo(output)
                    }
                }

                tempFile
            } catch (e: Exception) {
                Log.e("ImageUtils", "Greška pri konverziji URI u File", e)
                null
            }
        }
    }

    /**
     * Očisti privremene fajlove iz cache direktorijuma
     */
    fun clearTempFiles(context: Context) {
        try {
            context.cacheDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("upload_") || file.name.startsWith("compressed_")) {
                    file.delete()
                    Log.d("ImageUtils", "Obrisan privremeni fajl: ${file.name}")
                }
            }
        } catch (e: Exception) {
            Log.e("ImageUtils", "Greška pri brisanju privremenih fajlova", e)
        }
    }
}