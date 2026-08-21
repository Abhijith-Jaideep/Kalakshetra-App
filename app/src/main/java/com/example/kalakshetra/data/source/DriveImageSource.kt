package com.example.kalakshetra.data.source

import com.example.kalakshetra.BuildConfig
import com.example.kalakshetra.data.model.GalleryImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Lists the images in a public Google Drive folder.
 *
 * Uses the Drive REST API with an API key, which only works for folders shared
 * "Anyone with the link". No SDK is needed for one GET request, so this avoids pulling
 * in the whole Drive client library.
 */
object DriveImageSource {

    class DriveException(message: String) : Exception(message)

    /**
     * @throws DriveException when the key is missing, the folder is not shared
     *   publicly, or Drive rejects the request.
     */
    suspend fun listImages(folderId: String): List<GalleryImage> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.DRIVE_API_KEY

        if (apiKey.isBlank()) {
            throw DriveException(
                "Google Drive is not set up yet. Add driveApiKey to local.properties."
            )
        }

        if (folderId.isBlank()) {
            throw DriveException("This album has no Drive folder linked.")
        }

        val query = URLEncoder.encode("'$folderId' in parents and trashed = false", "UTF-8")

        val url = URL(
            "https://www.googleapis.com/drive/v3/files" +
                "?q=$query" +
                "&key=$apiKey" +
                "&fields=files(id,name,mimeType)" +
                "&orderBy=createdTime%20desc" +
                "&pageSize=200"
        )

        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 15_000
        }

        try {
            val responseCode = connection.responseCode

            if (responseCode != HttpURLConnection.HTTP_OK) {
                val detail = connection.errorStream
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()

                throw DriveException(driveErrorMessage(responseCode, detail))
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            parseImages(body)
        } finally {
            connection.disconnect()
        }
    }

    internal fun parseImages(json: String): List<GalleryImage> {
        val files = JSONObject(json).optJSONArray("files") ?: return emptyList()

        return (0 until files.length()).mapNotNull { index ->
            val file = files.optJSONObject(index) ?: return@mapNotNull null
            val mimeType = file.optString("mimeType")

            // Skip subfolders and anything that is not an image.
            if (!mimeType.startsWith("image/")) return@mapNotNull null

            val id = file.optString("id")
            if (id.isEmpty()) return@mapNotNull null

            GalleryImage(fileId = id, name = file.optString("name"))
        }
    }

    private fun driveErrorMessage(responseCode: Int, detail: String): String = when (responseCode) {
        HttpURLConnection.HTTP_NOT_FOUND ->
            "Album folder not found. Check the folder id in Firestore."

        HttpURLConnection.HTTP_FORBIDDEN ->
            "Drive refused the request. Check the folder is shared with " +
                "\"Anyone with the link\" and the API key allows the Drive API."

        else -> "Could not load photos (error $responseCode). $detail".trim()
    }
}
