package com.example.englishvocabularyproject.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query

// @Dao：Roomに対し、データベース操作用IFであることを知らせるアノテーション
// Dao：Data Access Object
// RoomがアノテーションやSQLを読み取って実装を自動生成する
@Dao
interface DeckDao {

    // @Insert：Insert処理が行える実装コードを、Roomがビルド時に自動生成する
    // デッキ新規登録
    // 「: Long」：Rommの@Insertでは、戻り値をLongにすると、新しく挿入された行のIDを取得できる
    // 因みに、戻り値をIntに指定することはできない
    @Insert
    suspend fun insert(deck: DeckEntity): Long

    // 全デッキ取得
    @Query("SELECT * FROM decks ORDER BY created_at DESC")
    suspend fun getAllDecks(): List<DeckEntity>

    // デッキIDを指定して取得
    // 「 :deckId」:getDeckById()呼び出し時に渡す引数deckIdを、SQL文中に組み入れる
    // LIMIT 1：取得行数を最大1に制限する
    @Query("SELECT * FROM decks WHERE deck_id = :deckId LIMIT 1")
    suspend fun getDeckById(deckId: Int): DeckEntity?

    // デッキ名を指定して取得
    @Query("SELECT * FROM decks WHERE name = :name LIMIT 1")
    suspend fun getDeckByName(name: String): DeckEntity?

    // デッキ削除
    // 外部キーを設定済みで、デッキ削除時に所属単語もまとめて削除される（CASCADE）
    @Delete
    suspend fun delete(deck: DeckEntity)
}