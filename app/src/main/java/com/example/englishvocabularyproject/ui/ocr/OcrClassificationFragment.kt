package com.example.englishvocabularyproject.ui.ocr

import android.graphics.Matrix
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.englishvocabularyproject.viewmodel.OcrViewModel
import com.example.englishvocabularyproject.data.ocr.model.TextCategory
import com.example.englishvocabularyproject.data.ocr.OcrGroupBuilder
import android.widget.Toast

class OcrClassificationFragment : Fragment() {

    // Activityに紐づくOcrViewModelを取得
    private val ocrViewModel: OcrViewModel by activityViewModels()

    // 現在の画面の操作モード
    private var operationMode = OcrOperationMode.CLASSIFICATION

    // 引数① inflater：XMLレイアウトからViewを生成するためのオブジェクト。今回は未使用
    // 引数② container：FragmentのViewを配置する親ViewGroup
    // 引数③ savedInstanceState：保存されていた状態（以前の状態を復元するために使用するが、今回は未使用）
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        // Fragmentが紐づいているContextを取得
        val context = requireContext()

        // 登録内容確認画面から戻ってきた場合にペアリングモードから再開する方が良いため、下記コードをコメントアウト
//        // 画面生成時は分類モードから開始
//        operationMode = OcrOperationMode.CLASSIFICATION

        // LinearLayout：子Viewを縦または横方向に並べるレイアウト
        val root = LinearLayout(context).apply {
            // 子Viewを縦方向に並べる
            orientation = LinearLayout.VERTICAL
            // TODO: pxではなくdpにする？
            setPadding(32, 32, 32, 32)
        }

        // 画面タイトル
        val title = TextView(context).apply {
            text = "OCR分類画面"
            textSize = 20f
        }

