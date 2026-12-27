package com.example.englishvocabularyproject.ui

import android.os.Bundle
import android.view.GestureDetector
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.englishvocabularyproject.viewmodel.WordViewModel

class QuizFragment : Fragment() {

    // by：プロパティ委譲（プロパティの処理を別のオブジェクトに委譲する）
    // activityViewModel()：Activityを所有者とするViewModelを取得する仕組み（同じActivityを所有者とするFragment間で、同じViewModelインスタンスを共有する）
    // （続き）Androidxのこの関数は Lazy<WordViewModel> を返すため、初めてvmにアクセスしたタイミングでWordViewModelを取得し、その後は取得したインスタンスを利用する、という動作になる
    private val vm by activityViewModels<WordViewModel>()

    // lateinit：後から代入することを前提に、初期化を省略する
    // wordText：問題
    private lateinit var wordText: TextView

    // hintText：操作案内"← 再出題   正解 →""タップで意味表示"
    private lateinit var hintText: TextView

    // isFinished：クイズが終了したか
    private var isFinished = false

    // showMeaning：意味を表示する状態かどうか
    private var showMeaning = false

    // deckId：MenuFragmentから渡されたデッキIDを保持（後でargumentsから取得）
    // デッキIDが渡されることが前提であるため、nullableにする必要はない（初期値0は仮の値であり、正常なデッキIDとして使用する想定ではない）
    private var deckId: Int = 0

    // onCreateの呼び出し：Fragmentが生成され初期化される段階で、AndroidのFragmentManagerから呼び出される
    // 画面のViewを作る前の初期化処理
    // 引数「savedInstanceState: Bundle?」：以前の状態を復元するために渡されることがあるBundle（今回は使用していない）
    override fun onCreate(savedInstanceState: Bundle?) {
        // 親クラスFragmentのonCreate()呼び出し
        super.onCreate(savedInstanceState)

        // 本Fragmentに渡されたBundleを取得
        val args = requireArguments()

        // MenuFragmentからデッキIDが渡されていない場合はエラー
        // containsKey()：Bundleの中に指定したキーが存在するかチェックする関数
        if (!args.containsKey("deckId")) {
            throw IllegalStateException("deckIdが渡されていません")
        }

        // MenuFragmentから渡されたデッキIDを取得
        deckId = args.getInt("deckId")
    }

