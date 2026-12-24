# 画面オフアシスト (ScreenOff Assist) v1.0.1

ホームボタン長押し (アシスト) で画面をオフにするだけの、最小の Android アプリ。
広告なし、ネットワーク通信なし、余計な権限なし。

- パッケージ名: `jp.masamasa1029.screenoffassist`
- 言語: Java のみ (Kotlin 不使用)
- minSdk 28 (Android 9)、targetSdk / compileSdk 35 (Android 15)
- 依存: AndroidX AppCompat のみ

## 仕組み

1. このアプリを「デジタルアシスタントアプリ」に設定する。
   `MainActivity` に `android.intent.action.ASSIST` の intent-filter が付いているため、
   設定の「デジタルアシスタントアプリ」の一覧に出てくる。
2. ホームボタン長押し (3ボタンナビ) や、画面下の角からのスワイプ (ジェスチャーナビ) で
   アシストが呼ばれると、`MainActivity` が起動する。
3. `MainActivity` は、ユーザー補助サービス
   (`ScreenOffAccessibilityService`) が接続中なら、即座に
   `performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)` を呼んで画面をオフにし、
   自分自身を閉じる。画面は出さない (透明テーマ + 即 finish)。

### なぜ指紋解除が維持されるのか

画面オフには2つの方式がある。

- **デバイス管理者方式**: `DevicePolicyManager.lockNow()` でロックする。
  こちらは次回の解除で PIN / パターン入力が必須になり、指紋が使えないことがある。
- **ユーザー補助方式 (このアプリ)**: AccessibilityService の
  `GLOBAL_ACTION_LOCK_SCREEN` (API 28 から) でロックする。
  これは電源ボタンを押したときと同じ挙動で、解除時に指紋がそのまま使える。

このアプリは後者だけを使う。デバイス管理者権限は使わない。
また、画面の内容は読み取らない
(`canRetrieveWindowContent="false"`、イベントも `typeWindowStateChanged` のみ)。

## インストール手順

APK は [Releases](https://github.com/masamasa1029/ScreenOffAssist/releases) から
ダウンロードできます。固定の署名鍵で署名されているため、
更新インストールできます。Play ストア経由ではないので、
サイドロードで入れます。

1. Releases から `ScreenOffAssist_v1.0.1.apk` をダウンロードして
   端末にコピーする。
2. 端末で APK を開いてインストールする。
   初回は「不明なアプリのインストール」を許可する必要がある。
3. アプリを開く。案内画面が出るので「ユーザー補助の設定を開く」をタップし、
   ユーザー補助の一覧で「画面オフアシスト」をオンにする。
   (設定 > ユーザー補助 > 画面オフアシスト、でも同じ)
4. 案内画面に戻り「アシスタントの設定を開く」をタップし、
   「デジタルアシスタントアプリ」で本アプリ (画面オフアシスト) を選ぶ。
   (設定 > アプリ > デフォルトアプリ > デジタルアシスタントアプリ、でも同じ)
5. 試す:
   - 3ボタンナビ: ホームボタンを長押し
   - ジェスチャーナビ: 画面下の左右どちらかの角から斜め上にスワイプ

   画面がすぐオフになれば成功。

## 元に戻す手順

1. 設定 > アプリ > デフォルトアプリ > デジタルアシスタントアプリ で、
   Google (または Gemini) を選び直す。
   これでホーム長押しは元の Google アシスタント / Gemini に戻る。
2. 設定 > ユーザー補助 > 画面オフアシスト をオフにする (任意)。

## アンインストール手順

1. 上の「元に戻す手順」でデジタルアシスタントを Google に戻す。
   (戻さなくてもアンインストールはできるが、戻しておくのが安全)
2. 設定 > ユーザー補助 > 画面オフアシスト がオンならオフにする。
3. 設定 > アプリ > 画面オフアシスト > アンインストール。
   またはホーム画面のアイコンを長押ししてアンインストール。

## 注意事項

- アシスタントに設定すると、そのジェスチャーで Gemini / Google アシスタントは
  出なくなります。「OK Google」の音声起動は別経路なので、設定次第では使えます。
- 「画面オフ」は「ロック」と同じことです。このアプリで画面をオフにすると、
  端末はロック状態になります。解除は指紋・顔・PIN など、普段の設定どおりです。
- ユーザー補助サービスをオフにすると、アシストで呼んでも画面はオフになりません。
  その場合はアプリを開くと案内画面が出ます。
- Releases の APK は作者の固定鍵で署名されています。Play ストア経由の
  配布ではないため、インストール時に警告が出る場合があります。
  自分でビルドして配布する場合は、自分の署名鍵を使ってください
  (署名が違う APK は更新インストールできません)。

## ビルド方法

ビルド環境: Ubuntu 24.04、OpenJDK 17.0.21.1、Gradle 8.11、
Android Gradle Plugin 8.7.2、Android SDK (platforms;android-35、
build-tools;35.0.0、platform-tools)。

```sh
export ANDROID_HOME=$HOME/Android/sdk
export PATH=$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH
cd ScreenOffAssist
./gradlew assembleDebug --no-daemon --max-workers=1
# 成果物: app/build/outputs/apk/debug/app-debug.apk
```

メモリが少ない環境では、Gradle のヒープを 1536MB 以下にすること
(`gradle.properties` の `org.gradle.jvmargs=-Xmx1536m` 参照)。

依存は AndroidX AppCompat のみです。通常のネットワーク環境では
`./gradlew assembleDebug` のみでビルドできます。

## 検証について

- ビルド + `aapt2 dump badging` / `aapt2 dump xmltree` による
  マニフェスト確認を実施。
- 実機で、デジタルアシスタントアプリの一覧に出ること、ユーザー補助
  サービス経由で画面オフまで行くことを確認済み。
- ただしアシスタント起動のジェスチャーは端末・OS によって異なります。
  画面下の角からのスワイプでアシスタントが起動しない機種もあります
  (その場合はホームボタン長押しなど、別の起動経路が必要です)。

## ソース構成

| ファイル | 役割 |
| --- | --- |
| `app/src/main/AndroidManifest.xml` | Activity (MAIN/LAUNCHER + ASSIST) と AccessibilityService の宣言。権限は宣言しない |
| `app/src/main/java/jp/masamasa1029/screenoffassist/MainActivity.java` | 起動したら即ロック、サービス無効なら案内画面 |
| `app/src/main/java/jp/masamasa1029/screenoffassist/ScreenOffAccessibilityService.java` | `GLOBAL_ACTION_LOCK_SCREEN` で画面オフするユーザー補助サービス |
| `app/src/main/res/xml/accessibility_service_config.xml` | サービスの設定 (画面内容は取得しない) |
| `app/src/main/res/drawable/ic_launcher_*.xml` | 電源マークのベクターアイコン (PNG 不使用) |

## ライセンス

MIT License です。詳細は [LICENSE](LICENSE) を参照してください。
