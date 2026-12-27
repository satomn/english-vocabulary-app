package com.example.englishvocabularyproject.viewmodel

import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.englishvocabularyproject.data.ocr.model.OcrTextItem
import com.example.englishvocabularyproject.data.ocr.model.TextCategory
import kotlin.text.category
import com.example.englishvocabularyproject.data.ocr.model.OcrGroupPair
import com.example.englishvocabularyproject.data.ocr.OcrGroupBuilder
import com.example.englishvocabularyproject.data.ocr.OcrWordPairBuilder
import com.example.englishvocabularyproject.data.ocr.model.OcrWordPair
import com.example.englishvocabularyproject.ui.ocr.OcrRegistrationState

class OcrViewModel : ViewModel() {

    // 選択された画像のURI
    // MutableLiveData：値変更可能な監視データ保持クラス
    // _imageUri.value = uri とすると、選択されたURIを更新できる
    // 初期値null（画像選択前の状態）
    private val _imageUri = MutableLiveData<Uri?>(null)

    // 選択された画像のURI
    // LiveData：変更不可
    // 外部から参照するための読み取り専用LiveData
    val imageUri: LiveData<Uri?> = _imageUri

    // OCRで認識した文字の一覧
    // 初期値emptyList()：要素が0件のリストを生成する関数（OCR実行前の状態）
    private val _textItems = MutableLiveData<List<OcrTextItem>>(emptyList())

    // OCRで認識した文字の一覧
    // 外部から参照するための読み取り専用LiveData
    val textItems: LiveData<List<OcrTextItem>> = _textItems

    // 次に作成するグループID
    private var nextGroupId = 0

    // 確定済みのペア情報を保持する
    // 初期値：emptyList()
    private val _groupPairs = MutableLiveData<List<OcrGroupPair>>(emptyList())

    // 確定済みのペア情報
    // 外部からペア情報を参照するためのLiveData
    val groupPairs: LiveData<List<OcrGroupPair>> = _groupPairs

    // 次に発行するペア（英・日）ID
    private var nextPairId = 0

    // OCR要素からグループを生成するためのインスタンス
    private val groupBuilder = OcrGroupBuilder()

    // 確定済みペアから登録準備用データを生成するためのインスタンス
    private val wordPairBuilder = OcrWordPairBuilder()

    // 確認・編集画面で使用する登録候補
    private val _reviewWordPairs = MutableLiveData<List<OcrWordPair>>(emptyList())

    // 外部から参照するための登録候補
    val reviewWordPairs: LiveData<List<OcrWordPair>> = _reviewWordPairs

    // OCR登録処理の現在の状態
    private val _registrationState =
        MutableLiveData<OcrRegistrationState>(
            OcrRegistrationState.IDLE
        )

    // 外部から参照するための登録処理状態
    val registrationState: LiveData<OcrRegistrationState> = _registrationState

    // 確認画面で登録候補が変更されたか
    private var isReviewModified = false

    // 選択画像のURIをセットする
    fun setImageUri(uri: Uri?) {

        // 画像変更に伴い、ペア情報を初期化する
        resetPairs()

        _imageUri.value = uri

        // 画像が変更されたら以前のOCR結果を削除する
        _textItems.value = emptyList()

        // グループIDを初期化
        nextGroupId = 0
    }