    // Fragmentの画面を生成する（Androidから呼び出される）
    // 引数① inflater：XMLレイアウトからViewを生成するためのオブジェクト。今回は未使用
    // 引数② container：FragmentのViewを配置する親ViewGroup
    // 引数③ savedInstanceState：保存されていた状態（以前の状態を復元するために使用するが、今回は未使用）
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        // root：画面全体の親となるLinearLayout
        // LinearLayout：AndroidのViewGroupの一種で、子Viewを縦または横に並べるレイアウト
        val root = LinearLayout(requireContext()).apply {
            // 子Viewを縦方向に並べる
            orientation = LinearLayout.VERTICAL
            // 本rootビューのレイアウトパラメータは、実際にはそのViewを受け入れる親コンテナ側のルールに従うため、ここでrootにLinearLayout.LayoutParamsを指定することは必須ではない
            layoutParams = LinearLayout.LayoutParams(
                // MATCH_PARENT：親Viewの利用可能なサイズに合わせる
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // 上エリア（単語表示）
        val topArea = LinearLayout(requireContext()).apply {
            // 子Viewを縦方向に並べる
            orientation = LinearLayout.VERTICAL
            // 子Viewを中央に配置する
            gravity = Gravity.CENTER

            layoutParams = LinearLayout.LayoutParams(
                // MATCH_PARENT：親Viewの利用可能なサイズに合わせる
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                // weight：残りのスペースの配分を指定（1f：余白を全部使う）
                // bottomAreaではWRAP_CONTENTで必要な高さを確保し、topAreaでは残りの高さを全て使う
                1f
            )
        }

        // 英単語を表示するTextView（topAreaに配置する子View）
        wordText = TextView(requireContext()).apply {
            // 文字サイズ28sp
            textSize = 28f
            // TextView内部で文字を中央配置
            gravity = Gravity.CENTER
        }

        // 作成したTextViewをtopAreaの子Viewとして追加
        topArea.addView(wordText)

        // 下エリア（固定UI）
        val bottomArea = LinearLayout(requireContext()).apply {
            // 子Viewを縦方向に並べる
            orientation = LinearLayout.VERTICAL
            // 子Viewを中央に配置する
            gravity = Gravity.CENTER

            layoutParams = LinearLayout.LayoutParams(
                // 親Viewの利用可能なサイズに合わせる
                ViewGroup.LayoutParams.MATCH_PARENT,
                // 子Viewの内容に応じた高さ
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        // 操作案内"← 再出題   正解 →""タップで意味表示"
        hintText = TextView(requireContext()).apply {
            // 文字サイズ16sp
            textSize = 16f
            // TextView内部で文字を中央配置
            gravity = Gravity.CENTER
        }

        // メニューに戻るボタン
        val backButton = Button(requireContext()).apply {
            text = "メニューに戻る"
            setOnClickListener {
                // popBackStack()：FragmentManagerのバックスタックを1つ戻す処理
                // MenuFragmentで「parentFragmentManager.beginTransaction().addToBackStack(null)」と書いていたため、ここではQuizFragmentを開く前のMenuFragmentへ戻ることになる
                parentFragmentManager.popBackStack()
            }
        }

        // 作成したTextView、およびbackButtonをbottomAreaの子Viewとして追加
        bottomArea.addView(hintText)
        bottomArea.addView(backButton)
        // 下部に50pxの余白を設定　TODO: dpにする？
        bottomArea.setPadding(0, 0, 0, 50)


        // 作成したView2つ（topArea, bottomArea）を、親View（root）の子Viewとして追加
        root.addView(topArea)
        root.addView(bottomArea)

        // ジェスチャーはrootに付ける
        // GestureDetector：タップやスワイプなどのタッチ操作を検出するクラス
        val gesture = GestureDetector(requireContext(),
            // 匿名オブジェクト式：名前を付けたクラスを別に宣言せず、その場でオブジェクトを生成できる仕組み
            // GestureDetector.SimpleOnGestureListenerを継承し、複数のメソッドをオーバーライドした匿名オブジェクトを生成している
            object : GestureDetector.SimpleOnGestureListener() {

                // onSingeTapConfirmed：単一タップ時にGestureDetectorから呼び出される
                // 引数「e: MotionEvent」：タッチ操作に関する情報が入っているオブジェクト（タッチ位置や時刻など）
                // TODO: onSingleTapConfirmedはダブルタップでない単一タップだと確定した後に呼び出されるので呼び出しが遅く、今回はダブルタップを使用していないので、onSingleTapUpの方が良いかも
                override fun onSingleTapConfirmed(e: MotionEvent): Boolean {

                    // クイズが終了している場合は何もしない
                    if (isFinished) return true

                    // 意味を表示する状態に変更
                    showMeaning = true

                    // 画面表示する文字を更新
                    updateText()

                    return true
                }

                // onFling：左右のスワイプ（指を素早く動かして離した）時にGestureDetectorから呼び出される
                // 引数① 「e1: MotionEvent?」：ジェスチャー開始時のMotionEvent（タッチ操作に関する情報が入っているオブジェクト）
                // 引数② 「e2: MotionEvent」：ジェスチャー終了時のMotionEvent
                // 引数③ 「velocityX: Float」：横方向の速度（未使用）
                // 引数④ 「velocityY: Float」：縦方向の速度（未使用）
                override fun onFling(
                    e1: MotionEvent?,
                    e2: MotionEvent,
                    velocityX: Float,
                    velocityY: Float
                ): Boolean {

                    // クイズが終了している場合は何もしない
                    if (isFinished) return true

                    // 横方向に動かした指の距離
                    val diff = if (e1 != null) e2.x - e1.x else 0f

                    // 意味を表示している状態の場合のみ、次の問題へ進む
                    if (showMeaning) {
                        // 右方向に100pxより大きくスワイプした場合
                        if (diff > 100) {
                            // WordViewModelに正解として次に進む処理を依頼
                            vm.next(true)
                            // 次問題出題時に、意味表示状態をOFFにする
                            showMeaning = false
                            // 右方向のアニメーションを実行
                            animateNext(1f)
                        // 左方向に100pxより大きくスワイプした場合
                        } else if (diff < -100) {
                            // WordViewModelに不正解として再出題扱いにする処理を依頼
                            vm.next(false)
                            // 次問題出題時に、意味表示状態をOFFにする
                            showMeaning = false
                            // 左方向のアニメーションを実行
                            animateNext(-1f)
                        }
                    }
                    return true
                }
            })

        // setOnTouchListener：Viewにタッチイベントのリスナーを設定するメソッド
        // rootに届いたタッチイベントをGestureDetectorへ渡す
        // 第一引数：タッチされたView： _：Kotlinでは使わないラムダ引数を_で表せる
        // 第二引数：MotionEvent：event：これによってGestureDetectorへタッチイベントを渡し、GestureDetectorがタップやスワイプを判定し、必要に応じてonSingleTapConfirmed()やonFling()を呼び出す
        root.setOnTouchListener { _, event ->
            gesture.onTouchEvent(event)
            // 戻り値。Kotlinでは、ラムダ式の最後の式が戻り値になる
            true
        }

        // TODO: 画面回転などでonCreateView()が再実行されると、そのたびにloadQuiz()が実行され、vm.loadQuiz内の処理でindex = 0となり最初からやり直しになる
        // TODO:（続き）そのため、「新しいクイズの開始」と「途中のクイズ画面の再生成」を区別する設計にする方が良い
        // 新クイズ開始時の、画面状態の初期化
        vm.loadQuiz(deckId) {
            // 全問出題完了状態を解除
            isFinished = false
            // 意味表示状態ではなく単語表示状態にする
            showMeaning = false
            // 最初の単語を画面に表示する
            updateText()
        }

        // 生成した画面全体のViewを返す
        return root
    }

    // 画面の文字を更新
    private fun updateText() {
        // getOrNull()：リストの指定位置の要素を取得する（範囲外ならnullを返す）
        val word = vm.quizList.getOrNull(vm.index)

        // 全問終了時の処理
        if (word == null) {

            // クイズ終了状態にする
            isFinished = true

            vm.hasDueWords { hasMore ->

                // hasMore = true：復習対象の単語が存在する
                if (hasMore) {
                    wordText.text = "今すぐ復習する単語アリ(。-`ω-)\nすぐやろう。"
                } else {
                    wordText.text = "現在の復習単語は以上です(*'ω'*)\nまた4時間後にね。"
                }

                hintText.text = ""
            }

            return
        }

        // 出題単語がまだある場合
        // 単語と意味の表示を切り替える
        if (!showMeaning) {
            wordText.text = word.word
            hintText.text = "タップで意味表示"
        } else {
            wordText.text = word.meaning
            hintText.text = "← 再出題   正解 →"
        }
    }

    // direction：アニメーションの方向（ 右 = 1f, 左 = -1f ）
    private fun animateNext(direction: Float) {

        // wordText.animate()：TextViewのアニメーションを設定するためのViewPropertyAnimatorを取得
        wordText.animate()
            // 横方向へ移動
            .translationX(300f * direction)
            // 透明度を0にする（1f：完全に不透明、0f：完全に透明）
            .alpha(0f)
            // アニメーションの時間を200ミリ秒とする
            .setDuration(200)
            // 最初のアニメーションが正常に完了したあとに実行する処理を登録
            .withEndAction {

                // 次単語のスタート位置をリセット
                wordText.translationX = -300f * direction

                // 次の問題に更新
                updateText()

                // 入ってくるアニメーション
                wordText.animate()
                    // 真正面へ移動
                    .translationX(0f)
                    // 透明度を1（完全に不透明）にする
                    .alpha(1f)
                    // アニメーションの時間を200ミリ秒とする
                    .setDuration(200)
                    // アニメーションを開始
                    .start()
            }
            .start()
    }
}