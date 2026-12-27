package com.example.englishvocabularyproject.data.ocr.model

data class OcrGroupPair(

    // ペア（英・日）を識別するID
    val id: Int,

    // 英語グループID
    val wordGroupId: Int,

    // 日本語訳グループID
    val meaningGroupId: Int
)