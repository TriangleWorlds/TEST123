package com.example.progallery;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private LinearLayout root;
    private RecyclerView grid;
    private TextView title, subtitle, empty;
    private final List<MediaItem> media = new ArrayList<>();
    private ActivityResultLauncher<String[]> permissionLauncher;
    private ActivityResultLauncher<Intent> modelPicker;
    private int accent = 0xFFBFC3CA;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(0xFF17191D);
        getWindow().setNavigationBarColor(0xFF17191D);
        permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), result -> loadMedia());
        modelPicker = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                Intent i = new Intent(this, ModelViewerActivity.class);
                i.setData(result.getData().getData());
                startActivity(i);
            }
        });
        showFirstLanguageIfNeeded();
        buildUi();
        requestMediaAccess();
    }

    private void showFirstLanguageIfNeeded() {
        SharedPreferences prefs = getSharedPreferences("settings", MODE_PRIVATE);
        if (!prefs.getBoolean("language_selected", false)) {
            String[] langs = {"Русский (Russian)", "English (Английский)"};
            new MaterialAlertDialogBuilder(this).setTitle("Выберите язык (Choose language)")
                .setSingleChoiceItems(langs, 0, (dialog, which) -> {
                    prefs.edit().putString("language", which == 0 ? "ru" : "en")
                        .putBoolean("language_selected", true).apply();
                    dialog.dismiss();
                    buildUi();
                }).setCancelable(false).show();
        }
    }

    private void buildUi() {
        boolean en = "en".equals(getSharedPreferences("settings", MODE_PRIVATE).getString("language", "ru"));
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(14), dp(18), dp(8));
        root.setBackgroundColor(0xFF17191D);
        setContentView(root);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setOrientation(LinearLayout.HORIZONTAL);
        title = new TextView(this);
        title.setText("ProGallery");
        title.setTextColor(0xFFF2F3F5);
        title.setTextSize(27);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        MaterialButton settings = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        settings.setText(en ? "Settings" : "Настройки");
        settings.setOnClickListener(v -> showSettings());
        top.addView(settings);
        root.addView(top);

        subtitle = new TextView(this);
        subtitle.setText(en ? "Your moments, in one place" : "Все ваши моменты в одном месте");
        subtitle.setTextColor(0xFF9DA2AA);
        subtitle.setTextSize(14);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = dp(4);
        sp.bottomMargin = dp(16);
        root.addView(subtitle, sp);

        LinearLayout actions = new LinearLayout(this);
        MaterialButton photos = new MaterialButton(this);
        photos.setText(en ? "Photos & videos" : "Фото и видео");
        photos.setOnClickListener(v -> { requestMediaAccess(); });
        MaterialButton models = new MaterialButton(this);
        models.setText(en ? "Open 3D model" : "Открыть 3D-модель");
        models.setOnClickListener(v -> openModelPicker());
        actions.addView(photos, new LinearLayout.LayoutParams(0, dp(48), 1));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, dp(48), 1);
        mp.leftMargin = dp(8);
        actions.addView(models, mp);
        root.addView(actions);

        empty = new TextView(this);
        empty.setText(en ? "Allow media access to see your gallery." : "Разрешите доступ к медиафайлам, чтобы увидеть галерею.");
        empty.setTextColor(0xFFB8BDC5);
        empty.setGravity(Gravity.CENTER);
        empty.setTextSize(15);
        root.addView(empty, new LinearLayout.LayoutParams(-1, dp(100)));

        grid = new RecyclerView(this);
        grid.setLayoutManager(new GridLayoutManager(this, 3));
        grid.setClipToPadding(false);
        grid.setPadding(0, dp(8), 0, dp(8));
        root.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private void requestMediaAccess() {
        if (Build.VERSION.SDK_INT >= 33) {
            List<String> needed = new ArrayList<>();
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED)
                needed.add(Manifest.permission.READ_MEDIA_IMAGES);
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) != PackageManager.PERMISSION_GRANTED)
                needed.add(Manifest.permission.READ_MEDIA_VIDEO);
            if (!needed.isEmpty()) permissionLauncher.launch(needed.toArray(new String[0]));
            else loadMedia();
        } else if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE});
        } else loadMedia();
    }

    private void loadMedia() {
        if (grid == null) return;
        media.clear();
        readCollection(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, false);
        readCollection(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true);
        grid.setAdapter(new MediaAdapter(this, media));
        boolean en = "en".equals(getSharedPreferences("settings", MODE_PRIVATE).getString("language", "ru"));
        empty.setVisibility(media.isEmpty() ? View.VISIBLE : View.GONE);
        if (media.isEmpty()) empty.setText(en ? "No media found, or permission was not granted." : "Медиафайлы не найдены или разрешение не предоставлено.");
    }

    private void readCollection(Uri collection, boolean video) {
        String[] projection = {MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME};
        String order = MediaStore.MediaColumns.DATE_ADDED + " DESC";
        try (Cursor cursor = getContentResolver().query(collection, projection, null, null, order)) {
            if (cursor == null) return;
            int idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID);
            int nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME);
            while (cursor.moveToNext()) {
                long id = cursor.getLong(idCol);
                Uri uri = Uri.withAppendedPath(collection, String.valueOf(id));
                media.add(new MediaItem(uri, cursor.getString(nameCol), video));
            }
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось прочитать медиатеку", Toast.LENGTH_SHORT).show();
        }
    }

    private void openModelPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
            "model/gltf-binary", "model/gltf+json", "text/plain", "application/octet-stream"
        });
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        modelPicker.launch(intent);
    }

    private void showSettings() {
        boolean en = "en".equals(getSharedPreferences("settings", MODE_PRIVATE).getString("language", "ru"));
        String[] choices = en
            ? new String[]{"Language: Русский", "Language: English", "Accent: Graphite", "Accent: Silver", "Accent: Blue"}
            : new String[]{"Язык: Русский", "Язык: English", "Цвет: Графитовый", "Цвет: Серебристый", "Цвет: Синий"};
        new MaterialAlertDialogBuilder(this).setTitle(en ? "Customization" : "Настройка")
            .setItems(choices, (d, which) -> {
                SharedPreferences.Editor ed = getSharedPreferences("settings", MODE_PRIVATE).edit();
                if (which == 0 || which == 1) {
                    ed.putString("language", which == 0 ? "ru" : "en").putBoolean("language_selected", true).apply();
                    buildUi();
                    loadMedia();
                } else {
                    int[] colors = {0xFF777D87, 0xFFBFC3CA, 0xFF8EA9D6};
                    accent = colors[which - 2];
                    Toast.makeText(this, en ? "Accent saved for this session" : "Цвет применён до перезапуска", Toast.LENGTH_SHORT).show();
                }
            }).show();
    }

    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }
}
