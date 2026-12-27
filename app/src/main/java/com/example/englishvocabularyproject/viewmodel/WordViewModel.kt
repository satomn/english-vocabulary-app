// package：名前空間みたいなもの
package com.example.englishvocabularyproject.viewmodel

import android.app.Application
// androidx：Android Jetpack 通常のViewModelとは、Applicationを保持できる点で異なる（？）
import androidx.lifecycle.AndroidViewModel
import com.example.englishvocabularyproject.data.AppDatabase
import com.example.englishvocabularyproject.data.WordEntity
import com.example.englishvocabularyproject.data.WordRepository
import kotlinx.coroutines.launch
// viewModelScope：ViewModelが破棄されるとその中で実行中のコルーチンをキャンセルする
// （続き）→画面を離れてViewModelが不要になった後に、無関係な処理が残り続けることを防ぎやすくなる
// （続き）ただし、キャンセルは協調的（キャンセルに対応した中断関数（delayなど）を呼び出していればキャンセルを検知して終了できる）な仕組みなので、全ての処理が必ず瞬時に停止するということではない
import androidx.lifecycle.viewModelScope
import com.example.englishvocabularyproject.data.CsvExporter
import com.example.englishvocabularyproject.data.DeckEntity
import kotlinx.coroutines.CancellationException
import java.io.File

// 「: AndroidViewModel(application)」：継承（同時にコンストラクタも呼び出している）
class WordViewModel(application: Application) : AndroidViewModel(application) {

    // repo：下記init内で初期化
    private val repo: WordRepository

    // quizList：出題する単語リスト（復習対象のみ）
    // List：KotlinのListは読み取り専用のIF
    // （続き）なので、「= newList」のようにリスト全体の差し替えは可能だが、「quizList.add(word)」のように直接要素を追加することができない
    // emptyList()：空のリストを作成
    var quizList: List<WordEntity> = emptyList()

    // wordList：単語リスト（指定デッキの全単語）
    var wordList: List<WordEntity> = emptyList()

    // index：現在何問目を扱っているかを表す位置番号
    var index = 0

    // currentDeckId：現在選択されているデッキID
    // TODO: 現在のデッキIDをloadQuiz()で設定しているため、もしクイズ画面を開かず単語一覧画面へ直接移動した場合、currentDeckIdが空のままになる可能性がある
    var currentDeckId: Int? = null

    // init：インスタンス生成時に実行される初期化ブロック
    init {
        // Roomのデータベースインスタンスを取得
        val database = AppDatabase.getDatabase(application)
        // データベースインスタンスのWordDao()実行→WordDao型のオブジェクトを取得
        val wordDao = database.wordDao()
        val deckDao = database.deckDao()

        // repo：取得したdaoを使用してWordRepositoryを生成
        repo = WordRepository(
            wordDao,
            deckDao,
            database)
    }

    // onDone: () -> Unit ：関数を引数に受け取る書き方
    // （続き）「()」：引数なし
    // （続き）「->」：戻り値の型を示す
    // （続き）「Unit」：有用な戻り値なし
    // viewModelScope.launch：コルーチン開始（コルーチンを管理するためのJobオブジェクトを返す）
    // loadQuiz呼び出し元は、Jobが返ってくればその後の処理を進められる。launchで開始したコルーチン内では、内部の処理順序に従って処理実行される
    // suspend関数は、原則として、別のsuspend関数、またはコルーチンなど、呼び出しが許可された場所から呼ぶ必要がある
    // 式本体関数：右辺を｛｝で囲まず、左辺の戻り値を省略した形
    fun loadQuiz(deckId: Int, onDone: () -> Unit) = viewModelScope.launch {
        // 現在選択されているデッキIDを保存
        currentDeckId = deckId
        // 復習対象の単語を取得
        quizList = repo.getQuiz(deckId)
        // クイズの現在位置を最初に戻す（1問目から開始するため）
        index = 0

        onDone()
    }

    // next：回答結果を記録して次の問題へ進める関数
    // true：正解、false：不正解　を引数で受け取る
    fun next(correct: Boolean) {
        // 現在地がリストの範囲外なら、関数を終了する
        if (index >= quizList.size) return

        // 現在の問題のWordEntityを取得
        val word = quizList[index]

        // 回答結果をRepositoryに渡す（repo.update()：正解なら復習段階を進める、不正解なら復習段階を0に戻す、次回復習時刻を計算、DB更新）
        viewModelScope.launch {
            repo.update(word, correct)
        }
        // 現在位置を1増やす
        // TODO: 上記DB保存処理完了を待たず追い越して実行される可能性がある。DB保存失敗時の扱いや、クイズ終了直後の画面遷移との整合性を確認する必要がある
        index++
    }

