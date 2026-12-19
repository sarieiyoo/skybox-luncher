package com.example.skyboxlauncher;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final int[] PICK_CODES = {101,102,103,104,105,106};
    private static final String[] FACES = {"Right (+X)", "Left (-X)", "Top (+Y)", "Bottom (-Y)", "Front (+Z)", "Back (-Z)"};
    private final Uri[] selected = new Uri[6];
    private TextView[] labels = new TextView[6];
    private EditText flagsEditor;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(24, 24, 24, 24);
        page.setBackgroundColor(0xFF10151F);

        TextView title = new TextView(this);
        title.setText("Skybox Launcher");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);
        page.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView note = new TextView(this);
        note.setText("画像と設定JSONを整理する試作アプリです。Robloxへの適用・ゲーム内反映は行いません。");
        note.setTextColor(0xFFFFD27A);
        note.setPadding(0, 16, 0, 16);
        page.addView(note);

        TextView section = new TextView(this);
        section.setText("Skybox画像（6面）");
        section.setTextColor(0xFFFFFFFF);
        section.setTextSize(18);
        page.addView(section);

        for (int i=0;i<6;i++) {
            final int index = i;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView name = new TextView(this);
            name.setText(FACES[i]);
            name.setTextColor(0xFFE6EAF2);
            row.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
            labels[i] = new TextView(this);
            labels[i].setText("未選択");
            labels[i].setTextColor(0xFF9EACC2);
            row.addView(labels[i]);
            Button pick = new Button(this);
            pick.setText("画像選択");
            pick.setOnClickListener(v -> chooseImage(index));
            row.addView(pick);
            page.addView(row);
        }

        TextView flagTitle = new TextView(this);
        flagTitle.setText("Fast Flags JSON（編集・保管用）");
        flagTitle.setTextColor(0xFFFFFFFF);
        flagTitle.setTextSize(18);
        flagTitle.setPadding(0, 22, 0, 8);
        page.addView(flagTitle);

        flagsEditor = new EditText(this);
        flagsEditor.setText("{\n  \"注意\": \"JSONの保管用です。Robloxへの適用機能はありません。\"\n}");
        flagsEditor.setTextColor(0xFFFFFFFF);
        flagsEditor.setHintTextColor(0xFF9EACC2);
        flagsEditor.setGravity(Gravity.TOP);
        flagsEditor.setMinLines(5);
        flagsEditor.setBackgroundColor(0xFF202A39);
        page.addView(flagsEditor, new LinearLayout.LayoutParams(-1, 220));

        Button export = new Button(this);
        export.setText("設定JSONを書き出す");
        export.setOnClickListener(v -> exportJson());
        page.addView(export);

        TextView footer = new TextView(this);
        footer.setText("Version 0.1.0 • Android 10+");
        footer.setTextColor(0xFF9EACC2);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, 18, 0, 8);
        page.addView(footer);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
    }

    private void chooseImage(int index) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        startActivityForResult(intent, PICK_CODES[index]);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;

        if (requestCode == 220) {
            try {
                JSONObject root = new JSONObject();
                JSONObject faces = new JSONObject();
                for (int i = 0; i < FACES.length; i++) {
                    faces.put(FACES[i], selected[i] == null ? JSONObject.NULL : selected[i].toString());
                }
                root.put("skyboxFaces", faces);
                root.put("fastFlagsWorkspace", new JSONObject(flagsEditor.getText().toString()));
                try (OutputStream out = getContentResolver().openOutputStream(data.getData());
                     OutputStreamWriter writer = new OutputStreamWriter(out, "UTF-8")) {
                    writer.write(root.toString(2));
                }
                Toast.makeText(this, "JSONを書き出しました", Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "JSONを確認してください: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
            return;
        }

        for (int i=0;i<PICK_CODES.length;i++) {
            if (requestCode == PICK_CODES[i]) {
                selected[i] = data.getData();
                try { getContentResolver().takePersistableUriPermission(selected[i], Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch (Exception ignored) {}
                labels[i].setText("選択済み");
                Toast.makeText(this, FACES[i] + " を選択しました", Toast.LENGTH_SHORT).show();
                break;
            }
        }
    }

    private void exportJson() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "skybox-settings.json");
        startActivityForResult(intent, 220);
    }
}
