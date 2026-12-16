# AGENTS.md

## コマンド
| 用途 | コマンド |
|------|----------|
| 単体テストの実行 | `./gradlew testDebugUnitTest --tests "com.rmc8.android.urara.ui.util.RichTextParserTest"` |
| 全ユニット・UIテストの実行 | `./gradlew testDebugUnitTest` |
| Android Lintの実行 | `./gradlew lintDebug` |
| Kotlinフォーマット | `./gradlew ktlintFormat` / `./gradlew ktlintCheck` |
| デバッグAPKのビルド | `./gradlew assembleDebug` |
| CIと同等の確認 | `./gradlew testDebugUnitTest lintDebug ktlintCheck assembleDebug assembleRelease` |

- `JAVA_HOME`が未設定の場合はAndroid Studio同梱のJBRを指定してください。

## 参照ファイル
| 用途 | ファイル |
|------|----------|
| セットアップ・構成 | `docs/JA/README.ja.md` |
| デバッグ環境変数テンプレート | `.example.env` |
| ライセンス（GPLv3） | `LICENSE` |
| 英語版指示書 | `AGENTS.md` |

## 規約
- 開発はGitHub Flowで行い、`main`から作業ブランチを切ってPR経由でマージしてください。
- 変更後は`./gradlew testDebugUnitTest lintDebug ktlintCheck`を実行してください。PRのCIでは`assembleDebug`、`main`のCIでは`assembleRelease`も実行します。
- データ境界はインターフェースとFakeでテスト可能に保ってください。ViewModel・APIのテストはKtorの`MockEngine`、`FakeSessionStore`、`MainDispatcherRule`を使います。
- `Mutex`によるトークン更新の直列化と`didDoc`からのPDS URL解決を維持してください。
- セッションは`SessionCipher`（Android KeystoreのAES-GCM）経由で保存し、JWTやDPoP鍵を平文保存しないでください。`enc:v1:`の旧平文読み込みフォールバックは維持してください。
- ユーザー向け文字列は`app/src/main/res/values/strings.xml`と全ロケールの`app/src/main/res/values-<locale>/strings.xml`（`de`, `es`, `fr`, `ja`, `ko`, `pt`）に追加してください。翻訳漏れはLintエラーになります。
- 大きな画面・コンポーネントは単一ファイルを膨らませず、同一パッケージ内の用途別ファイル（例: `ProfileComponents.kt`, `ComposePostComponents.kt`）に分割してください。
- `AtProtoClient`は公開ファサードとし、ドメイン別XRPC呼び出しはinternalな`AtProto*Api`クラス、共通の認証/リフレッシュ/エラー処理は`AtProtoTransport`、モデルは`data/remote/model/AtProto*Models.kt`へ分割してください。
- `.env`、署名鍵、認証情報は絶対にコミットしないでください。
- Blueskyの商標やプロプライエタリなアセットを含めないでください。
