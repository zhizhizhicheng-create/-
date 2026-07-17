package com.q2511.walletassistant.service.ocr

import android.graphics.Bitmap
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OcrRecognizerTest {

    private class FakeEngine : TextRecognitionEngine {
        var result: String = ""
        var error: Exception? = null

        override suspend fun recognize(bitmap: Bitmap): String {
            if (error != null) throw error!!
            return result
        }
    }

    private fun createBitmap(): Bitmap {
        return Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
    }

    @Test
    fun recognizeText_returnsEngineResult() {
        val fake = FakeEngine().apply { result = "识别出的文本内容" }
        val recognizer = OcrRecognizer(fake)
        val actual = runBlocking {
            recognizer.recognizeText(createBitmap())
        }
        assertEquals("识别出的文本内容", actual)
    }

    @Test(expected = RuntimeException::class)
    fun recognizeText_propagatesEngineError() {
        val fake = FakeEngine().apply { error = RuntimeException("识别失败") }
        val recognizer = OcrRecognizer(fake)
        runBlocking {
            recognizer.recognizeText(createBitmap())
        }
    }
}
