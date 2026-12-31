
package com.example.amlak;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class ActivationActivity extends Activity {

    private static final String PREF = "amlak_access_v3";
    private static final String PUBLIC_KEY = BuildConfig.OWNER_PUBLIC_KEY;

    private GradientDrawable shape(int color, int strokeColor) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(18);
        bg.setStroke(2, strokeColor);
        return bg;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.rgb(245, 245, 245));
        getWindow().setNavigationBarColor(Color.rgb(245, 245, 245));
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
                View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        );

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(28, 35, 28, 35);
        root.setBackgroundColor(Color.rgb(245, 245, 245));

        TextView title = new TextView(this);
        title.setText("فعال‌سازی املاک من");
        title.setTextColor(Color.rgb(35, 40, 50));
        title.setTextSize(25);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("برای ورود، شماره موبایل و کد اختصاصی ۸ کاراکتری را وارد کنید");
        subtitle.setTextColor(Color.DKGRAY);
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams subParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
        subParams.setMargins(0, 15, 0, 30);
        root.addView(subtitle, subParams);

        EditText phone = new EditText(this);
        phone.setHint("شماره موبایل");
        phone.setSingleLine(true);
        phone.setInputType(3);
        phone.setTextColor(Color.BLACK);
        phone.setHintTextColor(Color.GRAY);
        phone.setTextSize(17);
        phone.setPadding(18, 12, 18, 12);
        phone.setBackground(shape(Color.WHITE, Color.rgb(190, 160, 80)));

        LinearLayout.LayoutParams fieldParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 60);
        fieldParams.setMargins(-32, 8, -32, 12);
        root.addView(phone, fieldParams);

        EditText code = new EditText(this);
        code.setHint("کد اختصاصی فعال‌سازی");
        code.setSingleLine(true);
        code.setInputType(
                android.text.InputType.TYPE_CLASS_TEXT |
                android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        code.setTextColor(Color.BLACK);
        code.setHintTextColor(Color.GRAY);
        code.setTextSize(17);
        code.setPadding(18, 12, 18, 12);
        code.setBackground(shape(Color.WHITE, Color.rgb(190, 160, 80)));

        LinearLayout.LayoutParams codeParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 60);
        codeParams.setMargins(-32, 8, -32, 22);
        root.addView(code, codeParams);

        Button activate = new Button(this);
        activate.setText("فعال‌سازی");
        activate.setTextColor(Color.WHITE);
        activate.setTextSize(18);
        activate.setTypeface(null, Typeface.BOLD);
        activate.setBackground(shape(
                Color.rgb(190, 145, 35),
                Color.rgb(160, 115, 20)));

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 58);
        buttonParams.setMargins(-32, 0, -32, 0);
        root.addView(activate, buttonParams);

        setContentView(root);

        activate.setOnClickListener(v -> {
            String p = phone.getText().toString().trim();
            String c = code.getText().toString().trim().toUpperCase();

            if (p.isEmpty() || c.isEmpty()) {
                Toast.makeText(this, "شماره و کد را وارد کنید",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (c.length() != 8) {
                Toast.makeText(this, "کد باید ۸ کاراکتر باشد",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (PUBLIC_KEY == null || PUBLIC_KEY.isEmpty()) {
                Toast.makeText(this, "کلید مالک تنظیم نشده است",
                        Toast.LENGTH_LONG).show();
                return;
            }

            if (!AccessKeyManager.verifyPhone(p, c, PUBLIC_KEY)) {
                Toast.makeText(this, "شماره یا کد اشتباه است",
                        Toast.LENGTH_LONG).show();
                return;
            }

            SharedPreferences pref =
                    getSharedPreferences(PREF, MODE_PRIVATE);

            String previousCode = pref.getString("last_activation_code", "");

            if (c.equals(previousCode)) {
                Toast.makeText(this,
                        "این کد قبلاً در این گوشی استفاده شده است. کد جدید بگیرید.",
                        Toast.LENGTH_LONG).show();
                return;
            }

            long now = System.currentTimeMillis();

            boolean saved = pref.edit()
                    .putBoolean("activated", true)
                    .putString("phone", p)
                    .putString("last_activation_code", c)
                    .putLong("activated_at", now)
                    .putInt("activation_version", 2)
                    .commit();

            if (!saved) {
                Toast.makeText(this,
                        "ذخیره فعال‌سازی انجام نشد. دوباره تلاش کنید.",
                        Toast.LENGTH_LONG).show();
                return;
            }

            Toast.makeText(this, "فعال‌سازی موفق بود؛ اعتبار ۶۰ روزه آغاز شد.",
                    Toast.LENGTH_LONG).show();

            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                    Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }
}
