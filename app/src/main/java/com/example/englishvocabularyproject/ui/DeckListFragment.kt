package com.example.englishvocabularyproject.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.englishvocabularyproject.R
import com.example.englishvocabularyproject.viewmodel.WordViewModel

class DeckListFragment : Fragment() {

    // by：プロパティ委譲。vmの値を取得する仕組みを、右側のオブジェクトに任せる
    // activityViewModels<WordViewModel>()：Activityを所有者としてViewModelを取得するための仕組み（Fragment間で同じViewModelインスタンスを共有できる）
    private val vm by activityViewModels<WordViewModel>()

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
        val layout = LinearLayout(requireContext()).apply {
            // 子Viewを縦方向に並べる
            orientation = LinearLayout.VERTICAL
            // LinearLayoutの内側の余白設定　TODO: px単位ではなくdp単位に変更したい
            setPadding(0, 60, 0, 0)
        }

        // Button(requireContext())：AndroidのボタンViewを生成
        val backButton = Button(requireContext()).apply {
            text = "戻る"
            setOnClickListener {
                // parentFragmentManager：このFragmentを管理しているFragmentManagerを取得するプロパティ（FragmentManager：Fragmentの追加・削除・置き換え、パックスタック管理などが可能）
                parentFragmentManager.popBackStack()
            }
        }

        // backButtonをLinearLayoutの子Viewとして追加
        layout.addView(backButton)

        // デッキ一覧を表示するView（Roomから取得したデッキ一覧の行を後で追加する）
        val deckContainer = LinearLayout(requireContext()).apply {
            // 子Viewを縦方向に並べる
            orientation = LinearLayout.VERTICAL
        }

        // deckContainerをLinearLayoutの子Viewとして追加
        layout.addView(deckContainer)

//        // TODO（対応済み）: 現在はCSVファイルからデッキ名を取得して一覧表示しているが、Roomから取得するよう変更する（Roomをデッキ管理の正式な情報源とする）
//        // requireContext()：Fragmentが関連付けられているContextを取得する関数
//        // filesDir：アプリ専用の内部ストレージにあるファイル保存用ディレクトリを表すFileオブジェクト
//        // listFiles()：指定したディレクトリ直下にあるファイルやサブディレクトリを、Fileオブジェクトの配列として取得する（Array<File>?）
//        // （続き）取得するオブジェクトは、必要に応じてファイルの内容を読み書きするためのオブジェクトであり、ファイルの中身そのものではない
//        // .?：セーフコール演算子。左辺がnullでなければ右辺実行、nullならnullを返す
//        // it：取得した配列のそれぞれのFileオブジェクト
//        val files = requireContext().filesDir.listFiles()
//            ?.filter { it.extension == "csv" }
//
//        // CSVファイル1件毎に処理
//        files?.forEach { file ->

