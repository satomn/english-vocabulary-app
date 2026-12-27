// package：名前空間みたいなもの
package com.example.englishvocabularyproject.ui

import android.os.Bundle
// AppCompatActivity：Androidの画面を構成するための基底クラス
import androidx.appcompat.app.AppCompatActivity
// R：Androidのリソースを参照するために生成されるクラス（RはAndroidのビルド処理によって生成される）
import com.example.englishvocabularyproject.R

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

// AppCompatActivity()：継承＋コンストラクタ呼び出し
// MainActivityを土台として、その中で複数のFragmentを切り替えて画面表示する（WPFでいうところの、Windowの中でUserControlを切り替える構造に近い）
class MainActivity : AppCompatActivity() {

    // onCreate()：Activityが作成されるときにAndroidから呼び出されるライフサイクルメソッドであり、どこかで「onCreate()」と呼び出されているわけではない
    // （続き）アプリの起動時だけでなく、画面回転などによる再生成時にもonCreate()が呼ばれることがある
    // 「savedInstanceState: Bundle?」：初回作成時null、以前に保存された状態がある場合にはBundleが渡されることがある
    // （続き）このコードでは引数を自分で参照していないが、親クラスへ渡している
    override fun onCreate(savedInstanceState: Bundle?) {
        // 親クラスのonCreate()を呼び出し（overrideしたからといって親クラスの処理が自動的に実行されるわけではないので、明示的に呼び出している）
        super.onCreate(savedInstanceState)

        // システムバーを含む画面領域の余白をアプリ側で管理する
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Activityの画面レイアウトを設定
        // R.layout.activity_main：これが指すのはres/layout/activity_main.xml
        setContentView(R.layout.activity_main)

        // Fragment表示領域に共通の余白を設定する
        applyWindowInsets()

        // supportFragmentManager：Fragmentを管理するためのFragmentManagerオブジェクトを取得するプロパティ
        // Fragment：Activityの中に配置できる、独自の画面構造やライフサイクルを持つコンポーネント
        // beginTransaction()：Fragmentに対する一連の変更操作を準備するメソッド（Fragmentの追加・削除・置換など）
        // Activityが画面回転によって再生成された際、毎度MenuFragmentへ置き換える予約をしてしまう処理になっており、FragmentManagerによる以前のFragment復元を邪魔する可能性がある
        // （続き）：そのため一般的には「if(savedInstanceState == null) { // 処理省略 }」などとし、初回作成時だけ最初のFragmentを設定する書き方が使われる
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                // replace()：指定したコンテナ内のFragmentを置き換える操作（ただし、実際の画面表示の反映はcommit()によって予約される）
                // 第一引数：どこにFragmentを表示するかを指定
                // R.id.fragment_container：Activityのコンテンツ領域（android.R.id.content）の内側に配置したFragmentLayout
                // 第二引数：なにを
                // MenuFragment()：コンストラクタを呼び出してインスタンスを生成し、replace()に渡している
                .replace(R.id.fragment_container, MenuFragment())
                // commit()：準備したFragmentの変更確定・実行予約する
                .commit()
        }
    }

    // Fragment表示領域に共通の余白を設定する
    private fun applyWindowInsets() {

        // Fragmentを表示するコンテナを取得
        val fragmentContainer =
            findViewById<View>(R.id.fragment_container)

        // 画面密度を取得
        val density = resources.displayMetrics.density

        // 上下に追加する余白を設定する（dpからpxへ変換）
        val extraTopPadding = (16 * density).toInt()
        val extraBottomPadding = (16 * density).toInt()

        // システム領域の情報が通知された際の処理を設定
        ViewCompat.setOnApplyWindowInsetsListener(
            fragmentContainer
        ) { view, insets ->

            // システムバーおよび画面の切り欠きの占有領域を取得
            val systemInsets = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                        WindowInsetsCompat.Type.displayCutout()
            )

            // ソフトウェアキーボードの占有領域を取得
            val imeInsets = insets.getInsets(
                WindowInsetsCompat.Type.ime()
            )

            // Fragment表示領域の上下左右に余白を設定
            view.setPadding(
                systemInsets.left,
                systemInsets.top + extraTopPadding,
                systemInsets.right,
                maxOf(systemInsets.bottom, imeInsets.bottom) +
                        extraBottomPadding
            )

            // WindowInsetsを子Viewへ引き継ぐ
            insets
        }

        // WindowInsetsの適用を要求
        ViewCompat.requestApplyInsets(fragmentContainer)
    }
}