    // OCR認識結果を保存する
    fun setTextItems(items: List<OcrTextItem>) {

        // OCR認識結果の更新（OCR再実行）に伴い、ペア情報を初期化する
        resetPairs()

        // 次のグループIDを設定
        // mapNotNull：各要素を指定した値へ変換し、nullを除外したリストを返す
        // maxOrNull：リストの最大値を取得、リストが空の場合はnullを返す
        nextGroupId = (items.mapNotNull { it.groupId }.maxOrNull() ?: -1) +1

        _textItems.value = items
    }

//    // 指定された文字の分類状態（赤・青）を変更する
    // 指定された文字（複数で1センテンスグループ化OK）を分類する
    // 引数①itemId：OCRで認識した文字領域を区別するためのID
    // 引数②category：ユーザーの操作によってWORDやMEANINGなどに変更する
    fun updateCategory(
//        itemId: Int,
        itemIds: Set<Int>,
        category: TextCategory
    ) {

        // 現在の認識結果（OCRで認識した文字の一覧）を取得
        val currentItems = _textItems.value ?: return

        // 選択されたOCR要素が存在しない場合は処理しない
        // none()：指定した条件を満たす要素が1件も存在しない場合にtrueを返す
        if (currentItems.none {it.id in itemIds }) {
            return
        }

        // 分類変更前に所属していたグループIDを取得
        val affectedGroupIds = currentItems

            .filter { item ->

                item.id in itemIds
            }

            // null除外
            .mapNotNull { item ->

                item.groupId
            }

            // 重複除外
            .toSet()

        // 分類状態に応じてグループIDを決定
        val groupId = if (category == TextCategory.UNASSIGNED) {

            // 分類解除の場合はグループ所属も解除
            null
        } else {

            // 新しいグループIDを発行
            // （変数）++：現在の値を返してから1増やす
            // ++（変数）：1増やしてから値を返す
            nextGroupId++
        }

        // 選択されたOCR要素の分類状態とグループIDを更新
        // .map：リストの各要素を変換し、新しいリストを作成する関数
        val updatedItems = currentItems.map { item ->

            // 引数で指定したitemIdを、引数で指定したcategoryに変換
//            if (item.id == itemId) {
            if (item.id in itemIds) {

                // .copy：元のオブジェクトを元に新しいオブジェクトを作成する（categoryおよびgroupIdだけを変更し、それ以外のプロパティは引き継ぐ）
                item.copy(
                    category = category,
                    groupId = groupId
                )

            } else {

                // 変更しない要素は、copyせず元のオブジェクトを再利用
                item
            }
        }

        // 分類変更の影響を受けるペアを解除
        removePairsByGroupIds(affectedGroupIds)

        // 更新後のOCR認識結果を保存
        // 新しいリストをLiveDataへ設定する
        // 新しいリストをLiveDataに再代入することで、LiveDataを監視しているFragmentへ変更を通知する
        // （続き）各Fragmentから「ocrViewModel.textItems.observe(viewLifecycleOwner) { items -> // 分類状態に応じて文字色変更}」などとして画面表示を変更できる (TODO)
        _textItems.value = updatedItems
    }

    // 英語グループと日本語訳グループのペアを生成する
    // 戻り値：ペア生成の 成功 or 失敗
    fun createPair(
        wordGroupId: Int,
        meaningGroupId: Int
    ): Boolean {

        // 現在のOCR認識結果を取得
        val currentItems = _textItems.value.orEmpty()

        // 現在のペア情報を取得
        val currentPairs = _groupPairs.value.orEmpty()

        // 指定された英語グループが存在するか確認
        // any()：指定された条件を満たす要素が1件以上あるか判定（ある：true, ない：false）
        val wordExists = currentItems.any { item ->

            item.groupId == wordGroupId &&
                    item.category == TextCategory.WORD
        }

        // 指定された日本語訳グループが存在するか確認
        // any()：指定された条件を満たす要素が1件以上あるか判定（ある：true, ない：false）
        val meaningExists = currentItems.any { item ->

            item.groupId == meaningGroupId &&
                    item.category == TextCategory.MEANING
        }

        // 指定されたグループが存在しない場合は処理しない（どちらか一方でも存在しなければNG）
        if (!wordExists || !meaningExists) {

            return false
        }

        // 同じグループ同士のペアリングを防止
        if (wordGroupId == meaningGroupId) {

            return false
        }

        // 指定されたグループが既にペアリングされているか確認する
        // any()：指定された条件を満たす要素が1件以上あるか判定（ある：true, ない：false）
        val alreadyPaired = currentPairs.any { pair ->

            pair.wordGroupId == wordGroupId ||
                    pair.meaningGroupId == meaningGroupId
        }

        // 既にペアリングされている場合は処理しない
        if (alreadyPaired) {

            return false
        }

        // 新しいペアを生成
        val newPair = OcrGroupPair(
            id = nextPairId++,
            wordGroupId = wordGroupId,
            meaningGroupId = meaningGroupId
        )

        // 現在のペア情報に新しいペアを追加
        _groupPairs.value = currentPairs + newPair

        // ペア生成に成功
        return true
    }

