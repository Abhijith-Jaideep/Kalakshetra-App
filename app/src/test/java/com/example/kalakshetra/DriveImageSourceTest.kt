package com.example.kalakshetra

import com.example.kalakshetra.data.model.GalleryImage
import com.example.kalakshetra.data.source.DriveImageSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The gallery reads a folder listing straight from Drive's REST API, so the parsing has
 * to cope with whatever that folder happens to contain.
 */
class DriveImageSourceTest {

    @Test
    fun `images are read from the listing`() {
        val json = """
            {"files":[
              {"id":"1aaa","name":"one.jpg","mimeType":"image/jpeg"},
              {"id":"1bbb","name":"two.png","mimeType":"image/png"}
            ]}
        """.trimIndent()

        val images = DriveImageSource.parseImages(json)

        assertEquals(2, images.size)
        assertEquals("1aaa", images[0].fileId)
        assertEquals("one.jpg", images[0].name)
    }

    @Test
    fun `subfolders and documents are skipped`() {
        // A folder can easily contain a nested folder or a stray PDF.
        val json = """
            {"files":[
              {"id":"1aaa","name":"photo.jpg","mimeType":"image/jpeg"},
              {"id":"1bbb","name":"Sub folder","mimeType":"application/vnd.google-apps.folder"},
              {"id":"1ccc","name":"notes.pdf","mimeType":"application/pdf"}
            ]}
        """.trimIndent()

        val images = DriveImageSource.parseImages(json)

        assertEquals(1, images.size)
        assertEquals("photo.jpg", images[0].name)
    }

    @Test
    fun `an empty folder yields no images rather than failing`() {
        assertTrue(DriveImageSource.parseImages("""{"files":[]}""").isEmpty())
        assertTrue(DriveImageSource.parseImages("""{}""").isEmpty())
    }

    @Test
    fun `entries missing an id are ignored`() {
        val json = """{"files":[{"name":"broken.jpg","mimeType":"image/jpeg"}]}"""

        assertTrue(DriveImageSource.parseImages(json).isEmpty())
    }

    @Test
    fun `thumbnail and full size point at the same file`() {
        val image = GalleryImage(fileId = "1abc", name = "photo.jpg")

        assertTrue(image.thumbnailUrl.contains("1abc"))
        assertTrue(image.fullUrl.contains("1abc"))
        // The grid must not download full resolution for every tile.
        assertTrue(image.thumbnailUrl.contains("w600"))
        assertTrue(image.fullUrl.contains("w1600"))
    }
}
