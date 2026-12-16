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

APK は固定の署名鍵で署名されています (更新インストールできます)。Play ストア経由ではないので、サイドロードで入れます。
同じ APK を K40 (Android 16) と Galaxy A25 (Android 17) の両方に入れられます。

1. `ScreenOffAssist_v1.0.1.apk` を端末にコピーする。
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
- この APK は自分用の固定鍵で署名されています。Play ストア向けの
  正式なリリース署名ではありません。
  自分用の端末に入れる分には問題ありませんが、Play ストアへの公開や
  他人への配布には使わないでください。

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

なお、ビルドした VM では Gradle の HTTP クライアントが egress プロキシ経由の
HTTPS 取得で Connection reset になる環境問題があり、依存 (AGP 8.7.2 と
AppCompat 1.7.0 とその推移的依存) を Maven で事前に `~/.m2/repository` へ
落とし、`settings.gradle` で `mavenLocal()` を先頭にして
`./gradlew assembleDebug --offline` でビルドした。
通常のネットワーク環境では `--offline` は不要で、
`./gradlew assembleDebug` のみでビルドできるはず。
また、Kotlin 標準ライブラリのバージョン揃え (`app/build.gradle` の
`resolutionStrategy.force`) は、ローカルの mavenLocal に Gradle Module
Metadata (`.module`) が無いために必要になった措置で、オンライン環境では
Gradle の Kotlin アライメントが同じことを自動で行う。

## 検証について

- VM でのビルド + `aapt2 dump badging` / `aapt2 dump xmltree` による
  マニフェスト確認まで実施。
- **実機での動作確認は未実施**。K40 / Galaxy A25 での実機確認が必要です。
  特に「デジタルアシスタントアプリの一覧に出るか」「ホーム長押しで画面がオフになるか」
  の2点を確認してください。

## ソース構成

| ファイル | 役割 |
| --- | --- |
| `app/src/main/AndroidManifest.xml` | Activity (MAIN/LAUNCHER + ASSIST) と AccessibilityService の宣言。権限は宣言しない |
| `app/src/main/java/jp/masamasa1029/screenoffassist/MainActivity.java` | 起動したら即ロック、サービス無効なら案内画面 |
| `app/src/main/java/jp/masamasa1029/screenoffassist/ScreenOffAccessibilityService.java` | `GLOBAL_ACTION_LOCK_SCREEN` で画面オフするユーザー補助サービス |
| `app/src/main/res/xml/accessibility_service_config.xml` | サービスの設定 (画面内容は取得しない) |
| `app/src/main/res/drawable/ic_launcher_*.xml` | 電源マークのベクターアイコン (PNG 不使用) |
