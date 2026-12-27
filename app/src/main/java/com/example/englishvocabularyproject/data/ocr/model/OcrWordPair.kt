package com.example.englishvocabularyproject.data.ocr.model

data class OcrWordPair(

    // ペアを識別するためのID
    val id: Int,

    // 英単語・英文
    val word: String,

    // 日本語訳
    val meaning: String,

    // 英単語・英文を構成するOCR要素のID一覧
    val wordItemIds: List<Int> = emptyList(),

    // 日本語訳を構成するOCR要素のID一覧
    val meaningItemIds: List<Int> = emptyList()
)