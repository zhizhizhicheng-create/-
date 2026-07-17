package com.q2511.walletassistant.ui.ocr

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.q2511.walletassistant.data.local.PendingTransactionEntity
import com.q2511.walletassistant.data.local.TransactionEntity
import com.q2511.walletassistant.service.ocr.OcrBillResult
import com.q2511.walletassistant.service.ocr.OcrRecognizer
import com.q2511.walletassistant.service.ocr.parseOcrBill
import com.q2511.walletassistant.ui.transactions.formatAmountYuan
import kotlinx.coroutines.launch

@Composable
fun OcrScreen(
    onSavePendingTransaction: (suspend (PendingTransactionEntity) -> Long)? = null,
    onSaveTransaction: (suspend (TransactionEntity) -> Long)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var recognizedText by remember { mutableStateOf("") }
    var billResult by remember { mutableStateOf<OcrBillResult?>(null) }
    var isRecognizing by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var saveMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val ocrRecognizer = remember { OcrRecognizer() }

    val pickMedia = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        selectedUri = uri
        recognizedText = ""
        billResult = null
        saveMessage = null
        errorMessage = null
    }

    val bitmap = remember(selectedUri) {
        selectedUri?.let { uri ->
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "OCR 图片识别",
            style = MaterialTheme.typography.headlineSmall
        )

        Button(
            onClick = {
                pickMedia.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("从相册选择图片")
        }

        bitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = "选中的图片",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            )
        }

        selectedUri?.let {
            Button(
                enabled = !isRecognizing,
                onClick = {
                    isRecognizing = true
                    errorMessage = null
                    recognizedText = ""
                    billResult = null
                    saveMessage = null
                    coroutineScope.launch {
                        runCatching {
                            bitmap?.let { bmp -> ocrRecognizer.recognizeText(bmp) }
                                ?: throw IllegalStateException("无法加载图片")
                        }.onSuccess { text ->
                            recognizedText = text
                            billResult = parseOcrBill(text)
                        }.onFailure { e ->
                            errorMessage = e.localizedMessage ?: "识别失败"
                        }
                        isRecognizing = false
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isRecognizing) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .height(20.dp)
                            .padding(end = 8.dp),
                        strokeWidth = 2.dp
                    )
                }
                Text(if (isRecognizing) "识别中..." else "开始识别")
            }
        }

        // ── 识别原始文本 ──────────────────────────────────────

        if (recognizedText.isNotBlank()) {
            HorizontalDivider()
            Text(
                text = "识别文本",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = recognizedText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // ── 解析结果 ──────────────────────────────────────────

        billResult?.let { bill ->
            HorizontalDivider()
            Text(
                text = "解析结果",
                style = MaterialTheme.typography.titleMedium
            )

            // 金额
            Text(
                text = "金额：¥${formatAmountYuan(bill.amountCents)}",
                style = MaterialTheme.typography.bodyLarge
            )

            // 商户
            Text(
                text = "商户：${bill.merchant ?: "未识别"}",
                style = MaterialTheme.typography.bodyMedium
            )

            // 渠道
            Text(
                text = "渠道：${bill.channel ?: "未识别"}",
                style = MaterialTheme.typography.bodyMedium
            )

            // 建议分类
            val categoryText = bill.suggestedCategory?.let {
                "${it.categoryName}（匹配关键词：${it.matchedKeyword}）"
            } ?: "未匹配"
            Text(
                text = "建议分类：$categoryText",
                style = MaterialTheme.typography.bodyMedium
            )

            // ── 保存按钮 ──────────────────────────────────────

            if (onSavePendingTransaction != null || onSaveTransaction != null) {
                Spacer(modifier = Modifier.height(4.dp))

                val suggested = bill.suggestedCategory
                if (suggested != null && onSaveTransaction != null) {
                    Button(
                        enabled = !isSaving,
                        onClick = {
                            isSaving = true
                            saveMessage = null
                            coroutineScope.launch {
                                runCatching {
                                    val now = System.currentTimeMillis()
                                    val source = buildString {
                                        append("ocr")
                                        bill.channel?.let { append(":$it") }
                                    }
                                    onSaveTransaction(
                                        TransactionEntity(
                                            amountCents = bill.amountCents,
                                            categoryId = suggested.categoryId,
                                            merchant = bill.merchant,
                                            note = "OCR 图片识别",
                                            occurredAtMillis = now,
                                            source = source
                                        )
                                    )
                                }.onSuccess {
                                    saveMessage = "已自动入账（${suggested.categoryName}）"
                                }.onFailure {
                                    saveMessage = "保存失败，请稍后重试"
                                }
                                isSaving = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (isSaving) "保存中..."
                            else "直接入账 → ${suggested.categoryName}"
                        )
                    }
                }

                if (onSavePendingTransaction != null) {
                    OutlinedButton(
                        enabled = !isSaving,
                        onClick = {
                            isSaving = true
                            saveMessage = null
                            coroutineScope.launch {
                                runCatching {
                                    val now = System.currentTimeMillis()
                                    onSavePendingTransaction(
                                        PendingTransactionEntity(
                                            channel = bill.channel ?: "OCR识别",
                                            amountCents = bill.amountCents,
                                            merchant = bill.merchant,
                                            rawTitle = "OCR 图片识别",
                                            rawText = bill.rawText,
                                            notificationPostTimeMillis = now,
                                            createdAtMillis = now
                                        )
                                    )
                                }.onSuccess {
                                    saveMessage = "已保存为待确认交易"
                                }.onFailure {
                                    saveMessage = "保存失败，请稍后重试"
                                }
                                isSaving = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isSaving) "保存中..." else "保存为待确认交易")
                    }
                }

                saveMessage?.let { msg ->
                    Text(
                        text = msg,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // ── 未解析出账单时的提示 ──────────────────────────────

        if (recognizedText.isNotBlank() && billResult == null) {
            Text(
                text = "未能从识别文本中解析出账单信息。请确认图片包含金额和支付关键词。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        errorMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        if (selectedUri == null && recognizedText.isBlank() && errorMessage == null) {
            Text(
                text = "选择一张包含支付截图的图片（支付宝/微信支付成功页、银行消费短信等），即可识别并解析账单。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
