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
import android.widget.Toast
import androidx.fragment.app.Fragment
//import java.io.File
import androidx.fragment.app.activityViewModels
import com.example.englishvocabularyproject.viewmodel.WordViewModel

// 新しい単語デッキを手入力で作成する画面
class DataCreateFragment : Fragment() {

    // by：プロパティ委譲。vmを取得する仕組みを右側のオブジェクトに任せる
    // activityViewModels<WordViewModel>()：activityを所有者とするViewModelを取得する仕組みで、同じViewModelインスタンスを、Fragment間で共有できる
    private val vm by activityViewModels<WordViewModel>()

    // アクセス方法：rows.first　rows.second
    // TODO: これはFragmentのプロパティであるため、Viewが破棄されてもrowsがEditTextへの参照を保持し続ける可能性がある（ライフサイクルの整理）
    private val rows = mutableListOf<Pair<EditText, EditText>>()

    // 画面のViewを生成するタイミングでAndroidから呼ばれる
    // inflater：XMLレイアウトからViewオブジェクトを生成するためのオブジェクト（未使用）
    // container：FragmentのViewが配置される予定の親コンテナ（ViewGroup：複数のViewを子要素として持てるViewの一種）
    // savedInstanceState：以前の状態が保存されていれば、その状態を受け取る（画面回転やプロセス再生成などでFragmentが再作成されたときに、保存済みの状態を復元する）（未使用）
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        val root = LinearLayout(requireContext()).apply {
            // 子Viewを縦方向に並べる
            orientation = LinearLayout.VERTICAL
        }

        val backButton = Button(requireContext()).apply {
            text = "メニューに戻る"
            layoutParams = LinearLayout.LayoutParams(
                // MATCH_PARENT：親の幅いっぱい
                LinearLayout.LayoutParams.MATCH_PARENT,
                // WRAP_CONTENT：内容に合わせた高さ
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener {
                // parentFragmentManager：このFragmentを管理しているFragmentManagerを取得するプロパティ（FragmentManager：Fragmentの追加・削除・置き換え、パックスタック管理などが可能）
                // popBackStack()：直前のFragmentTransactionを戻す（遷移時に.addToBackStack(null)を使用しているため、遷移前のFragmentへ戻る）
                parentFragmentManager.popBackStack()
            }
        }

        val createButton = Button(requireContext()).apply {
            text = "作成する"
//            // 押下で、ファイル名入力ダイアログを開く
//            setOnClickListener { showFileNameDialog() }
            // 押下で、デッキ名入力ダイアログを開く
            setOnClickListener { showDeckNameDialog() }
        }

        // ScrollView：内容が画面の表示領域を超えた場合にスクロールできるView
        val scroll = ScrollView(requireContext())
        val rowContainer = LinearLayout(requireContext()).apply {
            // 子Viewを縦方向に並べる
            orientation = LinearLayout.VERTICAL
        }

        // ScrollViewに1つの子Viewを入れ、その子Viewに後から入力欄を追加する
        scroll.addView(rowContainer)

        // TODO: 入力欄のヒントを追加したい（どちらが単語欄・意味欄かわかるように）
        val addRowButton = Button(requireContext()).apply {
            text = "行追加"
            // クリック毎に、新しい入力欄（単語、意味）を追加する
            setOnClickListener {
                // EditText：ユーザーが文字を入力・編集できるView
                val word = EditText(requireContext())
                val meaning = EditText(requireContext())

                rowContainer.addView(word)
                rowContainer.addView(meaning)

                // 画面に追加された入力欄と、保存処理（saveCsv）で参照する入力欄を対応付ける
                rows.add(word to meaning)
            }
        }

        // LinearLayoutの内側の余白設定　TODO: px単位ではなくdp単位に変更したい
        root.setPadding(0, 60, 0, 0)

        root.addView(backButton)
        root.addView(createButton)
        root.addView(addRowButton)
        root.addView(scroll)

        return root
    }

