package com.example.englishvocabularyproject.data.ocr.model

// Rect：長方形の領域を表すクラス、左x・上y・右x・下yの座標を保持できる
import android.graphics.Rect

// data class：Kotlinが以下などを自動生成してくれる（equals(), toString(), copy()）
data class OcrTextItem(
    // id：OCRで認識した文字領域（1単語）を区別するためのID
    val id: Int,
    // text：OCRで認識した文字列
    val text: String,
    // boundingBox：認識した文字の、画像中の位置情報
    val boundingBox: Rect,
    // category：文字が「単語」または「意味」のどちらであるか（初期値UNASSIGNED：未分類）
    // ユーザーの操作によってWORDやMEANINGなどに変更する
    val category: TextCategory = TextCategory.UNASSIGNED,
    // グループID（複数単語を1センテンスとして扱うため）
    val groupId: Int? = null
)

enum class TextCategory {
    // UNASSIGNED：未分類
    UNASSIGNED,
    // WORD：単語・英文
    WORD,
    // MEANING：意味・訳文
    MEANING
}
