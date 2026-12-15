<p align="center">
  <img src="../images/urara.jpeg" alt="Urara Logo" width="240" />
</p>

# Urara

Kotlinで開発している、シンプルで軽快なAndroid向けBluesky（AT Protocol）クライアントです。

[English README](../../README.md)

## 主な機能

- アプリパスワード認証: Blueskyのアプリパスワードでサインインし、`didDoc`から実際のPDSエンドポイントを解決します。トークン更新は`Mutex`で直列化しています。
- ホームタイムライン: `LazyColumn`によるスクロール表示、引っ張って更新、カーソルでの追加読み込み、画像グリッド、UTF-8バイトオフセット（`facets`）によるリッチテキスト表示に対応しています。
- 楽観的UI更新: いいね・リポストを即座にUIへ反映し、通信失敗時は自動でロールバックします。新規テキスト投稿にも対応しています。
- モダンなAndroid UI: Material 3（Dynamic Color対応）、Edge-to-Edge、Android 13以降のモノクロテーマアイコンに対応しています。

## 技術スタック

| 領域 | 採用技術 |
| --- | --- |
| 言語・UI | Kotlin, Jetpack Compose (Material 3), Navigation Compose |
| DI・非同期 | Hilt, Kotlin Coroutines & Flow |
| 通信・JSON | Ktor Client (OkHttp), `kotlinx.serialization` |
| 画像・永続化 | Coil 3, Jetpack DataStore |
| テスト | JUnit4, `kotlinx-coroutines-test`, Ktor `MockEngine`, Robolectric, Compose UI Test |

## 動作環境

- **Android SDK 37.1**が導入されたAndroid Studio（`minSdk = 26` / `targetSdk = 37`）
- **JDK 17以上**（Android Studio同梱のJBRで動作します）

## セットアップ

1. リポジトリをクローンし、Android Studioで開きます。

   ```bash
   git clone https://github.com/rmc8/Urara.git
   ```

2. デバッグ時にログイン入力を省略したい場合は、`.example.env`を`.env`にコピーしてテスト用アカウント情報を記入します（任意）。

   ```bash
   cp .example.env .env
   ```

   > [!IMPORTANT]
   > `.env`は`debug`ビルド時のみ`BuildConfig.DEV_BSKY_*`に読み込まれ、Git管理から除外されています。`.env`や認証情報は絶対にコミットしないでください。

3. デバッグAPKをビルドします。

   ```bash
   ./gradlew assembleDebug
   ```

   > [!TIP]
   > ターミナルで`JAVA_HOME`が未設定の場合は、Android Studio同梱のJBRを指定してください。
   > `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew assembleDebug`

## テスト

実機やエミュレータなしで、ローカルのユニットテストとRobolectric Compose UIテストを実行できます。

```bash
./gradlew testDebugUnitTest
```

特定のテストクラスだけを実行する場合は以下のように指定します。

```bash
./gradlew testDebugUnitTest --tests "com.rmc8.android.urara.ui.util.RichTextParserTest"
```
