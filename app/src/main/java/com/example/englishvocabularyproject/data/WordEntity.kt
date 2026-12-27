// 名前空間の指定
package com.example.englishvocabularyproject.data

import androidx.room.Index
// 下記3件全て、Roomのアノテーションを使用するためのimport
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
// 外部キー制約を定義するためのアノテーション
import androidx.room.ForeignKey

// 英単語1件分のデータを表す
// @Entity(tableName = "words")：このクラスをRoomのEntityとして扱い、テーブル名をwordsに指定（テーブル名を省略した場合、基本的にクラス名がテーブル名として使用される）
// data class：普通のclassと異なり、Kotlinがいくつか便利な関数を自動生成してくれる（copy(), equals(), hashCode()　など）
@Entity(
    tableName = "words",

    // foreignKeys：このテーブルが持つ外部キー制約の一覧を指定
    foreignKeys = [
        // 今回は外部キーは1つだけ
        ForeignKey(
            // 参照先のテーブルを指定
            entity = DeckEntity::class,
            // 参照先であるdecksテーブルの列（親）
            parentColumns = ["deck_id"],
            // 参照元であるwordsテーブルの列（子）
            childColumns = ["deck_id"],
            // 親データが削除された場合の、子データの扱いを指定（decksテーブルからあるdeck_idが削除された場合に、wordsテーブルの同一deck_idデータをどうするか）
            // CASCADE：あるデータに対する操作を、関連するデータにも連鎖させる仕組み
            // 親レコードが削除された場合、子レコードも削除する
            onDelete = ForeignKey.CASCADE
        )
    ],

    // wordsテーブルのdeck_idにインデックスを作成
    indices = [Index(value = ["deck_id"])]
)
data class WordEntity(
    // @PrimaryKey：主キー指定
    // 「autoGenerate = true」：主キーの値を自動生成する
    // val：読み取り専用
    // Int：整数型
    // 「= 0」：デフォルト値
    // string：Roomでは通常SQLiteのTEXT型に対応
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    // word：英単語
    // 「?」なし：Kotlinではnullを許容しない　→Roomも通常、このプロパティに対応するカラムへNOT NULL制約を付ける
    val word: String,
    // meaning：単語の意味
    // var：変更可能
    var meaning: String,
    // status：単語の学習状態
    // TODO: 現状【0未学習、1不正解、2正解】　マジックナンバーになっているため、将来的にはenum classや定数を使用して意味を明確にしたい
    val status: Int = 0,
    // interval：復習間隔の段階番号（実際の時刻はnextReviewTimeに保存）
    // TODO: 現状【0 次の出題機会、1 4時間、2 1日、3 3日、4 7日】
    val interval: Int = 0,

    // nextReviewTime：次回の複数予定時刻
    // @ColumnInfo：SQLite上の列名を指定するアノテーション
    // KotlinではnextReviewTime、DBではnext_review_timeという名前
    // Long：64ビット符号付整数型
    // System.currentTimeMillis()：1970年1月1日00:00:00 UTCからの経過時間をミリ秒単位で返す
    // SQLiteにはPostgreSQLのTIMESTAMPとまったく同じ専用日時型は無いため、日時を整数や文字列などで保存する
    @ColumnInfo(name = "next_review_time")
    var nextReviewTime: Long = System.currentTimeMillis(),

    // deckId：単語がどのデッキに所属しているか
    // 外部キー
    @ColumnInfo(name = "deck_id")
    val deckId: Int
)