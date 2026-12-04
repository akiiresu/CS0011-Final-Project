package com.example.finalproject;

import android.content.Context;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public final class ProfileAvatar {
    private ProfileAvatar() {}

    private static File file(Context context, String role) {
        return new File(context.getFilesDir(), "avatar_" + role + ".image");
    }

    public static boolean save(Context context, String role, Uri uri) {
        try (InputStream in = context.getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(file(context, role))) {
            if (in == null) return false;
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void show(Context context, String role, ImageView image, TextView fallback) {
        File saved = file(context, role);
        if (!saved.exists()) {
            image.setVisibility(View.GONE);
            fallback.setVisibility(View.VISIBLE);
            return;
        }
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(saved.getAbsolutePath(), bounds);
            BitmapFactory.Options scaled = new BitmapFactory.Options();
            scaled.inSampleSize = 1;
            while (bounds.outWidth / scaled.inSampleSize > 512 || bounds.outHeight / scaled.inSampleSize > 512)
                scaled.inSampleSize *= 2;
            android.graphics.Bitmap bitmap = BitmapFactory.decodeFile(saved.getAbsolutePath(), scaled);
            if (bitmap == null) throw new IllegalArgumentException("Unsupported image");
            image.setImageBitmap(bitmap);
            image.setClipToOutline(true);
            image.setVisibility(View.VISIBLE);
            fallback.setVisibility(View.GONE);
        } catch (Exception e) {
            image.setVisibility(View.GONE);
            fallback.setVisibility(View.VISIBLE);
        }
    }
}
