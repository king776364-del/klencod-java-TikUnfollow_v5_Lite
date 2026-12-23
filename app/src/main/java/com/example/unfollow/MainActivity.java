package com.example.unfollow;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.*;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(48, 120, 48, 48);
        TextView t = new TextView(this);
        t.setTextSize(18);
        t.setText("1) فعّل الخدمة من الزر بالأسفل\n2) افتح تيك توك ثم قائمة (أتابعه)\n3) اضغط الزر العائم (اجمع / نفّذ)");
        Button btn = new Button(this);
        btn.setText("تفعيل الخدمة");
        btn.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        l.addView(t);
        l.addView(btn);
        setContentView(l);
    }
}