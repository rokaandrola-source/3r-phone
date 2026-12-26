package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.net.Uri;
import android.telecom.Call;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Design renders for the first-run walkthrough, drawn over the app's own real screens: the dimmed
 * page, the spotlight on the element being explained, the card, the step counter and the two buttons.
 * Test-only: nothing here ships, and no walkthrough code exists yet.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class WalkthroughShots {

    private static final String NUMBER = "01000000000";
    private static final int TOTAL = 22;

    private void prefs() {
        RuntimeEnvironment.setQualifiers("ar-rEG-w411dp-h891dp-xhdpi");
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putInt("accent", 6).putInt("wall", 0).apply();
    }

    private void contacts() {
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication())
                .grantPermissions(android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_PHONE_STATE);
        Robolectric.buildContentProvider(WalkContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
    }

    // ---------------- the three sample steps ----------------

    @Test public void stepOneWelcome() throws Exception {
        prefs();
        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        Bitmap base = shot(a);
        overlay(a, base, null, 1, "أهلاً بيك في 3R Phone",
                "دي جولة على كل حاجة في التطبيق، خطوة خطوة: المكالمات، شاشة المكالمة وأزرارها، الشكل واللغات، وكل التفاصيل الصغيرة. تقدر تطلع منها في أي وقت من «تخطي».",
                "walk-1-welcome");
    }

    @Test public void stepCallScreen() throws Exception {
        prefs();
        Activity a = Robolectric.buildActivity(CallScreenActivity.class).setup().get();
        Bitmap base = shot(a);
        overlay(a, base, previewRect(a), 13, "شاشة المكالمة: الأزرار والترتيب",
                "من هنا تختار الأزرار اللي تظهر في المكالمة، وترتيبها بالسحب من المقبض، وتخليها صف واحد أو صفين. زرار إنهاء المكالمة الأحمر ثابت في مكانه ومش بيتشال.",
                "walk-2-call-screen");
    }

    @Test public void stepHideNumbers() throws Exception {
        prefs();
        Activity a = Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get();
        Bitmap base = shot(a);
        View row = byText(a.getWindow().getDecorView(), Loc.t("Hide phone numbers"));
        Rect r = row == null ? null : rectOf(row);
        if (row != null) {
            ScrollView sv = (ScrollView) byType(a.getWindow().getDecorView(), ScrollView.class);
            if (sv != null) {
                sv.scrollTo(0, Math.max(0, r.top - G.dp(a, 90)));
                base = shot(a);
                r = rectOf(row);
            }
        }
        overlay(a, base, r, 14, "إخفاء الأرقام",
                "لمّا تشغّله، الرقم ما يظهرش في شاشة المكالمة ولا في السجل: الاسم والصورة بس. الرقم اللي مش متسجل يفضل ظاهر عشان تعرف مين بيتصل.",
                "walk-3-hide-numbers");
    }

    /** The relation step, drawn on the real call screen with a relation already set for the contact. */
    @Test public void stepRelation() throws Exception {
        prefs();
        contacts();
        Relations.set(RuntimeEnvironment.getApplication(), 1, NUMBER, "brother");
        Call call = mock(Call.class);
        Call.Details det = mock(Call.Details.class);
        when(call.getState()).thenReturn(Call.STATE_ACTIVE);
        when(call.getDetails()).thenReturn(det);
        when(det.getHandle()).thenReturn(Uri.fromParts("tel", NUMBER, null));
        when(det.getConnectTimeMillis()).thenReturn(System.currentTimeMillis() - 42000L);
        when(det.getCallDirection()).thenReturn(Call.Details.DIRECTION_INCOMING);
        GlassInCallService.current = call;
        GlassInCallService.calls.clear();
        GlassInCallService.calls.add(call);

        ActivityController<InCallActivity> ctl = Robolectric.buildActivity(InCallActivity.class).setup();
        for (int i = 0; i < 6; i++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        Activity a = ctl.get();
        Bitmap base = shot(a);
        Relations.R rel = Relations.get(RuntimeEnvironment.getApplication(), "brother");
        View chip = rel == null ? null : byText(a.getWindow().getDecorView(), rel.label());
        overlay(a, base, chip == null ? null : rectOf(chip), 9, "صلة القرابة",
                "لمّا تحدد صلة القرابة من بروفايل الشخص، بيظهر شريط بلونها في المكالمة (أخ، أم، صديق…)، والصورة بتاخد إطارها، وفيه تأثير بيطير حوالين الصورة.",
                "walk-4-relation");
    }

    // ---------------- the real screen ----------------

    private Bitmap shot(Activity a) {
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        WindowInsets ins = new WindowInsets.Builder()
                .setInsets(WindowInsets.Type.systemBars(), android.graphics.Insets.of(0, G.dp(a, 24), 0, G.dp(a, 48)))
                .build();
        decor.dispatchApplyWindowInsets(ins);
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(T.opaquePage(a));
        decor.draw(c);
        return b;
    }

    private Rect previewRect(Activity a) {
        View decor = a.getWindow().getDecorView();
        ScrollView sv = (ScrollView) byType(decor, ScrollView.class);
        if (sv == null || sv.getChildCount() == 0) return null;
        ViewGroup box = (ViewGroup) sv.getChildAt(0);
        if (box.getChildCount() == 0) return null;
        return rectOf(box.getChildAt(0));
    }

    // ---------------- the overlay ----------------

    private void overlay(Activity a, Bitmap base, Rect target, int step, String title, String body, String name) throws Exception {
        int w = base.getWidth(), h = base.getHeight();
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawBitmap(base, 0, 0, null);

        Paint dim = new Paint();
        dim.setColor(0xB8000000);
        c.drawRect(0, 0, w, h, dim);

        if (target != null) {
            RectF spot = new RectF(target.left - G.dp(a, 6), target.top - G.dp(a, 6),
                    target.right + G.dp(a, 6), target.bottom + G.dp(a, 6));
            Path p = new Path();
            p.addRoundRect(spot, G.dp(a, 20), G.dp(a, 20), Path.Direction.CW);
            c.save();
            c.clipPath(p);
            c.drawBitmap(base, 0, 0, null);
            c.restore();
            Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(G.dp(a, 2.5f));
            ring.setColor(T.accent(a));
            c.drawPath(p, ring);
        }

        LinearLayout card = card(a, step, title, body);
        int cw = w - 2 * G.dp(a, 16);
        card.measure(View.MeasureSpec.makeMeasureSpec(cw, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        card.layout(0, 0, cw, card.getMeasuredHeight());
        int ch = card.getMeasuredHeight();
        int cy = h - ch - G.dp(a, 26);
        // A card that would sit on top of the spot goes above it instead.
        if (target != null && target.bottom + G.dp(a, 12) > cy) cy = Math.max(G.dp(a, 26), target.top - ch - G.dp(a, 18));
        c.save();
        c.translate(G.dp(a, 16), cy);
        card.draw(c);
        c.restore();

        File out2 = new File("/tmp/walk/" + name + ".png");
        out2.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out2);
        out.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + out2.getAbsolutePath());
    }

    private LinearLayout card(Activity a, int step, String title, String body) {
        int dp = G.dp(a, 1);
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(G.round(a, 26, 0xFFFFFFFF));
        card.setPadding(20 * dp, 18 * dp, 20 * dp, 16 * dp);

        LinearLayout top = new LinearLayout(a);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView n = G.tv(a, "خطوة " + step + " من " + TOTAL, 12, T.accent(a));
        n.setTypeface(Loc.bold());
        top.addView(n, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout dots = new LinearLayout(a);
        for (int i = 0; i < 5; i++) {
            View d = new View(a);
            d.setBackground(G.round(a, 3, i == (step - 1) % 5 ? T.accent(a) : 0x22000000));
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(6 * dp, 6 * dp);
            dl.setMarginStart(4 * dp);
            dots.addView(d, dl);
        }
        top.addView(dots);
        card.addView(top);

        TextView t = G.tv(a, title, 20, 0xFF11150F);
        t.setTypeface(Loc.bold());
        t.setPadding(0, 8 * dp, 0, 0);
        card.addView(t);

        TextView b = G.tv(a, body, 14, 0x99000000);
        b.setTypeface(Loc.regular());
        b.setLineSpacing(4 * dp, 1f);
        b.setPadding(0, 6 * dp, 0, 0);
        card.addView(b);

        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 16 * dp, 0, 0);
        TextView skip = G.tv(a, "تخطي", 15, 0x99000000);
        skip.setTypeface(Loc.bold());
        skip.setGravity(Gravity.CENTER);
        skip.setPadding(18 * dp, 13 * dp, 18 * dp, 13 * dp);
        skip.setBackground(G.round(a, 18, 0x0F000000));
        row.addView(skip, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView next = G.tv(a, "التالي", 15, 0xFFFFFFFF);
        next.setTypeface(Loc.bold());
        next.setGravity(Gravity.CENTER);
        next.setPadding(18 * dp, 13 * dp, 18 * dp, 13 * dp);
        next.setBackground(G.round(a, 18, T.accent(a)));
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(0, -2, 1.4f);
        nl.setMarginStart(10 * dp);
        row.addView(next, nl);
        card.addView(row);
        return card;
    }

    // ---------------- helpers ----------------

    private static Rect rectOf(View v) {
        int x = 0, y = 0;
        View cur = v;
        while (true) {
            x += cur.getLeft() - cur.getScrollX();
            y += cur.getTop() - cur.getScrollY();
            if (!(cur.getParent() instanceof View)) break;
            cur = (View) cur.getParent();
        }
        return new Rect(x, y, x + v.getWidth(), y + v.getHeight());
    }

    private static View byText(View v, String text) {
        if (v instanceof TextView && text != null && text.contentEquals(((TextView) v).getText())) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = byText(g.getChildAt(i), text);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static View byType(View v, Class<?> type) {
        if (type.isInstance(v)) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = byType(g.getChildAt(i), type);
                if (r != null) return r;
            }
        }
        return null;
    }
}