    // CSVファイル、およびRoomへ単語を保存
//    private fun saveCsv(fileName: String) {
    // Roomへ単語を保存
    private fun saveDeck(deckName: String) {

//        val deckId = fileName.trim()
        val name = deckName.trim()

//        // ファイル名の入力チェック
//        if (deckId.isBlank() ||
//            deckId == "." ||
//            deckId == ".." ||
//            "/" in deckId ||
//            "//" in deckId
//        ) {
//            Toast.makeText(
//                requireContext(),
//                "有効なファイル名を入力してください",
//                Toast.LENGTH_SHORT
//            ).show()
//            return
//        }

        // デッキ名の入力チェック
        if (name.isBlank()) {
            Toast.makeText(
                requireContext(),
                "デッキ名を入力してください",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

//        // requireContext()：Fragmentが関連付けられているContextを取得する関数
//        // filesDir：アプリ専用の内部ストレージにあるファイル保存用ディレクトリを表すFileオブジェクト
//        // 保存先ディレクトリとファイル名を組み合わせたFileオブジェクトを作成（書き込みはまだ）
//        val file = File(requireContext().filesDir, "$fileName.csv")
//
//        // CSVファイルの重複チェック
//        if (file.exists()) {
//            Toast.makeText(
//                requireContext(),
//                "同じ名前のデッキが既に存在します",
//                Toast.LENGTH_SHORT
//            ).show()
//            return
//        }

        // 入力欄から単語データを取得
        val words = rows.map { (word, meaning) ->
            // .text：EditTextに入力された文字列を取得（戻り値はEditable型 → String型にするためにtoString()を付ける）
            word.text.toString() to meaning.text.toString()
        }.filter { (word, _) ->
            // 単語入力欄が空でない行だけ取得
            word.isNotBlank()
        }

        // 単語を1件以上入力するよう制限
        if (words.isEmpty()) {
            Toast.makeText(
                requireContext(),
                "単語を1件以上入力してください",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        // Roomのデッキ名の重複チェック -> 重複なければCSV・Roomともに保存処理へ
        // deckExists()は内部でコルーチンを開始するため、コールバック処理としてCSVファイル作成とRoomへの保存処理を実行させる
        vm.deckExists(name) { exists ->

            // Room側に同名デッキが存在する場合は保存しない
            if (exists) {
                Toast.makeText(
                    requireContext(),
                    "同じ名前のデッキが既に存在します",
                    Toast.LENGTH_SHORT
                ).show()
                return@deckExists
            }

//            // CSVファイル作成
//            try {
//                if (!file.createNewFile()) {
//                    Toast.makeText(
//                        requireContext(),
//                        "CSVファイルの作成に失敗しました",
//                        Toast.LENGTH_SHORT
//                    ).show()
//                    return@deckExists
//                }
//
//                // printWriter()：ファイルに文字列を書き込むためのPrintWriterを生成（上書き処理であるため、同名のCSVが存在する場合は注意が必要）
//                // .use：処理が終わったタイミングでリソースを自動的に閉じるための関数（ファイルを開いたままにしない）
//                file.printWriter().use { out ->
//                    // forEachIndexed：リストの各要素について、インデックスと要素の両方を受け取って処理する関数（インデックス：index、要素：(word, meaning)）
//                    rows.forEachIndexed { index, (word, meaning) ->
//                        out.println("${index + 1},$word,$meaning")
//                    }
//                }
//            } catch (e: Exception) {
//                file.delete()
//
//                Toast.makeText(
//                    requireContext(),
//                    "CSVファイルの保存に失敗しました :$e",
//                    Toast.LENGTH_SHORT
//                ).show()
//                return@deckExists
//            }

            // Roomへ登録
            vm.createDeck(
                name = name,
                words = words,
                onSuccess = {
                    Toast.makeText(
                        requireContext(),
                        "保存完了",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onError = { error ->
//                    file.delete()

                    Toast.makeText(
                        requireContext(),
                        "デッキの保存に失敗しました",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
        }

//        // printWriter()：ファイルに文字列を書き込むためのPrintWriterを生成（上書き処理であるため、同名のCSVが存在する場合は注意が必要）
//        // .use：処理が終わったタイミングでリソースを自動的に閉じるための関数（ファイルを開いたままにしない）
//        file.printWriter().use { out ->
//            // forEachIndexed：リストの各要素について、インデックスと要素の両方を受け取って処理する関数（インデックス：index、要素：(word, meaning)）
//            rows.forEachIndexed { index, (word, meaning) ->
//                // .text：EditTextに入力された文字列を取得（戻り値はEditable型 → String型にするためにtoString()を付ける）
//                val w = word.text.toString()
//                val m = meaning.text.toString()
//
//                // isNotBlank：文字列が空白文字だけではないかを判定（""：false、" "：false）
//                if (w.isNotBlank()) {
//                    // TODO: カンマ区切りの文字列を直接書いているため、単語や意味にカンマ・改行・引用符が含まれると、CSVとして正しく読み取れない可能性がある
//                    out.println("${index + 1},$w,$m")
//                    // Roomへ登録
//                    // TODO: Roomへの登録は別のコルーチンとして開始されるため、次の行の処理やsaveCsv()の終了が、Room登録処理完了より先に行われる可能性がある
//                    vm.addWord(w, m, fileName)
//                }
//            }
//        }

//        Toast.makeText(
//            requireContext(),
//            "保存完了",
//            Toast.LENGTH_SHORT
//        ).show()
    }

//    // 保存ファイル名を入力するダイアログ
//    // TODO: ファイル名空欄を受け付けない処理を追加
//    // TODO: 同名のCSVファイルが存在するかチェックする処理を追加
//    private fun showFileNameDialog() {
//
//        // EditText：ユーザーが文字を入力・編集できるView
//        val input = EditText(requireContext())
//
//        // AltertDialog：ユーザーに確認や選択を求めるためのダイアログ
//        // Builder：ダイアログ内容を段階的に設定するためのオブジェクト
//        AlertDialog.Builder(requireContext())
//            .setTitle("ファイル名")
//            .setView(input)
//            // _：ラムダ式の引数を使用しない場合、_で受け取らずに無視できる（？）
//            .setPositiveButton("保存") { _, _ ->
//                // .text：EditTextに入力された文字列を取得（戻り値はEditable型 → String型にするためにtoString()を付ける）
//                saveCsv(input.text.toString())
//            }
//            .show()
//    }

    // 保存デッキ名を入力するダイアログ
    private fun showDeckNameDialog() {

        // EditText：ユーザーが文字を入力・編集できるView
        val input = EditText(requireContext())

        // AltertDialog：ユーザーに確認や選択を求めるためのダイアログ
        // Builder：ダイアログ内容を段階的に設定するためのオブジェクト
        AlertDialog.Builder(requireContext())
            .setTitle("デッキ名")
            .setView(input)
            // _：ラムダ式の引数を使用しない場合、_で受け取らずに無視できる（？）
            // TODO: 保存ボタンの連打を許可しない（ボタン無効化）処理の追加を検討したい（Roomの一意制約によって同名デッキの重複登録は防がれるが、ユーザーにエラーが表示されてしまう）
            .setPositiveButton("保存") { _, _ ->
                // .text：EditTextに入力された文字列を取得（戻り値はEditable型 → String型にするためにtoString()を付ける）
                saveDeck(input.text.toString())
            }
            .show()
    }
}