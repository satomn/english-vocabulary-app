package com.example.englishvocabularyproject.data.ocr.model

import android.graphics.Rect

data class OcrTextGroup(

    // グループID（複数単語を1センテンスとして扱うため）
    val groupId: Int,

    // グループ内のOCR要素を結合した文字列
    val text: String,

    // グループの分類状態
    val category: TextCategory,

    // グループ全体を囲む元画像上の矩形（描画用ではなくデータ保持用であるため、元のOcrTextItemと同じRect型）
    val boundingBox: Rect,

    // グループを構成するOCR要素のID一覧
    val itemIds: List<Int>
)