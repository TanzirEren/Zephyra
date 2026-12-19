package com.zephyra.console;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;

public class MainActivity extends Activity {
    FrameLayout root;
    View cur;
    Shell shell;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.init(this);
        St.load(this);
        if (Build.VERSION.SDK_INT >= 26) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        } else if (Build.VERSION.SDK_INT >= 23) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);
        route();
    }

    /** Decides which screen to show: database setup, login or the main shell. */
    void route() {
        shell = null;
        if (!St.hasSetup()) {
            show(Auth.setup(this));
        } else if (!St.loggedIn()) {
            show(Auth.login(this));
        } else {
            shell = new Shell(this);
            show(shell);
        }
    }

    void show(final View v) {
        final View old = cur;
        cur = v;
        root.addView(v, new FrameLayout.LayoutParams(Ui.M, Ui.M));
        v.setAlpha(0f);
        v.setTranslationY(Ui.dp(18));
        v.animate().setListener(null).setStartDelay(0).alpha(1f).translationY(0f).setDuration(420).start();
        if (old != null) {
            old.animate().setListener(null).setStartDelay(0).alpha(0f).setDuration(260).withEndAction(() -> {
                root.removeView(old);
                if (old instanceof Shell) ((Shell) old).stop();
            }).start();
        }
    }

    @Override
    public void onBackPressed() {
        if (shell != null && cur == shell && shell.back()) return;
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (cur instanceof Shell) ((Shell) cur).stop();
        super.onDestroy();
    }
}
