package com.example.englishvocabularyproject.ui

import android.view.ViewGroup
import android.widget.Button
import androidx.recyclerview.widget.RecyclerView
import com.example.englishvocabularyproject.data.DeckEntity

// デッキ一覧の文字列からボタンを作成、クリックされたデッキをMenuFragmentへ通知、選択中のボタンの色を変える
// 引数① decksデッキリスト（読み取り専用プロパティとして保持）
// 引数② onSelect：引数DeckEntity戻り値なしの関数（読み取り専用プロパティとして保持）
// 「: RecyclerView.Adapter<DeckAdapter.VH>()」：継承、ジェネリック型引数、親クラスのコンストラクタ呼び出し
class DeckAdapter(
    private val decks: List<DeckEntity>,
    private val onSelect: (DeckEntity) -> Unit
) : RecyclerView.Adapter<DeckAdapter.VH>() {

    // 選択中のデッキ（ボタンの色変更用）
    private var selectedDeckId: Int? = null

    // VH：RecyclerView.ViewHolderの略として付けたクラス名
    // ViewHolder：RecyclerViewの1項目分のViewを保持するオブジェクト
    // ViewHolder(btn)：今回のViewHolderは、Buttonそのものを1項目のViewとして扱っている（？）
    class VH(val btn: Button) : RecyclerView.ViewHolder(btn)

    // ボタンを作成する
    // onCreateViewHolder()：RecyclerViewが必要に応じて呼び出すメソッドで、表示に使うViewHolderを新しく生成する
    // override：親クラス定義のメソッドをオーバーライド
    // 「parent: ViewGroup」：生成する項目の親となるRecyclerView側のViewGroup
    // 「viewType: Int」：項目のViewの種類を表す整数（今回は全項目がButtonであるため、使用していない）
    // 「: VH」：戻り値（ViewHolder）
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        // ボタン生成
        // parent.context：親ViewのContext（Viewを生成するためにContextが必要）
        val btn = Button(parent.context).apply {
            layoutParams = ViewGroup.LayoutParams(
                // WRAP_CONTENT：中身に応じたサイズ
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            // minWidth：最小幅px TODO: dpにする
            minWidth = 300
            // minHeight：最小高px TODO: dpにする
            minHeight = 200
        }
        // このreturn時点では、デッキ名の設定は行われていない（ボタン生成とデータ設定は別のメソッドが担当）
        return VH(btn)
    }

    // RecyclerViewにデータの件数を教えるメソッド（decks.size：リストの要素数）
    // 「override fun getItemCount(): Int { return decks.size }」の省略した書き方（式本体構文）
    // RecyclerViewはこのメソッドを使ってAdapterが持つ項目数を把握し、表示位置やスクロール範囲、必要な項目の配置などを管理する。よって、このメソッドは必要
    override fun getItemCount() = decks.size

    // ボタンにデータを設定する（ViewHolderが保持しているViewに、指定された位置のデータを設定する）
    // onBindViewHolder()はRecyclerViewが必要なタイミングで呼び出す
    // 引数① 「holder: VH」：データを設定する対象のViewHolder
    // 引数② 「position: Int」：データの位置を表す整数
    // 一般的なRecyclerViewの実装でonCreateViewHolder()とonBindViewHolder()を分けるのは、Viewを再利用するから（生成済みのViewHolderやButtonに、表示する文字などを入れ替えるイメージ）
    override fun onBindViewHolder(holder: VH, position: Int) {
        // 指定位置のデッキ名を取得
        val deck = decks[position]
        // ViewHolderが保持しているButtonの文字を設定
        holder.btn.text = deck.name

        // ボタン押下時の処理
        holder.btn.setOnClickListener {

            // 選択状態を更新
            selectedDeckId = deck.deckId

            // 保持しておいたラムダ式を実行（MenuFragmentでは{ selectedDeck -> selectedDeckId = selectedDeck }としているので、「deck = "英検"」の場合は「selectedDeckId = "英検"」となる）
            // 関数を渡す側：MenuFragment、関数を実行する側：DeckAdapter
            onSelect(deck)

            // RecyclerViewにデータ全体の変更を通知する（選択状態の変更でボタンの背景色が変わるため、表示を更新する必要がある）
            // TODO: 選択状態が変わっただけなのに全権更新している。将来的には、以前選択されていた項目と新しく選択された項目だけを更新する方が良いかも
            notifyDataSetChanged()
        }

        // 選択状態の色
        // setBackgroundColor()：Buttonの背景色を設定するメソッド
        holder.btn.setBackgroundColor(
            // 0xFF90CAF9：16進数で表したARGB形式の色の値で、明るい水色
            // 分解すると
            // 0x 16進数　
            // FF Alpha（不透明度）255　（00: 完全に透明、FF: 完全に不透明）
            // 90 Red 144
            // CA Green 202
            // F9 Blue 249
            // .toInt()：Kotlinでは0xFF90CAF9のような値は符号付Intの正の範囲を超えるので、Longとして扱われる。
            // （続き）しかし、setBackgroundColorの引数はIntである
            // （続き）よって、32ビットのIntへ変換する必要がある（変更後は符号付整数として負の値になるが、色を表す32ビットのビットパターンは保持されるので問題ない）
            if (deck.deckId == selectedDeckId) 0xFF90CAF9.toInt()
            // 0xFFE0E0E0: 薄いグレー
            else 0xFFE0E0E0.toInt()
        )
    }

    // MenuFragmentから呼び出し、デッキ選択状態（DeckAdapter内のプロパティselectedDeckId：ボタンの色替え用　※MenuFragment内のプロパティselectedDeckId：クイズ画面に渡す用）を更新する
    fun setSelectedDeck(deckId: Int?) {

        // DeckAdapterのselectedDeckIdも更新する
        selectedDeckId = deckId

        // RecyclerViewのAdapterに対し、デッキリストが変更されたので一覧を更新するよう通知する
        // deckListの中身を変更しただけではRecyclerViewが自動的に変更を検知するとは限らないため、明示的に通知している
        notifyDataSetChanged()
    }
}