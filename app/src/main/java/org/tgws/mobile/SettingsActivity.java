package org.tgws.mobile;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.util.*;

public class SettingsActivity extends Screen {
    static final String DC = "2:149.154.167.220\n4:149.154.167.220";
    private EditText portField, secret, pool, buffer, dc, domains, workers;
    private Switch eco, cf, h2;
    private Spinner theme;
    private int nextId = 100;

    private EditText field(String title,String initial,int type) {
        TextView label = text(title,14,muted);
        EditText e = new EditText(this);
        e.setId(nextId++);
        label.setLabelFor(e.getId());
        e.setTextSize(16);
        e.setTextColor(ink);
        e.setInputType(type);
        e.setText(initial);
        e.setMinHeight(dp(48));
        box.addView(e);
        return e;
    }
    private Switch option(String name, String key) {
        Switch sw = new Switch(this);
        sw.setId(nextId++);
        sw.setText(name);
        sw.setTextSize(16);
        sw.setTextColor(ink);
        sw.setMinHeight(dp(52));
        sw.setChecked(prefs.getBoolean(key,true));
        box.addView(sw);
        return sw;
    }
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        text("Настройки",28,ink);
        action("Сохранить",true,v -> save());
        card();
        text("Подключение",20,ink);
        text("Только на этом телефоне  ·  127.0.0.1",14,muted);
        portField = field("Порт",port(),InputType.TYPE_CLASS_NUMBER);
        secret = field("Секрет MTProto",ProxyService.secret(this),
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        secret.setSaveEnabled(false);
        if (android.os.Build.VERSION.SDK_INT >= 26)
            secret.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        action("Создать новый секрет",false,v ->
            secret.setText(UUID.randomUUID().toString().replace("-","")));
        text("После смены порта или секрета подключите Telegram заново.",14,muted);
        card();
        text("Батарея и скорость",20,ink);
        eco = option("Экономия заряда","eco");
        text("Соединения открываются по запросу. Первое подключение может занять больше времени.",14,muted);
        pool = field("Резервных соединений на DC (1–8)",value("pool","1"),InputType.TYPE_CLASS_NUMBER);
        pool.setEnabled(!eco.isChecked());
        eco.setOnCheckedChangeListener((v,on) -> pool.setEnabled(!on));
        buffer = field("Буфер, КиБ (16–4096)",value("buffer","256"),InputType.TYPE_CLASS_NUMBER);
        card();
        text("Маршруты",20,ink);
        cf = option("Резерв через Cloudflare","cf");
        h2 = option("HTTP/2 для медиа","h2");
        int multi = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
        domains = field("Свои домены CFProxy",value("domains",""),multi);
        workers = field("Домены Workers",value("workers",""),multi);
        text("По одному домену в строке, без https://. Пустое поле оставляет автоматический выбор. Используйте только доверенные узлы.",14,muted);
        cf.setOnCheckedChangeListener((v,on) -> enableCf(on));
        enableCf(cf.isChecked());
        dc = field("Центры данных · DC:IPv4",value("dc",DC),multi);
        card();
        text("Тема приложения",20,ink);
        theme = new Spinner(this);
        theme.setId(nextId++);
        theme.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,
            new String[]{"Как в системе","Светлая","Тёмная"}));
        theme.setSelection(prefs.getInt("theme",0));
        box.addView(theme,-1,dp(54));
        action("Применить настройки",true,v -> save());
        action("Вернуть исходные значения",false,v -> new AlertDialog.Builder(this)
            .setMessage("Сбросить настройки? Текущий секрет сохранится.")
            .setNegativeButton("Отмена",null).setPositiveButton("Сбросить",(d,w) -> {
                prefs.edit().clear().putString("secret",ProxyService.secret(this)).apply();
                done();
            }).show());
        action("Назад без сохранения",false,v -> finish());
    }
    private void enableCf(boolean on) {
        h2.setEnabled(on);
        domains.setEnabled(on);
        workers.setEnabled(on);
    }
    private String read(EditText e) { return e.getText().toString().trim(); }
    private void reject(EditText e,String msg) {
        e.requestFocus();
        e.setError(msg);
        Toast.makeText(this,msg,Toast.LENGTH_LONG).show();
    }
    private boolean range(EditText e,int min,int max) {
        try {
            int n = Integer.parseInt(read(e));
            if (n >= min && n <= max) return true;
        } catch (NumberFormatException ignored) {}
        reject(e,"Введите число от " + min + " до " + max);
        return false;
    }
    private void save() {
        if (!range(portField,1024,65535) || !range(buffer,16,4096)
            || (!eco.isChecked() && !range(pool,1,8))) return;
        if (!read(secret).matches("[a-fA-F0-9]{32}")) {
            reject(secret,"Секрет должен содержать 32 символа 0–9 и A–F");
            return;
        }
        Set<String> seen = new HashSet<>();
        if (!read(dc).isEmpty()) for (String line : read(dc).split("\\s+")) {
            String[] pair = line.split(":",2);
            if (pair.length != 2 || !pair[0].matches("[1-9][0-9]{0,3}") ||
                !seen.add(pair[0]) || !android.util.Patterns.IP_ADDRESS.matcher(pair[1]).matches()
                || pair[1].contains(":") || pair[1].matches(".*(?:^|\\.)0[0-9].*")) {
                reject(dc,"Проверьте DC и IPv4. Пример 2:149.154.167.220");
                return;
            }
        }
        for (EditText e : new EditText[]{domains,workers}) {
            if (!cf.isChecked() || read(e).isEmpty()) continue;
            for (String host : read(e).split("[,;\\s]+")) {
                if (host.length()>253 || !host.matches("(?i)([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}")) {
                    reject(e,"Укажите домен без протокола и пути");
                    return;
                }
            }
        }
        SharedPreferences.Editor edit = prefs.edit()
            .putString("port",Integer.toString(Integer.parseInt(read(portField))))
            .putString("secret",read(secret).toLowerCase(Locale.ROOT))
            .putString("dc",read(dc)).putString("buffer",read(buffer))
            .putBoolean("eco",eco.isChecked()).putBoolean("cf",cf.isChecked())
            .putBoolean("h2",h2.isChecked()).putInt("theme",theme.getSelectedItemPosition());
        if (!eco.isChecked()) edit.putString("pool",read(pool));
        if (cf.isChecked()) edit.putString("domains",read(domains)).putString("workers",read(workers));
        edit.apply();
        done();
    }
    private void done() {
        ProxyService.error = null;
        setResult(RESULT_OK);
        finish();
    }
}
