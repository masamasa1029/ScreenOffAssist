package jp.masamasa1029.screenoffassist;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * アプリの唯一の画面。
 *
 * <p>用語ガイド:</p>
 * <ul>
 *   <li>ASSIST: Android の「アシスト」機能。ホームボタン長押しや
 *       画面下の角からのスワイプで呼び出される
 *       「デジタルアシスタントアプリ」のこと。</li>
 *   <li>ユーザー補助 (Accessibility): 設定でオンにする
 *       ScreenOffAccessibilityService のこと。
 *       これが無効だと画面ロックはできない。</li>
 *   <li>透明テーマ: 画面が透けて見えるテーマ。
 *       ロック成功時はこの Activity をすぐ閉じるので、
 *       画面が一瞬表示されてチラつくのを防ぐ。</li>
 * </ul>
 *
 * <p>動作:</p>
 * <ol>
 *   <li>起動時にユーザー補助サービスが接続中なら、即ロックして閉じる。</li>
 *   <li>サービスが無効なら、案内画面を出して設定へ誘導する。</li>
 * </ol>
 *
 * <p>注意: テーマを NoDisplay (画面なし) にしてはいけない。
 * NoDisplay だと案内画面が出せなくなるため、透明テーマ + すぐ finish する
 * 方式にしている。</p>
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // サービスが接続中なら、画面を出さずに即ロックして閉じる。
        if (tryLockScreenAndFinish()) {
            return;
        }

        // ここに来たのはサービスが無効なときだけ。案内画面を出す。
        setContentView(R.layout.activity_main);

        TextView statusText = findViewById(R.id.status_text);
        statusText.setText(getString(R.string.status_disabled));

        Button openAccessibilityButton = findViewById(R.id.button_open_accessibility);
        openAccessibilityButton.setOnClickListener(view -> openAccessibilitySettings());

        Button openAssistButton = findViewById(R.id.button_open_assist);
        openAssistButton.setOnClickListener(view -> openAssistSettings());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 設定画面から戻ってきたときにサービスが有効になっていれば、
        // 案内画面を残さず即ロックする (アシスト起動時の流れと同じにする)。
        // ただし onCreate 直後の onResume では、案内画面を出す前に
        // tryLockScreenAndFinish() が既に呼ばれているので、
        // ここでロックされるのは「設定から戻ったとき」だけになる。
        // 案内画面が表示されていない状態 (ロック済みで finish 寸前) では
        // 何もしないよう、コンテンツが設定済みかどうかで判定する。
        if (findViewById(R.id.status_text) != null) {
            tryLockScreenAndFinish();
        }
    }

    /**
     * ロックを試み、成功したらこの Activity を閉じる。
     *
     * @return ロックできて閉じる場合は true、サービス未接続で閉じない場合は false
     */
    private boolean tryLockScreenAndFinish() {
        if (!ScreenOffAccessibilityService.isServiceConnected()) {
            return false;
        }
        boolean lockRequested = ScreenOffAccessibilityService.requestLockScreen();
        if (!lockRequested) {
            // 参照はあったがロック操作を渡せなかった場合。
            // 画面を出して案内するのではなく、短い通知だけ出して閉じる。
            Toast.makeText(this, R.string.lock_failed, Toast.LENGTH_SHORT).show();
        }
        // アニメーションなしで閉じる (チラつき防止)。
        finish();
        overridePendingTransition(0, 0);
        return true;
    }

    /**
     * ユーザー補助の設定画面を開く。
     */
    private void openAccessibilitySettings() {
        Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
        startActivity(intent);
    }

    /**
     * アシスト (デジタルアシスタントアプリ) の設定画面を開く。
     * まず音声入力 (アシスト) の設定を試み、開けなければ
     * デフォルトアプリの一覧を開く。
     */
    private void openAssistSettings() {
        Intent assistIntent = new Intent(Settings.ACTION_VOICE_INPUT_SETTINGS);
        if (assistIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(assistIntent);
            return;
        }
        Intent defaultAppsIntent = new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS);
        startActivity(defaultAppsIntent);
    }
}
