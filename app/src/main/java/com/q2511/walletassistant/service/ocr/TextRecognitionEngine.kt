package com.q2511.walletassistant.service.ocr

import android.graphics.Bitmap

interface TextRecognitionEngine {
    suspend fun recognize(bitmap: Bitmap): String
}
