
package com.example.englishvocabularyproject.ui.ocr

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.MotionEvent
import androidx.room.ColumnInfo
import kotlin.math.max
import kotlin.math.min
import com.example.englishvocabularyproject.data.ocr.model.OcrTextItem
import com.example.englishvocabularyproject.data.ocr.model.TextCategory
import android.view.ViewConfiguration
import com.example.englishvocabularyproject.data.ocr.model.OcrGroupPair

// 引数② attrs：XMLレイアウトからViewを生成するための属性情報。今回は未使用
// 「: View」：Viewを継承。画面全体ではなく、画像上に枠を描くための部品をつくることが目的であるため
class OcrOverlayView(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    // OCR認識結果の一覧（単なる文字列ではなく、位置情報や分類状態を含む）
    // ViewModelの保持している情報を、OverlayViewでも参照するため
    private var textItems: List<OcrTextItem> = emptyList()

    // 元画像の座標を画面表示用の座標へ変換するMatrix
    // Matrix：座標の変換に使用するクラス（拡大・縮小、平行移動、回転などの変換を表現できる）
    private val imageMatrix = Matrix()

    // ドラッグ開始位置
    private var startX = 0f
    private var startY = 0f

    // 現在のドラッグ位置
    private var currentX = 0f
    private var currentY = 0f

    // ドラッグ操作中かどうか
    private var isDragging = false

    // 選択されたOCR文字のID一覧
    // Set：重複する要素を保持しないコレクション
    private var selectedItemIds: Set<Int> = emptySet()

    // 現在の操作モード
    // 初期値：分類モード
    private var operationMode = OcrOperationMode.CLASSIFICATION

    // 選択中の英語グループID
    // 1グループしか選択しないので、SetではなくIntでOK
    private var selectedWordGroupId: Int? = null

    // 選択中の日本語訳グループID
    // 1グループしか選択しないので、SetではなくIntでOK
    private var selectedMeaningGroupId: Int? = null

    // 確定済みのペア情報
    // ViewModelが保持している確定済みペア情報を、OverlayViewでも参照できるようにする
    private var groupPairs: List<OcrGroupPair> = emptyList()

    // 選択中の確定済みペアID
    private var selectedPairId: Int? = null

    // グループの選択状態が変更された際の通知処理（OcrClassificationFragmentへ通知したい）
    // 引数2つ（Int）、戻り値Unitの関数を保持する変数
    // ()?：関数自体がnullであってもOK
    private var onGroupSelectionChanged:
            ((Int?, Int?) -> Unit)? = null

    // タップとドラッグを区別するための許容移動距離
    // scaledTouchSlop：Androidが提供する、タップかドラッグかを判別する関数
    // 開始地点と終了地点が一定座標以内である場合に、タップと判定する
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    // ペアリングモードでのタップ判定状態
    private var isPairingTap = false

    // OCR枠の描画設定
    // Paint：Canvasに図形や文字を描画するときの設定を保持するクラス
    // Paint.ANTI_ALIAS_FLAG：描画する線の輪郭をなめらかにするための設定
    private val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {

        // 図形の輪郭線のみを描画
        style = Paint.Style.STROKE

        // 枠線の太さ
        strokeWidth = 3f

        // 色
        color = Color.GRAY
    }

    // ペアリング済みグループの塗りつぶし
    private val pairFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {

        // 矩形の内部を塗りつぶす
        style = Paint.Style.FILL
    }

    // ペア番号の背景描画用Paint
    private val pairNumberBackgroundPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {

            // 矩形の内部を塗りつぶす
            style = Paint.Style.FILL
        }

    // ペア番号の文字描画用Paint
    private val pairNumberTextPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {

            // 文字の色
            color = Color.WHITE

            // 文字の内部を塗りつぶす
            style = Paint.Style.FILL

            // 文字サイズ
            // px×画面密度
            textSize = 12f * resources.displayMetrics.density

            // 文字の描画位置：左揃え
            textAlign = Paint.Align.LEFT

            // 太字
            isFakeBoldText = true
        }

    // ドラッグ選択範囲の描画設定
    private val selectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {

        // 図形を塗りつぶし
        style = Paint.Style.FILL
//        style = Paint.Style.STROKE

        // 枠線の太さ
        strokeWidth = 3f

        // 色
        color = Color.GREEN

//        // DashPathEffect：破線設定
//        pathEffect = android.graphics.DashPathEffect(
//            // 12px描画、8px空ける
//            floatArrayOf(12f, 8f),
//            // 破線パターンの開始位置
//            0f
//        )
    }

    // 現在選択されているOCR文字のID一覧を取得する（プロパティselectedItemIdsがprivateで外部から参照できないため、取得する関数を用意する）
    fun getSelectedItemIds(): Set<Int> {

        return selectedItemIds
    }

    // 現在選択されているOCR文字のID一覧をクリアする
    fun clearSelection() {

        selectedItemIds = emptySet()

        // 再描画
        invalidate()
    }

    // グループ選択状態の変更通知を登録する
    fun setOnGroupSelectionChangedListener(
        listener: (Int?, Int?) -> Unit
    ) {

        onGroupSelectionChanged = listener
    }

    // 選択中の英語グループIDを取得する
    fun getSelectedWordGroupId(): Int? {

        return selectedWordGroupId
    }

    // 選択中の日本語訳グループIDを取得する
    fun getSelectedMeaningGroupId(): Int? {

        return selectedMeaningGroupId
    }

    // グループの選択状態を解除する
    fun clearGroupSelection() {

        selectedWordGroupId = null

        selectedMeaningGroupId = null

        // 確定済みペアの選択状態を解除
        selectedPairId = null

        // 選択状態が変更されたことを通知
        // invoke()：保持している関数を実行
        onGroupSelectionChanged?.invoke(
            selectedWordGroupId,
            selectedMeaningGroupId
        )

        // 再描画
        invalidate()
    }

    // 操作モードを変更する
    fun setOperationMode(mode: OcrOperationMode) {

        // 現在と同じ操作モードの場合は処理しない
        if (operationMode == mode) {

            return
        }

        // 操作モードを更新
        operationMode = mode

        // ドラッグ状態を解除
        isDragging = false

        // OCR要素の選択状態を解除
        clearSelection()

        // ペアリング用のタップ判定状態を解除
        isPairingTap = false

        // グループの選択状態を解除
        clearGroupSelection()
    }

    // OCR認識結果を設定する
    fun setTextItems(items: List<OcrTextItem>) {

        // 受け取ったリストをプロパティに保存
        textItems = items

        // Viewの再描画を要求（Androidに再描画onDrowが必要であることを通知する）
        invalidate()
    }

    // 確定済みのペア情報を設定する
    fun setGroupPairs(pairs: List<OcrGroupPair>) {

        // 確定済みペア情報を更新
        groupPairs = pairs

        // 選択中のペアが削除されていないか確認
        val pairId = selectedPairId

        if (
            pairId != null &&
            // none()：条件を満たすものが1件もなければtrue
            groupPairs.none { it.id == pairId }
        ) {

            // グループの選択状態を解除
            clearGroupSelection()

            return
        }

        // 再描画する
        invalidate()
    }

    // 選択中の確定済みペアのIDを取得する
    fun getSelectedPairId(): Int? {

        return selectedPairId
    }

    // 画像の座標変換情報を設定する
    fun setImageMatrix(matrix: Matrix) {

        // valなので再代入はできないが、オブジェクト内部の状態を更新することはできる（set()）
        imageMatrix.set(matrix)

        // Viewの再描画を要求（Androidに再描画onDrowが必要であることを通知する）
        invalidate()
    }

    // onDrow()：Viewが描画される際にAndroidから呼び出されるメソッド
    // 引数① canvas：図形や文字を描くための描画領域を表す（今回は、このCanvas上にOCRの枠を描画する）
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // グループに所属していないOCR要素を抽出
        val ungroupedItems = textItems.filter {
            it.groupId == null
        }

        // グループに所属していないOCR要素を個別に描画
        for (item in ungroupedItems) {

            // 分類状態に応じて枠の色を変更
            // when：条件に応じて処理を切り替えるKotlinの構文
            boxPaint.color = when (item.category) {

                    TextCategory.WORD -> Color.RED

                    TextCategory.MEANING -> Color.BLUE

                    TextCategory.UNASSIGNED -> Color.GRAY
                }

            // OCRのRectを描画用RectFへ変換
            // OcrTextItemでは位置情報をRect型で保持しているが、Rect型は整数の座標を保持するクラス
            // （続き）一方、RectFは浮動小数点数の座標を保持するクラス
            // （続き）今回の座標変換では倍率が小数（0.xxとか）となり、変換後の座標が小数になる可能性がある
            // （続き）よって、描画時にはRectFを使用する
            val rect = RectF(item.boundingBox)

            // 元画像の座標を画面上の座標へ変換
            // mapRect()：Matrixによる座標変換を矩形に適用するメソッド（left, top, right, bottomのそれぞれの数値に倍率を適用する）
            imageMatrix.mapRect(rect)

            // 変換後の座標に枠を描画（OCRで認識した文字の位置に枠を表示）
            // 引数① rect：描画位置（座標変換済み）
            // 引数② boxPaint：線の色や太さなどの指定
            canvas.drawRect(rect, boxPaint)
        }

        // グループに属するOCR要素をgroupIdごとにまとめる
        val groupedItems = textItems
            // groupIdがnullの要素は除外
            .filter { it.groupId != null }
            // groupBy()：指定した値をキーとして、リストの要素をグループ化する（groupIdをキーとして、値にそのグループに属するOCR要素のリストを設定）
            .groupBy { it.groupId }

        // グループ単位で枠を描画
        // groupIdとitemsをまとめて取り出す
        for ((groupId, items) in groupedItems) {

            // グループの分類状態を取得
            // first()：要素の最初を取得（同グループに属する要素は、同じ分類状態であるよう設計している（OcrViewModel.updateCategory()））
            val category = items.first().category

            // 分類状態に応じて枠の色を変更
            // when：条件に応じて処理を切り替えるKotlinの構文
            boxPaint.color = when (category) {

                TextCategory.WORD -> Color.RED

                TextCategory.MEANING -> Color.BLUE

                TextCategory.UNASSIGNED -> Color.GRAY
            }

            // ペアリングモードで選択中のグループを緑色にする
            if (
                operationMode == OcrOperationMode.PAIRING &&
                (
                        groupId == selectedWordGroupId ||
                                groupId == selectedMeaningGroupId
                        )
            ) {

                boxPaint.color = Color.GREEN
            }

            // グループ全体を囲む矩形を取得
            val groupRect = getGroupBoundingBox(items)

            // 元画像の座標を画面上の座標へ変換
            // mapRect()：Matrixによる座標変換を矩形に適用するメソッド（left, top, right, bottomのそれぞれの数値に倍率を適用する）
            imageMatrix.mapRect(groupRect)

            // ペアリング済みグループの内部を塗りつぶす
            if (groupId != null) {

                drawPairedGroupFill(
                    canvas,
                    groupId,
                    category,
                    groupRect
                )
            }

            // 変換後の座標にグループ全体の枠を描画
            // 引数① groupRect：グループ矩形描画位置（座標変換済み）
            // 引数② boxPaint：線の色や太さなどの指定
            canvas.drawRect(groupRect, boxPaint)

            // ペアリング済みグループのペア番号を描画
            if (groupId != null) {

                drawPairNumber(
                    canvas,
                    groupId,
                    category,
                    groupRect
                )
            }
        }

        // 選択されたOCR要素を緑色で描画
        for (item in textItems) {

            if (item.id in selectedItemIds) {

                boxPaint.color = Color.GREEN

                // OCRのRectを描画用RectFへ変換
                // OcrTextItemでは位置情報をRect型で保持しているが、Rect型は整数の座標を保持するクラス
                // （続き）一方、RectFは浮動小数点数の座標を保持するクラス
                // （続き）今回の座標変換では倍率が小数（0.xxとか）となり、変換後の座標が小数になる可能性がある
                // （続き）よって、描画時にはRectFを使用する
                val rect = RectF(item.boundingBox)

                // 元画像の座標を画面上の座標へ変換
                // mapRect()：Matrixによる座標変換を矩形に適用するメソッド（left, top, right, bottomのそれぞれの数値に倍率を適用する）
                imageMatrix.mapRect(rect)

                // 変換後の座標に枠を描画（OCRで認識した文字の位置に枠を表示）
                // 引数① rect：描画位置（座標変換済み）
                // 引数② boxPaint：線の色や太さなどの指定
                canvas.drawRect(rect, boxPaint)
            }
        }

        // ドラッグ中
        if (isDragging) {

            val selectionRect = RectF(
                min(startX, currentX),
                min(startY, currentY),
                max(startX, currentX),
                max(startY, currentY),
            )

            canvas.drawRect(selectionRect, selectionPaint)
        }
    }

    // 【追加】タッチ開始位置から許容距離以上移動したか判定する
    private fun hasMovedBeyondTouchSlop(
        x: Float,
        y: Float
    ): Boolean {

        // X方向の移動距離
        val dx = x - startX

        // Y方向の移動距離
        val dy = y - startY

        // 許容移動距離をFloat型に変換する
        val threshold = touchSlop.toFloat()

        // 移動距離が許容範囲を超えているか判定する
        return dx * dx + dy * dy >
                threshold * threshold
    }

    // ペアリングモードのタッチイベントを処理する
    private fun handlePairingTouch(
        event: MotionEvent
    ): Boolean {

        when (event.actionMasked) {

            MotionEvent.ACTION_DOWN -> {

                // タッチ開始位置を保持
                startX = event.x

                startY = event.y

                // タップの候補として扱う
                isPairingTap = true
            }

            MotionEvent.ACTION_MOVE -> {

                // 許容距離以上移動した場合はタップと判定しない
                if (
                    hasMovedBeyondTouchSlop(
                        event.x,
                        event.y
                    )
                ) {

                    isPairingTap = false
                }
            }

            MotionEvent.ACTION_UP -> {

                // タップと判定された場合のみグループを選択
                if (
                    isPairingTap &&
                    !hasMovedBeyondTouchSlop(
                        event.x,
                        event.y
                    )
                ) {

                    selectGroupAt(event.x, event.y)

                    performClick()
                }

                // タップ判定状態を解除
                isPairingTap = false
            }

            MotionEvent.ACTION_POINTER_DOWN,
            MotionEvent.ACTION_CANCEL -> {

                // 複数指での操作やキャンセルはタップと判定しない
                isPairingTap = false
            }
        }

        return true
    }

    // 画面上のタッチ操作（ドラッグ）を処理する
    // MotionEvent：画面上で発生したタッチ操作の情報を保持するクラス
    override fun onTouchEvent(event: MotionEvent): Boolean {

//        // ペアリングモードではドラッグ選択しない
        // ペアリングモード用のタッチ処理を実行
        if (operationMode == OcrOperationMode.PAIRING) {

//            return true
            return handlePairingTouch(event)
        }

        when (event.actionMasked) {

            // ACTION_DOWN：指が画面に触れた
            MotionEvent.ACTION_DOWN -> {

                // ドラッグ開始位置を保存
                startX = event.x
                startY = event.y

                // 現在位置も開始位置で初期化
                currentX = startX
                currentY = startY

                // ドラッグ開始
                isDragging = true

                // 以前の選択状態を解除
                selectedItemIds = emptySet()

                invalidate()

                return true
            }

            // ACTION_MOVE：指が画面上を移動した
            // ACTION_MOVEは指の移動に応じて何度も呼び出され、そのたびに選択範囲を更新することで、ドラッグ中の文字選択を実現できる
            MotionEvent.ACTION_MOVE -> {

                if (isDragging) {

                    // 現在の指の位置を更新
                    currentX = event.x
                    currentY = event.y

                    // ドラッグ範囲に含まれる文字を取得
                    updateSelection()

                    invalidate()
                }

                return true
            }

            // ACTION_UP：指が画面から離れた
            MotionEvent.ACTION_UP -> {

                if (isDragging) {

                    // 指を離した位置を保存
                    currentX = event.x
                    currentY = event.y

                    // 最終的な選択状態を更新
                    updateSelection()

                    // ドラッグ終了
                    isDragging = false

                    invalidate()
                }

                performClick()

                return true
            }

            // ACTION_CANCEL：タッチ操作がキャンセルされた
            MotionEvent.ACTION_CANCEL -> {

                // ドラッグを中止
                isDragging = false

                invalidate()

                return true
            }
        }

        return super.onTouchEvent(event)
    }

    // ドラッグ範囲と重なるOCR文字を選択する
    private fun updateSelection() {

        // ドラッグ範囲を作成
        val selectionRect = RectF(
            min(startX, currentX),
            min(startY, currentY),
            max(startX, currentX),
            max(startY, currentY)
        )

        // 選択範囲と重なる文字のIDを取得
        selectedItemIds = textItems
            // filter()：条件を満たす要素のみを取り出し、新しいリストを作成する関数
            .filter { item ->

                // OCR文字の元画像上の座標
                val itemRect = RectF(item.boundingBox)

                // 画面上の座標へ変換
                imageMatrix.mapRect(itemRect)

                // ドラッグ範囲と重なっているか判定（少しでも矩形が重なれば選択対象）
                RectF.intersects(selectionRect, itemRect)
            }
            // map()：filterで取り出したOcrTextItemからIDのみを取り出す
            .map { item ->
                item.id
            }
            // リストをSet型に変換する（重複なしで保存）
            .toSet()
    }

    // グループに所属するOCR要素を囲む矩形を取得する（複数単語を1つの矩形で囲む）
    // 引数① items：同一グループに属するOCR要素のリスト
    // 注：空のリストを受け取る想定はしていない（groupBy()で生成されたグループのみ渡すためOK）
    private fun getGroupBoundingBox(
        items: List<OcrTextItem>
    ): RectF {

        // グループの内最初のOCR要素の矩形を取得
        // first()：リストの最初の要素を取得する関数
        // RectF()：新しいRectFを生成し、元のOCR座標を書き換えない
        val groupRect = RectF(items.first().boundingBox)

        // 2件目以降のOCR要素の矩形を結合
        // drop()：リストの先頭からn件を除いた新しいリストを返す
        for (item in items.drop(1)) {

            // union()：呼び出し元の矩形を、引数矩形も含むように拡張する（groupRect矩形自体を拡張する）
            groupRect.union(
                RectF(item.boundingBox)
            )
        }

        // グループ全体を囲む矩形を返す
        return groupRect
    }

    // ペアリング済みグループの内部を塗りつぶす
    // 引数① canvas：描画先のcanvas
    // 引数② groupId：描画対象のグループID
    // 引数③ category：分類状態（英語・日本語）
    // 引数④ groupRect：グループ全体を囲む矩形
    private fun drawPairedGroupFill(
        canvas: Canvas,
        groupId: Int,
        category: TextCategory,
        groupRect: RectF
    ) {

        // ペアリングモード以外では描画しない
        if (operationMode != OcrOperationMode.PAIRING) {

            return
        }

        // 指定されたグループがペアリング済みか判定
        val isPaired = groupPairs.any { pair ->

            pair.wordGroupId == groupId ||
                    pair.meaningGroupId == groupId
        }

        // 未ペアリングの場合は描画しない
        if (!isPaired) {

            return
        }

        // グループの分類状態に応じて塗りつぶし色を設定する
        pairFillPaint.color = when (category) {

            // ARGBのA:不透明度（255で完全に不透明）（51：255×0.2　20％の不透明度）
            TextCategory.WORD -> Color.argb(51, 255, 0, 0)

            TextCategory.MEANING -> Color.argb(51, 0, 0, 255)

            // 一応
            TextCategory.UNASSIGNED -> return
        }

        // グループ全体を囲む矩形の内部を塗りつぶす
        canvas.drawRect(groupRect, pairFillPaint)
    }

    // ペアリング済みグループのペア番号を描画する
    // 引数① canvas：描画先のcanvas
    // 引数② groupId：描画対象のグループID
    // 引数③ category：分類状態（英語・日本語）
    // 引数④ groupRect：グループ全体を囲む矩形
    private fun drawPairNumber(
        canvas: Canvas,
        groupId: Int,
        category: TextCategory,
        groupRect: RectF
    ) {

        // ペアリングモード以外では描画しない
        if (operationMode != OcrOperationMode.PAIRING) {

            return
        }

        // 指定されたグループが所属するペアを取得
        val pair = groupPairs.find { pair ->

            pair.wordGroupId == groupId ||
                    pair.meaningGroupId == groupId

        } ?: return

        // ペアIDを表示用の番号へ変換
        // ペアIDは0から採番しているが、ユーザーに見せる番号は1スタートの方が自然なので、+1する
        val pairNumber = (pair.id + 1).toString()

        // グループの分類状態に応じて背景色を設定
        pairNumberBackgroundPaint.color = when (category) {

            TextCategory.WORD -> Color.RED

            TextCategory.MEANING -> Color.BLUE

            // 一応
            TextCategory.UNASSIGNED -> return
        }

        // 端末の画面密度を取得
        val density = resources.displayMetrics.density

        // 番号の背景と文字の間に設ける余白
        val paddingX = 4f * density
        val paddingY = 2f * density

        // 描画する文字列の横幅を取得
        // 文字列の桁数に応じた背景矩形の横幅にするため
        // measureText()：指定した文字列を現在のPaintの設定で描画する場合に必要となる横幅を取得する関数（戻り値：Float、単位：px）
        val textWidth = pairNumberTextPaint.measureText(pairNumber)

        // 文字の縦方向の描画情報を取得
        val fontMetrics = pairNumberTextPaint.fontMetrics

        // 文字の高さを取得
        val textHeight =
            fontMetrics.descent - fontMetrics.ascent

        // 番号の背景矩形の横幅と高さを算出
        // *2：左右・上下にをれぞれ1つずつ余白を設けるため
        val backgroundWidth = textWidth + paddingX * 2
        val backgroundHeight = textHeight + paddingY * 2

        // 番号の背景矩形の左端を設定（グループ矩形の左端と番号背景矩形の左端を揃える）
        val backgroundLeft = groupRect.left

        // 番号の背景矩形の上端を設定
        // coerceAtLeast(0f)：背景矩形の上端を最低0となるようにし、Viewの上端からはみ出さないようにする
        val backgroundTop =
            (groupRect.top - backgroundHeight)
                .coerceAtLeast(0f)

        // 番号の背景矩形を生成
        val backgroundRect = RectF(
            backgroundLeft,
            backgroundTop,
            backgroundLeft + backgroundWidth,
            backgroundTop + backgroundHeight
        )

        // 番号の背景を描画
        canvas.drawRect(backgroundRect, pairNumberBackgroundPaint)

        // 文字の描画位置を算出
        val textX = backgroundRect.left + paddingX

        // TODO: この辺の高さの話の理解は一旦保留で・・・( ﾟДﾟ)
        val textY =
            backgroundRect.top + paddingY -
                    fontMetrics.ascent

        // ペア番号を描画
        canvas.drawText(
            pairNumber,
            textX,
            textY,
            pairNumberTextPaint
        )
    }

    // タップされた座標に存在するグループを選択する
    private fun selectGroupAt(x: Float, y: Float) {

        // 分類済みのOCR要素をグループIDごとにまとめる
        val groupedItems = textItems
            .filter {

                it.groupId != null &&
                        it.category != TextCategory.UNASSIGNED
            }
            .groupBy { it.groupId }

        // タップされたグループを保持
        var tappedGroup: List<OcrTextItem>? = null

        // タップされたグループの矩形面積を保持
        var smallestArea = Float.MAX_VALUE

        // 各グループについてタップ位置を確認
        for ((_, items) in groupedItems) {

            // グループ全体を囲む矩形を取得
            val groupRect = getGroupBoundingBox(items)

            // 元画像の座標から画面上の座標へ変換
            imageMatrix.mapRect(groupRect)

            // タップ位置が矩形内に存在するか判定
            if (groupRect.contains(x, y)) {

                // グループの矩形面積を計算
                val area =
                    groupRect.width() * groupRect.height()

                // 複数の矩形が重なる場合は小さい方を優先
                if (area < smallestArea) {

                    smallestArea = area

                    tappedGroup = items
                }
            }
        }

        // タップされたグループが存在しない場合は処理しない
        val group = tappedGroup ?: return

        // グループIDを取得
        val groupId = group.first().groupId ?: return

        // グループの分類状態を取得
        val category = group.first().category

        // タップされたグループに対応する確定済みペアを取得
        val existingPair = groupPairs.find { pair ->

            pair.wordGroupId == groupId ||
                    pair.meaningGroupId == groupId
        }

        // 確定済みのペアが存在する場合
        if (existingPair != null) {

            // 同じペアを再タップした場合は選択を解除する
            if (selectedPairId == existingPair.id) {

                clearGroupSelection()

                return
            }

            // 確定済みペアのIDを保持する
            selectedPairId = existingPair.id

            // ペアを構成する英語・日本語訳を両方選択する
            selectedWordGroupId = existingPair.wordGroupId

            selectedMeaningGroupId = existingPair.meaningGroupId

            // 選択状態が変更されたことを通知する
            onGroupSelectionChanged?.invoke(
                selectedWordGroupId,
                selectedMeaningGroupId
            )

            // 再描画
            invalidate()

            // 新規グループの選択処理は実行しない
            return
        }

        // 確定済みペアの選択中に未ペアリングのグループをタップした場合、以前の選択状態を初期化する
        if (selectedPairId != null) {

            selectedPairId = null

            selectedWordGroupId = null

            selectedMeaningGroupId = null
        }

        // 分類状態に応じて選択対象を更新
        when (category) {

            TextCategory.WORD -> {

                selectedWordGroupId =
                    if (selectedWordGroupId == groupId) {

                        null

                    } else {

                        groupId
                    }
            }

            TextCategory.MEANING -> {

                selectedMeaningGroupId =
                    if (selectedMeaningGroupId == groupId) {

                        null

                    } else {

                        groupId
                    }
            }

            TextCategory.UNASSIGNED -> {

                return
            }
        }

        // グループの選択状態が変更されたことを通知
        onGroupSelectionChanged?.invoke(
            selectedWordGroupId,
            selectedMeaningGroupId
        )

        // 選択状態を画面に反映
        invalidate()
    }

    // アクセシビリティ用のクリック処理
    override fun performClick(): Boolean {

        super.performClick()

        return true
    }
}
