package com.example.unfollow;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import android.widget.*;
import java.util.*;

public class UnfollowService extends AccessibilityService {
    private static final List<String> LABELS = Arrays.asList(
            "الأصدقاء", "following", "friends", "أتابعه", "تتابعه", "متابَع", "متابع", "أصدقاء", "الأصدقاء");
    private static final int LIMIT = 150;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Random r = new Random();
    private Button floating;
    private boolean running;
    private int count, empty;

    static final Set<String> found = new LinkedHashSet<>();
    static final Set<String> selected = new HashSet<>();
    private final Set<String> done = new HashSet<>();

    private final Runnable step = new Runnable() {
        @Override public void run() {
            if (!running) return;
            AccessibilityNodeInfo root = getRootInActiveWindow();
            String pkg = root == null ? "" : String.valueOf(root.getPackageName());
            if (!pkg.startsWith("com.zhiliaoapp.musically") && !pkg.startsWith("com.ss.android.ugc") && !pkg.contains("tiktok")) {
                stop("توقف: تيك توك غير مفتوح " + pkg);
                return;
            }
            boolean removing = !selected.isEmpty();
            List<AccessibilityNodeInfo> buttons = new ArrayList<>();
            find(root, buttons);
            boolean progress = false;
            for (AccessibilityNodeInfo n : buttons) {
                String name = nameOf(n);
                if (name == null) continue;
                if (!removing) {
                    progress |= found.add(name);
                } else if (selected.contains(name) && done.add(name)) {
                    Rect r2 = new Rect();
                    n.getBoundsInScreen(r2);
                    tap(r2.centerX(), r2.centerY(), r2.centerX(), r2.centerY(), 60);
                    h.postDelayed(() -> {
                        if (!running) return;
                        // إن ظهرت نافذة تأكيد
                        AccessibilityNodeInfo ok = byText(getRootInActiveWindow(), "إلغاء المتابعة", "Unfollow");
                        if (ok != null) {
                            Rect c = new Rect();
                            ok.getBoundsInScreen(c);
                            tap(c.centerX(), c.centerY(), c.centerX(), c.centerY(), 60);
                        }
                        count++;
                        empty = 0;
                        floating.setText("إيقاف (" + count + ")");
                        h.postDelayed(step, 2500 + r.nextInt(2000));
                    }, 1500);
                    return;
                }
            }
            empty = progress ? 0 : empty + 1;
            if (removing && (count >= LIMIT || done.size() >= selected.size())) {
                selected.clear();
                stop("انتهى: " + count);
                return;
            }
            if (empty >= (removing ? 30 : 5)) {
                stop(removing ? "انتهى: " + count : "تم جمع " + found.size());
                if (!removing && found.isEmpty()) copyScreen(root);
                else if (!removing) startActivity(new Intent(UnfollowService.this, ReviewActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return;
            }
            int w = getResources().getDisplayMetrics().widthPixels;
            int ht = getResources().getDisplayMetrics().heightPixels;
            tap(w / 2, ht * 3 / 4, w / 2, ht * 2 / 5, 500);
            h.postDelayed(this, 2000);
        }
    };

    private void press(String ar, String en, Runnable next) {
        if (!running) return;
        AccessibilityNodeInfo n = byText(getRootInActiveWindow(), ar, en);
        if (n == null) {
            stop("لم أجد: " + ar);
            return;
        }
        Rect b = new Rect();
        n.getBoundsInScreen(b);
        tap(b.centerX(), b.centerY(), b.centerX(), b.centerY(), 60);
        h.postDelayed(() -> { if (running) next.run(); }, 1500);
    }

    private AccessibilityNodeInfo byText(AccessibilityNodeInfo n, String ar, String en) {
        if (n == null) return null;
        String t = textOf(n);
        if (t.equals(ar) || t.equalsIgnoreCase(en)) return n;
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo f = byText(n.getChild(i), ar, en);
            if (f != null) return f;
        }
        return null;
    }

    private static String textOf(AccessibilityNodeInfo n) {
        CharSequence s = n.getText() != null ? n.getText() : n.getContentDescription();
        return s == null ? "" : s.toString().trim();
    }

    private void find(AccessibilityNodeInfo n, List<AccessibilityNodeInfo> out) {
        if (n == null) return;
        if (n.isVisibleToUser() && LABELS.contains(textOf(n).toLowerCase(Locale.ROOT))) {
            Rect b = new Rect();
            n.getBoundsInScreen(b);
            int ht = getResources().getDisplayMetrics().heightPixels;
            if (b.centerY() > ht * 17 / 100 && b.centerY() < ht * 9 / 10) { out.add(n); return; }
        }
        for (int i = 0; i < n.getChildCount(); i++) find(n.getChild(i), out);
    }

    // اسم الحساب: أول نص في نفس السطر غير نص الزر
    private String nameOf(AccessibilityNodeInfo button) {
        Rect b = new Rect();
        button.getBoundsInScreen(b);
        AccessibilityNodeInfo p = button.getParent();
        for (int up = 0; p != null && up < 4; up++, p = p.getParent()) {
            Rect row = new Rect();
            p.getBoundsInScreen(row);
            if (row.height() > b.height() * 4) return null;
            String s = firstText(p);
            if (s != null) return s;
        }
        return null;
    }

    private String firstText(AccessibilityNodeInfo n) {
        if (n == null) return null;
        CharSequence s = n.getText();
        if (s != null && s.length() > 0 && !LABELS.contains(s.toString().trim().toLowerCase(Locale.ROOT)))
            return s.toString().trim();
        for (int i = 0; i < n.getChildCount(); i++) {
            String f = firstText(n.getChild(i));
            if (f != null) return f;
        }
        return null;
    }

    private void dump(AccessibilityNodeInfo n, StringBuilder out) {
        if (n == null || out.length() > 3000) return;
        if (!textOf(n).isEmpty()) out.append(textOf(n)).append(" | ");
        for (int i = 0; i < n.getChildCount(); i++) dump(n.getChild(i), out);
    }

    private void copyScreen(AccessibilityNodeInfo root) {
        StringBuilder out = new StringBuilder("SCREEN: ");
        dump(root, out);
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                .setPrimaryClip(ClipData.newPlainText("screen", out));
        Toast.makeText(this, "لم أجد الأزرار. نُسخ تقرير، الصقه في المحادثة", Toast.LENGTH_LONG).show();
    }

    private void tap(int x1, int y1, int x2, int y2, int ms) {
        Path p = new Path();
        p.moveTo(x1, y1);
        p.lineTo(x2, y2);
        dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(p, 0, ms)).build(), null, null);
    }

    private void stop(String msg) {
        running = false;
        h.removeCallbacksAndMessages(null);
        floating.setText("اجمع / نفّذ");
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }

    @Override protected void onServiceConnected() {
        floating = new Button(this);
        floating.setText("اجمع / نفّذ");
        floating.setOnClickListener(v -> {
            if (running) { stop("تم الإيقاف"); return; }
            running = true;
            count = 0;
            empty = 0;
            done.clear();
            if (selected.isEmpty()) found.clear();
            floating.setText("إيقاف");
            h.postDelayed(step, 1000);
        });
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-2, -2,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.BOTTOM | Gravity.START;
        p.y = 40;
        ((WindowManager) getSystemService(WINDOW_SERVICE)).addView(floating, p);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }
    @Override public void onDestroy() { running = false; h.removeCallbacks(step); super.onDestroy(); }
}
