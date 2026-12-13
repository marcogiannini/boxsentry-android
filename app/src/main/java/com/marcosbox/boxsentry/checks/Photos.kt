package com.marcosbox.boxsentry.checks

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface

/**
 * Foto con la posizione GPS nella Galleria. Le coordinate si leggono con ExifInterface; per
 * toglierle Android chiede il permesso all'utente (una sola volta per tutte le foto) e poi si
 * azzerano solo i campi GPS. Tutto sul telefono.
 */
object Photos {
    data class Photo(val uri: Uri, val name: String, val lat: Double, val lon: Double)

    fun scan(ctx: Context, progress: (Int) -> Unit): Pair<Int, List<Photo>> {
        val found = mutableListOf<Photo>()
        var scanned = 0
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val cols = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME)
        ctx.contentResolver.query(collection, cols, null, null, "${MediaStore.Images.Media.DATE_ADDED} DESC")?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            while (c.moveToNext()) {
                val uri = ContentUris.withAppendedId(collection, c.getLong(idCol))
                scanned++
                if (scanned % 25 == 0) progress(scanned)
                // Senza «setRequireOriginal» Android nasconde le coordinate alle app.
                val original = if (Build.VERSION.SDK_INT >= 29) try { MediaStore.setRequireOriginal(uri) } catch (e: Exception) { uri } else uri
                try {
                    ctx.contentResolver.openInputStream(original)?.use { s ->
                        val ll = ExifInterface(s).latLong
                        if (ll != null && !(ll[0] == 0.0 && ll[1] == 0.0)) found += Photo(uri, c.getString(nameCol) ?: "?", ll[0], ll[1])
                    }
                } catch (e: Exception) {
                    // file illeggibile o formato senza EXIF
                }
            }
        }
        progress(scanned)
        return scanned to found
    }

    private val GPS_TAGS = listOf(
        ExifInterface.TAG_GPS_LATITUDE, ExifInterface.TAG_GPS_LATITUDE_REF, ExifInterface.TAG_GPS_LONGITUDE, ExifInterface.TAG_GPS_LONGITUDE_REF,
        ExifInterface.TAG_GPS_ALTITUDE, ExifInterface.TAG_GPS_ALTITUDE_REF, ExifInterface.TAG_GPS_TIMESTAMP, ExifInterface.TAG_GPS_DATESTAMP,
        ExifInterface.TAG_GPS_PROCESSING_METHOD, ExifInterface.TAG_GPS_AREA_INFORMATION, ExifInterface.TAG_GPS_DEST_LATITUDE,
        ExifInterface.TAG_GPS_DEST_LONGITUDE, ExifInterface.TAG_GPS_IMG_DIRECTION, ExifInterface.TAG_GPS_SPEED, ExifInterface.TAG_GPS_TRACK,
    )

    /** Toglie la posizione (dopo che l'utente ha concesso la modifica). `true` se riuscito. */
    fun removeGps(ctx: Context, uri: Uri): Boolean = try {
        ctx.contentResolver.openFileDescriptor(uri, "rw")?.use { pfd ->
            val exif = ExifInterface(pfd.fileDescriptor)
            GPS_TAGS.forEach { exif.setAttribute(it, null) }
            exif.saveAttributes()
            true
        } ?: false
    } catch (e: Exception) {
        false
    }
}
