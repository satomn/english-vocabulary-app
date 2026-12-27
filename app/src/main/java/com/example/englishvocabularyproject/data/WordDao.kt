// package：名前空間（同じ名前空間に属するWordEntityやAppDatabaseを参照できる）
package com.example.englishvocabularyproject.data

// 下記import5件全て、Roomのアノテーション用
// @Insert、@Delete、@Update：Entityの情報を使ってRoomが必要なSQLを自動生成する
// @Query：SQLを書く
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

// @Dao：Roomに「これはデータベースアクセス用のIFである」ことを知らせる
// interface：どんな関数を提供するかを定義するもの
// WordDaoはAppDatabaseクラスを継承していないが、Roomが自動生成するAppDatabaseの実装クラスがAppDatabaseを継承し、WordDaoの実装クラスがWordDaoを実装（override）している
// WordDao：(Data Access Object)データ操作を定義している
@Dao
interface WordDao {

    // @Insert：Roomが必要な実装コードをビルド時に生成してくれるため、SQL文を書かなくてもinsert()でDB登録処理を実行できる
    // suspend：コルーチンの中で中断・再開できる関数（DBアクセスは時間を要することがあるため、コルーチンとsuspendを使用し、画面表示などのメインスレッドを長時間止めずにDB操作お行う
    // wordDao.insert(word)で呼び出す：概念的には「INSERT INTO words(...) VALUES (...);」のようなSQLが実行される
    // TODO: 戻り値Unitでいいのか？追加した単語のIDをすぐに使いたい場合は戻り値Longで挿入した行のIDを受け取るなどできる
    @Insert
    suspend fun insert(word: WordEntity)

    // 複数の単語をまとめて登録
    @Insert
    suspend fun insertWords(words: List<WordEntity>)

    // TODO: 処理内容が重複しているため、どちらか片方に統一予定（update(), updateWords()）
    @Update
    suspend fun update(word: WordEntity)

    // getQuizWords：指定したデッキから、復習時刻が来ている単語を最大100件取得する関数
    // Query中の「:now」「:deckId」は、関数getQuizWordsの引数now, deckIdに対応するバインドパラメータ
    // バインドパラメータでのSQL作成は、文字列の直接連結と比べてSQLインジェクション対策に有効
    // 戻り値：List<WordEntity>（WordEntity型のリスト）
    @Query("SELECT * FROM words WHERE next_review_time <= :now AND deck_id = :deckId ORDER BY next_review_time  ASC LIMIT 100")
    suspend fun getQuizWords(now: Long, deckId: Int): List<WordEntity>

    // getAllWords：指定したデッキから、単語を全て取得する
    @Query("SELECT * FROM words WHERE deck_id = :deckId ORDER BY next_review_time ASC")
    suspend fun getAllWords(deckId: Int): List<WordEntity>

//    // TODO: 処理内容が重複しているため、どちらか片方に統一予定（update(), updateWords()）
//    @Update
//    suspend fun updateWord(word: WordEntity)

    // deleteWord：単語削除
    // TODO: 削除確認ダイアログや取り消し機能の検討
    @Delete
    suspend fun deleteWord(word: WordEntity)

    // hasDueWords：復習予定時刻が来ている単語が1件以上あるか
    // Roomではこの結果をBooleanとして扱ってくれる
    // TODO: SELECT COUNT(*)：SELECT EXISTS()の方が効率的かも
    @Query("SELECT COUNT(*) > 0 FROM words WHERE next_review_time <= :now AND deck_id = :deckId")
    suspend fun hasDueWords(now: Long, deckId: Int): Boolean

//    // deleteAll：wordsテーブルの全ての単語を削除
//    // TODO: デッキ指定は？
//    @Query("DELETE FROM words")
//    suspend fun deleteAll()

    // deleteByDeck：指定したデッキに属す単語を全て削除
    // デッキそのものを削除する場合はDeckDao.delete()を使用してCASCADEに任せるが、こちらのdeleteByDeck()はデッキの中身だけを削除したい場合に使用する
    @Query("DELETE FROM words WHERE deck_id = :deckId")
    suspend fun deleteByDeck(deckId: Int)

//    // 指定したデッキに属す単語が1件以上存在するか確認
//    // EXISTS：括弧内SQLが1行以上の結果を返せば真（SELECT EXISTS...はSQLiteでは0か1を返すが、Roomがそれをfalseまたはtrueとして扱えるようにしている）
//    @Query("SELECT EXISTS(SELECT 1 FROM words WHERE deck_id = :deckId)")
//    suspend fun deckExists(deckId: String): Boolean
}