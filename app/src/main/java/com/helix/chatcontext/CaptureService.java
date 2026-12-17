package com.helix.chatcontext;

import android.accessibilityservice.AccessibilityService;
import android.graphics.PixelFormat;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

public class CaptureService extends AccessibilityService {
    private WindowManager windows;
    private Button bubble;
    private WindowManager.LayoutParams params;
    private String foreground, target;
    private boolean capturing;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable sample = this::readScreen;

    @Override protected void onServiceConnected() {
        windows = (WindowManager) getSystemService(WINDOW_SERVICE);
        bubble = new Button(this);
        bubble.setText("●"); bubble.setTextColor(Color.WHITE); bubble.setTextSize(20);
        bubble.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(78, 58, 196)));
        bubble.setContentDescription("Chat Context: tap to start or stop capture; drag to move");
        params = new WindowManager.LayoutParams(dp(64), dp(64), WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.END; params.x = 0; params.y = dp(180);
        final float[] down = new float[2]; final int[] start = new int[2]; final boolean[] moved = new boolean[1];
        bubble.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: down[0] = event.getRawX(); down[1] = event.getRawY(); start[0] = params.x; start[1] = params.y; moved[0] = false; return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = event.getRawX() - down[0], dy = event.getRawY() - down[1];
                    if (Math.abs(dx) + Math.abs(dy) > dp(8)) moved[0] = true;
                    if (moved[0]) { params.x = start[0] - (int) dx; params.y = start[1] + (int) dy; windows.updateViewLayout(bubble, params); } return true;
                case MotionEvent.ACTION_UP: if (!moved[0]) v.performClick(); return true;
                default: return false;
            }
        });
        bubble.setOnClickListener(v -> toggle());
        windows.addView(bubble, params);
    }
    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density); }
    private void toggle() {
        if (capturing) {
            handler.removeCallbacks(sample); readScreen(); capturing = false; bubble.setText("●");
            Toast.makeText(this, "Capture stopped. Return to Chat Context to review." + (CaptureStore.truncated ? " Capture limit reached." : ""), Toast.LENGTH_LONG).show();
        } else {
            if (foreground == null) { Toast.makeText(this, "Open the chat app first, then tap the button.", Toast.LENGTH_LONG).show(); return; }
            target = foreground; CaptureStore.clear(); capturing = true; bubble.setText("■");
            Toast.makeText(this, "Capturing this app. Scroll slowly from start to end, then tap ■.", Toast.LENGTH_LONG).show();
            handler.postDelayed(sample, 400);
        }
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        CharSequence pkg = event.getPackageName();
        if (pkg == null) return;
        String name = pkg.toString();
        if (event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && !name.equals(getPackageName()) && !name.equals("com.android.systemui")) foreground = name;
        if (capturing && name.equals(target)) { handler.removeCallbacks(sample); handler.postDelayed(sample, 350); }
    }
    private void readScreen() {
        if (!capturing) return;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        try {
            if (root.getPackageName() == null || !target.contentEquals(root.getPackageName())) return;
            List<String> screen = new ArrayList<>(); collect(root, screen);
            CaptureStore.appendScreen(screen);
        } finally { root.recycle(); }
    }
    private void collect(AccessibilityNodeInfo node, List<String> out) {
        if (!node.isVisibleToUser() || node.isPassword()) return;
        // Prefer text-bearing leaves so container labels do not repeat their children.
        int before = out.size();
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) { try { collect(child, out); } finally { child.recycle(); } }
        }
        if (out.size() == before && node.getText() != null) {
            String text = node.getText().toString().trim();
            if (!text.isEmpty()) out.add(text);
        }
    }
    @Override public void onInterrupt() { capturing = false; handler.removeCallbacks(sample); if (bubble != null) bubble.setText("●"); }
    @Override public void onDestroy() { handler.removeCallbacksAndMessages(null); if (bubble != null && windows != null) windows.removeView(bubble); super.onDestroy(); }
}
