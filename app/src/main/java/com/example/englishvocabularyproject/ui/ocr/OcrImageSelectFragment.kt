package com.example.englishvocabularyproject.ui.ocr

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.englishvocabularyproject.data.ocr.OcrRecognizer
import com.example.englishvocabularyproject.viewmodel.OcrViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OcrImageSelectFragment : Fragment() {

    // Activityに紐づくOcrViewModelを取得
    private val ocrViewModel: OcrViewModel by activityViewModels()

    // 選択した画像のURI
    private var selectedImageUri: Uri? = null

    // インスタンス生成
    private val ocrRecognizer = OcrRecognizer()

    // 選択した画像を表示
    private var imagePreview: ImageView? = null

    // OCR結果を表示
    private var resultTextView: TextView? = null

    // OCR実行ボタン
    private var recognizeButton: Button? = null

    private var selectImageButton: Button? = null

    private var classificationButton: Button? = null

    // registerForActivityResult()：別画面で実行した操作の結果を受け取るための仕組み（今回は、Androidの画像選択画面から画像のURIを受け取る）
    private val imagePicker = registerForActivityResult(
        // ActivityResultContracts.GetContent()：端末内のコンテンツを選択するための契約を指定（？）
        // 今回は「imagePicker.launch("image/*")」として呼び出し、画像形式のファイルを対象にする
        ActivityResultContracts.GetContent()
        // uri ->：ユーザーが画像を選択した結果、URIが渡される
    ) { uri ->

        // キャンセル時は現在の画像を維持する
        if (uri != null) {

            // 選択した画像のuriを変数に格納
            selectedImageUri = uri

            // 画像変更時は以前のOCR結果を無効化
            classificationButton?.isEnabled = false

            // ViewModelに画像Uriを保存
            ocrViewModel.setImageUri(uri)

            // 選択した画像をImageViewに表示
            // imagePreviewがnullでない場合にsetImageURI()を実行
            imagePreview?.setImageURI(uri)

            // isEnabled：ボタン押下の可不可
            // 画像が選択されている場合はOCR実行ボタン押下可能とする
            recognizeButton?.isEnabled = true

            // OCR実行前にOCR実行結果を空にする
            resultTextView?.text = ""

        }
    }

    // 引数① inflater：XMLレイアウトからViewを生成するためのオブジェクト。今回は未使用
    // 引数② container：FragmentのViewを配置する親ViewGroup
    // 引数③ savedInstanceState：保存されていた状態（以前の状態を復元するために使用するが、今回は未使用）
    override fun onCreateView(
        inflater: android.view.LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        // Fragmentが紐づいているContextを取得
        val context = requireContext()

        // LinearLayout：子Viewを縦または横方向に並べるレイアウト
        val root = LinearLayout(context).apply {
            // 子Viewを縦方向に並べる
            orientation = LinearLayout.VERTICAL
            // TODO: pxではなくdpにする？
            setPadding(32, 32, 32, 32)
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

        val selectButton = Button(context).apply {
            text = "画像を選択"
            setOnClickListener {
                // 画像ファイル選択、URI格納、OCR実行ボタンを押下可能状態へ変更
                imagePicker.launch("image/*")
            }
        }

        val preview = ImageView(context).apply {

            layoutParams = LinearLayout.LayoutParams(
                // MATCH_PARENT：親の幅いっぱい
                ViewGroup.LayoutParams.MATCH_PARENT,
                // TODO: pxではなくdpにする？
                500
            )

            // FIT_CENTER：画像の縦横比を維持したまま、ImageViewに収まるように表示する
            scaleType = ImageView.ScaleType.FIT_CENTER
        }

        // OCR実行ボタン
        val ocrButton = Button(context).apply {
            text = "OCR実行"

            // 初期状態：ボタン押下不可
            // imagePicker()処理内で画像選択によってtrueに変更する
            isEnabled = false

            setOnClickListener {

                // 選択した画像のURI
                val uri = selectedImageUri

                if (uri == null) {

                    Toast.makeText(
                        requireContext(),
                        "画像を選択してください",
                        Toast.LENGTH_SHORT
                    ).show()

                    return@setOnClickListener
                }

                // OCRの実行処理
                recognizeText(uri)
            }
        }

        val resultLabel = TextView(context).apply {
            text = "OCR認識結果"

            textSize = 18f
        }

        // OCR実行結果表示領域
        val resultView = TextView(context).apply {
            textSize = 16f
        }

        // OCR分類画面へ遷移
        val nextButton = Button(context).apply {

            text = "OCR分類画面へ進む"

            // OCR実行前は押下不可
            isEnabled = false

            // ボタン押下時の処理
            setOnClickListener {
                parentFragmentManager.beginTransaction()
                    // 現在のFragmentをOCR分類画面へ置き換える
                    .replace(
                        com.example.englishvocabularyproject.R.id.fragment_container,
                        OcrClassificationFragment()
                    )
                    // 戻るボタンでOCR画像選択画面へ戻る
                    .addToBackStack(null)
                    .commit()
            }
        }

        root.addView(backButton)
        root.addView(selectButton)
        root.addView(preview)
        root.addView(ocrButton)
        root.addView(resultLabel)
        root.addView(resultView)
        root.addView(nextButton)

        imagePreview = preview
        recognizeButton = ocrButton
        resultTextView = resultView
        selectImageButton = selectButton
        classificationButton = nextButton

        // >>>ViewModelから画像とOCR結果を復元【復】
        // 【復】ViewModelから画像Uriを取得
        selectedImageUri = ocrViewModel.imageUri.value

        // 【復】取得したUriの画像をプレビューに表示
        imagePreview?.setImageURI(selectedImageUri)

        // 【復】ViewModel保存画像が存在する場合のみOCR実行ボタンを押下可能にする
        recognizeButton?.isEnabled = selectedImageUri != null

        // 【復】ViewModelからOCR結果を取得
        // orEmpty()：取得結果がnullの場合に空のリストを返す（まだOCRを実行していない状態でも安全に扱うため）
        val savedItems = ocrViewModel.textItems.value.orEmpty()

        // 【復】保存済みのOCR結果がある場合、分類画面へ進める
        classificationButton?.isEnabled = savedItems.isNotEmpty()

        // 【復】取得OCR結果を表示（あれば）
        if (savedItems.isNotEmpty()) {
            // リストの要素を、改行を挟んで1つの文字列にまとめる
            resultTextView?.text = savedItems.joinToString("\n") {
                it.text
            }
        }
        // <<<ViewModelから画像とOCR結果を復元【復】

        return ScrollView(context).apply {
            addView(root)
        }
    }

    // OCR実行処理
    private fun recognizeText(uri: Uri) {

        // OCR実行中は再押下不可
        recognizeButton?.isEnabled = false

        // OCR実行中は別の画像を選択不可
        selectImageButton?.isEnabled = false

        // OCR結果表示領域に「認識中...」文字列表示
        resultTextView?.text = "認識中..."

        // FragmentのViewのライフサイクルに紐づくコルーチンを開始
        // （続き）→実行中に画面を離れてViewが破棄された場合、本スコープのコルーチンはキャンセルされる
        viewLifecycleOwner.lifecycleScope.launch {

            try {

                // ファイル読み込みなどのI/O処理に適したバックグラウンドスレッドで実行
                // 戻り値List<OcrTextItem>（OCR認識結果のリスト）をitemsに格納
                val items = withContext(Dispatchers.IO) {

                    // OCR実行、戻り値List<OcrTextItem>（認識結果リスト）を取得
                    // 内部でawait()によって非同期Taskの処理完了を待つ
                    ocrRecognizer.recognize(
                        requireContext().applicationContext,
                        uri
                    )
                }

                // COR認識結果をocrViewModelに保存
                ocrViewModel.setTextItems(items)

                // OCR認識結果がある場合は分類画面へ進める
                classificationButton?.isEnabled = items.isNotEmpty()

                // リストの要素を、改行を挟んで1つの文字列にまとめる
                val result = items.joinToString("\n") {
                    it.text
                }

                // ifEmpty：文字列が空の場合に変わりの文字を返す関数
                // 取得結果が空だった場合、結果表示領域に「文字を認識できませんでした」を表示
                resultTextView?.text = result.ifEmpty {
                    "文字を認識できませんでした"
                }

            // コルーチンがキャンセルされたことを表す例外
            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                resultTextView?.text = "OCRエラー：${e.message}"

            } finally {
                // OCR実行ボタンの押下可・不可状態を変更（画像選択されている場合：押下可能、選択されていない場合：押下不可能）
                // （OCR実行中は押下不可にしているため、OCR処理終了時に状態を更新する）
                recognizeButton?.isEnabled = selectedImageUri != null

                // 画像選択ボタンの押下可・不可状態を変更（OCR実行中は押下不可にしているため）
                selectImageButton?.isEnabled = true
            }
        }
    }

    // Fragmentは画面が破棄されてもインスタンスが残る場合があるため、本処理内でViewへの参照を解除する（？）
    override fun onDestroyView() {
        super.onDestroyView()

        imagePreview = null
        resultTextView = null
        recognizeButton = null
        selectImageButton = null
        classificationButton = null
    }
}