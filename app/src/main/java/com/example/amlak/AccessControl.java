package com.example.amlak;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public final class AccessControl {

    private static final String PREF = "amlak_access_v3";
    private static final long VALIDITY =
            60L * 24 * 60 * 60 * 1000;

    private AccessControl() {}

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static boolean isManager(Context c) {
        return BuildConfig.IS_OWNER;
    }

    public static boolean isActivated(Context c) {
        if (BuildConfig.IS_OWNER) return true;

        SharedPreferences pref = p(c);

        if (!pref.getBoolean("activated", false)) return false;

        // فقط فعال‌سازی با سیستم جدید پذیرفته می‌شود
        if (pref.getInt("activation_version", 0) != 2) {
            return false;
        }

        long activatedAt = pref.getLong("activated_at", 0);

        if (activatedAt <= 0) return false;

        long now = System.currentTimeMillis();

        if (now < activatedAt) return false;

        if (now - activatedAt >= VALIDITY) return false;

        return true;
    }

    public static boolean requireAccess(Activity a) {
        if (isActivated(a)) return true;

        Intent intent = new Intent(a, ActivationActivity.class);
        a.startActivity(intent);
        a.finish();
        return false;
    }

    public static void showAdmin(Activity a) {
        if (!BuildConfig.IS_OWNER) {
            Toast.makeText(a, "دسترسی مدیر ندارید",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String[] options = {
                "ساخت کد فعال‌سازی",
                "نمایش کلید عمومی مالک"
        };

        new AlertDialog.Builder(a)
                .setTitle("پنل مدیریت املاک")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) createUserCode(a);
                    else showPublicKey(a);
                })
                .setNegativeButton("بستن", null)
                .show();
    }

    private static void createUserCode(Activity a) {
        EditText phone = new EditText(a);
        phone.setHint("شماره موبایل کاربر");
        phone.setSingleLine(true);
        phone.setInputType(3);

        new AlertDialog.Builder(a)
                .setTitle("ساخت کد فعال‌سازی")
                .setMessage("شماره موبایل را وارد کنید:")
                .setView(phone)
                .setPositiveButton("تولید کد", (dialog, which) -> {
                    String number = phone.getText().toString().trim();

                    if (number.isEmpty()) {
                        Toast.makeText(a, "شماره را وارد کنید",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String code = AccessKeyManager.signPhone(number);

                    if (code == null || code.length() != 8) {
                        Toast.makeText(a, "ساخت کد ناموفق بود",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    showGeneratedCode(a, number, code);
                })
                .setNegativeButton("انصراف", null)
                .show();
    }

    private static void showGeneratedCode(
            Activity a, String phone, String code) {

        LinearLayout layout = new LinearLayout(a);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24, 8, 24, 8);

        TextView number = new TextView(a);
        number.setText("شماره موبایل: " + phone);
        layout.addView(number);

        EditText result = new EditText(a);
        result.setText(code);
        result.setTextIsSelectable(true);
        result.setSingleLine(true);
        layout.addView(result);

        new AlertDialog.Builder(a)
                .setTitle("کد ۸ کاراکتری فعال‌سازی")
                .setMessage("اعتبار ۶۰ روز از زمان ورود کد توسط کاربر آغاز می‌شود.")
                .setView(layout)
                .setPositiveButton("کپی کد", (dialog, which) -> {
                    ClipboardManager clipboard =
                            (ClipboardManager) a.getSystemService(
                                    Context.CLIPBOARD_SERVICE);

                    if (clipboard != null) {
                        clipboard.setPrimaryClip(
                                ClipData.newPlainText("Activation Code", code));
                        Toast.makeText(a, "کد کپی شد",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("بستن", null)
                .show();
    }

    private static void showPublicKey(Activity a) {
        Toast.makeText(a,
                "در روش جدید نیازی به کلید عمومی نیست.",
                Toast.LENGTH_LONG).show();
    }
}
