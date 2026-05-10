package com.crazycoderz.detectionapp.storage

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Handles saving images to the device storage using MediaStore (Scoped Storage compatible).
 */
@Singleton
class ImageStorageManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dateFormatter = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.getDefault())

    /**
     * Saves a palm image with the specific naming convention: {HandType}_Hand_{timestamp}.jpg
     */
    fun savePalmImage(bitmap: Bitmap, handType: String): Uri? {
        val fileName = buildPalmFileName(handType, dateFormatter.format(Date()))
        return saveImageToGallery(bitmap, fileName, FINGER_DATA_FOLDER)
    }

    /**
     * Saves a finger image with the specific naming convention: {HandType}_Hand_{FingerName}_Finger_{timestamp}.jpg
     */
    fun saveFingerImage(bitmap: Bitmap, handType: String, fingerName: String): Uri? {
        val fileName = buildFingerFileName(handType, fingerName, dateFormatter.format(Date()))
        return saveImageToGallery(bitmap, fileName, FINGER_DATA_FOLDER)
    }

    fun saveMetadataJson(fileNamePrefix: String, json: String): Uri? {
        val fileName = "${fileNamePrefix}_${dateFormatter.format(Date())}.json"
        return saveTextToDocuments(fileName, json, FINGER_DATA_FOLDER)
    }

    private fun saveImageToGallery(bitmap: Bitmap, fileName: String, relativePath: String): Uri? {
        var uri: Uri? = null
        try {
            val contentResolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$relativePath")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }

            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }

            uri = contentResolver.insert(collection, contentValues)

            uri?.let {
                contentResolver.openOutputStream(it).use { outputStream ->
                    if (outputStream != null) {
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, outputStream)
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    contentResolver.update(it, contentValues, null, null)
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Error saving image: $fileName")
        }
        return uri
    }

    private fun saveTextToDocuments(fileName: String, text: String, relativePath: String): Uri? {
        return try {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOCUMENTS}/$relativePath")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Files.getContentUri("external")
            }
            val uri = context.contentResolver.insert(collection, contentValues)
            uri?.let {
                context.contentResolver.openOutputStream(it).use { outputStream ->
                    outputStream?.write(text.toByteArray())
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    context.contentResolver.update(it, contentValues, null, null)
                }
            }
            uri
        } catch (exception: Exception) {
            Timber.e(exception, "Error saving metadata: $fileName")
            null
        }
    }

    companion object {
        const val FINGER_DATA_FOLDER = "Finger Data"

        fun buildPalmFileName(handType: String, timestamp: String): String {
            return "${formatHandName(handType)}_Hand_$timestamp.jpg"
        }

        fun buildFingerFileName(handType: String, fingerName: String, timestamp: String): String {
            return "${formatHandName(handType)}_Hand_${fingerName}_Finger_$timestamp.jpg"
        }

        fun formatHandName(handType: String): String {
            return handType.lowercase(Locale.US).replaceFirstChar { char ->
                if (char.isLowerCase()) char.titlecase(Locale.US) else char.toString()
            }
        }
    }
}
