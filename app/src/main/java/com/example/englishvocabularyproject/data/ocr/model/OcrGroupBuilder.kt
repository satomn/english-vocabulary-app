package com.example.englishvocabularyproject.data.ocr

import android.graphics.Rect
import com.example.englishvocabularyproject.data.ocr.model.OcrTextGroup
import com.example.englishvocabularyproject.data.ocr.model.OcrTextItem
import com.example.englishvocabularyproject.data.ocr.model.TextCategory
import kotlin.math.abs

class OcrGroupBuilder {

    // OCR認識結果からグループ単位のデータを生成する
    fun build(items: List<OcrTextItem>): List<OcrTextGroup> {

        // 分類済みかつグループに所属するOCR要素を抽出
        val classifiedItems = items.filter {

            it.category != TextCategory.UNASSIGNED &&
                    it.groupId != null
        }

        // ★グループIDごとにOCR要素をまとめる
        // groupBy()：指定した値をキーとして、リストの要素をグループ化する（groupIdをキーとして、値にそのグループに属するOCR要素のリストを設定）
        val groupedItems = classifiedItems.groupBy {

            it.groupId
        }

        // グループ単位のデータを生成する
        // mapNotNull()：各要素を変換しながら、変換結果がnullであったものを除外
        // キー：groupId, 値：members（OcrTextItemのリストが入った変数名をここで付けている）
        val groups = groupedItems.mapNotNull { (groupId, members) ->

            // グループIDがnullの場合は生成しない
            // 上記★でnullを除外しているため通常はnullでないが、型上はgroupIdがInt?であるため、安全にIntとして扱えるようにしている
            if (groupId == null) {
                return@mapNotNull null
            }

            // グループの分類状態を取得
            val category = members.first().category

            // OCR要素を読み順（上➡下、左➡右）に並べ替え
            val sortedItems = sortInReadingOrder(members)

            // OCR要素の文字列を結合
            val text = joinText(sortedItems, category)

            // グループ全体を囲む矩形を取得
            val boundingBox = getGroupBoundingBox(members)

            // グループ単位のデータを生成
            OcrTextGroup(
                groupId = groupId,
                text = text,
                category = category,
                boundingBox = boundingBox,
                itemIds = sortedItems.map { it.id }
            )
        }

        // グループを画像の上から下へ並べて返す
        return groups.sortedBy {
            it.boundingBox.top
        }
    }

    // OCR要素を上から下、さらに左から右の順序に並べ替える
    private fun sortInReadingOrder(
        items: List<OcrTextItem>
    ): List<OcrTextItem> {

        // OCR要素が存在しない場合は空のリストを返す
        if (items.isEmpty()) {
            return emptyList()
        }

        // OCR要素の高さを取得
        val heights = items
            // height()：Rectの高さを取得するメソッド（bottom - top）
            .map { it.boundingBox.height() }
            // 昇順で並べ替え
            .sorted()

        // OCR要素の高さの中央値を取得
        // 高さ昇順で並べ替えた要素数の1/2番目の要素の高さを取得（小数切り捨て。目安なので簡易的な計算）
        val medianHeight = heights[heights.size / 2]

        // 同じ行と判定するためのY座標の許容差
        // medianHeightの半分の縦幅を、Y座標の許容差とする
        val lineThreshold = (medianHeight * 0.5f)
            // 指定した値委譲になるように補正（許容差が極端に小さくならないように）TODO: 必要？
            .coerceAtLeast(1f)

        // 縦方向の中心座標を基準に並べ替え
        // 上から順に行判定するための事前処理
        val sortedByY = items.sortedBy {

            it.boundingBox.exactCenterY()
        }

        // 行ごとのOCR要素を保持するリスト
        // 外側リスト：行一覧
        // 内側リスト：その行に所属するOCR要素の一覧
        val lines = mutableListOf<MutableList<OcrTextItem>>()

        // OCR要素を1件ずつ処理
        for (item in sortedByY) {

            // 現在のOCR要素の中心Y座標
            val centerY = item.boundingBox.exactCenterY()

            // 最後に生成された行を取得
            // lastOrNull()：リストの最後の要素、または空の場合にはnullを返す
            val lastLine = lines.lastOrNull()

            // まだ行が存在しない場合
            if (lastLine == null) {

                // 新しい行を生成
                lines.add(mutableListOf(item))

            } else {

                // 最後の行に所属する要素の平均中心Y座標
                val lineCenterY = lastLine
                    .map { it.boundingBox.exactCenterY() }
                    .average()
                    // 上記average()の戻り値がDouble型なので、Float型に変換
                    .toFloat()

                // 同じ行に所属するか判定
                // abs()：絶対値を返す
                if (abs(centerY - lineCenterY) <= lineThreshold) {

                    // 既存の行にOCR要素を追加
                    lastLine.add(item)

                } else {

                    // 新しい行を生成
                    lines.add(mutableListOf(item))
                }
            }
        }

        // 各行を左から右へ並べ替え、全ての行を1つのリストにまとめる
        // flatMap()：各要素をコレクションに変換した後、それらを1つのリストにまとめる（二重構造を解消）（map()とflat()を組み合わせたような関数）
        return lines.flatMap { line ->

            // 各行を左から右へ並べ替え
            line.sortedBy {
                it.boundingBox.left
            }
        }
    }

    // 分類状態に応じてOCR要素の文字列を結合する
    private fun joinText(
        items: List<OcrTextItem>,
        category: TextCategory
    ): String {

        // 英語は半角スペース、日本語は空文字を区切り文字とする
        val separator = when (category) {

            TextCategory.WORD -> " "

            TextCategory.MEANING -> ""

            TextCategory.UNASSIGNED -> " "
        }

        // OCR要素の文字列を結合する
        return items
            // trim()：先頭・末尾の空白を除去
            .map { it.text.trim() }
            // isNotEmpty()：空文字の要素を除外
            .filter { it.isNotEmpty() }
            .joinToString(separator)
    }

    // グループ全体を囲む矩形を取得する
    // TODO: リファクタリング候補（ocrOverlayViewにも同様の矩形結合処理がある）
    private fun getGroupBoundingBox(
        items: List<OcrTextItem>
    ): Rect {

        // 最初のOCR要素の矩形をコピーする
        val groupRect = Rect(items.first().boundingBox)

        // 2件目以降の矩形を結合する
        for (item in items.drop(1)) {

            groupRect.union(item.boundingBox)
        }

        return groupRect
    }
}