    // TODO: 登録完了を待つため、他関数と同様にonDoneを渡すコールバック方式にする？
    // launch：コルーチンを起動し、その処理の完了を待たずに呼び出し元へ戻る
    fun addWord(
        word: String,
        meaning: String,
        deckId: Int
    ) {
        viewModelScope.launch {
            repo.addWord(word, meaning, deckId)
        }
    }

    // 既存のデッキへ複数の単語をまとめて追加登録する
    fun addWords(
        deckId: Int,
        words: List<Pair<String, String>>,
        onSuccess: () -> Unit,
        onError: (Throwable) -> Unit
    ) = viewModelScope.launch {

        try {
            // Repositoryで単語の一括登録を実行
            repo.addWords(
                deckId = deckId,
                words = words
            )

            // CancellationException：コルーチンがキャンセルされたときに使用される例外
            // コルーチンのキャンセルを妨げないように再スロー（コルーチンのキャンセルを通常のDB操作失敗として処理しないようにする）
        } catch (e: CancellationException) {
            throw e

            // データベース操作の失敗を呼び出し元へ通知
        } catch (e: Exception) {
            onError(e)

            // 登録成功時の処理を実行せずに終了
            return@launch
        }

        // 単語の一括登録が完了したことを呼び出し元へ通知
        onSuccess()
    }

//    // 指定したデッキの単語をまとめて置き換える
//    fun replaceDeck(
//        deckId: String,
//        words: List<Pair<String, String>>,
//        onSuccess: () -> Unit,
//        onError: (Throwable) -> Unit
//    ) = viewModelScope.launch {
//
//        try {
//            repo.replaceDeck(deckId, words)
//            onSuccess()
//
//        // CancellationException：コルーチンがキャンセルされたときに使用される例外
//        // 再スローして、コルーチンのキャンセル処理を妨げないようにしている（？）
//        } catch (e: CancellationException) {
//            throw (e)
//
//        // データベース操作の失敗をキャッチし、エラーを画面に知らせる用途
//        } catch (e: Exception) {
//            onError(e)
//        }
//    }

    // createDeck：デッキ、単語登録
    fun createDeck(
        name: String,
        words: List<Pair<String, String>>,
        onSuccess: () -> Unit,
        onError: (Throwable) -> Unit,
        ) = viewModelScope.launch {

            try {
                repo.createDeck(name, words)

            // CancellationException：コルーチンがキャンセルされたときに使用される例外
            // 再スローして、コルーチンのキャンセル処理を妨げないようにしている（？）
            } catch (e: CancellationException) {
                throw e

            // データベース操作の失敗をキャッチし、エラーを画面に知らせる用途
            } catch (e: Exception) {
                onError(e)

                // 登録成功時の処理を実行せずに終了
                return@launch
            }

        // 単語の一括登録が完了したことを呼び出し元へ通知
        // DB登録時の例外と画面遷移時の例外を分けるため、tryの中には入れない
        onSuccess()
    }

    // loadAllWords：単語一覧を読み込む
    // onLoaded: () -> Unit ：関数を引数に受け取る書き方
    // （続き）「()」：引数なし
    // （続き）「->」：戻り値の型を示す
    // （続き）「Unit」：有用な戻り値なし
    fun loadAllWords(onLoaded: () -> Unit) = viewModelScope.launch {
        // 現在のデッキIDが未設定なら、単語一覧を取得せずreturn（ラベル付きreturn）
        val deckId = currentDeckId ?: return@launch
        // 指定デッキの全単語をRepositoryから取得
        wordList = repo.getAllWords(deckId)
        // 呼び出し元から渡された関数を実行する（通常はメインスレッドで実行される）
        onLoaded()
    }

    // loadAllDecks：デッキ一覧取得
    fun loadAllDecks(
        onLoaded: (List<DeckEntity>) -> Unit
    ) = viewModelScope.launch {
        val decks = repo.getAllDecks()
        onLoaded(decks)
    }

