English Vocabulary App
OCRを活用した英語（単語・文章）学習支援Androidアプリ

1. アプリ概要

英単語の登録から復習までを効率化する、ユーザー専用の単語・文章帳アプリ。

<img width="220" alt="Screenshot_20261227_161455" src="https://github.com/user-attachments/assets/b869ad34-7bbf-4050-a6f8-04aee603f264" />
<img width="220" alt="Screenshot_20261227_161501" src="https://github.com/user-attachments/assets/b2f41397-425c-494a-92a4-3e1cb97a6875" />
<img width="220" alt="Screenshot_20261227_161506" src="https://github.com/user-attachments/assets/c4c60ed9-440c-4afa-b4ab-2e3176a36d50" />


2. 開発背景・解決したい課題

ユーザーが既に保持している本をそのまま使用して、忘却曲線に基づく英単語・文章復習を行えるようにする。
単語・文章帳を作成する際の手入力の負担軽減と、効率的な復習の実現。

3. 主な機能

デッキ管理・忘却曲線を考慮した出題・OCR文字認識・手動ペアリング・CSV出入力。

OCRによる学習データ作成画面

<img width="220" alt="Screenshot_20261227_161314" src="https://github.com/user-attachments/assets/cef586df-bd7c-4dfa-8af7-3ecbe525fe4d" />
<img width="220" alt="Screenshot_20261227_161351" src="https://github.com/user-attachments/assets/efee1cfe-cf0c-46c1-a4d4-6419412d4366" />
<img width="220" alt="Screenshot_20261227_161410" src="https://github.com/user-attachments/assets/172b371a-8de9-4407-87de-bc6cf7edb0f2" />



4. 使用技術
Kotlin、Android SDK、SQLite、ML Kit、Coroutines、LiveData、Git

5. アーキテクチャ
Activity / Fragment
ViewModel
Repository
DAO / Room

6. 技術的に工夫した点

OCR座標と画面座標の変換、文字の分類・グループ化、ペアリング状態の管理、トランザクションによる一括登録、ライフサイクルへの対応。

7. ビルド・実行方法

（追記予定）

8. 今後の改善予定

自動ペアリング、学習履歴の可視化、UI・UXの改善。
