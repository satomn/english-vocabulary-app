package com.example.englishvocabularyproject.data

import android.content.Context
import com.example.englishvocabularyproject.data.WordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// object：インスタンスを1つだけ持つオブジェクトを定義（毎回「CsvExport()」とインスタンスを生成する必要がなく、「CsvExporter.export(...)」で呼び出せる）
object CsvExporter {

    // Dispatchers.IO：ファイルI/Oはバックグラウンドで実行
    suspend fun export(
        context: Context,
        deckName: String,
        words: List<WordEntity>
    ): File = withContext(Dispatchers.IO) {

        // ファイル名に使用できない文字を置き換え
        var safeName = deckName.replace(
            Regex("""[\\/:*?"<>|\r\n]"""),
            "_"
        )

        // 既存ファイルを上書きしないよう、未使用のファイル名を探す
        var file = File(context.filesDir, "$safeName.csv")
        var number = 1

        while (file.exists()) {
            file = File(context.filesDir, "${safeName}_$number.csv")
            number++
        }

        // CSVデータ作成
        // buildString：文字列を組み立てる関数で、内部的にはStringBuilderが使用される
        val csvText = buildString {
            words.forEachIndexed { index, word ->

                append(index + 1)
                append(",")
                append(escapeCsv(word.word))
                append(",")
                append(escapeCsv(word.meaning))
                append("\r\n")
            }
        }

        // CSVファイル保存
        file.writeText(csvText, Charsets.UTF_8)

        file
    }

    // CSVの特殊文字を処理
    // TODO: Import側はまだ「split(",")」を使用しているので、修正が必要
    private fun escapeCsv(value: String): String {

        val escaped = value.replace("\"", "\"\"")

        return if (
            ',' in value ||
            '"' in value ||
            '\n' in value ||
            '\r' in value
        ) {
            "\"$escaped\""
        } else {
            escaped
        }
    }
}