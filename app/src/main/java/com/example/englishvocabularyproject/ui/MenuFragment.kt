package com.example.englishvocabularyproject.ui

// Bundle：画面遷移時に、クイズ画面へデッキIDを渡すために使用
import android.os.Bundle
import android.util.Log
// Gravity：Viewやその内容の配置位置を指定
import android.view.Gravity
// LayoutInflater：XMLレイアウトをViewへ変換（現状は使用していない）
import android.view.LayoutInflater
// View：Androidの画面部品の基本クラス
import android.view.View
// ViewGroup：子Viewを持てるコンテナ
import android.view.ViewGroup
// Button：ボタン
import android.widget.Button
// LinearLayout：子Viewを縦または横に並べるレイアウト
import android.widget.LinearLayout
// TextView：文字を表示するView
import android.widget.TextView
// Toast：トースト表示（デッキ未選択時に使用）
import android.widget.Toast
// MenuFragmentが継承する基底クラス
import androidx.fragment.app.Fragment
// 以下3つ：デッキ一覧の横スクロール表示用
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.example.englishvocabularyproject.R
import androidx.fragment.app.activityViewModels
import com.example.englishvocabularyproject.data.DeckEntity
import com.example.englishvocabularyproject.viewmodel.WordViewModel
import com.example.englishvocabularyproject.ui.ocr.OcrImageSelectFragment

// 「: Fragment()」：継承＋親クラスのコンストラクタ呼び出し
class MenuFragment : Fragment() {

    // by：プロパティ委譲。vmにアクセスしたタイミングで、Activityに紐づくWordViewModelを取得する（Activityが同一のFragment間でViewModelインスタンスを共有できる）
    private val vm: WordViewModel by activityViewModels()

    // lateinit：プロパティの初期化を後回しにするためのキーワード（Kotlinではプロパティに初期値が必要）
    // プロパティを初期化前に参照すると実行時例外が発生するため、初期化の順序が重要
    private lateinit var adapter: DeckAdapter

    // デッキリスト
    // DeckEntity型の要素を持つ、変更可能なリスト
    // mutableListOf：要素の追加・削除が可能（valがついていても、リストの中身は変更できる）
    private val deckList = mutableListOf<DeckEntity>()

    // 現在選択されているデッキのID（未選択：null）
    // デッキ選択時に更新され、クイズ画面へ渡す
    private var selectedDeckId: Int? = null

    // Fragmentの画面を作る（Fragmentが表示するViewを作成して返す（「: View」戻り値がView）
    // onCreateView()：Fragmentが作成されるときにAndroidから呼び出されるライフサイクルメソッドであり、どこかで「onCreateView()」と呼び出されているわけではない
    // 引数① inflater: LayoutInflater
    // （続き）XMLレイアウトをViewへ変換するためのオブジェクト
    // （続き）ただし、今回はXMLを使用しないため、処理内では使われていない
    // 引数② container: ViewGroup?
    // （続き）このFragmentのViewを配置する親コンテナ
    // 引数③ savedInstanceState: Bundle?
    // （続き）以前保存された状態を受け取る
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        // LinearLayout()：LinearLayoutのインスタンス生成
        // requireContext()：このFragmentが紐づいているContextを取得するメソッド
        // Context：アプリのリソースやシステム機能などへアクセスするための情報・機能を提供するオブジェクト（？）で、Viewを生成するときにも必要
        // .apply：オブジェクトに対して初期設定をまとめて行うためのKotlinのスコープ関数（この中では対象オブジェクトをthisとして扱える）で、設定したオブジェクトを返す（今回の場合はlayoutに代入される）
        val layout = LinearLayout(requireContext()).apply {
            // 子Viewを縦方向に並べる
            orientation = LinearLayout.VERTICAL
            // 子Viewを中央寄せにする
            gravity = Gravity.CENTER
        }

        val title = TextView(requireContext()).apply {
            text = "デッキを選択↓"
            // TODO: pxではなくdpに変更したほうが良いかも。Androidでは画面密度によってpxとdpの対応が変わるため、レイアウトの余白はdpを基準にする方が一般的（？）
            setPadding(80,0,0,0)
        }

