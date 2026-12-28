package org.tgws.mobile;

import android.app.*;
import android.content.*;
import android.os.*;
import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;
import java.util.UUID;

public class ProxyService extends Service {
    static volatile ProxyService current;
    static volatile String error;
    public volatile boolean stopping, ready;

    static Runnable listener;
    static void changed() {
        new Handler(Looper.getMainLooper()).post(() -> {
            if (listener != null) listener.run();
        });
    }

    public void onReady() {
        ready = true;
        if (stopping) requestStop(); else changed();
    }

    void requestStop() {
        stopping = true;
        changed();
        if (ready) new Thread(() -> Python.getInstance().getModule("mobile").callAttr("stop")).start();
    }

    static synchronized String secret(Context c) {
        SharedPreferences prefs = c.getSharedPreferences("proxy", MODE_PRIVATE);
        String key = prefs.getString("secret", null);
        if (key == null) {
            key = UUID.randomUUID().toString().replace("-", "");
            prefs.edit().putString("secret", key).apply();
        }
        return key;
    }

    public IBinder onBind(Intent intent) { return null; }

    public int onStartCommand(Intent intent, int flags, int id) {
        if (current != null) return START_NOT_STICKY;
        current = this;
        error = null;
        changed();
        SharedPreferences prefs = getSharedPreferences("proxy", MODE_PRIVATE);
        org.json.JSONObject settings = new org.json.JSONObject(prefs.getAll());
        settings.remove("secret");
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel("proxy", "Прокси", NotificationManager.IMPORTANCE_LOW));
            b = new Notification.Builder(this, "proxy");
        } else b = new Notification.Builder(this);
        startForeground(1, b.setSmallIcon(R.drawable.notice)
            .setContentTitle("TG WS Proxy").setContentText("127.0.0.1 · " + prefs.getString("port", "1443"))
            .setContentIntent(PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE))
            .setOngoing(true).build());
        new Thread(() -> {
            try {
                if (!Python.isStarted()) Python.start(new AndroidPlatform(this));
                Python.getInstance().getModule("mobile").callAttr("run", secret(this), this, settings.toString());
            } catch (Exception | LinkageError e) {
                error = "Не удалось запустить прокси · " + e.getClass().getSimpleName();
                android.util.Log.e("TGWS", "Startup failed", e);
            } finally {
                new Handler(getMainLooper()).post(() -> {
                    stopForeground(true);
                    stopSelf();
                    current = null;
                    changed();
                });
            }
        }, "proxy").start();
        return START_NOT_STICKY;
    }
    public void onDestroy() {
        if (current == this) requestStop();
        super.onDestroy();
    }
}
