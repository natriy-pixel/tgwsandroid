package org.tgws.mobile;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

abstract class Screen extends Activity {
    SharedPreferences prefs;
    LinearLayout page, box;
    int ink, muted, accent, surface, bg;
    boolean dark;
    int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    String value(String k, String fallback) { return prefs.getString(k, fallback); }
    String port() { return value("port", "1443"); }

    protected void onCreate(Bundle b) {
        prefs = getSharedPreferences("proxy", MODE_PRIVATE);
        int theme = prefs.getInt("theme", 0);
        dark = theme == 2 || (theme == 0 &&
            (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES);
        setTheme(dark ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
        super.onCreate(b);
        ink = dark ? 0xfff0f7ff : 0xff10263d;
        muted = dark ? 0xffa4bbcf : 0xff516880;
        accent = dark ? 0xff58dece : 0xff006e68;
        surface = dark ? 0xff14263a : 0xffffffff;
        bg = dark ? 0xff091624 : 0xffeff4fa;
        ScrollView root = new ScrollView(this);
        root.setBackgroundColor(bg);
        if (!dark) root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        root.setOnApplyWindowInsetsListener((v,i) -> {
            v.setPadding(i.getSystemWindowInsetLeft(), i.getSystemWindowInsetTop(),
                i.getSystemWindowInsetRight(), i.getSystemWindowInsetBottom());
            return i;
        });
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20),dp(22),dp(20),dp(30));
        root.addView(page);
        box = page;
        setContentView(root);
    }

    GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    void card() {
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(shape(surface, 24));
        box.setPadding(dp(18), dp(14), dp(18), dp(18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin = dp(16);
        page.addView(box, lp);
    }

    TextView text(String title, int size, int color) {
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(0,dp(5),0,dp(5));
        if (size >= 19) t.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(t);
        return t;
    }

    Button action(String title, boolean primary, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(title);
        b.setTextSize(16);
        b.setTextColor(primary ? 0xffffffff : ink);
        b.setAllCaps(false);
        b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x3300cbb0),
            shape(primary ? 0xff00786f : bg,16),null));
        b.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin = dp(10);
        b.setMinimumHeight(dp(54));
        box.addView(b,lp);
        return b;
    }
}
