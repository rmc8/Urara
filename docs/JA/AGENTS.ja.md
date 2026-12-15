# AGENTS.md

## コマンド
| 用途 | コマンド |
|------|----------|
| 単体テストの実行 | `./gradlew testDebugUnitTest --tests "com.rmc8.android.urara.ui.util.RichTextParserTest"` |
| 全ユニット・UIテストの実行 | `./gradlew testDebugUnitTest` |
| デバッグAPKのビルド | `./gradlew assembleDebug` |

- `JAVA_HOME`が未設定の場合はAndroid Studio同梱のJBRを指定してください。

## 参照ファイル
| 用途 | ファイル |
|------|----------|
| セットアップ・構成 | `docs/JA/README.ja.md` |
| デバッグ環境変数テンプレート | `.example.env` |
| ライセンス（GPLv3） | `LICENSE` |
| 英語版指示書 | `AGENTS.md` |

## 規約
- データ境界はインターフェースとFakeでテスト可能に保ち、変更後は`./gradlew testDebugUnitTest`を実行してください。
- `Mutex`によるトークン更新の直列化と`didDoc`からのPDS URL解決を維持してください。
- `.env`、署名鍵、認証情報は絶対にコミットしないでください。
- Blueskyの商標やプロプライエタリなアセットを含めないでください。
