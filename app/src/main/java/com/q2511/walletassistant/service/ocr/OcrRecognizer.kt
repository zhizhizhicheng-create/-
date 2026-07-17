package com.q2511.walletassistant.service.ocr

import android.graphics.Bitmap

class OcrRecognizer(
    private val engine: TextRecognitionEngine = MlKitTextRecognitionEngine()
) {

    suspend fun recognizeText(bitmap: Bitmap): String {
        return engine.recognize(bitmap)
    }
}
