package com.example.englishvocabularyproject.data.ocr

import com.example.englishvocabularyproject.data.ocr.model.OcrGroupPair
import com.example.englishvocabularyproject.data.ocr.model.OcrTextGroup
import com.example.englishvocabularyproject.data.ocr.model.OcrWordPair
import com.example.englishvocabularyproject.data.ocr.model.TextCategory

class OcrWordPairBuilder {

    // 確定済みのペア情報から登録準備用データを生成する
    // 引数① groups：分類済みグループ一覧
    // 引数② pairs：確定済みペア一覧
    fun build(
        groups: List<OcrTextGroup>,
        pairs: List<OcrGroupPair>
    ): List<OcrWordPair> {

        // グループIDをキーとするMapを生成
        // associateBy()：コレクション内の各要素について、指定した値をキーとするMapを生成する
        // （続き）groupIdをキーとし、値をOcrTextGroupとする
        val groupMap = groups.associateBy { it.groupId }

        // 確定済みのペア情報を登録準備用データへ変換
        // mapNotNull()：nullが返った場合はリストから除外（不正なペア情報を登録しないため）
        val wordPairs = pairs.mapNotNull { pair ->

            // 英語グループを取得
            val wordGroup = groupMap[pair.wordGroupId]
                // 現在処理しているラムダ式からnullを返し、次のペアの処理に進む
                ?: return@mapNotNull null

            // 日本語訳グループを取得
            val meaningGroup = groupMap[pair.meaningGroupId]
                ?: return@mapNotNull null

            // 英語グループの分類状態を確認
            if (wordGroup.category != TextCategory.WORD) {

                return@mapNotNull null
            }

            // 日本語訳グループの分類状態を確認
            if (meaningGroup.category != TextCategory.MEANING) {

                return@mapNotNull null
            }

            // 英語の文字列を取得
            val word = wordGroup.text.trim()

            // 日本語訳の文字列を取得
            val meaning = meaningGroup.text.trim()

            // いずれかの文字列が空または空白文字のみの場合は変換対象から除外
            if (word.isBlank() || meaning.isBlank()) {

                return@mapNotNull null
            }

            // 登録準備用データを生成
            OcrWordPair(
                id = pair.id,
                word = word,
                meaning = meaning,
                wordItemIds = wordGroup.itemIds,
                meaningItemIds = meaningGroup.itemIds
            )
        }

        // ペアIDの昇順で並べ替えて返す
        return wordPairs.sortedBy { it.id }
    }
}