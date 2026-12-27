package com.example.englishvocabularyproject.ui.ocr

import android.R
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.englishvocabularyproject.data.ocr.model.OcrWordPair
import com.example.englishvocabularyproject.viewmodel.OcrViewModel
import android.app.AlertDialog
import android.text.InputType
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.example.englishvocabularyproject.data.DeckEntity
import com.example.englishvocabularyproject.viewmodel.WordViewModel
import androidx.fragment.app.FragmentManager

class OcrReviewFragment : Fragment() {

    // Activityに紐づくOcrViewModelを取得
    private val ocrViewModel: OcrViewModel by activityViewModels()

    // デッキ・単語情報を管理するViewModel
    private val wordViewModel: WordViewModel by activityViewModels()

    // デッキ一覧の取得中であるかを保持
    private var isLoadingDecks = false

    // 表示中の登録先選択ダイアログを保持
    private var registrationDialog: AlertDialog? = null

    // 登録成功後の画面遷移を開始したか保持
    private var isFinishingRegistration = false

    // 引数① inflater：XMLレイアウトからViewを生成するためのオブジェクト。今回は未使用
    // 引数② container：FragmentのViewを配置する親ViewGroup
    // 引数③ savedInstanceState：保存されていた状態（以前の状態を復元するために使用するが、今回は未使用）
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        val context = requireContext()

        // 画面全体のレイアウト
        // LinearLayout：子Viewを縦または横に並べるレイアウト
        val root = LinearLayout(context).apply {

            // 子Viewを縦に並べる
            orientation = LinearLayout.VERTICAL

            setPadding(32, 32, 32, 32)

            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // 画面タイトル
        val title = TextView(context).apply {

            text = "OCR取り込みの確認"

            textSize = 20f
        }

        // 登録候補の件数を表示するTextView
        val pairCountTextView = TextView(context).apply {

            text = "登録候補：0件"

            textSize = 16f
        }

        // 登録候補をスクロール表示するためのScrollView
        val scrollView = ScrollView(context).apply {

            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                // 残りの高さを割り当て
                1f
            )
        }

        // 登録候補を縦方向に並べるレイアウト
        val pairListLayout = LinearLayout(context).apply {

            orientation = LinearLayout.VERTICAL

            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        // ScrollViewに登録候補一覧を配置する
        // ScrollViewは直接的に持てる子Viewは1つのみであるため、pairListLayoutを配置することで複数の登録候補を並べるようにする
        scrollView.addView(pairListLayout)

        // 登録ボタン
        val registerButton = Button(context).apply {

            text = "登録する"

            // 初期状態では登録ボタン無効
            isEnabled = false

            // 登録ボタン押下時の処理
            setOnClickListener {
                showRegistrationDestinationDialog()
            }
        }

        // ペアリング画面へ戻るボタン
        val backButton = Button(context).apply {

            text = "ペアリング画面へ戻る"

            setOnClickListener {

                // 変更状態を確認してからペアリング画面へ戻る
                requestBackToPairing()
            }
        }

        // 画面全体に各Viewを配置
        root.addView(title)
        root.addView(pairCountTextView)
        root.addView(scrollView)
        root.addView(registerButton)
        root.addView(backButton)

        // 登録候補の変更を監視
        ocrViewModel.reviewWordPairs.observe(
            viewLifecycleOwner
        ) { pairs ->

            // 登録候補の件数を更新
            pairCountTextView.text =
                "登録候補：${pairs.size}件"

            // 登録候補の一覧を更新
            renderWordPairs(
                pairListLayout,
                pairs
            )

            // 登録候補が1件以上存在する場合、登録ボタンを活性化
            registerButton.isEnabled =
                pairs.isNotEmpty() && canOperateReview()
        }

        // 登録処理の状態を監視
        ocrViewModel.registrationState.observe(
            viewLifecycleOwner
        ) { state ->

            // 現在の登録候補を取得
            val pairs =
                ocrViewModel.reviewWordPairs.value.orEmpty()

            // 登録操作が可能であるか確認
            val canOperate = canOperateReview()

            // 登録ボタンの操作可否を更新
            registerButton.isEnabled =
                canOperate && pairs.isNotEmpty()

            // 登録ボタンの表示内容を更新
            registerButton.text = when (state) {

                OcrRegistrationState.IDLE ->
                    "登録する"

                OcrRegistrationState.REGISTERING ->
                    "登録処理中..."

                OcrRegistrationState.SUCCESS ->
                    "登録済み"
            }

            // 登録処理中は戻る操作を無効化
            backButton.isEnabled = canOperate

            // 登録候補の一覧を再描画
            renderWordPairs(
                pairListLayout,
                pairs
            )

            // 登録が正常に完了した場合
            if (state == OcrRegistrationState.SUCCESS) {

                // 登録成功後の完了処理を実行
                finishRegistration()
            }
        }

        // Android標準の戻る操作実行時の処理を独自に登録（変更状態を確認してからペアリング画面へ戻る）
        requireActivity().onBackPressedDispatcher.addCallback(

            // Viewのライフサイクルに紐づけ（この画面から移動した場合は、独自に登録した処理も破棄する）
            viewLifecycleOwner,

            // OnBackPressedCallbackを継承したクラスのインスタンスをその場で生成
            // コンストラクタに渡すtrueは、コールバックが有効であることを示す
            object : OnBackPressedCallback(true) {

                // handleOnBackPressed()：戻る操作呼び出し時に実行される関数
                override fun handleOnBackPressed() {

                    // 変更状態を確認してからペアリング画面へ戻る
                    requestBackToPairing()
                }
            }
        )

        return root
    }

