package com.example.englishvocabularyproject.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.englishvocabularyproject.data.WordEntity
import com.example.englishvocabularyproject.viewmodel.WordViewModel
import kotlin.time.Duration.Companion.hours

// デッキ内の単語を一覧表示し、編集・削除・主題日変更を行う画面
class WordListFragment : Fragment() {

    // by：プロパティ委譲。vmの値を取得する仕組みを、右側のオブジェクトに任せる
    // activityViewModels<WordViewModel>()：Activityを所有者としてViewModelを取得するための仕組み（Fragment間で同じViewModelインスタンスを共有できる）
    private val vm by activityViewModels<WordViewModel>()

    // lateinit：後で初期化することを宣言 TODO: 初期化がViewで行われており、Viewが破棄された後もプロパティが参照を保持する点に注意して、ライフサイクル整理とともに見直しが必要（？）
    private lateinit var listLayout: LinearLayout

    private var deckId: Int = 0

    private var deckName: String = ""

    // onCreate：Fragmentのライフサイクルに属するメソッド（Fragmentのインスタンスが生成され、初期化される段階で呼ばれる）
    override fun onCreate(savedInstanceState: Bundle?) {
        // 親クラスであるFragmentのonCreateを呼び出し
        super.onCreate(savedInstanceState)

        // 本Fragmentに渡されたBundleを取得
        val args = requireArguments()

        // DeckListFragmentからデッキIDが渡されていない場合はエラー
        // containsKey()：Bundleの中に指定したキーが存在するかチェックする関数
        if (!args.containsKey("deckId")) {
            throw IllegalStateException("deckIdが渡されていない")
        }

        // DeckListFragmentで渡した値を取得
        deckId = args.getInt("deckId")

        // DeckListFragmentで渡した値を取得
        // キーに対応する値がnullだった場合に例外をスローする
        deckName = args.getString("deckName")
            ?: throw IllegalStateException("deckNameが渡されていない")

        vm.currentDeckId = deckId
    }

    // onCreateView：画面のViewを生成するタイミングでAndroidから呼ばれる
    // inflater：XMLレイアウトからViewオブジェクトを生成するためのオブジェクト（未使用）
    // container：FragmentのViewが配置される予定の親コンテナ（ViewGroup：複数のViewを子要素として持てるViewの一種）
    // savedInstanceState：以前の状態が保存されていれば、その状態を受け取る（画面回転やプロセス再生成などでFragmentが再作成されたときに、保存済みの状態を復元する）（未使用）
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        // LinearLayout(requireContext())：LinearLayoutのインスタンス生成
        // LinearLayout：子Viewを縦または横方向に並べるレイアウト
        // requireContext()：このFragmentが関連付けられているContextを取得する関数（Context：Androidのリソースやシステムサービスなどへアクセスするための情報・機能を提供するオブジェクト）
        // .apply：Kotlinのスコープ関数。オブジェクト生成直後に、そのプロパティや設定をまとめて指定できる。applyは設定後のオブジェクトを返すので、layoutには設定済みのLinearLayoutが代入される
        val root = LinearLayout(requireContext()).apply {
            // 子Viewを縦方向に並べる
            orientation = LinearLayout.VERTICAL
            // TODO: px単位ではなくdp単位に変更したい
            setPadding(0, 60, 0, 0)
        }

        val title = TextView(requireContext()).apply {
            text = "デッキ: $deckName"
            // f：Float型　20spの文字サイズを指定
            textSize = 20f
        }

        val backButton = Button(requireContext()).apply {
            text = "デッキ一覧へ戻る"
            setOnClickListener {
                // parentFragmentManager：このFragmentを管理しているFragmentManagerを取得するプロパティ（FragmentManager：Fragmentの追加・削除・置き換え、パックスタック管理などが可能）
                // popBackStack()：直前のFragmentTransactionを戻す（DeckListFragment → WordListFragment の遷移時に.addToBackStack(null)を使用しているため、DeckListFragmentへ戻る）
                parentFragmentManager.popBackStack()
            }
        }

