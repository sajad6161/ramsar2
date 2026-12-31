package com.example.amlak;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothServerSocket;
import android.bluetooth.BluetoothSocket;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;

public class BluetoothTransferActivity extends Activity {

    private static final UUID APP_UUID =
            UUID.fromString("7f2c9a10-6d3b-4e8f-a5c1-123456789abc");

    private static final int REQUEST_ENABLE = 101;
    private static final int REQUEST_PERMISSION = 102;

    private static final long MAX_FILE_SIZE =
            200L * 1024L * 1024L;

    BluetoothAdapter adapter;
    BluetoothServerSocket serverSocket;
    BluetoothSocket activeSocket;

    TextView status;
    Button receiveButton;
    Button sendButton;

    JSONArray properties = new JSONArray();

    boolean receiving = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        adapter = BluetoothAdapter.getDefaultAdapter();

        String raw = getIntent().getStringExtra("properties");

        if (raw != null) {
            try {
                properties = new JSONArray(raw);
            } catch (Exception e) {
                properties = new JSONArray();
            }
        }

        buildPage();
    }

    void buildPage() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(dp(18), dp(20), dp(18), dp(15));
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(0xFFF7F5F0);

        TextView title = new TextView(this);
        title.setText("📶 انتقال آگهی با بلوتوث");
        title.setTextSize(21);
        title.setTextColor(0xFFFFFFFF);
        title.setGravity(Gravity.CENTER);
        title.setPadding(dp(10), dp(20), dp(10), dp(20));
        title.setBackgroundColor(0xFFC7A35B);

        root.addView(title,
                new LinearLayout.LayoutParams(-1, -2));

        status = new TextView(this);
        status.setText(
                "برای انتقال، دو گوشی را از تنظیمات بلوتوث به هم متصل کنید."
        );
        status.setTextSize(15);
        status.setTextColor(0xFF242B34);
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(8), dp(25), dp(8), dp(25));

        root.addView(status);

        receiveButton = makeButton("📥 دریافت آگهی");
        sendButton = makeButton("📤 ارسال آگهی");

        root.addView(receiveButton,
                new LinearLayout.LayoutParams(-1, dp(58)));

        LinearLayout.LayoutParams sendParams =
                new LinearLayout.LayoutParams(-1, dp(58));

        sendParams.topMargin = dp(12);

        root.addView(sendButton, sendParams);

        Button back = makeButton("بازگشت");
        back.setBackgroundColor(0xFF111D30);

        LinearLayout.LayoutParams backParams =
                new LinearLayout.LayoutParams(-1, dp(52));

        backParams.topMargin = dp(25);

        root.addView(back, backParams);

        back.setOnClickListener(v -> finish());

        receiveButton.setOnClickListener(v -> {
            if (properties.length() > 0) {
                new AlertDialog.Builder(this)
                        .setMessage(
                                "این صفحه آگهی‌های انتخاب‌شده را نیز دریافت کرده است. "
                                + "می‌خواهی حالت دریافت را شروع کنی؟"
                        )
                        .setNegativeButton("انصراف", null)
                        .setPositiveButton("ادامه", (d, w) -> startReceive())
                        .show();
            } else {
                startReceive();
            }
        });

        sendButton.setOnClickListener(v -> startSend());

        setContentView(root);

        if (adapter == null) {
            status.setText("این گوشی از بلوتوث پشتیبانی نمی‌کند.");
            receiveButton.setEnabled(false);
            sendButton.setEnabled(false);
        }
    }

    Button makeButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(15);
        b.setTextColor(0xFFFFFFFF);
        b.setAllCaps(false);
        b.setBackgroundColor(0xFFC7A35B);
        return b;
    }

    boolean hasPermission() {
        if (Build.VERSION.SDK_INT >= 31) {
            return checkSelfPermission(
                    Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED;
        }

        return true;
    }

    boolean prepareBluetooth() {

        if (adapter == null) {
            showStatus("بلوتوث در این گوشی موجود نیست.");
            return false;
        }

        if (!hasPermission()) {
            if (Build.VERSION.SDK_INT >= 31) {
                requestPermissions(
                        new String[]{
                                Manifest.permission.BLUETOOTH_CONNECT
                        },
                        REQUEST_PERMISSION
                );
            }
            return false;
        }

        try {
            if (!adapter.isEnabled()) {
                Intent enable = new Intent(
                        BluetoothAdapter.ACTION_REQUEST_ENABLE
                );
                startActivityForResult(enable, REQUEST_ENABLE);
                return false;
            }
        } catch (Exception e) {
            showStatus("دسترسی بلوتوث تأیید نشد.");
            return false;
        }

        return true;
    }

    void startReceive() {

        if (!prepareBluetooth()) return;

        if (receiving) {
            showStatus("در حال انتظار برای اتصال گوشی دیگر هستیم.");
            return;
        }

        receiving = true;
        receiveButton.setEnabled(false);

        showStatus("در حال آماده‌سازی دریافت...");

        new Thread(() -> {

            BluetoothSocket socket = null;

            try {
                serverSocket = adapter.listenUsingRfcommWithServiceRecord(
                        "AmlakTransfer",
                        APP_UUID
                );

                showStatus("منتظر اتصال گوشی فرستنده هستیم...");

                socket = serverSocket.accept();

                activeSocket = socket;

                showStatus("اتصال برقرار شد؛ دریافت اطلاعات...");

                DataInputStream input =
                        new DataInputStream(socket.getInputStream());

                long size = input.readLong();

                if (size <= 0 || size > MAX_FILE_SIZE) {
                    throw new Exception("حجم فایل معتبر نیست.");
                }

                File file = new File(
                        getCacheDir(),
                        "received_" + System.currentTimeMillis() + ".zip"
                );

                FileOutputStream output = new FileOutputStream(file);

                byte[] buffer = new byte[8192];
                long remaining = size;

                try {
                    while (remaining > 0) {
                        int read = input.read(
                                buffer,
                                0,
                                (int) Math.min(buffer.length, remaining)
                        );

                        if (read == -1) {
                            throw new Exception("ارتباط هنگام دریافت قطع شد.");
                        }

                        output.write(buffer, 0, read);
                        remaining -= read;
                    }
                    output.flush();
                } finally {
                    output.close();
                }

                BluetoothTransferManager.importPackage(
                        BluetoothTransferActivity.this,
                        file
                );

                file.delete();

                showStatus("آگهی‌ها با موفقیت دریافت شدند.");

                runOnUiThread(() ->
                        Toast.makeText(
                                this,
                                "دریافت آگهی‌ها انجام شد.",
                                Toast.LENGTH_LONG
                        ).show()
                );

            } catch (Exception e) {
                showStatus("خطا در دریافت: " + e.getMessage());

            } finally {

                try {
                    if (socket != null) socket.close();
                } catch (Exception ignored) {}

                try {
                    if (serverSocket != null) serverSocket.close();
                } catch (Exception ignored) {}

                activeSocket = null;
                serverSocket = null;
                receiving = false;

                runOnUiThread(() -> receiveButton.setEnabled(true));
            }

        }).start();
    }

    void startSend() {

        if (!prepareBluetooth()) return;

        if (properties.length() == 0) {
            showStatus("هیچ آگهی‌ای برای ارسال انتخاب نشده است.");
            return;
        }

        try {
            Set<BluetoothDevice> paired = adapter.getBondedDevices();

            if (paired == null || paired.isEmpty()) {
                showStatus(
                        "ابتدا گوشی مقصد را از تنظیمات بلوتوث Pair کنید."
                );
                return;
            }

            ArrayList<BluetoothDevice> devices = new ArrayList<>();
            ArrayList<String> names = new ArrayList<>();

            for (BluetoothDevice device : paired) {
                devices.add(device);

                String name = device.getName();

                if (name == null || name.trim().isEmpty()) {
                    name = device.getAddress();
                }

                names.add(name);
            }

            String[] options = names.toArray(new String[0]);

            new AlertDialog.Builder(this)
                    .setTitle("انتخاب گوشی مقصد")
                    .setItems(options, (dialog, which) -> {
                        sendToDevice(devices.get(which));
                    })
                    .setNegativeButton("انصراف", null)
                    .show();

        } catch (SecurityException e) {
            showStatus("مجوز دسترسی به بلوتوث داده نشده است.");
        }
    }

    void sendToDevice(BluetoothDevice device) {

        sendButton.setEnabled(false);
        showStatus("در حال آماده‌سازی فایل آگهی‌ها...");

        new Thread(() -> {

            BluetoothSocket socket = null;
            File packageFile = null;

            try {
                packageFile = BluetoothTransferManager.createPackage(
                        BluetoothTransferActivity.this,
                        properties
                );

                if (packageFile == null || !packageFile.exists()) {
                    throw new Exception("فایل انتقال ساخته نشد.");
                }

                if (packageFile.length() <= 0 ||
                        packageFile.length() > MAX_FILE_SIZE) {
                    throw new Exception("حجم فایل برای انتقال معتبر نیست.");
                }

                socket = device.createRfcommSocketToServiceRecord(APP_UUID);

                activeSocket = socket;

                showStatus("در حال اتصال به گوشی مقصد...");

                socket.connect();

                showStatus("در حال ارسال آگهی‌ها...");

                DataOutputStream output =
                        new DataOutputStream(socket.getOutputStream());

                output.writeLong(packageFile.length());

                FileInputStream input = new FileInputStream(packageFile);

                try {
                    byte[] buffer = new byte[8192];
                    int read;

                    while ((read = input.read(buffer)) != -1) {
                        output.write(buffer, 0, read);
                    }

                    output.flush();

                } finally {
                    input.close();
                }

                showStatus("ارسال آگهی‌ها با موفقیت انجام شد.");

                runOnUiThread(() ->
                        Toast.makeText(
                                this,
                                "ارسال آگهی‌ها انجام شد.",
                                Toast.LENGTH_LONG
                        ).show()
                );

            } catch (Exception e) {
                showStatus("خطا در ارسال: " + e.getMessage());

            } finally {

                try {
                    if (socket != null) socket.close();
                } catch (Exception ignored) {}

                if (packageFile != null) {
                    packageFile.delete();
                }

                activeSocket = null;

                runOnUiThread(() -> sendButton.setEnabled(true));
            }

        }).start();
    }

    void showStatus(String message) {
        runOnUiThread(() -> {
            if (status != null) {
                status.setText(message);
            }
        });
    }

    int dp(int value) {
        return (int) (
                value * getResources().getDisplayMetrics().density + 0.5f
        );
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_ENABLE) {
            if (resultCode == RESULT_OK) {
                showStatus("بلوتوث روشن شد. دوباره دکمه موردنظر را بزن.");
            } else {
                showStatus("روشن کردن بلوتوث لغو شد.");
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {
        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == REQUEST_PERMISSION) {
            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                showStatus("مجوز بلوتوث داده شد. دوباره دکمه را بزن.");
            } else {
                showStatus("برای انتقال، مجوز بلوتوث لازم است.");
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        try {
            if (activeSocket != null) activeSocket.close();
        } catch (Exception ignored) {}

        try {
            if (serverSocket != null) serverSocket.close();
        } catch (Exception ignored) {}
    }
}