    // 画面がユーザー操作可能な状態になった際の処理
    override fun onResume() {

        // 親クラスのonResume()を呼び出す
        super.onResume()

        // ViewのLifecycleがRESUMEDになった後に実行
        view?.post {

            // 登録成功後の完了処理を実行
            finishRegistration()
        }
    }

    // 登録候補の操作が可能であるか確認する
    private fun canOperateReview(): Boolean {

        return !isFinishingRegistration && ocrViewModel.registrationState.value ==
                OcrRegistrationState.IDLE
    }

    // 登録候補の一覧を描画する
    // 引数① pairListLayout：複数の登録候補を乗せる先であるレイアウト（ScrollViewに乗せるレイアウト）
    // 引数② pairs：登録候補リスト
    private fun renderWordPairs(
        pairListLayout: LinearLayout,
        pairs: List<OcrWordPair>
    ) {

        // 既存の表示内容をすべて削除（あくまでViewの削除であり、ViewModelに保持しているデータは関係ない）
        pairListLayout.removeAllViews()

        // 登録候補ごとに表示用Viewを生成
        for (pair in pairs) {

            val pairView = createPairView(
                // Viewが保持しているContextを利用（LinearLayoutから取得できる）
                pairListLayout.context,
                pair
            )

            // 生成したViewを一覧へ追加
            pairListLayout.addView(pairView)
        }
    }

    // 1件分の登録候補を表示するViewを生成する
    private fun createPairView(
        context: Context,
        pair: OcrWordPair
    ): LinearLayout {

        // 1件の登録候補を囲むレイアウト
        val pairLayout = LinearLayout(context).apply {

            // 子Viewを縦に並べる
            orientation = LinearLayout.VERTICAL

            setPadding(24, 24, 24, 24)

            // レイアウトのサイズと外側の余白を設定
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {

                bottomMargin = 16
            }

            // 登録候補を囲む枠線を設定
            background = GradientDrawable().apply {

                // 背景色：透明
                setColor(Color.TRANSPARENT)

                // 枠線太さ(px)、色
                setStroke(2, Color.GRAY)

                // 矩形の角を丸くする
                cornerRadius = 16f
            }
        }

        // ペア番号
        val pairNumberTextView = TextView(context).apply {

            text = "ペア番号：${pair.id + 1}"

            textSize = 14f
        }

        // 英語の項目名
        val wordLabel = TextView(context).apply {

            text = "英語"

            textSize = 12f
        }

        // 英語の文字列
        val wordTextView = TextView(context).apply {

            text = pair.word

            textSize = 18f
        }

        // 日本語訳の項目名
        val meaningLabel = TextView(context).apply {

            text = "日本語訳"

            textSize = 12f
        }

        // 日本語訳の文字列
        val meaningTextView = TextView(context).apply {

            text = pair.meaning

            textSize = 16f
        }

        // 編集・削除ボタンを横方向に並べるレイアウト
        val actionButtonLayout = LinearLayout(context).apply {

            orientation = LinearLayout.HORIZONTAL

            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        // 登録候補を編集するボタン
        val editButton = Button(context).apply {

            text = "編集"

            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )

            // 登録操作が可能な状態である場合のみ操作を許可
            isEnabled = canOperateReview()

            setOnClickListener {

                // 登録処理中・登録成功後は処理しない
                if (!canOperateReview()) {
                    return@setOnClickListener
                }

                showEditDialog(pair)
            }
        }

        // 登録候補を削除するボタン
        val removeButton = Button(context).apply {

            text = "削除"

            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )

            // 登録操作が可能な状態である場合のみ操作を許可
            isEnabled = canOperateReview()

            setOnClickListener {

                // 登録処理中・登録成功後は処理しない
                if (!canOperateReview()) {
                    return@setOnClickListener
                }

                showRemoveDialog(pair)
            }
        }

