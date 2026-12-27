package com.example.englishvocabularyproject.data.ocr

import android.content.Context
import android.net.Uri
import com.example.englishvocabularyproject.data.ocr.model.OcrTextItem
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import kotlinx.coroutines.tasks.await

class OcrRecognizer {

    // 引数① Context：Androidアプリ環境にアクセスするため
    // 引数② imageUri：認識対象の画像を指すUri
    // 返り値 List<OcrTextItem>：認識結果リスト
    suspend fun recognize(
        context: Context,
        imageUri: Uri
    ): List<OcrTextItem> {

        // image：認識用画像データ
        // 画像UriからML Kit用の画像データを生成
        val image = InputImage.fromFilePath(
            context,
            imageUri
        )

        // recognizer：日本語文字認識実行用クライアント
        // 日本語認識モデルを使用するクライアントを生成
        val japaneseRecognizer = TextRecognition.getClient(
            // JapaneseTextRecognizerOptions：日本語認識モデルの設定を表すクラス
            // Builder()：設定オブジェクトを段階的に組み立てるためのオブジェクトを生成
            // build()：設定の完成
            JapaneseTextRecognizerOptions.Builder().build()
        )

        try {

            // OCR処理を実行し、完了まで待機する
            // japaneseRecognizer.process()：OCR処置開始、戻り値Task（非同期処理）
            // await()：Taskが完了するまで現在のコルーチンを一時停止する拡張関数
            val result = japaneseRecognizer.process(image).await()

            // 認識した文字を格納するための空のリストを作成
            val items = mutableListOf<OcrTextItem>()

            // OCR結果を順番に確認する
            // textBlocks：まとまった文字領域
            for (block in result.textBlocks) {

                // lines：1行文の文字
                for (line in block.lines) {

                    // elements：単語などの小さな文字単位
                    for (element in line.elements) {

                        // 文字領域の座標を取得
                        // nullの場合は現在のループをスキップ
                        val box = element.boundingBox
                            ?: continue

                        // アプリ内部で使用するデータ形式に変換
                        val item = OcrTextItem(
                            // items.size：リストの要素数をIDとして保持
                            // TODO: 画像をまたいで一意になるIDではないため、複数画像を同時に扱う場合は修正する必要がある
                            id = items.size,
                            // 認識された文字の文字列
                            text = element.text,
                            // 認識された文字の位置情報
                            boundingBox = box
                            // category：ここでは指定せず、初期値UNASSIGNED（未分類）のままとする
                        )

                        // リストに追加
                        items.add(item)
                    }
                }
            }

            // 読み取ったリストを返す
            return items

        // 正常終了時、例外発生時ともに実行する
        } finally {

            // OCRクライアントのリソースを解放（？）
            japaneseRecognizer.close()
        }
    }
}