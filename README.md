# NotifyFilter (Android / Java)

`spec.md` をもとに実装した Android 通知フィルタアプリです。

## 主な機能

- 通知監視 (`NotificationListenerService`)
- 通知フィルタリング（ローカル判定）
- 許可/ブロック通知をアプリ内一覧に保存・表示
- 一覧タップで通知の `contentIntent` 実行（可能な場合）
- 一覧の長押し/スワイプで削除
- 通知一覧は常時All表示（許可=ベル / ブロック=斜線ベルのアイコン表示）+ アプリ別/種類別タブでグループ表示
- 通知内容から複数種類タグ（例: `Important`, `Finance`, `Promo`）を付与
- パーソナライズ設定で「どの種類を通すか」をユーザが選択可能
- ホームウィジェットで最新通知の概要表示

## 技術スタック

- Java 17
- Android SDK 35
- Room
- LiveData / ViewModel
- Material Components

## 起動手順

1. Android Studio で本プロジェクトを開く
2. Gradle Sync
3. 実機でインストール・起動
4. アプリ内ボタンから通知アクセス権限を有効化

## テスト

```bash
./gradlew test
```

## 開発時のショートカット

毎回長いコマンドを打たなくていいように `Makefile` を用意しています。

```bash
# エミュレーター起動（初回は別ターミナルで）
make emulator

# app + demo を同時インストール
make install

# app / demo を前面起動
make run
```

個別実行:

```bash
make install-app
make install-demo
make run-app
make run-demo
make devices
```

別の AVD を使う場合:

```bash
make emulator AVD=Pixel_8_Pro
```

## 注意点

- 通知の「タップ再現」は `PendingIntent(contentIntent)` が存在する通知で有効です
- フィルタはローカルのヒューリスティック実装です。将来的にオンデバイスモデルへ差し替えしやすいよう `LocalFilterEngine` を分離しています
- 通知分類は `LlmBackedFilterEngine` 経由（LLM優先）で実行し、LLM失敗時のみ `LocalFilterEngine` にフォールバックします
- `LlamaCppNotificationLlmClassifier` は `llama.cpp` ネイティブブリッジを呼び出します。`libnotifyfilter_llama.so` 未配置またはモデル未配置時は自動でフォールバックします
- GGUFモデルの既定配置先は `files/models/notifyfilter.gguf` です
- モデルは `app/src/main/assets/models/notifyfilter.gguf` を同梱し、初回推論時に `files/models/notifyfilter.gguf` へ自動展開します
- JNIエントリポイントは `app/src/main/cpp/notifyfilter_llama_jni.cpp` です（llama.cppを呼び出して推論）
- llama.cpp本体は `third_party/llama.cpp` を参照します
- ネイティブABIは `arm64-v8a` のみ有効です
- 端末再起動・アプリアップデート後は `BootCompletedReceiver` が通知リスナー再バインドを要求します（通知アクセス権限が有効な場合）
- 外部通信は行いません
- 通知ステータスアイコンは [Heroicons](https://heroicons.com/)（MIT License）を使用しています
