
package com.example.skyboxlauncher;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import org.json.JSONObject;

import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.BufferedReader;
import java.io.InputStreamReader;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {

    private static final int REQUEST_PERMISSION = 1001;
    private static final int EXPORT_CODE = 220;
    private static final int IMPORT_CODE = 221;

    private static final int[] PICK_CODES = {
        101, 102, 103, 104, 105, 106
    };

    private static final String[] FACE_KEYS = {
        "right", "left", "top",
        "bottom", "front", "back"
    };

    private static final String[] FACE_NAMES = {
        "Right (+X)", "Left (-X)", "Top (+Y)",
        "Bottom (-Y)", "Front (+Z)", "Back (-Z)"
    };

    private final Uri[] selected = new Uri[6];

    private TextView[] labels = new TextView[6];
    private ImageView[] previews = new ImageView[6];

    private TextView shizukuStatus;
    private TextView robloxStatus;

    private EditText flagsEditor;

    private final Shizuku.OnRequestPermissionResultListener
        permissionListener = (requestCode, grantResult) -> {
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
        permissionButton.setOnClickListener(
            v -> requestShizukuPermission()
        );
        page.addView(permissionButton);

        robloxStatus = new TextView(this);
        robloxStatus.setTextColor(0xFFFFFFFF);
        robloxStatus.setTextSize(16);
        robloxStatus.setPadding(0, 20, 0, 8);
        page.addView(robloxStatus);

        Button checkRoblox = new Button(this);
        checkRoblox.setText("Robloxのインストール確認");
        checkRoblox.setOnClickListener(
            v -> checkRobloxInstallation()
        );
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
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, 12, 0, 12);

            TextView name = new TextView(this);
            name.setText(FACE_NAMES[i]);
            name.setTextColor(0xFFFFFFFF);
            name.setTextSize(16);
            row.addView(name);

            previews[i] = new ImageView(this);
            previews[i].setAdjustViewBounds(true);
            previews[i].setScaleType(ImageView.ScaleType.CENTER_CROP);
            previews[i].setVisibility(View.GONE);

            row.addView(previews[i],
                new LinearLayout.LayoutParams(-1, 180));

            labels[i] = new TextView(this);
            labels[i].setText("未選択");
            labels[i].setTextColor(0xFF9EACC2);
            row.addView(labels[i]);

            Button pick = new Button(this);
            pick.setText("画像選択");
            pick.setOnClickListener(v -> chooseImage(index));
            row.addView(pick);

            page.addView(row);

            View divider = new View(this);
            divider.setBackgroundColor(0xFF344054);
            page.addView(divider,
                new LinearLayout.LayoutParams(-1, 2));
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

        Button importButton = new Button(this);
        importButton.setText("JSONを読み込む");
        importButton.setOnClickListener(v -> importJson());
        page.addView(importButton);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);

        updateShizukuStatus();
        checkRobloxInstallation();
        restoreSelections();
    }

    private void updateShizukuStatus() {
        if (shizukuStatus == null) return;

        if (!Shizuku.pingBinder()) {
            shizukuStatus.setText("Shizuku：未接続");
            return;
        }

        if (Shizuku.checkSelfPermission()
                == PackageManager.PERMISSION_GRANTED) {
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

        if (Shizuku.checkSelfPermission()
                == PackageManager.PERMISSION_GRANTED) {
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

    private void updateImage(int index) {
        if (selected[index] == null) return;

        labels[index].setText("選択済み");
        previews[index].setVisibility(View.VISIBLE);

        try {
            InputStream input = getContentResolver()
                .openInputStream(selected[index]);

            Bitmap bitmap = BitmapFactory.decodeStream(input);

            if (input != null) input.close();

            previews[index].setImageBitmap(bitmap);

        } catch (Exception e) {
            labels[index].setText("画像を読み込めません");
        }
    }

    private void saveSelections() {
        android.content.SharedPreferences prefs =
            getSharedPreferences("skybox", MODE_PRIVATE);

        android.content.SharedPreferences.Editor editor =
            prefs.edit();

        for (int i = 0; i < 6; i++) {
            editor.putString(
                FACE_KEYS[i],
                selected[i] == null
                    ? null
                    : selected[i].toString()
            );
        }

        editor.apply();
    }

    private void restoreSelections() {
        android.content.SharedPreferences prefs =
            getSharedPreferences("skybox", MODE_PRIVATE);

        for (int i = 0; i < 6; i++) {
            String value = prefs.getString(FACE_KEYS[i], null);

            if (value != null) {
                selected[i] = Uri.parse(value);

                try {
                    updateImage(i);
                } catch (Exception ignored) {}
            }
        }
    }

    private void exportJson() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(
            Intent.EXTRA_TITLE,
            "skybox-settings.json"
        );

        startActivityForResult(intent, EXPORT_CODE);
    }

    private void importJson() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");

        startActivityForResult(intent, IMPORT_CODE);
    }

    private void writeJson(Uri destination) {
        try {
            JSONObject root = new JSONObject();
            JSONObject faces = new JSONObject();

            root.put("version", 1);

            for (int i = 0; i < 6; i++) {
                faces.put(
                    FACE_KEYS[i],
                    selected[i] == null
                        ? JSONObject.NULL
                        : selected[i].toString()
                );
            }

            root.put("faces", faces);

            root.put(
                "fastFlagsWorkspace",
                new JSONObject(flagsEditor.getText().toString())
            );

            OutputStream out =
                getContentResolver().openOutputStream(destination);

            if (out == null) {
                throw new Exception("ファイルを開けません");
            }

            OutputStreamWriter writer =
                new OutputStreamWriter(out, "UTF-8");

            writer.write(root.toString(2));
            writer.close();

            Toast.makeText(this,
                "JSONを書き出しました",
                Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            Toast.makeText(this,
                "JSONエラー: " + e.getMessage(),
                Toast.LENGTH_LONG).show();
        }
    }

    private void readJson(Uri source) {
        try {
            InputStream input =
                getContentResolver().openInputStream(source);

            if (input == null) {
                throw new Exception("ファイルを開けません");
            }

            BufferedReader reader = new BufferedReader(
                new InputStreamReader(input, "UTF-8")
            );

            StringBuilder content = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                content.append(line);
            }

            reader.close();

            JSONObject root =
                new JSONObject(content.toString());

            if (root.getInt("version") != 1) {
                throw new Exception("対応していないJSONバージョンです");
            }

            JSONObject faces = root.getJSONObject("faces");

            for (int i = 0; i < 6; i++) {
                if (faces.isNull(FACE_KEYS[i])) {
                    selected[i] = null;
                    labels[i].setText("未選択");
                    previews[i].setVisibility(View.GONE);
                } else {
                    Uri uri = Uri.parse(
                        faces.getString(FACE_KEYS[i])
                    );

                    getContentResolver().takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    );

                    selected[i] = uri;
                    updateImage(i);
                }
            }

            saveSelections();

            if (root.has("fastFlagsWorkspace")) {
                flagsEditor.setText(
                    root.getJSONObject("fastFlagsWorkspace").toString(2)
                );
            }

            Toast.makeText(this,
                "JSONを読み込みました",
                Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            Toast.makeText(this,
                "読み込みエラー: " + e.getMessage(),
                Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(
        int requestCode,
        int resultCode,
        Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK ||
                data == null ||
                data.getData() == null) {
            return;
        }

        Uri uri = data.getData();

        if (requestCode == EXPORT_CODE) {
            writeJson(uri);
            return;
        }

        if (requestCode == IMPORT_CODE) {
            readJson(uri);
            return;
        }

        for (int i = 0; i < PICK_CODES.length; i++) {
            if (requestCode == PICK_CODES[i]) {
                selected[i] = uri;

                try {
                    getContentResolver().takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    );
                } catch (Exception ignored) {}

                updateImage(i);
                saveSelections();
                break;
            }
        }
    }

    @Override
    protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(
            permissionListener
        );

        super.onDestroy();
    }
}
