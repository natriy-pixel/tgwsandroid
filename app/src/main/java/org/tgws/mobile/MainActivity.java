package org.tgws.mobile;

import android.content.*;
import android.net.Uri;
import android.os.*;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Screen {
    private Button toggle, telegram, settings;
    private TextView status, address, hint;

    public void onCreate(Bundle state) {
        super.onCreate(state);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.launcher);
        page.addView(logo,dp(56),dp(56));
        text("TG WS Proxy",30,ink);
        text("Для Telegram   /   Mobile 2",14,muted);
        card();
        status = text("",22,ink);
        address = text("",15,muted);
        toggle = action("Запустить",true,v -> {
            ProxyService s = ProxyService.current;
            if (s != null) { s.requestStop(); return; }
            toggle.setEnabled(false);
            settings.setEnabled(false);
            Intent i = new Intent(this, ProxyService.class);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
            else startService(i);
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0)
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        });
        telegram = action("Подключить в Telegram",false,v -> {
            Uri link = Uri.parse("tg://proxy?server=127.0.0.1&port=" + port() + "&secret=dd" + ProxyService.secret(this));
            try { startActivity(new Intent(Intent.ACTION_VIEW, link)); }
            catch (ActivityNotFoundException e) {
                Toast.makeText(this, "Установите Telegram", Toast.LENGTH_LONG).show();
            }
        });
        card();
        settings = action("Настройки",false,v -> {
            if (ProxyService.current != null) {
                Toast.makeText(this,"Для изменения настроек остановите прокси",Toast.LENGTH_LONG).show();
            } else startActivityForResult(new Intent(this,SettingsActivity.class),1);
        });
        hint = text("",14,muted);
        hint.setGravity(Gravity.CENTER);
    }

    private void refresh() {
        ProxyService s = ProxyService.current;
        boolean ready = s != null && s.ready && !s.stopping;
        status.setTextColor(ready ? accent : ink);
        status.setText(s == null ? (ProxyService.error == null ? "Остановлен" : ProxyService.error)
            : s.stopping ? "Остановка…" : ready ? "Локальный порт открыт" : "Запуск…");
        address.setText("127.0.0.1  ·  " + port() + (prefs.getBoolean("eco",true) ? "  ·  Экономия" : "  ·  Обычный"));
        toggle.setText(s == null ? "Запустить" : "Остановить");
        toggle.setEnabled(s == null || !s.stopping);
        telegram.setEnabled(ready);
        telegram.setAlpha(ready ? 1f : .45f);
        hint.setText(s == null ? "Запустите прокси и подтвердите подключение в Telegram."
            : "Перед остановкой отключите прокси в Telegram.");
    }
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request,result,data);
        if (result == RESULT_OK) recreate();
    }
    public void onResume() { super.onResume(); ProxyService.listener = this::refresh; refresh(); }
    public void onPause() { ProxyService.listener = null; super.onPause(); }
}
