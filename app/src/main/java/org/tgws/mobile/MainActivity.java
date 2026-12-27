package org.tgws.mobile;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {
    private LinearLayout panel;
    private Button toggle, telegram;
    private TextView status;
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    private TextView label(String text, int size, int color) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setPadding(0, dp(12), 0, dp(12));
        panel.addView(v);
        return v;
    }

    private Button button(String text, View.OnClickListener action) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setOnClickListener(action);
        panel.addView(b, -1, dp(60));
        return b;
    }

    public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView root = new ScrollView(this);
        root.setBackgroundColor(0xffeff5fc);
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(24), dp(64), dp(24), dp(48));
        root.addView(panel);
        setContentView(root);
        label("TELEGRAM    /    MTPROTO", 13, 0xff236ca8);
        label("TG WS Proxy", 34, 0xff102944);
        status = label("", 20, 0xff006857);
        label("127.0.0.1  ·  1443\nДоступ только на этом устройстве", 16, 0xff485c70);
        toggle = button("", v -> {
            ProxyService s = ProxyService.current;
            if (s != null) { s.stopping = true; return; }
            Intent i = new Intent(this, ProxyService.class);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
            else startService(i);
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0)
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        });
        telegram = button("Подключить в Telegram", v -> {
            Uri link = Uri.parse("tg://proxy?server=127.0.0.1&port=1443&secret=dd" + ProxyService.secret(this));
            try { startActivity(new Intent(Intent.ACTION_VIEW, link)); }
            catch (ActivityNotFoundException e) {
                Toast.makeText(this, "Установите Telegram", Toast.LENGTH_LONG).show();
            }
        });
        label("Запустите прокси и подтвердите подключение в Telegram. Перед остановкой отключите прокси в настройках Telegram.", 15, 0xff485c70);
    }

    private final Runnable refresh = new Runnable() {
        public void run() {
            ProxyService s = ProxyService.current;
            boolean ready = s != null && s.ready && !s.stopping;
            status.setText(s == null ? (ProxyService.error == null ? "Остановлен" : ProxyService.error)
                : s.stopping ? "Остановка…" : ready ? "Локальный порт открыт" : "Запуск…");
            toggle.setText(s == null ? "Запустить" : "Остановить");
            toggle.setEnabled(s == null || !s.stopping);
            telegram.setEnabled(ready);
            panel.postDelayed(this, 400);
        }
    };
    public void onResume() { super.onResume(); refresh.run(); }
    public void onPause() { panel.removeCallbacks(refresh); super.onPause(); }
}
