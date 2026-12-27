package com.example.englishvocabularyproject.ui.ocr

// OCR登録処理の状態を表すenumクラス
enum class OcrRegistrationState {

    // 登録処理を実行していない状態
    IDLE,

    // 登録処理を実行している状態
    REGISTERING,

    // 登録処理が正常に完了した状態
    SUCCESS
}