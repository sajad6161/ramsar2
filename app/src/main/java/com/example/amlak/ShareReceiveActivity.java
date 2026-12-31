package com.example.amlak;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class ShareReceiveActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        receive(getIntent());
    }

    private void receive(Intent intent) {
        if (intent == null || !Intent.ACTION_SEND.equals(intent.getAction())) {
            finish();
            return;
        }
        Uri uri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
        if (uri == null) {
            Toast.makeText(this, "فایل انتقال دریافت نشد.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        new Thread(() -> {
            File copy = new File(getCacheDir(), "share_received_" + System.currentTimeMillis() + ".zip");
            try (InputStream in = getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(copy)) {
                if (in == null) throw new Exception("امکان خواندن فایل وجود ندارد.");
                byte[] buffer = new byte[8192];
                int n;
                while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
                runOnUiThread(() -> confirmImport(copy));
            } catch (Exception e) {
                runOnUiThread(() -> {
                    Toast.makeText(this, "دریافت فایل ناموفق بود: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    finish();
                });
            }
        }).start();
    }

    private void confirmImport(File file) {
        try {
            int count = BluetoothTransferManager.countPackageProperties(file);
            new AlertDialog.Builder(this)
                    .setTitle("تأیید دریافت آگهی‌ها")
                    .setMessage(count + " آگهی در فایل وجود دارد.\n"
                            + "آگهی‌های جدید به اطلاعات فعلی اضافه می‌شوند و موارد تکراری نادیده گرفته می‌شوند.\n"
                            + "آیا وارد شوند؟")
                    .setNegativeButton("انصراف", (d, w) -> {
                        file.delete();
                        finish();
                    })
                    .setPositiveButton("تأیید و افزودن", (d, w) -> {
                        try {
                            int added = BluetoothTransferManager.importPackage(this, file);
                            Toast.makeText(this, added + " آگهی جدید اضافه شد.", Toast.LENGTH_LONG).show();
                        } catch (Exception e) {
                            Toast.makeText(this, "وارد کردن فایل ناموفق بود: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        } finally {
                            file.delete();
                            finish();
                        }
                    })
                    .setOnCancelListener(d -> {
                        file.delete();
                        finish();
                    })
                    .show();
        } catch (Exception e) {
            file.delete();
            Toast.makeText(this, "فایل انتقال معتبر نیست.", Toast.LENGTH_LONG).show();
            finish();
        }
    }
}
