package com.example.englishvocabularyproject.ui

import android.view.View
import androidx.recyclerview.widget.RecyclerView

// RecyclerViewに並ぶ各項目の左右に余白を設定する
// 「(private val space: Int)」：コンストラクタの引数であり、同時にプロパティ宣言でもある
// 「: RecyclerView.ItemDecoration()」：継承＋コンストラクタ呼び出し。ItemDecorationはRecyclerViewの各項目に余白や装飾を加えるための仕組み
class SpaceItemDecoration(private val space: Int) : RecyclerView.ItemDecoration() {

    // 項目の周囲にどの程度の余白を確保するかを設定する
    // MenuFragment内で「recyclerView.addItemDecoration(SpaceItemDecoration(20))」として余白設定用オブジェクトをRecyclerViewに登録している
    // （続き）RecyclerViewは各項目のレイアウト計算時にgetItemOffsetsを呼ぶ
    // 引数① outRect：設定する余白の値を入れるオブジェクト（android.graphics.Rectは長方形の座標を表すのに使うクラスで、left, top, right, bottomの4つの整数値を持っている）
    // 引数② view：余白を計算する対象の項目
    // 引数③ parent：項目を管理しているRecyclerView
    // 引数④ state：RecyclerViewの現在のレイアウト状態（今回は使用していない）
    override fun getItemOffsets(
        outRect: android.graphics.Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        // 対象のView（今回は各デッキボタン）がAdapter内の何番目の項目に対応するかをRecyclerViewに問い合わせて取得
        // parent：RecyclerView
        // view：現在余白を設定しようとしている項目のView
        val position = parent.getChildAdapterPosition(view)

        // 全ての項目の右側にspace分の余白を設定
        outRect.right = space

        // 最初の項目だけ左側にもspace分の余白を設定
        if (position == 0) {
            outRect.left = space
        }
        // 引数として渡されたRectオブジェクトそのものを書き換えているため、returnで戻り値を返していなくても余白が反映される
        // RectオブジェクトはRecyclerViewが用意している
        // メソッド終了時に、変更されたRectの値を使用してRecyclerViewが余白を計算する
    }
}