        // Roomからデッキリストを取得（戻り値：List<DeckEntity>）
        // TODO: データ取得中にFragmentが破棄された場合でも、Activityに紐づくViewModelの処理が継続する可能性がある
        vm.loadAllDecks { decks ->

            deckContainer.removeAllViews()

            // DeckEntityのリストから1要素ずつ取り出して処理
            decks.forEach { deck ->

                val deckId = deck.deckId
                val deckName = deck.name

//            // nameWithoutExtension：ファイル名から拡張子を取り除いた文字列を取得するプロパティ
//            // ここで取得するCSVファイル名（拡張子なし）をdeckIdとし、Room操作に使用している
//            val deckId = file.nameWithoutExtension

                // デッキ1件分の行
                val row = LinearLayout(requireContext()).apply {
                    // 子Viewを横方向に並べる
                    orientation = LinearLayout.HORIZONTAL
                    // LinearLayoutの内側の余白設定　TODO: px単位ではなくdp単位に変更したい
                    setPadding(10, 10, 10, 10)
                }

                // デッキ選択ボタン
                // Button(requireContext())：AndroidのボタンViewを生成
                val openBtn = Button(requireContext()).apply {
                    text = deckName

                    // layoutParams：親レイアウトに対して、子Viewの幅・高さなどの配置条件を知らせるオブジェクト
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        // WRAP_CONTENT：内容に合わせる
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        // 同じLinearLayoutに配置された他の子Viewとの比率によって幅や高さを決める
                        // 今回は親がHORIZONTALなので、横方向の幅に作用する
                        // 削除ボタンの幅を確保したうえで、残りの幅を全て使用する
                        1f
                    )

                    setOnClickListener {
                        // WordListFragment()：WordListFragmentインスタンスを生成
                        val fragment = WordListFragment().apply {
                            arguments = Bundle().apply {
                                // キー：deckId、値：${deckId}
                                putInt("deckId", deckId)
                                putString("deckName", deckName)
                            }
                        }

                        // parentFragmentManager：このFragmentを管理しているFragmentManagerを取得するプロパティ（FragmentManager：Fragmentの追加・削除・置き換え、パックスタック管理などが可能）
                        // beginTransaction()：Fragmentの追加・削除・置き換えなどの操作をまとめるためのFragmentTransactionを作成する
                        parentFragmentManager.beginTransaction()
                            // 指定したコンテナ内の既存Fragmentを、新しいFragmentに置き換える操作を設定する
                            // android.R.id.content：Activityのコンテンツ領域に対応するID
                            .replace(R.id.fragment_container, fragment)
                            // このFragmentTransactionをバックスタックに追加（後でpopBackStack()を呼んだ際に、この DeckListFragment → WordListFragment への画面遷移を元に戻すことができる）
                            .addToBackStack(null)
                            // FragmentTransactionの実行を予約（呼び出しはFragmentManagerが適切なタイミングで行う）
                            .commit()
                    }
                }

                // CSV出力ボタン
                val exportBtn = Button(requireContext()).apply {

                    text = "CSV"

                    // layoutParams：親レイアウトに対して、子Viewの幅・高さなどの配置条件を知らせるオブジェクト
                    layoutParams = LinearLayout.LayoutParams(
                        // WRAP_CONTENT：内容に合わせる
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        // MATCH_PARENT：親のLinearLayoutが許す範囲で親に合わせる（親：row）
                        LinearLayout.LayoutParams.MATCH_PARENT
                    )

                    setOnClickListener {

                        vm.exportDeck(
                            deckId = deck.deckId,
                            deckName = deck.name,

                            onSuccess = { file ->
                                Toast.makeText(
                                    requireContext(),
                                    "エクスポート完了：${file.name}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },

                            onError = { error ->
                                Toast.makeText(
                                    requireContext(),
                                    "エクスポート失敗：${error.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        )
                    }
                }

                // 削除ボタン
                // ImageButton(requireContext())：画像を表示するボタンViewを生成
                val deleteBtn = ImageButton(requireContext()).apply {

                    // ImageButtonに表示する画像リソースを設定
                    // android.R.drawable.ic_menu_delete：Androidが提供する削除用の画像リソースを示すID（画像データそのものではなく、画像リソースを識別する整数ID）
                    setImageResource(android.R.drawable.ic_menu_delete)

                    // ImageButtonの背景を取り除く（テーマによってボタンらしい背景や押下時の表示が付く場合がある）
                    background = null

                    // layoutParams：親レイアウトに対して、子Viewの幅・高さなどの配置条件を知らせるオブジェクト
                    layoutParams = LinearLayout.LayoutParams(
                        // WRAP_CONTENT：内容に合わせる
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        // MATCH_PARENT：親のLinearLayoutが許す範囲で親に合わせる（親：row）
                        LinearLayout.LayoutParams.MATCH_PARENT
                    )

                    // 削除ボタン押下時の処理
                    setOnClickListener {

                        // AlterDialog：ユーザーに確認や選択を求めるためのダイアログ
                        // Builder：ダイアログ内容を段階的に設定するためのオブジェクト
                        AlertDialog.Builder(requireContext())
                            .setTitle("削除確認")
                            .setMessage("$deckName を削除しますか？")
                            // _：ラムダ式の引数を使用しない場合、_で受け取らずに無視できる（？）
                            .setPositiveButton("削除") { _, _ ->

//                                // 削除中の一時ファイル名を作成
//                                // 元のCSVファイル（file）と同じディレクトリに、別名のファイルを表すFileオブジェクトを作成
//                                val tempFile = java.io.File(
//                                    file.parentFile,
//                                    "${file.name}.deleting"
//                                )
//
//                                // 同名の一時ファイルが存在する場合は処理中止
//                                if (tempFile.exists()) {
//                                    Toast.makeText(
//                                        requireContext(),
//                                        "削除用の一時ファイルが残っています",
//                                        Toast.LENGTH_SHORT
//                                    ).show()
//
//                                    // 一時ファイル作成に失敗した場合は処理中止
//                                    // file.renameTo(xx)：元のファイルを指定した名前へ変更するメソッドであり、結果をBooleanで返す
//                                } else if (!file.renameTo(tempFile)) {
//                                    Toast.makeText(
//                                        requireContext(),
//                                        "ファイルを退避できませんでした",
//                                        Toast.LENGTH_SHORT
//                                    ).show()
//
//                                } else {
//                                    // CSVの退避に成功したらDB削除
//                                    vm.deleteDeck(
//                                        // 名前付き引数
//                                        deckId = deckId,
//
//                                        onDone = {
//                                            // Room削除成功後、一時ファイルを削除（Roomのデッキ削除はvm.deleteDeck内の処理repo.deleteDeck(deckId)で先に行われている）
//                                            val fileDeleted = tempFile.delete()
//
//                                            // 画面更新（削除したデッキ分を取り除く）
//                                            // 親ViewGroupであるlayoutから、子Viewであるrow（現在処理しているデッキ1件分）を取り除く
//                                            layout.removeView(row)
//
//                                            val message = if (fileDeleted) {
//                                                "削除しました"
//                                            } else {
//                                                "デッキを削除しましたが、一時ファイルが残っています"
//                                            }
//
//                                            // Toast：画面上に短時間だけ表示されるメッセージ
//                                            Toast.makeText(
//                                                requireContext(),
//                                                message,
//                                                Toast.LENGTH_SHORT // 短時間表示
//                                            ).show()
//                                        },
//
//                                        onError = {
//                                            // Room削除失敗時は、元のCSV名に戻す
//                                            val restored = tempFile.renameTo(file)
//
//                                            val message = if (restored) {
//                                                "削除に失敗しました"
//                                            } else {
//                                                "削除に失敗し、CSVの復元も失敗しました"
//                                            }
//
//                                            // Toast：画面上に短時間だけ表示されるメッセージ
//                                            Toast.makeText(
//                                                requireContext(),
//                                                message,
//                                                Toast.LENGTH_SHORT
//                                            ).show()
//                                        }
//                                    )
//                                }

                                // Roomのデータ一元管理に変更したことにより、以下内容のsetPositiveButton押下時処理に変更
                                vm.deleteDeck(
                                    deckId = deckId,

                                    onDone = {
                                        // 画面更新（削除したデッキ分を取り除く）
                                        // 親ViewGroupであるdeckContainerから、子Viewであるrow（現在処理しているデッキ1件分）を取り除く
                                        deckContainer.removeView(row)

                                        Toast.makeText(
                                            requireContext(),
                                            "削除しました",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },

                                    onError = {
                                        Toast.makeText(
                                            requireContext(),
                                            "削除に失敗しました",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }

                                )
                            }
                            // 第２引数null：独自のクリックリスナーを指定しない（標準的なAlertDialogでは、キャンセルボタン押下でダイアログが閉じる）
                            .setNegativeButton("キャンセル", null)
                            .show()
                    }
                }

                // View.post：渡された処理を、そのViewに関連するUIスレッドのメッセージキューへ登録するメソッド
                // row.post：デッキボタンの高さと削除ボタンの高さを同一にする処理を、Viewのメッセージキューに登録（後でUIスレッドで実行）
                // TODO: レイアウトの計測タイミングによっては期待した高さにならない場合がある（？）　また、MATCH_PARENTなどのレイアウト指定をする方がわかりやすい
                row.post {
                    // layoutParams.height：親レイアウトに伝える高さ
                    // openBtn.height：Viewの現在の高さをピクセル単位で取得するプロパティ
                    deleteBtn.layoutParams.height = openBtn.height
                    exportBtn.layoutParams.height = openBtn.height
                    // Viewのレイアウトを再計算するよう要求するメソッド
                    deleteBtn.requestLayout()
                    exportBtn.requestLayout()
                }

                // 横方向のLinearLayoutであるrowに、子Viewを追加
                row.addView(openBtn)
                row.addView(exportBtn)
                row.addView(deleteBtn)

                // 画面全体のViewに、デッキ1件分の子Viewを追加
                layout.addView(row)
//        }
            }
        }
        return layout
    }
}