// package：名前空間
package com.example.englishvocabularyproject.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase


// @Database：アノテーション。Roomへ「このクラスがデータベース定義であること」を知らせる
// @Database[...]：アノテーションに渡す配列の記法
// entities：DBで管理するEntityクラスの一覧
// WordEntity::class：WordEntityクラスを参照する記法
// version = 1：DBのスキーマバージョン（スキーマ：データベースの構造を定義したもの）で、マイグレーションに必要（マイグレーション：Db構造を新しいものへ移行する処理）
// Roomではアプリ側に「期待するスキーマ」を宣言し、端末内DBのスキーマバージョンと照合して移行処理（マイグレーション）を行うことができる
// 「exportSchema = true」：Roomのスキーマ情報をJSONファイルとして出力する設定（出力先の設定は、Gradle側でスキーマ出力先を設定する必要がある（build.gradle.kts））
// Room：アノテーションをもとに必要な実装クラスをコード生成し、後でRoom.databaseBuilder()から取得する
@Database(
    entities = [
        WordEntity::class,
        DeckEntity::class
    ],
    version = 2,
    // データベースのテーブル構造などをJSONファイルとして出力する機能
    // TODO: 将来的にはtrueにする
    exportSchema = false
)
// abstract：抽象クラス（直接インスタンス化せず、継承先で実装を完成させるクラス）
// Roomがビルド時に実装クラスを自動生成してくれる！！
// 「：」：クラスを継承する
// RoomDatabase()：親クラスのコンストラクタ呼び出し
abstract class AppDatabase : RoomDatabase() {

    // abstract：抽象クラス
    // Roomがビルド時に実装メソッド（override）を自動生成してくれる！！
    // fun：関数の宣言
    // 「: WordDao」：戻り値の型
    // wordDao()の処理内容は書いていないが、これはRoomがビルド時に実装コードを生成してくれるため（WordDao型のオブジェクトを返す処理）
    abstract fun wordDao(): WordDao
    abstract fun deckDao(): DeckDao

    // companion object：通常は、クラス内の関数や変数を使うにはそのインスタンスが必要だが、
    // （続き)companion objectの中に定義すると、インスタンスを作らなくても、クラス名からアクセスできる
    // （続き）Javaのstaticに近い使い方だが、Kotlinのcompanion objectはオブジェクトとして扱われる点が異なる
    companion object {
        private const val DATABASE_NAME = "word_db"
        // @Volatile：複数スレッドから同じ変数にアクセスする場合に、他のスレッドから適切に見えるようにするための指定
        // （続き）ただし、@Volatileだけで複数スレッドの処理をまとめて安全に実行できるわけではない（synchronizedなど）
        // 「: AppDatabase?」：nullableな型指定
        // 「= null」：初期値はnull
        // INSTANCE：変数。最初はDBが未作成であるためnull（getDatabase()呼び出しでDBのインスタンスを作成し、その後使いまわす）
        // （続き）AppDatabaseのインスタンスを複数作っても、同じデータベースファイルを開いていれば、基本的には同じデータを読み書きできる
        // （続き）データベースファイルが同じ：保存されるデータは共通
        // （続き）データベースインスタンスが同じ：データベースにアクセスするための管理オブジェクトを共通化
        // （続き）つまり、今回シングルトンにする理由は、データの一元管理ではなく、接続やスレッド管理などのリソースを無駄に増やさず安全かつ効率的に共有するため
        @Volatile private var INSTANCE: AppDatabase? = null

        // getDatabase()：DBのインスタンスを取得する関数
        // 「context:Context」：Context型の変数
        // Context：Androidアプリが自身の動作環境やAndroid機能にアクセスするための入口
        // 「: AppDatabase」：戻り値の型
        fun getDatabase(context: Context): AppDatabase {
            // 「?:」：エルビス演算子。左辺がnullなら右辺を実行。既にINSTANCEが存在すればそれを使用する、ということ
            // synchronized：複数のスレッドが同じ処理を同時に実行しないための仕組み（同じオブジェクトを指定してsynchronizedを使う処理同士が、互いに順番を待つ）
            // this：companion object自身を指す。これをロックとして使い、同じロックを使用する他のスレッドが同時に処理を進めることを防ぐ
            // 「オブジェクトをロックとして使う」とは、そのオブジェクトをどの処理同士が排他的に実行されるかを識別するための共通の目印とするということ（オブジェクトに鍵をかけてアクセスを禁止するわけではない）
            return INSTANCE ?: synchronized(this) {
                // 「INSTANCE ?:」：ダブルチェック。同オブジェクトをロックに指定してsynchronizedを使う別処理スレッドAがINSTANCEを作成していた場合でも、ロックの内側で再確認することで、重複生成を防ぐ
                // Roomデータベースの構築設定
                // context：Androidアプリ環境情報
                // context.applicationContext：アプリケーション全体に対応するContextを取得する
                // Contextの代表的種類2つ
                // ・Application Context：アプリ全体対象、寿命はアプリのプロセス中
                // ・Activity Context：特定の画面対象、Activityのライフサイクルに従った寿命（スマホの向き変更により、Activityが破棄され新しく生成されることがある）
                // 「::class.java」：JavaのAPIで使用できるクラス情報
                // "word_db"：データベースファイルの名前
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    // 既存データの移行経路が見つからない場合に、既存のRoomテーブルを破棄して新しいスキーマで作り直すことを許可する　TODO: デバッグ用（公開時には正式なマイグレーション必須）
                    .fallbackToDestructiveMigration()
                    // .build()：databaseBuilder()で設定した内容をもとにRoomデータベースのインスタンスを構築する
                    // .also：スコープ関数（オブジェクトに対して追加の処理を行い、そのオブジェクト自体を返す）
                    // （続き）生成したデータベースインスタンスitをINSTANCEに保存した上で、呼び出し元に返す
                    .build()
                    .also { database ->
                    INSTANCE = database }
            }
        }
    }
}