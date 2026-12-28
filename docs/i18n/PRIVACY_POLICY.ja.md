# プライバシーポリシー — WindE6B

**発効日：** 2026年12月28日  
**開発者：** Northfield Software LTD (Maani Singh)  
**住所：** 89 Queens Head Road, Birmingham, UK  
**連絡先：** maanindersinghsidhu@gmail.com  

## 1. オフラインファーストの動作とローカルストレージ
WindE6Bは、すべてのE6B風三角形計算、滑走路横風分解、ISA密度/気圧高度計算、およびICAO METAR/TAFデコードをデバイス上で100%ローカルに実行します。航空機プロファイル、ナブログ区間、およびデコードされたMETAR履歴は、デバイス上のローカルRoomデータベースおよびDataStoreプリファレンスに保存されます。

## 2. オプションのクラウド同期とGoogleサインイン
Googleでのサインインは厳密に任意です。デバイス間で航空機プロファイルやナブログを同期するためにサインインを選択した場合、WindE6BはGoogle Credential ManagerおよびFirebase Authentication（Identity Platform テナント `wind-e6b-arzxg`）を使用し、お客様のプライベートなオーナー権限付きCloud Firestoreパス（`/users/{uid}/...`）にのみ同期された飛行計画記録を保存します。

## 3. オプションのAIフライト前ブリーファー
ProのAIフライト前気象 &amp; 口述試験ブリーファーを起動すると、貼り付けたMETAR/TAF文字列とルートサマリーが、気象リスクサマリーと口述準備の質問を生成するためだけに Firebase AI Logic（`gemini-2.5-flash`）に送信されます。個人識別子や位置情報のテレメトリは送信されません。

## 4. 権限と広告
WindE6Bは、機密性の高いランタイム権限（位置情報、カメラ、マイク、連絡先へのアクセスなし）を一切要求せず、広告やサードパーティの広告トラッカーも一切表示しません。

## 5. データ削除
アプリ内でいつでもローカルの区間やプロファイルを削除したり、設定でサインアウトしたり、`maanindersinghsidhu@gmail.com` に連絡して同期されたクラウドデータの削除を要求することができます。