        // 編集・削除ボタンをレイアウトに配置
        actionButtonLayout.addView(editButton)
        actionButtonLayout.addView(removeButton)

        // 1件分の登録候補を構成するView
        pairLayout.addView(pairNumberTextView)
        pairLayout.addView(wordLabel)
        pairLayout.addView(wordTextView)
        pairLayout.addView(meaningLabel)
        pairLayout.addView(meaningTextView)
        pairLayout.addView(actionButtonLayout)

        // 生成した登録候補1件分のViewを返す
        return pairLayout
    }

    // 登録候補の編集ダイアログを表示する
    private fun showEditDialog(
        pair: OcrWordPair
    ) {

        val context = requireContext()

        // ダイアログ内の入力項目を縦方向に並べる
        val inputLayout = LinearLayout(context).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(32, 16, 32, 16)
        }

        // ペア番号を表示するTextView
        val pairNumberTextView = TextView(context).apply {

            text = "ペア番号：${pair.id + 1}"

            textSize = 14f
        }

        // 英語の入力欄
        val wordInput = EditText(context).apply {

            hint = "英語"

            // 現在の英語の文字列を初期表示
            setText(pair.word)

            // 複数行の文字列を入力可能
            inputType =
                InputType.TYPE_CLASS_TEXT or
                        InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }

        // 日本語訳の入力欄
        val meaningInput = EditText(context).apply {

            hint = "日本語訳"

            // 現在の日本語訳の文字列を初期表示
            setText(pair.meaning)

            // 複数行の文字列を入力可能
            inputType =
                InputType.TYPE_CLASS_TEXT or
                        InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }

        // 英語の項目名
        val wordLabel = TextView(context).apply {

            text = "英語"
        }

        // 日本語訳の項目名
        val meaningLabel = TextView(context).apply {

            text = "日本語訳"
        }

        // ダイアログ内に各Viewを配置
        inputLayout.addView(pairNumberTextView)
        inputLayout.addView(wordLabel)
        inputLayout.addView(wordInput)
        inputLayout.addView(meaningLabel)
        inputLayout.addView(meaningInput)

        // 編集ダイアログを生成
        val dialog = AlertDialog.Builder(context)
            .setTitle("ペア編集")
            .setView(inputLayout)
            .setPositiveButton("保存", null)
            .setNegativeButton("キャンセル", null)
            .create()

        // ダイアログを表示する
        dialog.show()

        // 保存ボタンの押下処理
        dialog.getButton(
            AlertDialog.BUTTON_POSITIVE
        ).setOnClickListener {

            // 入力された英語を取得
            val word = wordInput.text.toString().trim()

            // 入力された日本語訳を取得
            val meaning =
                meaningInput.text.toString().trim()

            // 英語が空の場合はエラーを表示
            if (word.isBlank()) {

                // errorプロパティ：EditTextに用意されているプロパティ。便利
                wordInput.error = "英語を入力してください"
            }

            // 日本語訳が空の場合はエラーを表示
            if (meaning.isBlank()) {

                // errorプロパティ：EditTextに用意されているプロパティ。便利
                meaningInput.error =
                    "日本語訳を入力してください"
            }

            // いずれかが空の場合は保存しない
            if (word.isBlank() || meaning.isBlank()) {

                return@setOnClickListener
            }

            // ViewModelで登録候補を更新
            val success =
                ocrViewModel.updateReviewWordPair(
                    pair.id,
                    word,
                    meaning
                )

            // 更新に成功した場合
            if (success) {

                // ダイアログを閉じる
                dialog.dismiss()

            } else {

                // 更新に失敗した場合は通知する
                Toast.makeText(
                    context,
                    "登録候補を更新できませんでした",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // 登録候補の削除確認ダイアログを表示する
    private fun showRemoveDialog(
        pair: OcrWordPair
    ) {

        val context = requireContext()

        // 削除対象の登録候補を確認
        AlertDialog.Builder(context)
            .setTitle("登録候補の削除")
            .setMessage(
                "以下のペアを登録候補から削除しますか？\n\n" +
                        "ペア番号：${pair.id + 1}\n" +
                        "英語：${pair.word}\n" +
                        "日本語訳：${pair.meaning}"
            )
            .setPositiveButton("削除") { _, _ ->

                // ViewModelで登録候補を削除
                val success =
                    ocrViewModel.removeReviewWordPair(
                        pair.id
                    )

                // 削除に失敗した場合は通知する
                if (!success) {

                    Toast.makeText(
                        context,
                        "登録候補を削除できませんでした",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton("キャンセル", null)
            .show()
    }

    // 登録先選択ダイアログ
    private fun showRegistrationDestinationDialog() {

        // 既にデッキ一覧を取得している場合は処理しない
        if (isLoadingDecks) {
            return
        }

        // 既にダイアログを表示している場合は処理しない
        if (registrationDialog?.isShowing == true) {
            return
        }

//        // 登録操作が可能な状態であるか確認
//        if (
//            ocrViewModel.registrationState.value !=
//            OcrRegistrationState.IDLE
//        ) {
//            return
//        }

        // 登録操作が可能な状態であるか確認する
        if (!canOperateReview()) {
            return
        }

        // 現在の登録候補を取得
        val wordPairs =
            ocrViewModel.reviewWordPairs.value.orEmpty()

        // 登録候補が存在しない場合は処理終了
        if (wordPairs.isEmpty()) {
            Toast.makeText(
                requireContext(),
                "登録対象の単語が存在しません",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        // 現在のViewに対応するLifecycleOwnerを取得
        // デッキ一覧の取得はコルーチンを使用した非同期処理となり、データ取得完了時には既に画面が存在しない可能性があるため、ViewのLifecycleOwnerを保持しておく
        val owner = viewLifecycleOwner

        // デッキ一覧の取得を開始したことを記録
        isLoadingDecks = true

        // 登録先となる既存デッキの一覧を取得
        wordViewModel.loadAllDecks(

            // デッキ一覧の取得に成功した場合
            onLoaded = { decks ->

                // 古いViewに対する取得結果は使用しない
                if (
                    owner.lifecycle.currentState !=
                    Lifecycle.State.DESTROYED
                ) {
                    // デッキ一覧の取得状態を初期化
                    isLoadingDecks = false

                    // 画面が表示可能な状態である場合のみダイアログを表示
                    // ownerの状態を見ることで、新しいViewへ誤ってダイアログを表示することを防ぐ
                    if (
                        owner.lifecycle.currentState
                            .isAtLeast(Lifecycle.State.STARTED)
                    ) {
                        createRegistrationDestinationDialog(
                            decks = decks,
                            wordCount = ocrViewModel
                                .reviewWordPairs.value.orEmpty().size
                        )
                    }
                }
            },

            // デッキ一覧の取得に失敗した場合
            onError = { error ->

                // エラー内容をログに出力
                Log.e(
                    "OCR_REGISTRATION",
                    "デッキ一覧の取得に失敗しました",
                    error
                )

                // 画面が表示可能な状態である場合のみ エラーメッセージを表示
                if (
                    owner.lifecycle.currentState
                        .isAtLeast(Lifecycle.State.STARTED)
                ) {
                    Toast.makeText(
                        requireContext(),
                        "デッキ一覧の取得に失敗しました",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    // 登録先選択ダイアログを生成
    private fun createRegistrationDestinationDialog(
        decks: List<DeckEntity>,
        wordCount: Int
    ) {
        // 登録候補が存在しない場合は表示しない
        if (wordCount == 0) {
            return
        }

        val context = requireContext()

        // 画面密度を取得
        val density = resources.displayMetrics.density

        // ダイアログ内の余白を設定
        val padding = (20 * density).toInt()

        // ダイアログ内の要素を縦方向に並べるレイアウト
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL

            setPadding(
                padding,
                padding,
                padding,
                padding
            )
        }

        // 登録候補の件数を表示
        val countTextView = TextView(context).apply {
            text = "登録候補：${wordCount}件"
            textSize = 16f
        }

        // 登録先の選択肢を管理するRadioGroup
        // RadioGroup：排他的選択処理をしてくれる
        val radioGroup = RadioGroup(context).apply {
            orientation = RadioGroup.VERTICAL
        }

        // 新規デッキ作成用のRadioButton
        // RadioGroupの子要素として配置する
        val newDeckRadioButton = RadioButton(context).apply {
            // XMLではなくコードから生成したView（今回はラジオボタン）に対し、IDを生成して割り当てる
            // 下部で、このIDを使用してラジオボタンが押下されているかどうかを判定している
            id = View.generateViewId()
            text = "新規デッキを作成する"
        }

        // 既存デッキ追加用のRadioButton
        // RadioGroupの子要素として配置する
        val existingDeckRadioButton = RadioButton(context).apply {
            id = View.generateViewId()
            text = "既存デッキへ追加する"

            // 既存デッキが存在しない場合は選択不可
            isEnabled = decks.isNotEmpty()
        }

        // RadioGroupへ選択肢を配置
        radioGroup.addView(newDeckRadioButton)
        radioGroup.addView(existingDeckRadioButton)

        // 新規デッキ名の入力欄
        val deckNameEditText = EditText(context).apply {
            hint = "デッキ名を入力してください"

            // 1行のテキスト入力欄とする
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine(true)
        }

        // 既存デッキ選択欄の見出し
        val existingDeckLabel = TextView(context).apply {
            text = if (decks.isEmpty()) {
                "既存デッキが存在しません"
            } else {
                "追加先のデッキ"
            }
        }

        // 既存デッキを選択するSpinner
        // Spinner：複数の候補から1つを選択するプルダウン形式のUI部品
        val deckSpinner = Spinner(context)

        // デッキ一覧から表示用のデッキ名一覧を生成
        val deckNames = decks.map { deck ->
            deck.name
        }

        // Spinnerに表示するデータとレイアウトを設定
        val adapter = ArrayAdapter(
            context,
            R.layout.simple_spinner_item,
            deckNames
        )

        // Spinner展開時の各選択肢のレイアウト
        adapter.setDropDownViewResource(
            // Androidが標準で提供しているレイアウト
            android.R.layout.simple_spinner_dropdown_item
        )

        // SpinnerへAdapterを設定
        deckSpinner.adapter = adapter

        // 登録先と登録処理状態に応じて入力欄を制御する
        fun updateInputState() {

            // 登録処理中であるか確認
            val isBusy =
                ocrViewModel.registrationState.value ==
                        OcrRegistrationState.REGISTERING

            // 新規デッキ作成が選択されているか判定
            val isNewDeck =
                radioGroup.checkedRadioButtonId ==
                        newDeckRadioButton.id

            // 登録処理中でない場合のみ登録先の変更を許可
            newDeckRadioButton.isEnabled = !isBusy

            existingDeckRadioButton.isEnabled =
                !isBusy && decks.isNotEmpty()

            // 新規デッキ作成時のみデッキ名入力欄を有効化
            deckNameEditText.isEnabled =
                !isBusy && isNewDeck

            // 既存デッキ追加時のみSpinnerを有効化
            deckSpinner.isEnabled =
                !isBusy && !isNewDeck && decks.isNotEmpty()

            // 新規デッキ名のエラー表示を初期化
            if (!isNewDeck) {
                deckNameEditText.error = null
            }
        }

        // 選択された登録先（新規or追加）に応じて入力欄の状態を変更する
        // 引数① ：選択状態が変更されたRadioGroup（今回は使用しないので_（アンダースコア））
        // 引数② ：選択されたRadioButtonのID（今回は使用しないので_（アンダースコア））
        radioGroup.setOnCheckedChangeListener { _, _ ->

            updateInputState()
        }

        // 初期選択状態：新規デッキ作成
        radioGroup.check(newDeckRadioButton.id)

        // 入力欄の初期状態を反映する
        updateInputState()

        // ダイアログ内のレイアウトへ各要素を追加
        layout.addView(countTextView)
        layout.addView(radioGroup)
        layout.addView(deckNameEditText)
        layout.addView(existingDeckLabel)
        layout.addView(deckSpinner)

        // ダイアログを生成
        val dialog = AlertDialog.Builder(context)
            .setTitle("登録先の設定")
            .setView(layout)
            .setNegativeButton("キャンセル", null)
            .setPositiveButton("登録", null)
            .create()

        // ダイアログ表示後に登録ボタンの処理を設定する（登録ボタン押下直後にダイアログを閉じないため）
        dialog.setOnShowListener {

            // ダイアログの登録ボタンを取得
            val positiveButton =
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)

            // 登録ボタン押下時の処理
            positiveButton.setOnClickListener {

                // 登録操作が可能な状態であるか確認
                if (
                    ocrViewModel.registrationState.value !=
                    OcrRegistrationState.IDLE
                ) {
                    return@setOnClickListener
                }

                // 最新のOCR登録候補を既存の登録形式へ変換
                val words = getRegistrationWords()

                // 正常な登録候補を取得できなかった場合
                if (words == null) {
                    Toast.makeText(
                        context,
                        "登録候補の内容を確認してください",
                        Toast.LENGTH_SHORT
                    ).show()

                    return@setOnClickListener
                }

                // 選択されている登録先を取得
                when (radioGroup.checkedRadioButtonId) {

                    // 新規デッキを作成する場合
                    newDeckRadioButton.id -> {

                        // 入力されたデッキ名を取得
                        val deckName =
                            deckNameEditText.text.toString().trim()

                        // デッキ名が空欄の場合は処理終了
                        if (deckName.isBlank()) {

                            deckNameEditText.error =
                                "デッキ名を入力してください"

                            deckNameEditText.requestFocus()

                            return@setOnClickListener
                        }

                        // 登録処理を開始できるか確認
                        if (!ocrViewModel.startRegistration()) {
                            return@setOnClickListener
                        }

                        // ダイアログの操作を制限
                        setRegistrationDialogBusy(
                            dialog,
                            true
                        )

                        // 入力欄の操作を制限
                        updateInputState()

                        // 新規デッキへの登録処理を実行
                        registerToNewDeck(
                            deckName = deckName,
                            words = words,
                            dialog = dialog,
                            deckNameEditText = deckNameEditText,
                            restoreInputs = {
                                updateInputState()
                            }
                        )
                    }

                    // 既存デッキへ追加する場合
                    existingDeckRadioButton.id -> {

                        // Spinnerで選択されている位置を取得
                        val position =
                            deckSpinner.selectedItemPosition

                        // 選択位置に対応するDeckEntityを取得
                        val selectedDeck =
                            decks.getOrNull(position)

                        // デッキを取得できなかった場合は処理終了
                        if (selectedDeck == null) {

                            Toast.makeText(
                                context,
                                "追加先のデッキを選択してください",
                                Toast.LENGTH_SHORT
                            ).show()

                            return@setOnClickListener
                        }

                        // 登録処理を開始できるか確認
                        if (!ocrViewModel.startRegistration()) {
                            return@setOnClickListener
                        }

                        // ダイアログの操作を制限
                        setRegistrationDialogBusy(
                            dialog,
                            true
                        )

                        // 入力欄の操作を制限
                        updateInputState()

                        // 既存デッキへの追加登録処理を実行
                        registerToExistingDeck(
                            deckId = selectedDeck.deckId,
                            words = words,
                            dialog = dialog,
                            restoreInputs = {
                                updateInputState()
                            }
                        )
                    }
                }
            }
        }

        // 表示するダイアログの参照を保持
        registrationDialog = dialog

        // ダイアログ終了時に参照を初期化
        dialog.setOnDismissListener {

            // 「===」：同一のインスタンスか？
            if (registrationDialog === dialog) {
                registrationDialog = null
            }
        }

        // ダイアログを表示
        dialog.show()
    }

    // OCR登録候補を既存の単語登録用データへ変換する
    private fun getRegistrationWords(): List<Pair<String, String>>? {

        // 現在の登録候補を取得
        val pairs =
            ocrViewModel.reviewWordPairs.value.orEmpty()

        // 登録候補が存在しない場合は処理しない
        if (pairs.isEmpty()) {
            return null
        }

        // OCR登録候補を既存の単語登録用データへ変換
        val words = pairs.map { pair ->

            // Pair生成
            pair.word.trim() to pair.meaning.trim()
        }

        // 英語または日本語訳が空欄のデータが存在するか確認
        val hasBlankPair = words.any { (word, meaning) ->

            word.isBlank() || meaning.isBlank()
        }

        // 空欄のデータが存在する場合は処理しない
        if (hasBlankPair) {
            return null
        }

        // 変換した登録用データを返す
        return words
    }

    // 登録処理中のダイアログの操作可否を設定する
    private fun setRegistrationDialogBusy(
        dialog: AlertDialog,
        isBusy: Boolean
    ) {
        // 登録ボタンの操作可否
        dialog.getButton(
            AlertDialog.BUTTON_POSITIVE
        )?.isEnabled = !isBusy

        // キャンセルボタンの操作可否
        dialog.getButton(
            AlertDialog.BUTTON_NEGATIVE
        )?.isEnabled = !isBusy

        // 戻る操作によるダイアログの終了可否
        dialog.setCancelable(!isBusy)

        // ダイアログ外のタップによる終了可否
        dialog.setCanceledOnTouchOutside(!isBusy)

        // 登録処理中はタイトルを変更
        dialog.setTitle(
            if (isBusy) {
                "登録処理中..."
            } else {
                "登録先の設定"
            }
        )
    }

    // OCR登録処理が正常に完了した場合の処理（新規・既存どちらでも）
//    private fun onRegistrationSuccess(
//        owner: LifecycleOwner,
//        dialog: AlertDialog,
//        wordCount: Int
//    ) {
//        // ViewModelの登録処理状態を更新
//        ocrViewModel.completeRegistration()
//
//        // 登録開始時のViewが破棄されている場合は、古い画面に対する処理を実行しない
//        if (
//            owner.lifecycle.currentState ==
//            Lifecycle.State.DESTROYED
//        ) {
//            return
//        }
//
//        // 登録先選択ダイアログを閉じる
//        dialog.dismiss()
//
//        // 登録完了メッセージを表示
//        context?.let { currentContext ->
//
//            Toast.makeText(
//                currentContext,
//                "${wordCount}件の単語を登録しました",
//                Toast.LENGTH_LONG
//            ).show()
//        }
//
//        // TODO：OCR情報の初期化と メニュー画面への遷移処理
//    }

    // OCR登録処理が正常に完了した場合の処理（新規・既存どちらでも）
    private fun onRegistrationSuccess() {

        // ViewModelの登録処理状態を更新する
        ocrViewModel.completeRegistration()
    }

    // 登録成功後の完了処理
    private fun finishRegistration() {

        // 登録処理が正常に完了しているか確認
        // IDLE, REGISTERING：実行しない
        // SUCCESS：実行する
        if (
            ocrViewModel.registrationState.value !=
            OcrRegistrationState.SUCCESS
        ) {
            return
        }

        // 既に登録完了後の処理を開始している場合は処理しない
        if (isFinishingRegistration) {
            return
        }

        // 現在のViewに対応するLifecycleOwnerを取得（無い場合はreturn）
        val owner = viewLifecycleOwnerLiveData.value ?: return

        // 画面が操作可能な状態であるか確認
        if (
            !owner.lifecycle.currentState
                .isAtLeast(Lifecycle.State.RESUMED)
        ) {
            return
        }

        // FragmentManagerの状態が保存済みの場合、画面遷移処理を実行しない
        // 状態保存後にバックスタックを変更しようとするとIllegalStateExceptionを発生させる場合があるため
        if (parentFragmentManager.isStateSaved) {
            return
        }

        // 登録完了後の処理を開始したことを記録
        isFinishingRegistration = true

        // 初期化前に登録した単語の件数を取得
        val wordCount =
            ocrViewModel.reviewWordPairs.value.orEmpty().size

        // 登録先選択ダイアログを閉じる
        registrationDialog?.dismiss()

        // 登録完了メッセージ表示
        Toast.makeText(
            requireContext(),
            "${wordCount}件の単語を登録しました",
            Toast.LENGTH_LONG
        ).show()

        // OCR関連の一時情報を初期化
        ocrViewModel.clear()

        // バックスタック内の画面遷移をすべて取り消す （起点となるメニュー画面へ戻る）
        parentFragmentManager.popBackStack(
            // バックスタック項目を指定しない
            null,
            // 対象となる項目も含めて取り除く
            FragmentManager.POP_BACK_STACK_INCLUSIVE
        )
    }

    // OCR登録処理が失敗した場合の処理（新規・既存どちらでも）
    private fun onRegistrationError(
        owner: LifecycleOwner,
        dialog: AlertDialog,
        error: Throwable,
        restoreInputs: () -> Unit
    ) {
        // エラー内容をログに出力
        Log.e(
            "OCR_REGISTRATION",
            "OCR登録処理に失敗しました",
            error
        )

        // ViewModelの登録処理状態を更新
        ocrViewModel.failRegistration()

        // 登録開始時のViewが破棄されている場合は、古い画面に対する処理を実行しない
        if (
            owner.lifecycle.currentState ==
            Lifecycle.State.DESTROYED
        ) {
            return
        }

        // ダイアログの操作を再び可能にする
        setRegistrationDialogBusy(
            dialog = dialog,
            isBusy = false
        )

        // 登録先の入力欄を元の状態へ戻す
        restoreInputs()

        // 登録失敗メッセージを表示
        context?.let { currentContext ->

            Toast.makeText(
                currentContext,
                "登録に失敗しました。登録先を確認してください",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // OCR登録候補から新規デッキを作成する
    private fun registerToNewDeck(
        deckName: String,
        words: List<Pair<String, String>>,
        dialog: AlertDialog,
        deckNameEditText: EditText,
        restoreInputs: () -> Unit
    ) {
        // 登録開始時のViewのLifecycleOwnerを取得
        val owner = viewLifecycleOwner

        // 指定されたデッキ名が既に存在するか確認
        wordViewModel.deckExists(

            name = deckName,

            // デッキ名の存在確認に成功した場合
            onResult = { exists ->

                // 同じ名前のデッキが存在する場合
                if (exists) {

                    // 再び登録操作が可能な状態へ戻す
                    ocrViewModel.failRegistration()

                    // 登録開始時のViewが残っている場合のみ、ダイアログを操作する
                    if (
                        owner.lifecycle.currentState !=
                        Lifecycle.State.DESTROYED
                    ) {
                        // ダイアログの操作を可能にする
                        setRegistrationDialogBusy(
                            dialog,
                            false
                        )

                        // 入力欄の状態を元に戻す
                        restoreInputs()

                        // デッキ名の重複エラーを表示する
                        deckNameEditText.error =
                            "同じ名前のデッキが既に存在します"

                        deckNameEditText.requestFocus()
                    }

                    // 新規デッキ作成処理を実行せずに終了
                    return@deckExists
                }

                // 新規デッキと単語を登録する
                wordViewModel.createDeck(

                    name = deckName,

                    words = words,

                    // 登録成功時の処理
                    onSuccess = {
//                        onRegistrationSuccess(
//                            owner = owner,
//                            dialog = dialog,
//                            wordCount = words.size
//                        )
                        onRegistrationSuccess()
                    },

                    // 登録失敗時の処理
                    onError = { error ->
                        onRegistrationError(
                            owner = owner,
                            dialog = dialog,
                            error = error,
                            restoreInputs = restoreInputs
                        )
                    }
                )
            },

            // デッキ名の存在確認に失敗した場合
            onError = { error ->
                onRegistrationError(
                    owner = owner,
                    dialog = dialog,
                    error = error,
                    restoreInputs = restoreInputs
                )
            }
        )
    }

    // OCR登録候補を既存デッキへ追加登録する
    private fun registerToExistingDeck(
        deckId: Int,
        words: List<Pair<String, String>>,
        dialog: AlertDialog,
        restoreInputs: () -> Unit
    ) {
        // 登録開始時のViewのLifecycleOwnerを取得
        val owner = viewLifecycleOwner

        // 指定したデッキへ単語を一括登録
        wordViewModel.addWords(

            deckId = deckId,

            words = words,

            // 登録成功時の処理
            onSuccess = {
//                onRegistrationSuccess(
//                    owner = owner,
//                    dialog = dialog,
//                    wordCount = words.size
//                )

                onRegistrationSuccess()
            },

            // 登録失敗時の処理
            onError = { error ->
                onRegistrationError(
                    owner = owner,
                    dialog = dialog,
                    error = error,
                    restoreInputs = restoreInputs
                )
            }
        )
    }

    // ペアリング画面へ戻る際の処理（編集がある場合、編集内容が破棄されることをユーザーに確認する）
    private fun requestBackToPairing() {

        // 登録完了後の画面遷移中は処理しない
        if (isFinishingRegistration) {
            return
        }

        // 登録処理の状態に応じて戻る処理を制御
        when (ocrViewModel.registrationState.value) {

            // 登録処理中は戻る操作を許可しない
            OcrRegistrationState.REGISTERING -> {
                return
            }

            // 登録成功後は登録済みのOCR情報を破棄
            OcrRegistrationState.SUCCESS -> {

//                ocrViewModel.clear()
//
//                parentFragmentManager.popBackStack()

                finishRegistration()

                return
            }

            // 登録処理開始前は既存の戻る処理へ進む
            else -> Unit
        }

        // 登録候補が変更されていない場合
        if (!ocrViewModel.hasReviewChanges()) {

            // 登録候補を破棄
            ocrViewModel.discardReviewWordPairs()

            // ペアリング画面へ戻る
            parentFragmentManager.popBackStack()

            return
        }

        // 登録候補が変更されている場合
        AlertDialog.Builder(requireContext())
            .setTitle("変更内容の破棄")
            .setMessage(
                "ペアリング画面へ戻ると、" +
                        "確認画面で行った編集・削除の内容が失われます。\n\n" +
                        "変更内容を破棄して戻りますか？"
            )
            .setPositiveButton("破棄して戻る") { _, _ ->

                // 登録候補と変更状態を破棄
                ocrViewModel.discardReviewWordPairs()

                // ペアリング画面へ戻る
                parentFragmentManager.popBackStack()
            }
            .setNegativeButton("キャンセル", null)
            .show()
    }

    override fun onDestroyView() {

        // 表示中の登録先選択ダイアログを閉じる
        registrationDialog?.dismiss()

        // ダイアログの参照を初期化
        registrationDialog = null

        // デッキ一覧の取得状態を初期化
        isLoadingDecks = false

        // 登録完了後の画面遷移状態を初期化
        isFinishingRegistration = false

        super.onDestroyView()
    }
}