    // 指定されたペアを解除する
    fun removePair(pairId: Int): Boolean {

        // 現在のペア情報を取得
        val currentPairs = _groupPairs.value.orEmpty()

        // 指定されたペアが存在するか確認
        val pairExists = currentPairs.any { pair ->

            pair.id == pairId
        }

        // 指定されたペアが存在しない場合は処理しない
        if (!pairExists) {

            return false
        }

        // 指定されたペア以外を抽出
        val updatedPairs = currentPairs.filter { pair ->

            pair.id != pairId
        }

        // 更新後のペア情報を保存
        _groupPairs.value = updatedPairs

        // ペア解除に成功
        return true
    }

    // 指定されたグループに関連するペアを解除する
    // 分類変更時に関連するペアを解除したい
    private fun removePairsByGroupIds(
        groupIds: Set<Int>
    ) {

        // 対象となるグループが存在しない場合は処理しない
        if (groupIds.isEmpty()) {

            return
        }

        // 現在のペア情報を取得
        val currentPairs = _groupPairs.value.orEmpty()

        // 指定されたグループに関連しないペアを抽出
        val updatedPairs = currentPairs.filter { pair ->

            // !in：含まれていない = true
            pair.wordGroupId !in groupIds &&
                    pair.meaningGroupId !in groupIds
        }

        // 更新後のペア情報を保存
        _groupPairs.value = updatedPairs
    }

    // ペア情報とペアIDを初期化する
    private fun resetPairs() {

        // 確定済みのペア情報を空にする
        _groupPairs.value = emptyList()

        // ペアIDを初期値に戻す
        nextPairId = 0

        // 現在の登録候補と変更状態を初期化
        discardReviewWordPairs()

        // 登録処理の状態を初期化
        _registrationState.value =
            OcrRegistrationState.IDLE
    }

    // 確定済みペアから登録準備用データを生成する
    fun buildWordPairs(): List<OcrWordPair> {

        // 現在のOCR認識結果を取得
        val currentItems = _textItems.value.orEmpty()

        // 現在の確定済みペア情報を取得
        val currentPairs = _groupPairs.value.orEmpty()

        // OCR要素からグループ単位のデータを生成
        val groups = groupBuilder.build(currentItems)

        // 確定済みペアから登録準備用データを生成
        return wordPairBuilder.build(
            groups,
            currentPairs
        )
    }

    // 確認画面で使用する登録候補を準備する
    fun prepareReviewWordPairs(): Boolean {

        // 現在の登録候補と変更状態を初期化
        discardReviewWordPairs()

        // 確定済みペアの件数を取得
        val sourcePairCount =
            _groupPairs.value.orEmpty().size

        // 確定済みペアが存在しない場合は処理しない
        if (sourcePairCount == 0) {

            return false
        }

        // 確定済みペアから登録候補を生成
        val wordPairs = buildWordPairs()

        // 変換前後の件数が異なる場合は処理しない
        if (sourcePairCount != wordPairs.size) {

            return false
        }

        // 生成された登録候補を保持
        _reviewWordPairs.value = wordPairs

        // 登録候補の準備に成功
        return true
    }

    // 登録処理を開始する
    fun startRegistration(): Boolean {

        // 登録処理を開始できる状態であるか確認
        if (_registrationState.value != OcrRegistrationState.IDLE) {
            return false
        }

        // 登録処理中の状態へ変更する
        _registrationState.value =
            OcrRegistrationState.REGISTERING

        // 登録処理を開始できたことを返す
        return true
    }