    // loadAllDecks：デッキ一覧取得（エラー通知ありのオーバーロード）
    fun loadAllDecks(
        onLoaded: (List<DeckEntity>) -> Unit,
        onError: (Throwable) -> Unit
    ) = viewModelScope.launch {

        // デッキ一覧を取得
        val decks = try {
            repo.getAllDecks()

            // コルーチンのキャンセルを妨げないように再スロー
        } catch (e: CancellationException) {
            throw e

            // デッキ一覧の取得に失敗したことを通知
        } catch (e: Exception) {
            onError(e)
            return@launch
        }

        // 取得したデッキ一覧を呼び出し元へ渡す
        onLoaded(decks)
    }

    // delete：指定した単語を削除する
    fun delete(
        word: WordEntity,
        onDone: () -> Unit
    ) = viewModelScope.launch {
        repo.deleteWord(word)
        onDone()
    }

    // update：単語の編集内容を保存する
    fun update(word: WordEntity, onDone: () -> Unit) = viewModelScope.launch {
        repo.updateWord(word)
        onDone()
    }

    // hasDueWords：復習対象の単語があるか確認する
    // onResult: (Boolean) -> Unit ：関数を引数に受け取る書き方
    // （続き）「(Boolean)」：Boolean型の引数を１つ受け取る
    // （続き）「->」：戻り値の型を示す
    // （続き）「Unit」：有用な戻り値なし
    fun hasDueWords(onResult: (Boolean) -> Unit) = viewModelScope.launch {
        val deckId = currentDeckId

        if (deckId == null) {
            onResult(false)
            return@launch
        }
        val result = repo.hasDueWords(deckId)
        onResult(result)
    }

    // deckExists：指定したデッキ名が存在するか確認する
    fun deckExists(
        name: String,
        onResult: (Boolean) -> Unit
    ) = viewModelScope.launch {
        val exists = repo.deckExists(name)
        onResult(exists)
    }

    // deckExists：指定したデッキ名が存在するか確認する（エラー通知ありのオーバーロード）
    fun deckExists(
        name: String,
        onResult: (Boolean) -> Unit,
        onError: (Throwable) -> Unit
    ) = viewModelScope.launch {

        // 指定したデッキ名の存在を確認する
        val exists = try {
            repo.deckExists(name)

            // コルーチンのキャンセルを妨げないように再スローする
        } catch (e: CancellationException) {
            throw e

            // デッキ名の存在確認に失敗したことを通知する
        } catch (e: Exception) {
            onError(e)
            return@launch
        }

        // デッキ名の存在確認結果を通知する
        onResult(exists)
    }

//    // clearAll：全ての単語を削除する（TODO: デッキ指定ないが大丈夫か？）
//    // onDone: () -> Unit ：関数を引数に受け取る書き方
//    // （続き）「()」：引数なし
//    // （続き）「->」：戻り値の型を示す
//    // （続き）「Unit」：有用な戻り値なし
//    fun clearAll(onDone: () -> Unit) = viewModelScope.launch {
//        repo.deleteAll()
//        onDone()
//    }

    // deleteDeck：指定したデッキの単語を削除する
    fun deleteDeck(
        deckId: Int,
        onDone: () -> Unit,
        onError: (Throwable) -> Unit
    ) = viewModelScope.launch {

            try {
                repo.deleteDeck(deckId)
                onDone()

            // CancellationException：コルーチンがキャンセルされたときに使用される例外
            // 再スローして、コルーチンのキャンセル処理を妨げないようにしている（？）
            } catch (e: CancellationException) {
                throw e

            // データベース操作の失敗をキャッチし、エラーを画面に知らせる用途
            } catch (e: Exception) {
                onError(e)
            }
    }

    // exportDeck：指定したデッキをCSV出力する
    fun exportDeck(
        deckId: Int,
        deckName: String,
        onSuccess: (File) -> Unit,
        onError: (Exception) -> Unit
    ) {
        viewModelScope.launch {

            try {
                // Roomから単語一覧を取得
                val words = repo.getAllWords(deckId)

                // CSVファイルとして保存
                val file = CsvExporter.export(
                    context = getApplication(),
                    deckName = deckName,
                    words = words
                )

                // 保存成功を通知
                onSuccess(file)

            // CancellationException：コルーチンがキャンセルされたときに使用される例外
            // 再スローして、コルーチンのキャンセル処理を妨げないようにしている（？）
            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                onError(e)
            }
        }
    }

    // （メモ）Thread.sleep()：スレッドをブロックする
    // （メモ）delay()：コルーチンを中断する（待機中にスレッドを占有し続けない）
}