        // RecyclerView：スクロールで見えなくなった項目のViewを再利用することで、複数項目を効率よく一覧表示するためのView（今回はデッキ名を横方向に並べて表示する）
        // AdapterがデータとViewを結びつけ、RecyclerViewが一覧表示とViewの再利用を管理する分担（？）
        val recyclerView = RecyclerView(requireContext())

        // デッキ一覧を横スクロールできるようにしている
        // layoutManager：項目の並べ方を決める
        // LinerLayoutManager：項目を縦または横に並べるLayoutManager
        // 引数① requireContext()：このFragmentが紐づいているContextを取得するメソッド
        // 引数② LinearLayoutManager.HORIZONTAL：横方向に並べる
        // 引数③ false：並び順を反転しない
        recyclerView.layoutManager =
            LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)

        // RecyclerViewのサイズを設定
        // layoutParams：親レイアウトの中で、そのViewをどう配置するかを表す設定（今回の親はLinearLayout）
        recyclerView.layoutParams =
            LinearLayout.LayoutParams(
                // MATCH_PARENT：親の利用可能な幅に合わせる
                LinearLayout.LayoutParams.MATCH_PARENT,
                // 高さpx
                220
            )

        // 左右に80pxずつ内側余白
        // px：画面を構成する物理的な画素の単位
        // dp：density-independent pixel。画面密度の違いを考慮した、Androidのレイアウト用の単位
        // Androidでは、画面密度に応じてdpをpxへ変換して表示する
        recyclerView.setPadding(80, 0, 80, 0)
        // clipToPadding = false：RecyclerViewの子項目をパディング領域にも描画可能
        recyclerView.clipToPadding = false
        // addItemDecoration：RecyclerViewの各項目に装飾や余白を追加するためのメソッド
        // SpaceItemDecorationのインスタンスを生成してRecyclerViewに登録
        // SpaceItemDecoration(20)：TODO: 定義確認、余白などに関するコードの記載箇所整理
        // TODO: 引数20がpx単位であるため、dpに変更する方がよい
        recyclerView.addItemDecoration(SpaceItemDecoration(20))

        // DeckAdapterは引数を2つ受け取る
        // （続き）引数① decks: List<String> -----------------------------> deckList
        // （続き）引数② onSelect: (String) -> Unit-----------------------> selectedDeck -> 戻り値無し(Unit)でselectedDeckIdにselectedDeckを代入する処理　をonSelectという関数として保存
        // 書き方に関して：普通に書くと以下
        // DeckAdapter(
        //      deckList,
        //      { selectedDeck ->
        //          selectedDeckId = selectedDeck
        //      }
        // )
        // （続き）ただし、Kotlinでは最後の引数がラムダ式なら、丸括弧の外側へ出して書ける
        // （続き）よって、以下のような書き方（第2引数を丸括弧の外側に出す）になる
        // DeckAdapterのインスタンスを生成し、その参照をadapterに代入している。ラムダ式の実行結果をadapterに代入しているわけではない
        // selectedDeckIdはMenuFragmentのprivateプロパティだが、DeckAdapterに渡しているラムダ式はMenuFragment内部で書かれている
        // （続き）そして、Kotlinのラムダ式は「作られた場所にある変数やプロパティを参照できる」性質があり、これをクロージャと呼ぶ
        // 関数を外に渡しても、その関数が元々アクセスできたプロパティへのアクセス権を失うわけではない
        // privateは「外部から直接アクセスできない」という制限であって、「そのプロパティを変更する処理を外部から呼び出せない」という意味ではない
        adapter = DeckAdapter(deckList) { selectedDeck ->
            selectedDeckId = selectedDeck.deckId
        }

        // 上記で生成したAdapterをRecyclerViewに設定する
        // （続き）これにより、RecyclerViewがAdapterを通じてデッキ一覧の項目を表示できるようになる
        // RecyclerView用のAdapterの具体的役割3つ
        // （続き）①項目数を数える
        // （続き）②項目のViewを作る（例：デッキ名を表示するTextViewを用意する）
        // （続き）③Viewにデータを設定する（例：1件目のTextViewに「TOEIC」と表示する）
        recyclerView.adapter = adapter

        // 横スクロールの操作感を調整
        // LinearSnapHelper：スクロース終了時に項目が所定の位置に吸着するよう調整するクラス。通常、項目を中央付近へスナップさせる
        // attachToRecyclerView(recyclerView)：作成したSnapHelperをRecyclerViewへ取り付ける（デッキ一覧に適用する）
        val snapHelper = LinearSnapHelper()
        snapHelper.attachToRecyclerView(recyclerView)

        // Button生成、applyで初期設定
        val quizButton = Button(requireContext()).apply {
            text = "出題する"

            // ボタンクリック時の処理
            setOnClickListener {

                val deckId = selectedDeckId

                if (deckId == null) {
                    Toast.makeText(
                        requireContext(),
                        "デッキを選択してください",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }

                // クイズ画面のFragment生成、applyで初期設定
                val fragment = QuizFragment().apply {
                    // メニュー画面で選択したデッキIDをクイズ画面へ渡す
                    // QuizFragment側での取り出し方：「val deckId = arguments?.getInt("deckId")」など
                    // 技術的には単純なプロパティを使って渡すことも考えられるが、AndroidではFragmentが再生成されることがある
                    // （続き）Fragmentのargumentsは、FragmentManagerがFragmentを復元するときにも引き継ぐための仕組みとして利用できる
                    // （続き）ゆえに、Fragmentを作成するときに必要な情報は、argumentsに入れて渡すという書き方が一般的
                    arguments = Bundle().apply {
                        // 引数は(key, value)
                        putInt("deckId", deckId)
                    }
                }

                // Fragmentの置き換え
                // parentFragmentManager：現在のFragmentを管理しているFragmentManagerを取得
                // .replace：現在表示しているFragmentをfragment（上部で生成したQuizFragment）に置き換える
                // .addToBackStack：Fragmentの変更をバックスタックに追加（null：このバックスタック項目に名前を付けない）
                // .commit：準備したFragmentの変更を実行するよう予約する
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .addToBackStack(null)
                    .commit()
            }
        }

        // Button生成、applyで初期設定
        val editDeckButton = Button(requireContext()).apply {
            text = "デッキを編集する"

            // ボタンの大きさなどを設定するためのオブジェクト
            layoutParams = LinearLayout.LayoutParams(
                // MATCH_PARENT：親の利用可能な幅に合わせる
                LinearLayout.LayoutParams.MATCH_PARENT,
                // WRAP_CONTENT：中身に必要な高さに合わせる
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                // ボタンの外側上部の余白をpx単位で設定
                // TODO: 画面密度によって見た目が変わるため、将来的にはdpを使用する方がよさそう
                topMargin = 80
            }

            // ボタンクリック時の処理
            // Fragmentの置き換え
            // parentFragmentManager：現在のFragmentを管理しているFragmentManagerを取得
            // .replace：現在表示しているFragmentをDeckListFragmentに置き換える（遷移先へデッキIDを渡さないのでBundleは必要ない）
            // .addToBackStack：Fragmentの変更をバックスタックに追加（null：このバックスタック項目に名前を付けない）
            // .commit：準備したFragmentの変更を実行するよう予約する
            setOnClickListener {
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, DeckListFragment())
                    .addToBackStack(null)
                    .commit()
            }
        }

        // Button生成、applyで初期設定
        val createButton = Button(requireContext()).apply {
            text = "デッキを作成する"

            // ボタンクリック時の処理
            // Fragmentの置き換え
            setOnClickListener {
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, DataCreateFragment())
                    .addToBackStack(null)
                    .commit()
            }
        }

        // Button生成、applyで初期設定
        val importButton = Button(requireContext()).apply {
            text = "デッキを取り込む"

            // ボタンクリック時の処理
            // Fragmentの置き換え
            setOnClickListener {
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, DataImportFragment())
                    .addToBackStack(null)
                    .commit()
            }
        }

        // Button生成、applyで初期設定
        // OCR画像選択画面へ遷移するためのボタン
        val ocrButton = Button(requireContext()).apply {
            text = "画像からデッキを作成する"

            setOnClickListener {

                // OCR画像選択画面のFragmentを生成
                val fragment = OcrImageSelectFragment()

                // 現在のFragmentをOCR画像選択画面へ置き換え
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .addToBackStack(null)
                    .commit()
            }
        }

        // addView：作成した部品を画面に配置する（Viewを生成しただけでは、親レイアウトに自動的に追加されない）
        // 今回のlayoutは縦方向のLinearLayoutなので、追加した順に上から並ぶ
        // layout.addView(title)：layoutの子Viewとしてtitleを追加する
        layout.addView(title)
        layout.addView(recyclerView)
        layout.addView(quizButton)
        layout.addView(editDeckButton)
        layout.addView(createButton)
        layout.addView(importButton)
        layout.addView(ocrButton)

        // onCreateView()の戻り値として、作成したLinearLayoutを返す（LinearLayoutはViewを継承したクラスであるため、そのまま返せる）
        return layout
    }

    // onResume()：Fragmentがユーザー操作可能な状態になったときに呼び出されるライフサイクルメソッド
    override fun onResume() {
        super.onResume()

        // Roomからデッキ一覧を取得、表示更新
        // 別画面でデッキを作成して戻ってきたときに一覧を更新するため、onCreateView()からではなくonResume()から呼び出す
        loadDecks()
    }

