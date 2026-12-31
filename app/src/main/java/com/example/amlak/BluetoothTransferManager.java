package com.example.amlak;

import android.content.Context;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

public final class BluetoothTransferManager {

    private BluetoothTransferManager() {}

    public static File createPackage(
            Context context, JSONArray properties) throws Exception {

        File packageFile = new File(
                context.getCacheDir(),
                "amlak_transfer_" + System.currentTimeMillis() + ".zip"
        );

        JSONArray exported = new JSONArray();

        try (ZipOutputStream zip = new ZipOutputStream(
                new FileOutputStream(packageFile))) {

            for (int i = 0; i < properties.length(); i++) {

                JSONObject original = properties.optJSONObject(i);
                if (original == null) continue;

                JSONObject item = new JSONObject(original.toString());
                JSONArray photos = new JSONArray();
                JSONArray sourcePhotos = item.optJSONArray("photos");

                if (sourcePhotos == null) {
                    sourcePhotos = new JSONArray();
                    String single = item.optString("photo", "");
                    if (!single.isEmpty()) sourcePhotos.put(single);
                }

                for (int j = 0; j < sourcePhotos.length(); j++) {

                    String source = sourcePhotos.optString(j, "");
                    if (source.isEmpty()) continue;

                    String entryName =
                            "photos/" + i + "_" + j + ".jpg";

                    try (InputStream input =
                                 openPhoto(context, source)) {

                        if (input == null) continue;

                        zip.putNextEntry(new ZipEntry(entryName));

                        byte[] buffer = new byte[8192];
                        int count;

                        while ((count = input.read(buffer)) != -1) {
                            zip.write(buffer, 0, count);
                        }

                        zip.closeEntry();
                        photos.put("zip:" + entryName);

                    } catch (Exception ignored) {
                    }
                }

                item.put("photos", photos);

                if (photos.length() > 0) {
                    item.put("photo", photos.optString(0));
                } else {
                    item.remove("photo");
                }

                exported.put(item);
            }

            zip.putNextEntry(new ZipEntry("properties.json"));
            zip.write(exported.toString().getBytes("UTF-8"));
            zip.closeEntry();
        }

        return packageFile;
    }

    public static int countPackageProperties(File packageFile) throws Exception {
        try (ZipFile zip = new ZipFile(packageFile)) {
            ZipEntry entry = zip.getEntry("properties.json");
            if (entry == null) throw new Exception("فایل اطلاعات املاک پیدا نشد");
            StringBuilder text = new StringBuilder();
            try (InputStream in = zip.getInputStream(entry)) {
                byte[] buffer = new byte[8192];
                int n;
                while ((n = in.read(buffer)) != -1) text.append(new String(buffer, 0, n, "UTF-8"));
            }
            return new JSONArray(text.toString()).length();
        }
    }

    private static String fingerprint(JSONObject item) {
        String[] keys = {"type", "title", "address", "area", "price", "phone",
                "documentType", "usageType", "streetStatus"};
        StringBuilder value = new StringBuilder();
        for (String key : keys) {
            value.append(item.optString(key, "").trim().toLowerCase(Locale.ROOT))
                    .append('|');
        }
        if (value.toString().replace("|", "").trim().isEmpty()) {
            return item.toString();
        }
        return value.toString();
    }

    public static int importPackage(
            Context context, File packageFile) throws Exception {

        int imported = 0;
        JSONArray current = PropertyStorage.getProperties(context);
        java.util.HashSet<String> existing = new java.util.HashSet<>();
        for (int k = 0; k < current.length(); k++) {
            JSONObject old = current.optJSONObject(k);
            if (old != null) existing.add(fingerprint(old));
        }

        try (ZipFile zip = new ZipFile(packageFile)) {

            ZipEntry jsonEntry = zip.getEntry("properties.json");

            if (jsonEntry == null) {
                throw new Exception("فایل اطلاعات املاک پیدا نشد");
            }

            StringBuilder jsonText = new StringBuilder();

            try (InputStream input = zip.getInputStream(jsonEntry)) {

                byte[] buffer = new byte[8192];
                int count;

                while ((count = input.read(buffer)) != -1) {
                    jsonText.append(new String(
                            buffer, 0, count, "UTF-8"));
                }
            }

            JSONArray properties = new JSONArray(jsonText.toString());

            for (int i = 0; i < properties.length(); i++) {

                JSONObject item = properties.optJSONObject(i);
                if (item == null) continue;
                String key = fingerprint(item);
                if (existing.contains(key)) continue;

                JSONArray photos = item.optJSONArray("photos");
                JSONArray restoredPhotos = new JSONArray();

                if (photos != null) {

                    for (int j = 0; j < photos.length(); j++) {

                        String value = photos.optString(j, "");

                        if (!value.startsWith("zip:")) continue;

                        String entryName = value.substring(4);
                        ZipEntry photoEntry = zip.getEntry(entryName);

                        if (photoEntry == null) continue;

                        File destination = new File(
                                context.getFilesDir(),
                                "received_" + UUID.randomUUID() + ".jpg"
                        );

                        try (InputStream input =
                                     zip.getInputStream(photoEntry);
                             OutputStream output =
                                     new FileOutputStream(destination)) {

                            byte[] buffer = new byte[8192];
                            int count;

                            while ((count = input.read(buffer)) != -1) {
                                output.write(buffer, 0, count);
                            }
                        }

                        restoredPhotos.put(
                                destination.getAbsolutePath());
                    }
                }

                item.put("photos", restoredPhotos);

                if (restoredPhotos.length() > 0) {
                    item.put("photo", restoredPhotos.optString(0));
                } else {
                    item.remove("photo");
                }

                // آگهی جدید به اطلاعات قبلی اضافه می‌شود.
                // اطلاعات قبلی گوشی مقصد پاک نمی‌شود.
                current.put(item);
                existing.add(key);
                imported++;
            }
        }

        PropertyStorage.saveProperties(context, current);
        return imported;
    }

    private static InputStream openPhoto(
            Context context, String path) throws Exception {

        if (path.startsWith("content://")) {
            return context.getContentResolver().openInputStream(
                    Uri.parse(path));
        }

        if (path.startsWith("file://")) {
            return new FileInputStream(
                    new File(Uri.parse(path).getPath()));
        }

        return new FileInputStream(new File(path));
    }
}
