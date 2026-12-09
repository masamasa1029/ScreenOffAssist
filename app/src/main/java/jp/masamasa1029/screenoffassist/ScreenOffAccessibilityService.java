package jp.masamasa1029.screenoffassist;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

/**
 * 画面ロックだけを行うユーザー補助サービス。
 *
 * <p>用語ガイド:</p>
 * <ul>
 *   <li>AccessibilityService (ユーザー補助サービス):
 *       画面の操作を代行できるシステムの仕組み。
 *       ここでは画面ロック (GLOBAL_ACTION_LOCK_SCREEN) だけに使う。</li>
 *   <li>GLOBAL_ACTION_LOCK_SCREEN:
 *       電源ボタンを押したときと同じ「画面オフ+ロック」を実行する操作。
 *       API 28 から使える。デバイス管理者方式と違い、解除時に指紋が使える。</li>
 *   <li>static なサービス参照:
 *       システムがこのサービスを起動したときに、自分自身への参照を
 *       クラス変数に保持しておく仕組み。MainActivity はここ経由でロックを呼ぶ。</li>
 * </ul>
 *
 * <p>このサービスは画面の内容を読み取らない。
 * accessibility_service_config.xml で canRetrieveWindowContent を
 * false にしている。</p>
 */
public class ScreenOffAccessibilityService extends AccessibilityService {

    /** 現在システムに接続中のサービス実体。未接続のときは null。 */
    private static volatile ScreenOffAccessibilityService connectedService = null;

    /**
     * サービスがシステムに接続されたときに呼ばれる。
     * 自分自身への参照を保持する。
     */
    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        connectedService = this;
    }

    /**
     * サービスとの接続が切れたときに呼ばれる。
     * 保持していた参照を破棄する (古い参照でロックを呼ばないため)。
     */
    @Override
    public boolean onUnbind(android.content.Intent intent) {
        connectedService = null;
        return super.onUnbind(intent);
    }

    /**
     * サービスが破棄されるときに呼ばれる。参照の破棄を念のためここでも行う。
     */
    @Override
    public void onDestroy() {
        connectedService = null;
        super.onDestroy();
    }

    /**
     * 画面の変化を受け取るコールバック。
     * このアプリは画面の内容を見ないので、何もしない。
     */
    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // 何もしない (画面ロックだけが目的のため)。
    }

    /**
     * サービスが中断されたときに呼ばれるコールバック。何もしない。
     */
    @Override
    public void onInterrupt() {
        // 何もしない。
    }

    /**
     * サービスが現在接続中かどうかを返す。
     *
     * @return 接続中なら true、未接続 (ユーザー補助で無効) なら false
     */
    public static boolean isServiceConnected() {
        return connectedService != null;
    }

    /**
     * 画面をオフにしてロックする。
     *
     * @return ロック操作をシステムに渡せたら true、
     *         サービスが未接続で何もできなければ false
     */
    public static boolean requestLockScreen() {
        ScreenOffAccessibilityService service = connectedService;
        if (service == null) {
            // サービス参照が null のままロックを呼ばない。
            // 呼んでも失敗するだけで、NullPointerException を避けるため。
            return false;
        }
        return service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
    }
}