        // 画像とOCR枠を重ねるためのレイアウト
        // FrameLayout：複数のViewを同じ領域に重ねて配置できるレイアウト
        val imageContainer = FrameLayout(context).apply {

            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                // weight：残りの縦方向のスペースの配分を指定（1f：余白を全部使う）
                1f
            )
        }

        // 元画像を表示するImageView
        // ImageView：画像を表示するためのView
        val imageView = ImageView(context).apply {

            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )

            // FIT_CENTER：画像の縦横比を維持したままViewの領域に収まるように拡大・縮小する
            scaleType = ImageView.ScaleType.FIT_CENTER
        }

        // OCRの認識枠を描画するView
        val overlayView = OcrOverlayView(context).apply {

            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // 画像とOCR枠を同じ領域に重ねる（後から追加したViewが手前に描画される）
        imageContainer.addView(imageView)
        imageContainer.addView(overlayView)

        // ViewModelから画像URIを取得
        val imageUri = ocrViewModel.imageUri.value

        // 画像を表示
        if (imageUri != null) {
            imageView.setImageURI(imageUri)
        }

        // ViewModelからOCR結果を取得
        val items = ocrViewModel.textItems.value.orEmpty()

        // OCR結果をOverlayViewへ設定
        overlayView.setTextItems(items)

        // ImageViewのレイアウト確定後に座標変換情報を取得
        // AndroidのViewは、生成した瞬間に画面上のサイズや位置が全て確定しているわけではないため、レイアウトが確定してから座標返還情報の取得を行うようにしている
        // addOnLayoutChangeListener()：Viewのレイアウトが変更されたときに呼び出される処理を登録するメソッド
        // 引数たくさん：本Listenerは引数を9つ受け取るが、使用しないものは「_」で受け取っている（viewも現状無くてもかまわない）
        imageView.addOnLayoutChangeListener {
                view, _, _, _, _, _, _, _, _ ->

            val drawable = imageView.drawable

            if (drawable != null) {

                // ImageViewの画像表示時の座標変換情報を取得（例：画像を0.3倍に縮小する変換情報）
                // Matrix()：Matrixの内容をコピーした新しいMatrixを生成
                val matrix = Matrix(imageView.imageMatrix)

                // ImageViewの内部余白も考慮（paddingLeftとpaddingTopは整数であるため、toFloat()によって浮動小数点数に変換する）
                // postTranslate()：Matrixに平行移動の変換を追加するメソッド
                matrix.postTranslate(
                    imageView.paddingLeft.toFloat(),
                    imageView.paddingTop.toFloat()
                )

                // 取得した座標変換情報をOverlayViewに渡す
                overlayView.setImageMatrix(matrix)
            }
        }

        // 分類ボタンを横方向に並べるレイアウト
        // LinearLayout：子Viewを縦または横方向に並べるレイアウト
        val classificationButtonLayout = LinearLayout(context).apply {

            // 子Viewを横方向に並べる
            orientation = LinearLayout.HORIZONTAL
        }

        // 選択した文字を英単語として分類するボタン
        val wordButton = Button(context).apply {

            text = "英単語（赤）"

            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                // weight：残りの横方向のスペースの配分を指定（1f：余白を全部使う）
                1f
            )

            setOnClickListener {

                classifySelectedItems(
                    overlayView,
                    TextCategory.WORD
                )
            }
        }

        // 選択した文字を日本語訳として分類するボタン
        val meaningButton = Button(context).apply {

            text = "日本語訳（青）"

            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                // weight：残りの横方向のスペースの配分を指定（1f：余白を全部使う）
                1f
            )

            setOnClickListener {

                classifySelectedItems(
                    overlayView,
                    TextCategory.MEANING
                )
            }
        }

        // 選択した文字の分類を解除するボタン
        val unassignedButton = Button(context).apply {

            text = "分類解除"

            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                // weight：残りの横方向のスペースの配分を指定（1f：余白を全部使う）
                1f
            )

            setOnClickListener {

                classifySelectedItems(
                    overlayView,
                    TextCategory.UNASSIGNED
                )
            }
        }

        classificationButtonLayout.addView(wordButton)
        classificationButtonLayout.addView(meaningButton)
        classificationButtonLayout.addView(unassignedButton)

        // ペアリング用ボタンを横方向に並べるレイアウト
        val pairingButtonLayout = LinearLayout(context).apply {

            orientation = LinearLayout.HORIZONTAL

            // 初期状態では非表示
            // GONE：領域も無く非表示
            visibility = View.GONE
        }

        // 選択したグループのペアを確定するボタン
        val confirmPairButton = Button(context).apply {

            text = "ペア確定"

            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )

            // 初期状態ではグループが未選択であるため無効とする
            isEnabled = false
        }

        // 確定済みのペアを解除するボタン
        val removePairButton = Button(context).apply {

            text = "ペア解除"

            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )

            // 初期状態では確定済みペアが未選択であるため無効とする
            isEnabled = false
        }

        // ペアリング用ボタンをレイアウトに配置
        pairingButtonLayout.addView(confirmPairButton)
        pairingButtonLayout.addView(removePairButton)

        // 選択中のグループの内容を表示するTextView
        val selectedGroupTextView = TextView(context).apply {

            text = "英語：未選択\n日本語訳：未選択"

            textSize = 16f

            // 分類モードでは非表示
            visibility = View.GONE
        }

        // 確定済みペアの件数を表示するTextView
        val pairCountTextView = TextView(context).apply {

            text = "確定済みペア：0件"

            textSize = 16f

            // 分類モードでは非表示
            visibility = View.GONE
        }

        // OCR要素からグループを生成するためのインスタンス
        val groupBuilder = OcrGroupBuilder()

        // グループ選択状態の変更通知を受け取る（処理をOverlayViewのonGroupSelectionChangedに保存）
        overlayView.setOnGroupSelectionChangedListener {
                wordGroupId, meaningGroupId ->

            // 現在のOCR認識結果を取得
            val currentItems =
                ocrViewModel.textItems.value.orEmpty()

            // OCR要素からグループを生成
            val groups = groupBuilder.build(currentItems)

            // 選択された英語グループを取得
            // find()：条件を満たす最初の要素を返す（無ければnullを返す）（グループIDは一意なのでこれでOK）
            val wordGroup = groups.find {

                it.groupId == wordGroupId
            }

            // 選択された日本語訳グループを取得
            val meaningGroup = groups.find {

                it.groupId == meaningGroupId
            }

            // 英語グループの文字列を取得
            // 「?:」：nullなら"未選択"
            val wordText =
                wordGroup?.text ?: "未選択"

            // 日本語訳グループの文字列を取得
            // 「?:」：nullなら"未選択"
            val meaningText =
                meaningGroup?.text ?: "未選択"

            // 選択内容を画面に表示
            selectedGroupTextView.text = "英語：$wordText\n日本語訳：$meaningText"

            // 選択中の確定済みペアIDを取得
            val selectedPairId =
                overlayView.getSelectedPairId()

            // ペア確定ボタンを押下可能にするか判定
            confirmPairButton.isEnabled =
                wordGroupId != null &&
                        meaningGroupId != null &&
                        selectedPairId == null

            // ペア解除ボタンを押下可能にするか判定
            removePairButton.isEnabled =
                selectedPairId != null
        }

        // ペア確定ボタンの押下処理
        confirmPairButton.setOnClickListener {

            // 選択中の英語グループIDを取得
            val wordGroupId =
                overlayView.getSelectedWordGroupId()

            // 選択中の日本語訳グループIDを取得
            val meaningGroupId =
                overlayView.getSelectedMeaningGroupId()

            // どちらか一方が選択されていない場合は処理しない
            if (
                wordGroupId == null ||
                meaningGroupId == null
            ) {

                return@setOnClickListener
            }

            // ViewModelでペアを生成
            val success = ocrViewModel.createPair(
                wordGroupId,
                meaningGroupId
            )

            // ペアの生成結果に応じて処理
            if (success) {

                // 選択状態を解除
                overlayView.clearGroupSelection()

                Toast.makeText(
                    context,
                    "ペアを確定しました",
                    Toast.LENGTH_SHORT
                ).show()

            } else {

                Toast.makeText(
                    context,
                    "ペアを確定できませんでした",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        // ペア解除ボタンの押下処理
        removePairButton.setOnClickListener {

            // 選択中の確定済みペアIDを取得
            val pairId =
                overlayView.getSelectedPairId()

            // 確定済みペアが選択されていない場合は処理しない
            if (pairId == null) {

                return@setOnClickListener
            }

            // ViewModelで指定されたペアを解除
            val success = ocrViewModel.removePair(pairId)

            // ペアの解除結果に応じて処理
            if (success) {

                // 選択状態を解除
                overlayView.clearGroupSelection()

                Toast.makeText(
                    context,
                    "ペアを解除しました",
                    Toast.LENGTH_SHORT
                ).show()

            } else {

                Toast.makeText(
                    context,
                    "ペアを解除できませんでした",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        // 登録候補の確認画面へ進むボタン
        val reviewButton = Button(context).apply {

            text = "登録内容を確認する"

            // 初期状態は分類モードのため非表示
            visibility = View.GONE

            // 初期状態では確定済みペアが未確認のため無効
            isEnabled = false

            setOnClickListener {

                // 登録候補を準備
                val success = ocrViewModel.prepareReviewWordPairs()

                // 登録候補の準備に失敗した場合
                if (!success) {

                    Toast.makeText(
                        context,
                        "登録候補を生成できませんでした。" +
                                "ペア情報を確認してください。",
                        Toast.LENGTH_LONG
                    ).show()

                    return@setOnClickListener
                }

                // 登録候補の確認画面へ遷移
                parentFragmentManager
                    .beginTransaction()
                    .replace(
                        com.example.englishvocabularyproject.R.id.fragment_container,
                        OcrReviewFragment()
                    )
                    .addToBackStack(null)
                    .commit()
            }
        }

        // 操作モードを切り替えるボタン
        val modeSwitchButton = Button(context).apply {

            text = "ペアリングモードへ"

            setOnClickListener {

                // 現在の操作モードに応じて切り替え先を決定
                operationMode = when (operationMode) {

                    OcrOperationMode.CLASSIFICATION ->
                        OcrOperationMode.PAIRING

                    OcrOperationMode.PAIRING ->
                        OcrOperationMode.CLASSIFICATION
                }

                // OverlayViewの操作モードを更新（Fragment側での決定をOverlayViewにも反映させる）
                overlayView.setOperationMode(operationMode)

                // 操作モードに応じて画面の表示状態を変更
                when (operationMode) {

                    // 分類モードの場合
                    OcrOperationMode.CLASSIFICATION -> {

                        // 画面タイトルを変更
                        title.text = "OCR分類画面"

                        // モード切り替えボタンの文字列を変更
                        text = "ペアリングモードへ"

                        // 分類ボタン表示
                        classificationButtonLayout.visibility =
                            View.VISIBLE

                        // ペアリングボタン非表示
                        pairingButtonLayout.visibility =
                            View.GONE

                        // グループの選択内容非表示
                        selectedGroupTextView.visibility =
                            View.GONE

                        // 確定済みペアの件数を非表示
                        pairCountTextView.visibility =
                            View.GONE

                        // 登録内容の確認ボタン非表示
                        reviewButton.visibility =
                            View.GONE
                    }

                    // ペアリングモードの場合
                    OcrOperationMode.PAIRING -> {

                        // 画面タイトルを変更
                        title.text = "OCRペアリング画面"

                        // モード切り替えボタンの文字列を変更
                        text = "分類モードへ"

                        // 分類ボタン非表示
                        classificationButtonLayout.visibility =
                            View.GONE

                        // ペアリングボタン表示
                        pairingButtonLayout.visibility =
                            View.VISIBLE

                        // グループの選択内容を表示
                        selectedGroupTextView.visibility =
                            View.VISIBLE

                        // 確定済みペアの件数を表示
                        pairCountTextView.visibility =
                            View.VISIBLE

                        // 登録内容の確認ボタンを表示
                        reviewButton.visibility =
                            View.VISIBLE
                    }
                }
            }
        }

        // Viewの再生成時に以前の操作モードを反映する
        if (operationMode == OcrOperationMode.PAIRING) {

            // OverlayViewの操作モードを更新する
            overlayView.setOperationMode(operationMode)

            // 画面タイトルを更新する
            title.text = "OCRペアリング画面"

            // モード切り替えボタンの文字列を更新
            modeSwitchButton.text = "分類モードへ"

            // 分類ボタン非表示
            classificationButtonLayout.visibility = View.GONE

            // ペアリングボタン表示
            pairingButtonLayout.visibility = View.VISIBLE

            // 選択中のグループ情報を表示
            selectedGroupTextView.visibility = View.VISIBLE

            // 確定済みペア数を表示
            pairCountTextView.visibility = View.VISIBLE

            // 登録内容の確認ボタン表示
            reviewButton.visibility = View.VISIBLE
        }

        // 前の画面へ戻るボタン
        val backButton = Button(context).apply {

            text = "前の画面に戻る"

            setOnClickListener {
                parentFragmentManager.popBackStack()
            }
        }

        root.addView(title)
        root.addView(modeSwitchButton)
        root.addView(imageContainer)
        root.addView(classificationButtonLayout)
        root.addView(pairCountTextView)
        root.addView(selectedGroupTextView)
        root.addView(pairingButtonLayout)
        root.addView(reviewButton)
        root.addView(backButton)

        // 確定済みペア情報の変更を監視
        // viewLifecycleOwner：Viewのライフサイクルに紐づけ。今回監視処理で更新する対象はViewなので、FragmentではなくViewの方に紐づける
        ocrViewModel.groupPairs.observe(viewLifecycleOwner) { pairs ->

            // OverlayViewへ最新のペア情報を設定
            overlayView.setGroupPairs(pairs)

            // 確定済みペアの件数を更新
            pairCountTextView.text =
                "確定済みペア：${pairs.size}件"

            // 確定済みペアが存在する場合のみ、登録内容の確認ボタンを有効にする
            reviewButton.isEnabled = pairs.isNotEmpty()
        }

        return root
    }

    // 選択されたOCR文字の分類状態を更新する
    // 引数① overlayView：選択状態を保持しているOcrOverlayView
    // 引数② category：設定したい分類状態
    private fun classifySelectedItems(
        overlayView: OcrOverlayView,
        category: TextCategory
    ) {

        // 選択されているOCR文字のID一覧を取得
        val selectedIds = overlayView.getSelectedItemIds()

        // 選択されている文字がない場合は処理しない
        if (selectedIds.isEmpty()) {
            return
        }

//        // 選択された文字の分類状態をViewModelで更新
//        for (itemId in selectedIds) {
//
//            ocrViewModel.updateCategory(
//                itemId,
//                category
//            )
//        }

        // 選択されたOCR文字を1グループ（1センテンス）として分類
        ocrViewModel.updateCategory(
            selectedIds,
            category
        )

        // 更新後のOCR結果を取得
        val updatedItems = ocrViewModel.textItems.value.orEmpty()

        // OverLayViewに更新後のOCR結果を設定
        // （setTextItems()内部でinvalidate()が呼ばれ再描画される）
        overlayView.setTextItems(updatedItems)

        // 未分類の選択状態（緑色）を解除
        overlayView.clearSelection()
    }
}