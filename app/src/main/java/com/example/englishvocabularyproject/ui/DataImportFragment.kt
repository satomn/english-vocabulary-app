package com.example.englishvocabularyproject.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.englishvocabularyproject.R
import com.example.englishvocabularyproject.data.csv.CsvImporter
import com.example.englishvocabularyproject.viewmodel.WordViewModel
import java.io.File

class DataImportFragment : Fragment() {

    // by：プロパティ委譲（プロパティの処理を別のオブジェクトに委譲する）
    // activityViewModel()：Activityを所有者とするViewModelを取得する仕組み（同じActivityを所有者とするFragment間で、同じViewModelインスタンスを共有する）
    // （続き）Androidxのこの関数は Lazy<WordViewModel> を返すため、初めてvmにアクセスしたタイミングでWordViewModelを取得し、その後は取得したインスタンスを利用する、という動作になる
    // （続き）この構造によって、DataImportFragmentがデータを登録し、QuizFragmentがそのデータを読み込むという連携ができる
    private val vm by activityViewModels<WordViewModel>()

    // Fragmentの画面を生成する（Androidから呼び出される）
    // 引数① inflater：XMLレイアウトからViewを生成するためのオブジェクト。今回は未使用
    // 引数② container：FragmentのViewを配置する親ViewGroup
    // 引数③ savedInstanceState：保存されていた状態（以前の状態を復元するために使用するが、今回は未使用）
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        // LinearLayout：子Viewを縦または横咆哮に並べるレイアウト
        val layout = LinearLayout(requireContext()).apply {
            // VERTICAL：縦方向に並べる
            orientation = LinearLayout.VERTICAL
            // px単位　TODO: dp単位にする？
            setPadding(0, 60, 0, 0)
        }

        // 戻るボタン
        val backButton = Button(requireContext()).apply {
            text = "メニューに戻る"
            setOnClickListener {
                // popBackStack()：FragmentManagerのバックスタックを1つ戻す処理
                // MenuFragmentで「parentFragmentManager.beginTransaction().addToBackStack(null)」と書いていたため、ここではDataImportFragmentを開く前のMenuFragmentへ戻ることになる
                parentFragmentManager.popBackStack()
            }
        }

        // 作成したbackButtonをlayoutの子Viewとして追加
        layout.addView(backButton)

        // CSVファイルの一覧を取得
        // fileDir：アプリ専用の内部ストレージにあるファイル保存用ディレクトリを表すオブジェクト
        // listFiles()：ファイルやサブディレクトリをFileオブジェクトの配列として取得するメソッド
        // ?.：左側がnullでなければ右側を実行
        // it：取得したFileオブジェクト配列から順番に取り出されたFileオブジェクト
        // .extension：拡張子を取得するプロパティ
        val files = requireContext().filesDir.listFiles()
            ?.filter { it.extension == "csv" }

