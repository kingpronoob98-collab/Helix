package com.helix.chatcontext;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private EditText key, transcript, result;
    private TextView status;
    private Button generate;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private boolean loadedCapture;
    private String lastLoadedCapture = "";
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        LinearLayout layout = new LinearLayout(this); layout.setOrientation(LinearLayout.VERTICAL); layout.setPadding(dp(20), dp(24), dp(20), dp(40));
        scroll.addView(layout); setContentView(scroll);
        TextView title = new TextView(this); title.setText("Chat Context"); title.setTextSize(28); title.setTextColor(0xff241b50); layout.addView(title);
        label(layout, "Turn a long conversation into context you can copy.");
        label(layout, "1  Enable the accessibility service. Open a chat, go to its beginning, then tap the floating ●. Scroll slowly to the end and tap ■ to stop. Return here to review.");
        button(layout, "Open accessibility settings", () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        label(layout, "2  Groq API key (stored privately on this device; sent only to Groq). Leave blank to use a key embedded at build time, if configured.");
        key = new EditText(this); key.setSingleLine(true); key.setHint("gsk_…"); key.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        key.setText(getPreferences(MODE_PRIVATE).getString("groq_key", "")); layout.addView(key);
        button(layout, "Save key", () -> { getPreferences(MODE_PRIVATE).edit().putString("groq_key", key.getText().toString().trim()).apply(); toast("Key saved on this device"); });
        label(layout, "3  Review and edit the captured text. UI labels and repeated or missing messages are possible. You can paste a chat instead.");
        transcript = editor("Captured chat or pasted text", 8); layout.addView(transcript);
        button(layout, "Load latest capture (replaces text)", this::loadCapture);
        button(layout, "Clear capture and text", () -> { CaptureStore.clear(); lastLoadedCapture = ""; loadedCapture = true; transcript.setText(""); result.setText(""); toast("Capture cleared"); });
        label(layout, "4  Generate context. Your reviewed text will be sent to Groq for processing. Check its privacy policy before sending sensitive information.");
        generate = button(layout, "Generate context", this::generate);
        status = new TextView(this); status.setPadding(0, dp(8), 0, dp(8)); layout.addView(status);
        result = editor("Your copyable context appears here", 8); layout.addView(result);
        button(layout, "Copy context", () -> {
            String value = result.getText().toString(); if (value.trim().isEmpty()) { toast("Nothing to copy yet"); return; }
            ((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Chat context", value)); toast("Copied");
        });
    }
    @Override protected void onResume() {
        super.onResume();
        String capture = CaptureStore.text();
        // Never replace edits automatically. Only populate an initially empty editor.
        if (!capture.isEmpty() && transcript != null && transcript.getText().length() == 0 && !capture.equals(lastLoadedCapture)) loadCapture();
        else if (!capture.isEmpty() && loadedCapture && !capture.equals(lastLoadedCapture)) toast("New capture available: tap Load latest capture");
    }
    private void loadCapture() {
        String capture = CaptureStore.text();
        if (capture.isEmpty()) { toast("No captured text yet"); return; }
        transcript.setText(capture); lastLoadedCapture = capture; loadedCapture = true;
        toast(CaptureStore.truncated ? "Capture loaded; size limit reached" : "Capture loaded; review before sending");
    }
    private void generate() {
        String text = transcript.getText().toString().trim();
        String apiKey = key.getText().toString().trim();
        if (apiKey.isEmpty()) apiKey = BuildConfig.DEFAULT_GROQ_API_KEY;
        if (apiKey.isEmpty()) { toast("Enter a Groq API key first"); return; }
        if (text.isEmpty()) { toast("Capture or paste some chat text first"); return; }
        if (text.length() > CaptureStore.MAX_CHARS) { toast("Text is too long; limit is 200,000 characters"); return; }
        generate.setEnabled(false); status.setText("Generating context with Groq…");
        final String selectedKey = apiKey;
        executor.execute(() -> {
            try {
                String answer = GroqClient.summarize(selectedKey, text);
                runOnUiThread(() -> { if (!isFinishing()) { result.setText(answer); status.setText("Done. Review before copying."); generate.setEnabled(true); } });
            } catch (Exception e) {
                // Do not display server response bodies, which could contain sensitive content.
                runOnUiThread(() -> { if (!isFinishing()) { status.setText("Could not generate context: " + e.getMessage()); generate.setEnabled(true); } });
            }
        });
    }
    private EditText editor(String hint, int lines) { EditText e = new EditText(this); e.setHint(hint); e.setGravity(Gravity.TOP); e.setMinLines(lines); e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES); return e; }
    private void label(LinearLayout l, String text) { TextView t = new TextView(this); t.setText(text); t.setTextSize(15); t.setPadding(0, dp(16), 0, dp(6)); l.addView(t); }
    private Button button(LinearLayout l, String text, Runnable action) { Button b = new Button(this); b.setText(text); b.setAllCaps(false); b.setOnClickListener(v -> action.run()); l.addView(b); return b; }
    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density); }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    @Override protected void onDestroy() { executor.shutdownNow(); super.onDestroy(); }
}
