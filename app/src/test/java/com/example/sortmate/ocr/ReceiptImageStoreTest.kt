package com.example.sortmate.ocr

import java.io.File
import java.io.RandomAccessFile
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ReceiptImageStoreTest {
    @get:Rule val files = TemporaryFolder()

    @Test fun legacyReceiptMustExistInThePrivateReceiptDirectory() {
        val directory = files.newFolder("receipts")
        val photo = File(directory, "receipt-123.jpg").apply { writeBytes(byteArrayOf(1, 2)) }
        val other = files.newFile("receipt-456.jpg").apply { writeBytes(byteArrayOf(3)) }

        assertArrayEquals(photo.readBytes(), ReceiptImageStore.readForUpload(files.root, photo.path))
        assertNull(ReceiptImageStore.findLocalFile(files.root, File(directory, "receipt-missing.jpg").path))
        assertNull(ReceiptImageStore.findLocalFile(files.root, File(directory, "../${other.name}").path))
    }

    @Test fun olderLargePhotosCanStillBeViewedLocally() {
        val photo = File(files.newFolder("receipts"), "receipt-123.jpg")
        RandomAccessFile(photo, "rw").use { it.setLength(10L * 1024 * 1024 + 1) }

        assertEquals(photo.canonicalFile, ReceiptImageStore.findLocalFile(files.root, photo.path))
        assertNull(ReceiptImageStore.readForUpload(files.root, photo.path))
    }
}