        // 取得したCSVファイルを1つずつ取得して処理
        // ?.：左側がnullでなければ右側を実行
        files?.forEach { file ->

            val btn = Button(requireContext()).apply {
                // file.name：拡張子を含むファイル名を取得するプロパティ
                text = file.name
                // クリック時の処理
                setOnClickListener {
                    // 拡張子を除いたファイル名を取得
                    val deckName = file.nameWithoutExtension.trim()

                    if (deckName.isBlank()) {
                        Toast.makeText(
                            requireContext(),
                            "ファイル名が不正です",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@setOnClickListener
                    }

//                    vm.deckExists(deckId) { exists ->
//
//                        // 既に同名のデッキが存在する場合は、確認ダイアログを表示
//                        if (exists) {
//                            // AlterDialog.Builder：確認ダイアログを組み立てるためのクラス
//                            AlertDialog.Builder(requireContext())
//                                .setTitle("デッキの置き換え")
//                                .setMessage("「${deckId}」は既に存在します。\n中身を置き換えますか？")
//                                .setPositiveButton("置き換える") { _, _ ->
//                                    importCsv(file, deckId)
//                                }
//                                .setNegativeButton("キャンセル", null)
//                                .show()
//                        // 同名のデッキが存在しない場合は、即座にImport
//                        } else {
//                            importCsv(file, deckId)
//                        }
//                    }

                    vm.deckExists(deckName) { exists ->

                        // 同名のデッキが存在する場合はImportしない（Roomで一意制約付き）
                        if (exists) {
                            Toast.makeText(
                                requireContext(),
                                "同じ名前のデッキが既に存在します",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@deckExists

                        // 同名のデッキが存在しない場合は、即座にImport
                        // TODO: 同じCSVを連打した場合、複数のImport処理が並行して実行される可能性がある（Roomのデッキ名一意制約によってガードはされるが）ので、処理中のボタン無効かや進捗表示など検討したい
                        } else {
                            importCsv(file, deckName)
                        }
                    }
                }
            }

            layout.addView(btn)
        }

        return layout
    }

    // CSVファイルの取り込み処理
    // 引数① file：読み込むCSVファイル
    // 引数② deckName：登録先のデッキ名
    // 引数③ onDome：処理完了後に実行したい関数（コールバック）
//    private fun importCsv(file: File, deckName: String, onDone: () -> Unit) {
//
//        vm.clearAll {
//            // ファイルを1行ずつ読み込む
//            file.forEachLine { line ->
//                // split()：指定した区切り文字で文字列を分割する
//                // TODO: 引用符の中にあるカンマも区切り文字として扱ってしまう
//                val parts = line.split(",")
//
//                // 分割した要素が3つ以上ある場合
//                if (parts.size >= 3) {
//                    val word = parts[1]
//                    val meaning = parts[2]
//
//                    // CSVから取り出した単語と意味を、WordViewModel経由でDB登録する
//                    vm.addWord(word, meaning, deckName)
//                }
//            }
//
//            // 引数① context：表示するためのContext
//            // 引数② text：表示メッセージ
//            // 引数③ duration：表示時間
//            Toast.makeText(
//                requireContext(),
//                "読み込み完了",
//                Toast.LENGTH_SHORT
//            ).show()
//
//            onDone()
//        }
//    }

    // CSVファイルの取り込み処理
    // 引数① file：読み込むCSVファイル
    // 引数② deckId：登録先のデッキ名
    private fun importCsv(file: File, deckName: String) {

        // FragmentのViewのライフサイクルに紐づいたコルーチンを起動（画面のViewが破棄されると、そのスコープのコルーチンはキャンセルされる）
        viewLifecycleOwner.lifecycleScope.launch {

            try {
                // CSVファイルの読み込みをバックグラウンドで実行
                // withContext()のブロックが終わるまで、呼び出し元のコルーチンは待機する
                val words = withContext(Dispatchers.IO) {

//                    // mapNotNull：リストの各要素を別の値へ変換し、nullになった要素は結果から除外する関数
//                    // 今回は、CSV内の1行をカンマで分けた要素が3つ未満の場合はnullとして除外
//                    file.readLines().mapNotNull { line ->
//                        // split()：指定した区切り文字で文字列を分割する
//                        // 引用符の中にあるカンマも区切り文字として扱ってしまう
//                        val parts = line.split(",")
//
//                        // 分割した要素が3つ以上ある場合
//                        if (parts.size >= 3) {
//                            // word, meaningでペアのリストを作成（Pair<String, String>）
//                            parts[1] to parts[2]
//                        } else {
//                            null
//                        }
//                    }

                    // 引用符の中にあるカンマを区切り文字として扱わないよう修正済み
                    CsvImporter.import(file)
                }

                // 有効な単語が1件もなければ取り込みを中止
                if (words.isEmpty()) {
                    Toast.makeText(
                        requireContext(),
                        "取り込める単語がありません",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@launch
                }

//                // 解析した単語をまとめて登録
//                vm.replaceDeck(
//                    deckId = deckId,
//                    words = words,
//
//                    onSuccess = {
//                        Toast.makeText(
//                            requireContext(),
//                            "読み込み完了",
//                            Toast.LENGTH_SHORT
//                        ).show()
//
//                        val fragment = QuizFragment().apply {
//                            arguments = Bundle().apply {
//                                putString("deckId", deckId)
//                            }
//                        }
//
//                        // Import完了でクイズ画面へ遷移
//                        parentFragmentManager.beginTransaction()
//                            .replace(R.id.fragment_container, fragment)
//                            .addToBackStack(null)
//                            .commit()
//                    },
//
//                    onError = {error ->
//                        Toast.makeText(
//                            requireContext(),
//                            "読み込み失敗：${error.message}",
//                            Toast.LENGTH_LONG
//                        ).show()
//                    }
//                )

                // 解析した単語をまとめて登録
                vm.createDeck(
                    name = deckName,
                    words = words,

                    onSuccess = {
                        Toast.makeText(
                            requireContext(),
                            "読み込み完了",
                            Toast.LENGTH_SHORT
                        ).show()
                    },

                    onError = { error ->
                        Toast.makeText(
                            requireContext(),
                            "読み込み失敗：${error.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )

            } catch (e: Exception) {
                Toast.makeText(
                    requireContext(),
                    "CSVの読み込みに失敗しました：${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}