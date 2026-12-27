// package：名前空間みたいなもの
package com.example.englishvocabularyproject.data

import androidx.room.withTransaction

// private valを引数に書く：引数の受け取りとプロパティ宣言をまとめて行える
// (...)：プライマリコンストラクタ
// 引数② db：Roomデータベース全体を表すオブジェクト　TODO: 追加によりWordRepository(dao)として生成している箇所に変更が必要
class WordRepository(
    private val wordDao: WordDao,
    private val deckDao: DeckDao,
    private val db: AppDatabase
) {

    // addWord：単語を追加登録する（1単語ずつ）
    // suspend：内部で呼び出す関数dao.insert()がsuspend関数であるため
    suspend fun addWord(
        word: String,
        meaning: String,
        deckId: Int
    ) {
        wordDao.insert(
            WordEntity(
                word = word,
                meaning = meaning,
                deckId = deckId
            )
        )
    }

    // 既存のデッキへ複数単語をまとめて追加登録する
    suspend fun addWords(
        deckId: Int,
        words: List<Pair<String, String>>
    ) {
        // 登録対象の単語が1件以上存在することを確認
        // require()：引数が適切かどうかを確認するKotlinの標準関数
        require(words.isNotEmpty()) {
            "登録対象の単語が存在しません"
        }

        // 波括弧内の処理を1つのトランザクションとして実行
        db.withTransaction {

            // 登録先のデッキが存在することを確認
            // check()：主に処理を続行できる状態であるかを確認する関数（？）
            check(deckDao.getDeckById(deckId) != null) {
                "登録先のデッキが存在しません"
            }

            // 登録用の単語リストを生成
            // List<Pair<String, String>> → List<WordEntity>
            val wordEntities = words.map { (word, meaning) ->
                WordEntity(
                    word = word,
                    meaning = meaning,
                    deckId = deckId
                )
            }

            // 単語をまとめて登録
            wordDao.insertWords(wordEntities)
        }
    }

    // getQuiz：指定デッキの中から復習対象の単語を取得する
    // System.currentTimeMillis()：1970年1月1日00:00:00 UTCからの経過時間をミリ秒単位で返す
    suspend fun getQuiz(deckId: Int): List<WordEntity> {
        return wordDao.getQuizWords(System.currentTimeMillis(), deckId)
    }

    // 式本体関数：右辺を｛｝で囲まず、左辺の戻り値を省略した形
    suspend fun getAllWords(deckId: Int) = wordDao.getAllWords(deckId)

    // デッキ一覧を取得する
    suspend fun getAllDecks(): List<DeckEntity> {
        return deckDao.getAllDecks()
    }

    suspend fun updateWord(word: WordEntity) = wordDao.update(word)

    // deleteWord：指定した単語を削除する
    suspend fun deleteWord(word: WordEntity) = wordDao.deleteWord(word)

    // update：正解したかによって次回の復習時刻を変更する
    // 引数word：今回回答した単語
    // 引数correct：正解true, 不正解false
    suspend fun update(word: WordEntity, correct: Boolean) {

        // if：kotlinでは式として値を返せる（trueなら1つ目の処理、falseならelseの処理）
        // coerceAtMost(4)：intervalは4を上限とする
        // interval：復習段階を表す数値（復習間隔そのものとは異なる）
        val newInterval = if (correct) {
            (word.interval + 1).coerceAtMost(4) // 最大4
        } else {
            0 // リセット（一度間違えると復習間隔は初期値（次回）からのやり直しになる）
        }

        // System.currentTimeMillis()：1970年1月1日00:00:00 UTCからの経過時間をミリ秒単位で返す
        val now = System.currentTimeMillis()

        // newIntervalに依るwhen
        // 1000l：Long型として扱うため
        val nextTime = when (newInterval) {
            0 -> now // 次回
            1 -> now + 4 * 60 * 60 * 1000L // 4時間後
            2 -> now + 24 * 60 * 60 * 1000L // 1日後
            3 -> now + 3 * 24 * 60 * 60 * 1000L // 3日後
            4 -> now + 7 * 24 * 60 * 60 * 1000L // 7日後
            else -> now
        }

        // WordEntityはデータクラスであり、copt()関数が自動生成される
        // copy()：元のオブジェクトを基に、一部のプロパティのみを変更した新しいオブジェクトを作成する関数（元のオブジェクトは変更されない）
        // status: TODO: 現状【0未学習、1不正解、2正解】　マジックナンバーになっているため、将来的にはenum classや定数を使用して意味を明確にしたい
        // dao.update()によって変更後のEntityがSQLiteへ保存される
        wordDao.update(
            word.copy(
                status = if (correct) 2 else 1,
                interval = newInterval,
                nextReviewTime = nextTime
            )
        )
    }

    // hasDueWords：復習予定時刻が来ている単語が1件以上あるか
    // true：ある、false：ない
    suspend fun hasDueWords(deckId: Int): Boolean {
        return wordDao.hasDueWords(System.currentTimeMillis(), deckId)
    }

//    // deleteAll：wordsテーブルの全ての単語を削除
//    suspend fun deleteAll() = dao.deleteAll()

    // deleteByDeck：指定したデッキを削除（単語、およびデッキ　※deckDao.delete()でデッキ削除すると、CASCADEによって所属する単語も削除される）
    suspend fun deleteDeck(deckId: Int) {
        // 削除対象のデッキが存在しない場合は何もしない
        val deck = deckDao.getDeckById(deckId) ?: return
        deckDao.delete(deck)
    }

    // デッキ名存在確認（重複チェック用）
    suspend fun deckExists(name: String): Boolean {
        // 「 != null」：左辺がnullならtrue、nullでないならfalseをreturnする（Kotlinでは、比較式そのものがBoolean型の値を返す）
        return deckDao.getDeckByName(name) != null
    }

//    // 指定したデッキの単語をCSVの内容で置き換える（指定デッキの単語を削除 → CSVから取得した複数の単語をまとめて登録）
//    suspend fun replaceDeck(
//        deckId: String,
//        words: List<Pair<String, String>>
//    ) {
//        // 波括弧内の処理を1つのトランザクションとして実行
//        db.withTransaction {
//
//            // 対象デッキの既存単語を削除
//            wordDao.deleteByDeck(deckId)
//
//            // CSVから取得した単語を登録
//            words.forEach { (word, meaning) ->
//                wordDao.insert(
//                    WordEntity(
//                        word = word,
//                        meaning = meaning,
//                        deckId = deckId
//                    )
//                )
//            }
//        }
//    }

    // デッキ、単語登録
    suspend fun createDeck(
        name: String,
        words: List<Pair<String, String>>
    ) {
        // 波括弧内の処理を1つのトランザクションとして実行
        db.withTransaction {

            // デッキを登録
            // 戻り値はLongなので、toInt()でIntへ変換
            // TODO: LongからIntへの変換では、値が範囲外である場合に情報が失われる可能性がある（今のところ、本アプリではそこまで大量のデッキを登録することを想定していない）
            val deckId = deckDao.insert(
                DeckEntity(name = name)
            ).toInt()

            // 単語リスト作成
            // map：型変換（List<Pair<String, String>> → List<WordEntity>）
            val wordEntities = words.map { (word, meaning) ->
                WordEntity(
                    word = word,
                    meaning = meaning,
                    deckId = deckId
                )
            }

            // 単語をまとめて登録
            wordDao.insertWords(wordEntities)
        }
    }
}