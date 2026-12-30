package com.r3.phone;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;
import com.r3.common.Loc;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * The backgrounds, in one place: the eight photographs that ship with the app, a photo from the
 * person's own gallery, the painted looks, and no background at all.
 *
 * <p>The gallery is the system photo picker: it hands back one picture the person chose and the app
 * never asks for any permission on their files or their pictures.
 */
public class WallpaperActivity extends Activity {

    private static final int PICK = 71;
    /** The eight photographs, in the order they were picked: resource name and the id they store as. */
    private static final String[] NAT = {"wall_nat1", "wall_nat2", "wall_nat3", "wall_nat4",
            "wall_nat5", "wall_nat6", "wall_nat7", "wall_nat8"};
    private static final String[] PAINTED = {"wall0", "wall1", "wall2"};

    private android.content.SharedPreferences gp;
    private LinearLayout box;
    private final java.util.List<Bitmap> thumbs = new java.util.ArrayList<>();

    private int dp(float v) { return G.dp(this, v); }

    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(Loc.wrap(base));
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        gp = getSharedPreferences("p", 0);
        build();
    }

    @Override protected void onDestroy() {
        for (Bitmap b : thumbs) if (b != null && !b.isRecycled()) b.recycle();
        thumbs.clear();
        super.onDestroy();
    }

    private int chosen() { return gp.getInt("wall", -1); }

    private void set(int id) {
        gp.edit().putInt("wall", id).apply();
        G.invalidateWall();
        build();
    }

    private void build() {
        for (Bitmap b : thumbs) if (b != null && !b.isRecycled()) b.recycle();
        thumbs.clear();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(T.opaquePage(this));
        G.insets(root, root);
        setContentView(root);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(14), dp(12), dp(16), dp(8));
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), G.pageInk(this, 0xFFFFFFFF));
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView title = G.tv(this, Loc.t("Background"), 20, G.pageInk(this, 0xFFF2F4F8));
        title.setTypeface(Loc.bold());
        title.setGravity(Gravity.CENTER);
        title.setSingleLine(true);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(new View(this), new LinearLayout.LayoutParams(dp(44), dp(1)));
        root.addView(head);

        ScrollView sv = new ScrollView(this);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), 0, dp(14), dp(28));
        sv.addView(box);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        TextView hint = G.tv(this, Loc.t("Tap a picture to put it behind the call screen."), 12, G.pageInk(this, 0x99F2F4F8));
        hint.setPadding(dp(4), dp(4), dp(4), dp(12));
        box.addView(hint);

        // the eight photographs, three to a row
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        for (int r = 0; r < 3; r++) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < 3; c++) {
                int i = r * 3 + c;
                View cell;
                if (i < NAT.length) {
                    cell = tile(NAT[i], 4 + i);
                } else if (i == 8) {
                    cell = galleryTile();
                } else {
                    cell = new View(this);
                }
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(150), 1f);
                lp.setMargins(dp(4), dp(4), dp(4), dp(4));
                line.addView(cell, lp);
            }
            grid.addView(line);
        }
        box.addView(grid);

        section(Loc.t("Painted backgrounds"));
        LinearLayout paints = new LinearLayout(this);
        paints.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < PAINTED.length; i++) {
            View cell = tile(PAINTED[i], i);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(110), 1f);
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            paints.addView(cell, lp);
        }
        box.addView(paints);

        section(Loc.t("No background"));
        TextView none = G.tv(this, Loc.t("Plain page, no picture behind the app"), 14, G.pageInk(this, 0xFFFFFFFF));
        none.setPadding(dp(16), dp(14), dp(16), dp(14));
        none.setBackground(T.card(this, 16));
        none.setOnClickListener(v -> set(-1));
        box.addView(none, new LinearLayout.LayoutParams(-1, -2));
    }

    private void section(String text) {
        TextView t = G.tv(this, text, 13, G.pageInk(this, 0x99F2F4F8));
        t.setPadding(dp(4), dp(18), dp(4), dp(6));
        box.addView(t);
    }

    /** One picture in the grid: the picture, a ring when it is the one in force, and a tap that sets it. */
    private View tile(String res, int id) {
        FrameLayout f = new FrameLayout(this);
        boolean on = chosen() == id;
        f.setBackground(G.round(this, 16, on ? T.accent(this) : 0x00000000));
        f.setPadding(dp(on ? 3 : 0), dp(on ? 3 : 0), dp(on ? 3 : 0), dp(on ? 3 : 0));
        ImageView iv = new ImageView(this);
        int rid = getResources().getIdentifier(res, "drawable", getPackageName());
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = 6;
        // a thumbnail at a sixth of the picture, two bytes a pixel: the grid costs a fifth of
        // what nine full bitmaps did, and it is thrown away when the page closes
        o.inPreferredConfig = Bitmap.Config.RGB_565;
        Bitmap bmp = rid == 0 ? null : BitmapFactory.decodeResource(getResources(), rid, o);
        thumbs.add(bmp);
        if (bmp != null) iv.setImageBitmap(bmp);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        f.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        f.setOnClickListener(v -> set(id));
        return f;
    }

    /** The last cell of the grid: the system photo picker, no permission on their pictures. */
    private View galleryTile() {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(T.card(this, 16));
        LinearLayout in = new LinearLayout(this);
        in.setOrientation(LinearLayout.VERTICAL);
        in.setGravity(Gravity.CENTER);
        View icon = T.icon(this, R.drawable.ic_image, 26, T.accentDeep(this));
        in.addView(icon);
        TextView t = G.tv(this, Loc.t("From your gallery"), 11, G.pageInk(this, 0xFFFFFFFF));
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(6), 0, 0);
        in.addView(t);
        f.addView(in, new FrameLayout.LayoutParams(-1, -1));
        f.setOnClickListener(v -> pick());
        return f;
    }

    private void pick() {
        try {
            Intent i;
            if (Build.VERSION.SDK_INT >= 33) {
                i = new Intent(MediaStore.ACTION_PICK_IMAGES);
                i.setType("image/*");
            } else {
                i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
            }
            startActivityForResult(i, PICK);
        } catch (Exception e) {
            try {
                startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), PICK);
            } catch (Exception e2) {
                Toast.makeText(this, Loc.t("No photo picker"), Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override protected void onActivityResult(int rc, int res, Intent d) {
        super.onActivityResult(rc, res, d);
        if (rc != PICK || res != RESULT_OK || d == null || d.getData() == null) return;
        try {
            int W = getResources().getDisplayMetrics().widthPixels, H = getResources().getDisplayMetrics().heightPixels;
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            InputStream in = getContentResolver().openInputStream(d.getData());
            BitmapFactory.decodeStream(in, null, o);
            in.close();
            o.inSampleSize = Math.max(1, Math.min(o.outWidth / W, o.outHeight / H));
            o.inJustDecodeBounds = false;
            in = getContentResolver().openInputStream(d.getData());
            Bitmap src = BitmapFactory.decodeStream(in, null, o);
            in.close();
            // the picture fills the screen: scale until both sides cover it, then take the middle
            float sc = Math.max(W / (float) src.getWidth(), H / (float) src.getHeight());
            Bitmap scaled = Bitmap.createScaledBitmap(src, Math.round(src.getWidth() * sc), Math.round(src.getHeight() * sc), true);
            Bitmap out = Bitmap.createBitmap(scaled, (scaled.getWidth() - W) / 2, (scaled.getHeight() - H) / 2, W, H);
            FileOutputStream fo = new FileOutputStream(new File(getFilesDir(), "wall.jpg"));
            out.compress(Bitmap.CompressFormat.JPEG, 90, fo);
            fo.close();
            set(3);
        } catch (Exception e) {
            Toast.makeText(this, Loc.t("Could not load the photo"), Toast.LENGTH_SHORT).show();
        }
    }
}
