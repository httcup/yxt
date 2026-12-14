package com.yxt.clock;

import android.app.Activity;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 内置选图器，不依赖系统的图片选择器：
 * - Android 5.0~10：直接浏览真实文件夹（File API）
 * - Android 11+：分区存储禁止遍历目录，改为按「文件夹（相册）」分组的媒体库浏览
 */
public class FilePickerActivity extends Activity {

    private static final int REQ_PERM = 2201;

    private static final String[] IMAGE_EXT = {
            ".jpg", ".jpeg", ".png", ".bmp", ".gif", ".webp", ".heic", ".heif"
    };

    private LinearLayout listBox;
    private TextView pathView;
    private TextView countView;
    private File current;
    private boolean mediaMode;
    /** -1：文件夹列表；-2：全部图片；0：某个相册文件夹 */
    private long bucketId = -1;
    private String currentBucketKey;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(12), dp(10), dp(12), dp(10));
        bar.setBackgroundColor(Color.WHITE);

        bar.addView(chip("上一级", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                goUp();
            }
        }));

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setPadding(dp(10), 0, dp(8), 0);
        pathView = new TextView(this);
        pathView.setTextSize(13);
        pathView.setSingleLine(true);
        pathView.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        pathView.setTextColor(Color.BLACK);
        pathView.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL));
        countView = new TextView(this);
        countView.setTextSize(11);
        countView.setTextColor(0xFF777777);
        mid.addView(pathView);
        mid.addView(countView);
        bar.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        bar.addView(chip("取消", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        }));
        root.addView(bar);

        View line = new View(this);
        line.setBackgroundColor(Color.BLACK);
        root.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                Math.max(1, dp(1))));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.WHITE);
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listBox, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);

        if (!hasPermission()) {
            askPermission();
        }

        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) {
            openMediaFolders();
        } else {
            File start = firstReadable(Prefs.getLastDir(this));
            if (start != null) {
                openDir(start);
            } else {
                openMediaFolders();
            }
        }
    }

    // ------------------------------------------------------------ 权限

    private String permission() {
        return Build.VERSION.SDK_INT >= 33
                ? "android.permission.READ_MEDIA_IMAGES"
                : android.Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    private boolean hasPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return true;
        }
        if (checkSelfPermission(permission()) == PackageManager.PERMISSION_GRANTED) {
            return true;
        }
        if (Build.VERSION.SDK_INT >= 34) {
            return checkSelfPermission("android.permission.READ_MEDIA_VISUAL_USER_SELECTED")
                    == PackageManager.PERMISSION_GRANTED;
        }
        return false;
    }

    /** 只给了「部分照片」权限（Android 14+） */
    private boolean partialOnly() {
        if (Build.VERSION.SDK_INT < 34) {
            return false;
        }
        return checkSelfPermission("android.permission.READ_MEDIA_IMAGES")
                != PackageManager.PERMISSION_GRANTED
                && checkSelfPermission("android.permission.READ_MEDIA_VISUAL_USER_SELECTED")
                == PackageManager.PERMISSION_GRANTED;
    }

    private void askPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return;
        }
        try {
            requestPermissions(new String[]{permission()}, REQ_PERM);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode != REQ_PERM) {
            return;
        }
        boolean ok = results != null && results.length > 0
                && results[0] == PackageManager.PERMISSION_GRANTED;
        File start = ok ? firstReadable(Prefs.getLastDir(this)) : null;
        if (start != null) {
            openDir(start);
        } else if (current != null && !mediaMode) {
            openDir(current);
        } else {
            openMediaFolders();
        }
    }

    // ------------------------------------------------------------ 真实目录

    private File firstReadable(String lastDir) {
        if (!TextUtils.isEmpty(lastDir)) {
            File f = new File(lastDir);
            if (f.isDirectory() && f.canRead() && readable(f)) {
                return f;
            }
        }
        List<File> candidates = new ArrayList<File>();
        try {
            File ext = Environment.getExternalStorageDirectory();
            if (ext != null) {
                candidates.add(new File(ext, "Pictures"));
                candidates.add(new File(ext, "DCIM"));
                candidates.add(new File(ext, "Download"));
                candidates.add(new File(ext, "Books"));
                candidates.add(ext);
            }
            File[] vols = new File("/storage").listFiles();
            if (vols != null) {
                Arrays.sort(vols);
                for (File v : vols) {
                    String n = v.getName();
                    if (!"emulated".equals(n) && !"self".equals(n)) {
                        candidates.add(v);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        for (File c : candidates) {
            if (c != null && c.isDirectory() && readable(c)) {
                return c;
            }
        }
        return null;
    }

    /** 能否真正列出内容（Android 11+ 分区存储下 listFiles 会返回空） */
    private static boolean readable(File dir) {
        try {
            File[] fs = dir.listFiles();
            return fs != null && fs.length > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private void openDir(File dir) {
        if (dir == null) {
            openMediaFolders();
            return;
        }
        current = dir;
        mediaMode = false;
        bucketId = -1;
        Prefs.setLastDir(this, dir.getAbsolutePath());
        pathView.setText(dir.getAbsolutePath());
        listBox.removeAllViews();

        File[] all = null;
        try {
            all = dir.listFiles();
        } catch (Exception ignored) {
        }
        if ((all == null || all.length == 0) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // 分区存储下读不到目录内容，切到媒体库
            openMediaFolders();
            return;
        }

        List<File> dirs = new ArrayList<File>();
        List<File> images = new ArrayList<File>();
        if (all != null) {
            for (File f : all) {
                if (f.getName().startsWith(".")) {
                    continue;
                }
                if (f.isDirectory()) {
                    dirs.add(f);
                } else if (isImage(f.getName())) {
                    images.add(f);
                }
            }
        }
        Comparator<File> byName = new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return a.getName().compareToIgnoreCase(b.getName());
            }
        };
        Collections.sort(dirs, byName);
        Collections.sort(images, byName);

        countView.setText(dirs.size() + " 个文件夹 · " + images.size() + " 张图片");

        if (dir.getParentFile() != null) {
            addRow("..", "返回上一级", null, true, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    File p = current.getParentFile();
                    if (p != null) {
                        openDir(p);
                    }
                }
            });
        }

        int limit = 400;
        int shown = 0;
        for (final File d : dirs) {
            if (shown++ > limit) {
                break;
            }
            addRow(d.getName(), dirMeta(d), null, true, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openDir(d);
                }
            });
        }
        for (final File img : images) {
            if (shown++ > limit) {
                break;
            }
            addRow(img.getName(), fileSize(img), img.getAbsolutePath(), false,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            pick(Uri.fromFile(img));
                        }
                    });
        }
        if (dirs.isEmpty() && images.isEmpty()) {
            emptyState("这个文件夹是空的。", true);
        }
    }

    private void goUp() {
        if (mediaMode) {
            if (bucketId != -1) {
                openMediaFolders();
            } else {
                finish();
            }
            return;
        }
        if (current != null && current.getParentFile() != null) {
            File p = current.getParentFile();
            if (p.canRead()) {
                openDir(p);
                return;
            }
        }
        openMediaFolders();
    }

    // ------------------------------------------------------------ 媒体库（按文件夹分组）

    private void openMediaFolders() {
        mediaMode = true;
        bucketId = -1;
        pathView.setText("媒体库 · 按文件夹");
        listBox.removeAllViews();

        Map<String, String> names = new LinkedHashMap<String, String>();
        Map<String, Integer> counts = new LinkedHashMap<String, Integer>();
        Cursor c = null;
        int total = 0;
        try {
            String[] proj = Build.VERSION.SDK_INT >= 29
                    ? new String[]{
                    MediaStore.Images.Media._ID,
                    MediaStore.Images.Media.RELATIVE_PATH,
                    MediaStore.Images.Media.BUCKET_DISPLAY_NAME}
                    : new String[]{
                    MediaStore.Images.Media._ID,
                    MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
                    MediaStore.Images.Media.BUCKET_ID};
            c = getContentResolver().query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    proj, null, null, null);
            while (c != null && c.moveToNext() && total < 3000) {
                total++;
                String key;
                String label;
                if (Build.VERSION.SDK_INT >= 29) {
                    String rel = c.getString(1);
                    String bucket = c.isNull(2) ? null : c.getString(2);
                    key = !TextUtils.isEmpty(rel) ? rel : (bucket == null ? "其他" : bucket);
                    label = !TextUtils.isEmpty(rel) ? rel : (bucket == null ? "其他" : bucket);
                } else {
                    label = c.isNull(1) ? "其他" : c.getString(1);
                    key = c.getString(2);
                }
                if (key == null) {
                    key = "其他";
                }
                label = label.replace("/", "").trim();
                if (TextUtils.isEmpty(label)) {
                    label = "其他";
                }
                if (!names.containsKey(key)) {
                    names.put(key, label);
                    counts.put(key, 0);
                }
                counts.put(key, counts.get(key) + 1);
            }
        } catch (Exception e) {
        } finally {
            if (c != null) {
                c.close();
            }
        }

        int sum = 0;
        for (Integer v : counts.values()) {
            sum += v;
        }
        countView.setText(names.size() + " 个文件夹 · " + sum + " 张图片");

        addRow("全部图片", sum + " 张", null, true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openMediaImages(null, "全部图片");
            }
        });

        for (final String key : names.keySet()) {
            final String label = names.get(key);
            addRow(label, counts.get(key) + " 张", null, true, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openMediaImages(key, label);
                }
            });
        }

        if (names.isEmpty()) {
            emptyState(hasPermission()
                            ? (partialOnly()
                            ? "只授权了「部分照片」，所以读不到全部图片。可在系统设置里改成允许访问全部照片。"
                            : "还没读到图片，设备里可能确实没有图片。")
                            : "需要「照片 / 存储」权限才能读图，请允许后重试。",
                    false);
        }
    }

    private void openMediaImages(String bucketKey, String title) {
        mediaMode = true;
        currentBucketKey = bucketKey;
        bucketId = bucketKey == null ? -2 : 0;
        pathView.setText("媒体库 · " + title);
        listBox.removeAllViews();

        List<Long> ids = new ArrayList<Long>();
        List<String> fileNames = new ArrayList<String>();
        Cursor c = null;
        try {
            String[] proj = Build.VERSION.SDK_INT >= 29
                    ? new String[]{MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME,
                    MediaStore.Images.Media.RELATIVE_PATH, MediaStore.Images.Media.BUCKET_DISPLAY_NAME}
                    : new String[]{MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME,
                    MediaStore.Images.Media.BUCKET_DISPLAY_NAME, MediaStore.Images.Media.BUCKET_ID};
            c = getContentResolver().query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    proj, null, null, null);
            while (c != null && c.moveToNext() && ids.size() < 400) {
                String key;
                if (Build.VERSION.SDK_INT >= 29) {
                    String rel = c.getString(2);
                    String bu = c.isNull(3) ? null : c.getString(3);
                    key = !TextUtils.isEmpty(rel) ? rel : (bu == null ? "其他" : bu);
                } else {
                    key = c.getString(3);
                }
                if (key == null) {
                    key = "其他";
                }
                if (bucketKey != null && !bucketKey.equals(key)) {
                    continue;
                }
                ids.add(c.getLong(0));
                fileNames.add(c.getString(1));
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) {
                c.close();
            }
        }

        countView.setText(ids.size() + " 张图片");
        for (int i = 0; i < ids.size(); i++) {
            final Uri uri = ContentUris.withAppendedId(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, ids.get(i));
            String name = fileNames.get(i);
            addRow(TextUtils.isEmpty(name) ? "图片" : name, "", uri, false,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            pick(uri);
                        }
                    });
        }
        if (ids.isEmpty()) {
            emptyState("这个文件夹里没有图片。", false);
        }
    }

    // ------------------------------------------------------------ 行 / 工具

    private void pick(Uri uri) {
        Intent data = new Intent();
        data.setData(uri);
        setResult(RESULT_OK, data);
        finish();
    }

    private void emptyState(String text, boolean withMediaFallback) {
        LinearLayout tip = new LinearLayout(this);
        tip.setOrientation(LinearLayout.VERTICAL);
        tip.setPadding(dp(16), dp(18), dp(16), 0);
        if (withMediaFallback) {
            tip.addView(chip("改用媒体库找图", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openMediaFolders();
                }
            }));
        }
        TextView tv = new TextView(this);
        tv.setText(text + "\n常见位置：/sdcard/Pictures、/sdcard/DCIM、/sdcard/Download");
        tv.setTextSize(13);
        tv.setTextColor(0xFF777777);
        tv.setPadding(0, dp(12), 0, 0);
        tv.setLineSpacing(dp(6), 1f);
        tip.addView(tv);
        listBox.addView(tip);
    }

    private void addRow(String title, String meta, Object thumb, boolean isDir,
                        View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(10), dp(12), dp(10));
        row.setOnClickListener(click);
        row.setBackgroundColor(Color.WHITE);

        Bitmap thumbBmp = null;
        if (thumb instanceof String) {
            thumbBmp = decodeThumbFile((String) thumb, dp(54));
        } else if (thumb instanceof Uri) {
            thumbBmp = decodeThumbUri((Uri) thumb, dp(54));
        }
        if (thumbBmp != null) {
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(40), dp(54));
            lp.rightMargin = dp(12);
            row.addView(iv, lp);
            iv.setImageBitmap(thumbBmp);
        } else if (isDir) {
            TextView tag = new TextView(this);
            tag.setText("目录");
            tag.setTextSize(11);
            tag.setGravity(Gravity.CENTER);
            tag.setTextColor(Color.WHITE);
            GradientDrawable g = new GradientDrawable();
            g.setColor(0xFF111111);
            g.setCornerRadius(dp(2));
            tag.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(38), dp(20));
            lp.rightMargin = dp(12);
            row.addView(tag, lp);
        }

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(15);
        t.setTextColor(Color.BLACK);
        t.setTypeface(Typeface.create(Typeface.SANS_SERIF,
                isDir ? Typeface.BOLD : Typeface.NORMAL));
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        texts.addView(t);
        if (!TextUtils.isEmpty(meta)) {
            TextView m = new TextView(this);
            m.setText(meta);
            m.setTextSize(11);
            m.setTextColor(0xFF777777);
            m.setSingleLine(true);
            texts.addView(m);
        }
        row.addView(texts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        listBox.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View line = new View(this);
        line.setBackgroundColor(0xFFE2E2E2);
        listBox.addView(line, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 1));
    }

    private TextView chip(String text, View.OnClickListener click) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(12), dp(7), dp(12), dp(7));
        tv.setTextColor(Color.BLACK);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.WHITE);
        g.setStroke(1, 0xFF999999);
        g.setCornerRadius(dp(3));
        tv.setBackground(g);
        tv.setOnClickListener(click);
        return tv;
    }

    private static boolean isImage(String name) {
        String lower = name.toLowerCase(Locale.US);
        for (String ext : IMAGE_EXT) {
            if (lower.endsWith(ext)) {
                return true;
            }
        }
        return false;
    }

    private static String dirMeta(File d) {
        File[] fs = null;
        try {
            fs = d.listFiles();
        } catch (Exception ignored) {
        }
        if (fs == null) {
            return "";
        }
        int n = 0;
        for (File f : fs) {
            if (f.isFile() && isImage(f.getName())) {
                n++;
            }
        }
        return fs.length + " 项" + (n > 0 ? " · " + n + " 张图" : "");
    }

    private static String fileSize(File f) {
        long size = f.length();
        if (size < 1024) {
            return size + " B";
        }
        if (size < 1024 * 1024) {
            return (size / 1024) + " KB";
        }
        return String.format(Locale.US, "%.1f MB", size / 1048576f);
    }

    private Bitmap decodeThumbFile(String path, int target) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sampleFor(bounds.outWidth, bounds.outHeight, target);
            return BitmapFactory.decodeFile(path, opts);
        } catch (Throwable t) {
            return null;
        }
    }

    private Bitmap decodeThumbUri(Uri uri, int target) {
        InputStream in = null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            in = getContentResolver().openInputStream(uri);
            BitmapFactory.decodeStream(in, null, bounds);
            if (in != null) {
                in.close();
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sampleFor(bounds.outWidth, bounds.outHeight, target);
            in = getContentResolver().openInputStream(uri);
            Bitmap bmp = BitmapFactory.decodeStream(in, null, opts);
            if (in != null) {
                in.close();
            }
            return bmp;
        } catch (Throwable t) {
            return null;
        }
    }

    private static int sampleFor(int w, int h, int target) {
        int sample = 1;
        int longest = Math.max(w, h);
        while (longest / sample > target * 2) {
            sample *= 2;
        }
        return sample;
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics()));
    }
}