        // ScrollView(requireContext())：内部のコンテンツを縦方向にスクロールできようにするViewGroupのインスタンスを作成
        val scrollView = ScrollView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                // MATCH_PARENT：親のLinearLayoutが許す範囲で親に合わせる（親：root）
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                // 同じLinearLayoutに配置された他の子Viewとの比率によって幅や高さを決める
                // 今回は親がVERTICALなので、縦方向の幅（高さ）に作用する
                // 他の子View（今回はタイトルと戻るボタン）の高さを確保したうえで、残り高さを全て使用する（残りの縦方向スペースをscrollViewに割り当て、単語一覧のみをスクロールできるようになる）
                1f
            )
        }

        // リスト部分（単語1件分のView）
        listLayout = LinearLayout(requireContext()).apply {
            // 子Viewを縦方向に並べる
            orientation = LinearLayout.VERTICAL
        }

        // ScrollViewは通常、直接の子Viewを1つだけ持つ（子ViewであるlistLayoutに、createItemView()で作成したitemLayoutという子Viewをさらに追加することで、単語毎のリストを生成している）
        scrollView.addView(listLayout)

        root.addView(title)
        root.addView(backButton)
        root.addView(scrollView)

        // 単語一覧取得および表示更新
        // 初回表示時にonCreateViewとonResumeで2回refreshList()が呼ばれ、不要なDBアクセスや処理競合になる可能性がある