//    // アプリ内に保存されているCSVファイル名からデッキ一覧を作成
//    private fun loadDecks() {
//        // filesDir：アプリ専用の内部ストレージディレクトリ（アプリが保存したCSVファイルなど）
//        // listFiles()：ディレクトリ内のファイルやサブディレクトリを取得する（戻り値：Array<File>?　→ファイルの配列またはnull）
//        // ?.：セーフコール演算子。左側がnullであればnullを返し、nullでなければ右側の処理を実行する
//        // filter：条件に一致する要素だけを抽出する関数
//        // it：ラムダ式の引数が1つの場合に使える暗黙の引数名（ここでは各ファイルを表す）
//        // it.extension：各ファイルの拡張子
//        // filter { it.extension == "csv" }：拡張子がcsvのファイルのみ抽出する
//        val files = requireContext().filesDir.listFiles()
//            ?.filter { it.extension == "csv" }
//
//        // 現在のデッキ一覧を空にする
//        deckList.clear()
//
//        // ?.：セーフコール演算子。左側がnullであればnullを返し、nullでなければ右側の処理を実行する
//        // it.nameWithoutExtension：拡張子を除いたファイル名を取得
//        // deckList.add：デッキ一覧へ追加（CSVファイル名をデッキ名として使用している）
//        files?.forEach {
//            deckList.add(it.nameWithoutExtension)
//        }
//
//        // RecyclerViewのAdapterに対し、デッキリストが変更されたので一覧を更新するよう通知する
//        // deckListの中身を変更しただけではRecyclerViewが自動的に変更を検知するとは限らないため、明示的に通知している
//        adapter.notifyDataSetChanged()
//    }

    // Roomからデッキ一覧取得
    private fun loadDecks() {
        vm.loadAllDecks { decks ->

            // 現在のデッキ一覧を空にする
            deckList.clear()

            // デッキリストを更新
            // addAll()：リストに複数の要素をまとめて追加する関数
            deckList.addAll(decks)

            // MenuFragment内のプロパティselectedDeckId：クイズ画面に渡す用　を更新する
            // selectedDeckIdに選択中のデッキIDを保持しているが、別画面でそのデッキを削除した場合、選択中のIDだけが残る可能性がある（削除済みのデッキをクイズ開始時に指定してしまう可能性がある）
            // （続き）よって、selectedDeckIdがRoomから取得したデッキ一覧に含まれない場合に、selectedDeckIdをnullにする
            // none {...}：コレクションの要素が指定した条件を1件も満たさない場合にtrueを返す（decksの要素が{指定した要素}を1件も満たさないかどうか）
            if (decks.none {it.deckId == selectedDeckId}) {
                selectedDeckId = null
            }

            // DeckAdapter内のプロパティselectedDeckId：ボタンの色替え用　を更新する
            adapter.setSelectedDeck(selectedDeckId)
        }
    }
}