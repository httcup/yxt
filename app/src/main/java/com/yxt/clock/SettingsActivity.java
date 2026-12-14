package com.yxt.clock;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** 设置页：替换背景、调整背景浓淡与时钟位置、开关常亮/自启、查看版本与下载新版。 */
public class SettingsActivity extends Activity {

    private static final int REQ_PICK = 1001;
    private static final int REQ_FOLDER = 1002;

    private static final String URL_PAGE = "https://httcup.github.io/yxt/download.html";
    private static final String URL_APK = "https://github.com/httcup/yxt/releases/latest/download/yxt.apk";

    private static final int INK = 0xFF000000;
    private static final int MUTED = 0xFF666666;
    private static final int LINE = 0xFFCCCCCC;

    private LinearLayout body;
    private TextView bgStatus;
    private TextView veilLabel;
    private ImageView bgThumb;
    private TextView chipTop;
    private TextView chipCenter;
    private TextView chipBottom;
    private TextView chipStd;
    private TextView chipCompact;
    private TextView offsetLabel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.WHITE);
        scroll.setFillViewport(true);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20), dp(18), dp(20), dp(40));
        scroll.addView(body, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);
        buildUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshState();
    }

    // ------------------------------------------------------------------ UI

    private void buildUi() {
        body.removeAllViews();

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("设置");
        title.setTextSize(24);
        title.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        title.setTextColor(INK);
        header.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView done = chip("返回屏保", false);
        done.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
                overridePendingTransition(0, 0);
            }
        });
        header.addView(done);
        body.addView(header, matchWrap());

        // ---------------- 外观
        body.addView(sectionLabel("外观"));

        LinearLayout look = card();
        LinearLayout bgRow = row();
        LinearLayout bgLeft = new LinearLayout(this);
        bgLeft.setOrientation(LinearLayout.VERTICAL);
        TextView bgLabel = label("背景图片", 16, INK, true);
        bgStatus = label("", 13, MUTED, false);
        bgLeft.addView(bgLabel);
        bgLeft.addView(bgStatus);
        bgRow.addView(bgLeft, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bgThumb = new ImageView(this);
        bgThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams thumbLp = new LinearLayout.LayoutParams(dp(42), dp(56));
        thumbLp.rightMargin = dp(10);
        bgRow.addView(bgThumb, thumbLp);
        bgRow.addView(chip("选择", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickImage();
            }
        }));
        look.addView(bgRow);

        LinearLayout bgActions = new LinearLayout(this);
        bgActions.setOrientation(LinearLayout.HORIZONTAL);
        bgActions.setPadding(0, dp(4), 0, dp(4));
        bgActions.addView(chip("从文件夹选", true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickFolder();
            }
        }));
        bgActions.addView(chip("系统相册", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickImage();
            }
        }));
        bgActions.addView(chip("清除背景", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                clearBackground();
            }
        }));
        look.addView(bgActions);
        look.addView(hint("「从文件夹选」自带文件浏览器，不依赖系统的图片选择器。"));

        look.addView(hairLine());

        LinearLayout veilRow = row();
        veilLabel = label("背景淡化 " + Prefs.getVeil(this) + "%", 16, INK, false);
        veilRow.addView(veilLabel, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        look.addView(veilRow);

        SeekBar seek = new SeekBar(this);
        seek.setMax(100);
        seek.setProgress(Prefs.getVeil(this));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                veilLabel.setText("背景淡化 " + progress + "%");
                if (fromUser) {
                    Prefs.setVeil(SettingsActivity.this, progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
        LinearLayout seekWrap = new LinearLayout(this);
        seekWrap.setPadding(dp(6), 0, dp(6), dp(2));
        seekWrap.addView(seek, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        look.addView(seekWrap);
        look.addView(hint("数值越大，背景越浅、文字越清晰；调到 100% 等于纯白底。"));

        look.addView(hairLine());

        LinearLayout alignRow = row();
        alignRow.addView(label("时钟位置", 16, INK, false), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chipTop = chip("顶部", false, null);
        chipCenter = chip("居中", false, null);
        chipBottom = chip("底部", false, null);
        chips.addView(chipTop);
        chips.addView(chipCenter);
        chips.addView(chipBottom);
        alignRow.addView(chips);
        look.addView(alignRow);

        View.OnClickListener alignClick = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int value = Prefs.ALIGN_CENTER;
                if (v == chipTop) {
                    value = Prefs.ALIGN_TOP;
                } else if (v == chipBottom) {
                    value = Prefs.ALIGN_BOTTOM;
                }
                Prefs.setAlign(SettingsActivity.this, value);
                refreshState();
            }
        };
        chipTop.setOnClickListener(alignClick);
        chipCenter.setOnClickListener(alignClick);
        chipBottom.setOnClickListener(alignClick);

        look.addView(hairLine());

        LinearLayout layoutRow = row();
        layoutRow.addView(label("版式", 16, INK, false), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout layoutChips = new LinearLayout(this);
        layoutChips.setOrientation(LinearLayout.HORIZONTAL);
        chipStd = chip("竖排", false, null);
        chipCompact = chip("紧凑横排", false, null);
        layoutChips.addView(chipStd);
        layoutChips.addView(chipCompact);
        layoutRow.addView(layoutChips);
        look.addView(layoutRow);
        look.addView(hint("紧凑横排＝时间在左，竖线右边是年月/星期+大号日号，细线下接农历，适合压在图片顶部的窄空白带里。"));

        View.OnClickListener layoutClick = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setLayout(SettingsActivity.this, v == chipCompact
                        ? Prefs.LAYOUT_COMPACT : Prefs.LAYOUT_STANDARD);
                refreshState();
            }
        };
        chipStd.setOnClickListener(layoutClick);
        chipCompact.setOnClickListener(layoutClick);

        look.addView(hairLine());

        LinearLayout adjustRow = row();
        adjustRow.addView(label("位置微调", 16, INK, false), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout arrows = new LinearLayout(this);
        arrows.setOrientation(LinearLayout.HORIZONTAL);
        arrows.addView(chip("↑", false, nudge(0, -1)));
        arrows.addView(chip("↓", false, nudge(0, 1)));
        arrows.addView(chip("←", false, nudge(-1, 0)));
        arrows.addView(chip("→", false, nudge(1, 0)));
        arrows.addView(chip("归零", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setOffset(SettingsActivity.this, 0, 0);
                refreshState();
            }
        }));
        adjustRow.addView(arrows);
        look.addView(adjustRow);

        offsetLabel = hint("");
        look.addView(offsetLabel);

        body.addView(look);

        // ---------------- 行为
        body.addView(sectionLabel("行为"));

        LinearLayout behavior = card();
        behavior.addView(switchRow("保持屏幕常亮", Prefs.isKeepScreenOn(this),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton b, boolean checked) {
                        Prefs.setKeepScreenOn(SettingsActivity.this, checked);
                    }
                }));
        behavior.addView(hairLine());
        behavior.addView(switchRow("开机自动进入屏保", Prefs.isAutoStart(this),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton b, boolean checked) {
                        Prefs.setAutoStart(SettingsActivity.this, checked);
                    }
                }));
        behavior.addView(hairLine());
        behavior.addView(switchRow("隐藏状态栏 / 全屏", Prefs.isImmersive(this),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton b, boolean checked) {
                        Prefs.setImmersive(SettingsActivity.this, checked);
                    }
                }));
        body.addView(behavior);

        // ---------------- 更新
        body.addView(sectionLabel("更新"));

        LinearLayout update = card();
        LinearLayout verRow = row();
        verRow.addView(label("当前版本", 16, INK, false), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        verRow.addView(label("v" + versionName(), 15, MUTED, false));
        update.addView(verRow);
        update.addView(hairLine());

        TextView url = label(URL_APK, 12, MUTED, false);
        url.setPadding(0, dp(6), 0, dp(8));
        update.addView(url);

        LinearLayout updateActions = new LinearLayout(this);
        updateActions.setOrientation(LinearLayout.HORIZONTAL);
        updateActions.addView(chip("打开下载页", true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openUrl(URL_PAGE);
            }
        }));
        updateActions.addView(chip("复制链接", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copy(URL_APK);
            }
        }));
        update.addView(updateActions);
        update.addView(hint("手机或电脑浏览器打开下载页即可拿到最新 APK；直接覆盖安装不会丢失本页设置。"));
        body.addView(update);

        // ---------------- 关于
        body.addView(sectionLabel("关于"));
        LinearLayout about = card();
        TextView aboutText = label("阅星曈时钟 v" + versionName()
                + "\n为 480×800 墨水屏设计的息屏 / 屏保时钟，全离线运行，不联网、不收集数据。"
                + "\n\n用法：在时钟上连续点击「时间数字」5 次，即可回到本设置页。",
                13, MUTED, false);
        aboutText.setLineSpacing(dp(5), 1f);
        about.addView(aboutText);
        body.addView(about);

        body.addView(hint("字体：Saira Stencil One（OFL 1.1）  作者：httcup"));
    }

    private void refreshState() {
        int align = Prefs.getAlign(this);
        applyChip(chipTop, align == Prefs.ALIGN_TOP);
        applyChip(chipCenter, align == Prefs.ALIGN_CENTER);
        applyChip(chipBottom, align == Prefs.ALIGN_BOTTOM);

        int layout = Prefs.getLayout(this);
        applyChip(chipStd, layout == Prefs.LAYOUT_STANDARD);
        applyChip(chipCompact, layout == Prefs.LAYOUT_COMPACT);

        int ox = Prefs.getOffsetX(this);
        int oy = Prefs.getOffsetY(this);
        if (offsetLabel != null) {
            offsetLabel.setText("当前偏移：上下 " + signed(oy) + " · 左右 " + signed(ox)
                    + "（点箭头每次 6，可反复点）");
        }

        String path = Prefs.getBgPath(this);
        if (path == null) {
            bgStatus.setText("使用内置默认背景（名片）· 点「选择」可更换");
            bgThumb.setImageDrawable(null);
            bgThumb.setVisibility(View.GONE);
        } else if (path.length() == 0) {
            bgStatus.setText("未设置，当前为纯白底");
            bgThumb.setImageDrawable(null);
            bgThumb.setVisibility(View.GONE);
        } else {
            File f = new File(path);
            boolean hasBg = f.exists();
            bgStatus.setText(hasBg ? "已设置 · 点「选择」可更换" : "图片丢失，已回到默认背景");
            if (hasBg) {
                Bitmap bmp = decodeSampled(path, 160);
                bgThumb.setVisibility(View.VISIBLE);
                bgThumb.setImageBitmap(bmp);
            } else {
                bgThumb.setVisibility(View.GONE);
            }
        }
    }

    private static String signed(int v) {
        return v > 0 ? "+" + v : String.valueOf(v);
    }

    private View.OnClickListener nudge(final int dirX, final int dirY) {
        return new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int step = 6;
                int x = clamp(Prefs.getOffsetX(SettingsActivity.this) + dirX * step, -60, 60);
                int y = clamp(Prefs.getOffsetY(SettingsActivity.this) + dirY * step, -220, 220);
                Prefs.setOffset(SettingsActivity.this, x, y);
                refreshState();
            }
        };
    }

    private static int clamp(int v, int min, int max) {
        return v < min ? min : (v > max ? max : v);
    }

    // ------------------------------------------------------- 背景图片

    private void pickFolder() {
        try {
            startActivityForResult(new Intent(this, FilePickerActivity.class), REQ_FOLDER);
        } catch (Exception e) {
            Toast.makeText(this, "打开文件浏览器失败", Toast.LENGTH_LONG).show();
        }
    }

    private void pickImage() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        if (intent.resolveActivity(getPackageManager()) == null) {
            intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
        }
        try {
            startActivityForResult(intent, REQ_PICK);
        } catch (Exception e) {
            Toast.makeText(this, "没有可用的图片选择器", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        if (requestCode == REQ_PICK || requestCode == REQ_FOLDER) {
            importImage(data.getData());
        }
    }

    private void importImage(Uri uri) {
        InputStream in = null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            in = getContentResolver().openInputStream(uri);
            BitmapFactory.decodeStream(in, null, bounds);
            closeQuietly(in);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                Toast.makeText(this, "无法识别这张图片", Toast.LENGTH_LONG).show();
                return;
            }
            int sample = 1;
            int longest = Math.max(bounds.outWidth, bounds.outHeight);
            while (longest / sample > 1600) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            in = getContentResolver().openInputStream(uri);
            Bitmap bmp = BitmapFactory.decodeStream(in, null, opts);
            closeQuietly(in);
            if (bmp == null) {
                Toast.makeText(this, "图片解码失败", Toast.LENGTH_LONG).show();
                return;
            }
            int rotated = readRotation(uri);
            if (rotated != 0) {
                Bitmap rotatedBmp = rotate(bmp, rotated);
                if (rotatedBmp != bmp) {
                    bmp.recycle();
                    bmp = rotatedBmp;
                }
            }
            File out = new File(getFilesDir(), "background.jpg");
            FileOutputStream fos = new FileOutputStream(out);
            bmp.compress(Bitmap.CompressFormat.JPEG, 88, fos);
            fos.flush();
            fos.close();
            bmp.recycle();
            Prefs.setBgPath(this, out.getAbsolutePath());
            refreshState();
            Toast.makeText(this, "背景已更新", Toast.LENGTH_SHORT).show();
        } catch (OutOfMemoryError e) {
            Toast.makeText(this, "图片太大，换一张试试", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "导入失败：" + e.getClass().getSimpleName(), Toast.LENGTH_LONG).show();
        } finally {
            closeQuietly(in);
        }
    }

    private int readRotation(Uri uri) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            return 0;
        }
        InputStream in = null;
        try {
            in = getContentResolver().openInputStream(uri);
            int orientation = new ExifInterface(in).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    return 90;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return 180;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    return 270;
                default:
                    return 0;
            }
        } catch (Throwable t) {
            return 0;
        } finally {
            closeQuietly(in);
        }
    }

    private Bitmap rotate(Bitmap src, int degrees) {
        android.graphics.Matrix m = new android.graphics.Matrix();
        m.postRotate(degrees);
        return Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), m, true);
    }

    private static Bitmap decodeSampled(String path, int max) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            int sample = 1;
            while (Math.max(bounds.outWidth, bounds.outHeight) / sample > max) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            return BitmapFactory.decodeFile(path, opts);
        } catch (Throwable t) {
            return null;
        }
    }

    private void clearBackground() {
        String path = Prefs.getBgPath(this);
        if (path != null && path.length() > 0) {
            File f = new File(path);
            if (f.exists()) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
        }
        Prefs.setBgPath(this, "");
        refreshState();
        Toast.makeText(this, "已恢复纯白背景", Toast.LENGTH_SHORT).show();
    }

    // ------------------------------------------------------- 工具

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            copy(url);
            Toast.makeText(this, "已复制链接，请到浏览器打开", Toast.LENGTH_LONG).show();
        }
    }

    private void copy(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("yxt", text));
            Toast.makeText(this, "链接已复制", Toast.LENGTH_SHORT).show();
        }
    }

    private String versionName() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            return info.versionName == null ? "1.0.0" : info.versionName;
        } catch (Exception e) {
            return "1.0.0";
        }
    }

    private static void closeQuietly(InputStream in) {
        if (in != null) {
            try {
                in.close();
            } catch (Exception ignored) {
            }
        }
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private TextView sectionLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12);
        tv.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        tv.setTextColor(MUTED);
        tv.setPadding(dp(2), dp(22), 0, dp(8));
        tv.setLetterSpacing(0.14f);
        return tv;
    }

    private LinearLayout card() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(12), dp(12), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(3));
        bg.setStroke(1, LINE);
        box.setBackground(bg);
        return box;
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(6), 0, dp(6));
        return r;
    }

    private TextView label(String text, int sizeSp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(sizeSp);
        tv.setTextColor(color);
        if (bold) {
            tv.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        }
        return tv;
    }

    private TextView hint(String text) {
        TextView tv = label(text, 11, MUTED, false);
        tv.setLineSpacing(dp(4), 1f);
        tv.setPadding(0, dp(6), 0, 0);
        return tv;
    }

    private View hairLine() {
        View v = new View(this);
        v.setBackgroundColor(LINE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.7f)));
        lp.topMargin = dp(6);
        lp.bottomMargin = dp(2);
        v.setLayoutParams(lp);
        return v;
    }

    private LinearLayout switchRow(String text, boolean checked,
                                   CompoundButton.OnCheckedChangeListener listener) {
        LinearLayout r = row();
        r.addView(label(text, 16, INK, false), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch sw = new Switch(this);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener(listener);
        r.addView(sw);
        return r;
    }

    private TextView chip(String text, boolean selected) {
        return chip(text, selected, null);
    }

    private TextView chip(String text, boolean selected, View.OnClickListener listener) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(14), dp(9), dp(14), dp(9));
        applyChip(tv, selected);
        if (listener != null) {
            tv.setOnClickListener(listener);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(6);
        tv.setLayoutParams(lp);
        return tv;
    }

    private void applyChip(TextView tv, boolean selected) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(3));
        if (selected) {
            bg.setColor(INK);
            tv.setTextColor(Color.WHITE);
        } else {
            bg.setColor(Color.WHITE);
            bg.setStroke(1, 0xFF999999);
            tv.setTextColor(INK);
        }
        tv.setBackground(bg);
    }
}