//        refreshList()
        return root
    }

    // onResume：Fragmentが操作可能な状態へ移行するときに呼ばれるライフサイクルメソッド（？）　
    override fun onResume() {
        super.onResume()
        // 単語一覧取得および表示更新
        refreshList()
    }

    // 単語1件分のView
    // TODO: 1単語につき1回呼ばれるため、単語数が多い場合には全てのViewを一度に生成しようとして表示性能やメモリ使用量が問題になる可能性がある。RecyclerViewを使用する設計が一般的
    // 引数 word：Roomから取得した単語1件分のデータ
    private fun createItemView(word: WordEntity): View {

        // LinearLayout(requireContext())：LinearLayoutのインスタンス生成
        // LinearLayout：子Viewを縦または横方向に並べるレイアウト
        // requireContext()：このFragmentが関連付けられているContextを取得する関数（Context：Androidのリソースやシステムサービスなどへアクセスするための情報・機能を提供するオブジェクト）
        // .apply：Kotlinのスコープ関数。オブジェクト生成直後に、そのプロパティや設定をまとめて指定できる。applyは設定後のオブジェクトを返すので、layoutには設定済みのLinearLayoutが代入される
        val itemLayout = LinearLayout(requireContext()).apply {
            // 子Viewを縦方向に並べる
            orientation = LinearLayout.VERTICAL
            // LinearLayoutの内側の余白設定　TODO: px単位ではなくdp単位に変更したい
            setPadding(20, 20, 20, 20)
        }

        // 単語
        val textView = TextView(requireContext()).apply {
            text = "${word.word} : ${word.meaning}\n${getRemainingLabel(word)}"
        }

        val editBtn = Button(requireContext()).apply {
            text = "編集"
            setOnClickListener { showEditDialog(word) }
        }

        val deleteBtn = Button(requireContext()).apply {
            text = "削除"
            setOnClickListener {
                vm.delete(word) {
                    Toast.makeText(
                        requireContext(),
                        "削除しました",
                        Toast.LENGTH_SHORT
                    ).show()

                    // 単語一覧取得および表示更新
                    refreshList()
                }
            }
        }

        val changeDateBtn = Button(requireContext()).apply {
            text = "出題日変更"
            setOnClickListener { changeNextReview(word) }
        }

        itemLayout.addView(textView)
        itemLayout.addView(editBtn)
        itemLayout.addView(deleteBtn)
        itemLayout.addView(changeDateBtn)

        return itemLayout
    }

    // 次回出題時までの時間を表示
    // word.nextReviewTime：WordEntityが保持している、次回出題予定の時刻
    // System.currentTimeMillis()：1970年1月1日00:00:00 UTCからの経過時間をミリ秒単位で返す
    // Long型の割算では、少数部分は切り捨てられる（0方向に丸められる）
    private fun getRemainingLabel(word: WordEntity): String {
        val diff = word.nextReviewTime - System.currentTimeMillis()
        val hours = diff / (1000 * 60 * 60)
        val days = diff / (1000 * 60 * 60 * 24)
        // 引数を指定しないwhen式
        // 複数の条件を上から順に評価し、最初に成立した条件の右辺の値を返す
        // TODO: 残り時間をいくつかの大まかなカテゴリへ分類しているが、実態とカテゴリにかなり幅がある
        return when {
            diff <= 0 -> "次回" // 既に出題時刻を過ぎている
//            hours < 1 -> "次回" // 1時間未満
            hours < 4 -> "4時間以内"
//            hours < 24 -> "4時間後" // 1時間以上24時間未満
            hours < 24 -> "4~24時間以内" // 4時間以上24時間未満
            days == 1L -> "明日" // 24時間以上48時間未満
//            days in 2..6 -> "${days}日後" // 48時間以上7日未満
            days in 2..7 -> "${days}日後" // 48時間以上7日未満
//            days >= 7 -> "1週間後" // 7日以上
            else -> ""
        }
    }

    // 単語の意味を編集するダイアログ
    private fun showEditDialog(word: WordEntity) {
        // EditText：ユーザーが文字を入力・編集できるView
        val input = EditText(requireContext()).apply {
            setText(word.meaning)
        }

        // AlterDialog：ユーザーに確認や選択を求めるためのダイアログ
        // Builder：ダイアログ内容を段階的に設定するためのオブジェクト
        AlertDialog.Builder(requireContext())
            .setTitle("意味編集")
            // setView：ダイアログ内に表示するViewを設定
            .setView(input)
            .setPositiveButton("保存") { _, _ ->
                // input.text：EditTextに入力された文字列を取得（戻り値はEditable型 → String型にするためにtoString()を付ける）
                // word.meaning：メモリ上のオブジェクトをまず変更（Roomへの変更はまだ）
                word.meaning = input.text.toString()

                // Roomへの変更
                vm.update(word) {
                    // 単語一覧取得および表示更新
                    refreshList()
                }

            }
            .setNegativeButton("キャンセル", null)
            .show()
    }

    // 次回出題日時を変更するダイアログ（日時計算＋ダイアログ）
    private fun changeNextReview(word: WordEntity) {
        // arrayOf()：複数の値から配列を作成する（今回はArray<String>が作成される）
        val options = arrayOf(
            "次回",
            "4時間後",
            "明日",
            "3日後",
            "1週間後"
        )

        // AlterDialog：ユーザーに確認や選択を求めるためのダイアログ
        // Builder：ダイアログ内容を段階的に設定するためのオブジェクト
        AlertDialog.Builder(requireContext())
            .setTitle("出題日を選択")
            // setItems：ダイアログに選択肢の一覧を表示
            // 引数① ：表示する選択肢
            // 引数② ：項目が選択されたときに実行される処理
            // （続き）_：ダイアログを表すDialogInterface（使用しないので「 _ 」）
            // （続き）which：選択された項目のインデックス
            .setItems(options) { _, which ->

                // System.currentTimeMillis()：1970年1月1日00:00:00 UTCからの経過時間をミリ秒単位で返す
                val now = System.currentTimeMillis()

                val nextTime = when (which) {
                    0 -> now // 次回
                    1 -> now + 4 * 60 * 60 * 1000L // 4時間後
                    2 -> now + 24 * 60 * 60 * 1000L // 24時間後
                    3 -> now + 3 * 24 * 60 * 60 * 1000L // 3日後
                    4 -> now + 7 * 24 * 60 * 60 * 1000L // 1週間後
                    else -> now
                }

                // word.nextReviewTime：次回の複数予定時刻（メモリ上のオブジェクトをまず変更（Roomへの変更はまだ））
                word.nextReviewTime = nextTime

                // Roomへの変更
                vm.update(word) {
                    // 単語一覧取得および表示更新
                    refreshList()
                    Toast.makeText(
                        requireContext(),
                        "更新しました",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            }
            .show()
    }

    // 単語一覧取得および表示更新
    private fun refreshList() {
        vm.loadAllWords {
            // 子Viewをすべて削除（Viewのadd関係：スクロールscrollView > listLayout > itemLayout）
            listLayout.removeAllViews()

            // 単語1件毎にcreateItemView
            vm.wordList.forEach { word ->
                listLayout.addView(createItemView(word))
            }
        }
    }
}