    // 登録処理が正常に完了したことを記録する
    fun completeRegistration() {

        // 登録処理中でない場合は処理しない
        if (_registrationState.value != OcrRegistrationState.REGISTERING) {
            return
        }

        // 登録成功状態へ変更
        _registrationState.value =
            OcrRegistrationState.SUCCESS
    }

    // 登録処理が失敗したことを記録する
    fun failRegistration() {

        // 登録処理中でない場合は処理しない
        if (_registrationState.value != OcrRegistrationState.REGISTERING) {
            return
        }

        // 再び登録操作が可能な状態へ変更
        _registrationState.value =
            OcrRegistrationState.IDLE
    }

    // 指定された登録候補の文字列を更新する
    fun updateReviewWordPair(
        pairId: Int,
        word: String,
        meaning: String
    ): Boolean {

        // 現在の登録候補を取得
        val currentPairs = _reviewWordPairs.value.orEmpty()

        // 更新対象の登録候補を取得
        val targetPair = currentPairs.find {
            it.id == pairId
        } ?: return false

        // 文字列の前後の空白を取り除く
        val updatedWord = word.trim()
        val updatedMeaning = meaning.trim()

        // いずれかの文字列が空の場合は更新しない
        if (
            updatedWord.isBlank() ||
            updatedMeaning.isBlank()
        ) {

            return false
        }

        // 文字列に変更がない場合は更新処理を行わない
        if (
            targetPair.word == updatedWord &&
            targetPair.meaning == updatedMeaning
        ) {

            return true
        }

        // 指定された登録候補のみ更新
        val updatedPairs = currentPairs.map { pair ->

            if (pair.id == pairId) {

                // copy()：新しいインスタンスを生成
                // （続き）その際、指定したプロパティのみ変更したものを使い、指定していないものは元の値を引き継ぐ
                pair.copy(
                    word = updatedWord,
                    meaning = updatedMeaning
                )

            } else {

                pair
            }
        }

        // 登録候補が変更されたことを保持
        isReviewModified = true

        // 更新後の登録候補を保持（LiveDataに更新後のリストを設定）
        // OcrReviewFragmentでreviewWordPairsを監視している
        _reviewWordPairs.value = updatedPairs

        // 更新に成功
        return true
    }

    // 指定された登録候補を削除する
    fun removeReviewWordPair(
        pairId: Int
    ): Boolean {

        // 現在の登録候補を取得
        val currentPairs =
            _reviewWordPairs.value.orEmpty()

        // 削除対象の登録候補が存在するか確認
        val pairExists = currentPairs.any { pair ->

            pair.id == pairId
        }

        // 削除対象が存在しない場合は処理しない
        if (!pairExists) {

            return false
        }

        // 指定された登録候補を除外する
        val updatedPairs = currentPairs.filter { pair ->

            pair.id != pairId
        }

        // 登録候補が変更されたことを保持
        isReviewModified = true

        // 削除後の登録候補を保持（LiveDataに更新後のリストを設定）
        // OcrReviewFragmentでreviewWordPairsを監視している
        _reviewWordPairs.value = updatedPairs

        // 削除に成功
        return true
    }

    // 登録候補が変更されたかを取得
    fun hasReviewChanges(): Boolean {

        return isReviewModified
    }

    // 確認・編集画面の登録候補を破棄する
    fun discardReviewWordPairs() {

        // 登録候補を初期化
        _reviewWordPairs.value = emptyList()

        // 変更状態を初期化
        isReviewModified = false
    }

    // OCR作業状態を初期化する
    fun clear() {

        // ペア情報を初期化
        resetPairs()

        // 画像URIを初期化
        _imageUri.value = null

        // 認識結果を初期化
        _textItems.value = emptyList()

        // グループIDを初期化
        nextGroupId = 0
    }
}