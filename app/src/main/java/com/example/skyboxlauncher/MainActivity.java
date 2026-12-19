
package com.example.skyboxlauncher;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import org.json.JSONObject;
import java.io.OutputStream;
import java.io.OutputStreamWriter;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {

    private static final int REQUEST_PERMISSION = 1001;
    private static final int EXPORT_CODE = 220;

    private static final int[] PICK_CODES = {
        101, 102, 103, 104, 105, 106
    };

    private static final String[] FACES = {
        "Right (+X)", "Left (-X)", "Top (+Y)",
        "Bottom (-Y)", "Front (+Z)", "Back (-Z)"
    };

    private final Uri[] selected = new Uri[6];
    private TextView[] labels = new TextView[6];
    private TextView shizukuStatus;
    private TextView robloxStatus;
    private EditText flagsEditor;

    private final Shizuku.OnRequestPermissionResultListener permissionListener =
        (requestCode, grantResult) -> {
            if (requestCode == REQUEST_PERMISSION) {
                updateShizukuStatus();
            }
        };

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        Shizuku.addRequestPermissionResultListener(permissionListener);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(24, 24, 24, 24);
        page.setBackgroundColor(0xFF10151F);

        TextView title = new TextView(this);
        title.setText("Skybox Launcher");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);
        page.addView(title);

        shizukuStatus = new TextView(this);
        shizukuStatus.setTextColor(0xFFFFFFFF);
        shizukuStatus.setTextSize(16);
        shizukuStatus.setPadding(0, 20, 0, 8);
        page.addView(shizukuStatus);

        Button permissionButton = new Button(this);
        permissionButton.setText("Shizuku権限を確認");
        permissionButton.setOnClickListener(v -> requestShizukuPermission());
        page.addView(permissionButton);

        robloxStatus = new TextView(this);
        robloxStatus.setTextColor(0xFFFFFFFF);
        robloxStatus.setTextSize(16);
        robloxStatus.setPadding(0, 20, 0, 8);
        page.addView(robloxStatus);

        Button checkRoblox = new Button(this);
        checkRoblox.setText("Robloxのインストール確認");
        checkRoblox.setOnClickListener(v -> checkRobloxInstallation());
        page.addView(checkRoblox);

        TextView section = new TextView(this);
        section.setText("Skybox画像（6面）");
        section.setTextColor(0xFFFFFFFF);
        section.setTextSize(18);
        section.setPadding(0, 24, 0, 12);
        page.addView(section);

        for (int i = 0; i < 6; i++) {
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
        flagTitle.setText("Fast Flags JSON（保管用）");
        flagTitle.setTextColor(0xFFFFFFFF);
        flagTitle.setTextSize(18);
        flagTitle.setPadding(0, 22, 0, 8);
        page.addView(flagTitle);

        flagsEditor = new EditText(this);
        flagsEditor.setText("{\n  \"注意\": \"設定の保管用です\"\n}");
        flagsEditor.setTextColor(0xFFFFFFFF);
        flagsEditor.setMinLines(5);
        flagsEditor.setGravity(Gravity.TOP);
        flagsEditor.setBackgroundColor(0xFF202A39);
        page.addView(flagsEditor,
            new LinearLayout.LayoutParams(-1, 220));

        Button export = new Button(this);
        export.setText("設定JSONを書き出す");
        export.setOnClickListener(v -> exportJson());
        page.addView(export);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);

        updateShizukuStatus();
        checkRobloxInstallation();
    }

    private void updateShizukuStatus() {
        if (!Shizuku.pingBinder()) {
            shizukuStatus.setText("Shizuku：未接続");
            return;
        }

        if (Shizuku.checkSelfPermission() ==
                PackageManager.PERMISSION_GRANTED) {
            shizukuStatus.setText("Shizuku：接続済み・許可済み");
        } else {
            shizukuStatus.setText("Shizuku：接続済み・未許可");
        }
    }

    private void requestShizukuPermission() {
        if (!Shizuku.pingBinder()) {
            Toast.makeText(this,
                "Shizukuを起動してください",
                Toast.LENGTH_LONG).show();
            return;
        }

        if (Shizuku.checkSelfPermission() ==
                PackageManager.PERMISSION_GRANTED) {
            updateShizukuStatus();
            return;
        }

        Shizuku.requestPermission(REQUEST_PERMISSION);
    }

    private void checkRobloxInstallation() {
        String packageName = "com.roblox.client";

        try {
            getPackageManager().getPackageInfo(packageName, 0);
            robloxStatus.setText(
                "Roblox：インストール済み\nPackage: " + packageName
            );
        } catch (PackageManager.NameNotFoundException e) {
            robloxStatus.setText("Roblox：見つかりません");
        }
    }

    private void chooseImage(int index) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        startActivityForResult(intent, PICK_CODES[index]);
    }

    @Override
    protected void onActivityResult(
        int requestCode, int resultCode, Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null ||
                data.getData() == null) return;

        if (requestCode == EXPORT_CODE) {
            try {
                JSONObject root = new JSONObject();
                JSONObject faces = new JSONObject();

                for (int i = 0; i < FACES.length; i++) {
                    faces.put(FACES[i],
                        selected[i] == null
                        ? JSONObject.NULL
                        : selected[i].toString());
                }

                root.put("skyboxFaces", faces);
                root.put("fastFlagsWorkspace",
                    new JSONObject(flagsEditor.getText().toString()));

                try (OutputStream out =
                    getContentResolver().openOutputStream(data.getData());
                     OutputStreamWriter writer =
                    new OutputStreamWriter(out, "UTF-8")) {

                    writer.write(root.toString(2));
                }

                Toast.makeText(this, "JSONを書き出しました",
                    Toast.LENGTH_LONG).show();

            } catch (Exception e) {
                Toast.makeText(this, "JSONエラー: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
            }
            return;
        }

        for (int i = 0; i < PICK_CODES.length; i++) {
            if (requestCode == PICK_CODES[i]) {
                selected[i] = data.getData();

                try {
                    getContentResolver().takePersistableUriPermission(
                        selected[i],
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Exception ignored) {}

                labels[i].setText("選択済み");
                break;
            }
        }
    }

    private void exportJson() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "skybox-settings.json");
        startActivityForResult(intent, EXPORT_CODE);
    }

    @Override
    protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener);
        super.onDestroy();
    }
}
