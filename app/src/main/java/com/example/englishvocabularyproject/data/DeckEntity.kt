package com.example.englishvocabularyproject.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// デッキ情報を表す
// @Entity(tableName = "decks")：このクラスをRoomのEntityとして扱い、テーブル名をdecksに指定（テーブル名を省略した場合、基本的にクラス名がテーブル名として使用される）
// data class：普通のclassと異なり、Kotlinがいくつか便利な関数を自動生成してくれる（copy(), equals(), hashCode()　など）
// unique = true：同名デッキを重複できないようにする制約
@Entity(
    tableName = "decks",
    indices = [Index(value = ["name"], unique = true)])
data class DeckEntity(
    // @PrimaryKey：主キー指定
    // 「autoGenerate = true」：主キーの値を自動生成する
    // val：読み取り専用
    // Int：整数型
    // 「= 0」：デフォルト値
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "deck_id")
    val deckId: Int = 0,

    // デッキ名
    val name: String,

    // デッキ作成日時（ミリ秒単位）
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)