package com.driveverse.app;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileInputStream;
import java.io.IOException;

/** Test APK only. Uses framework classes so the provider can start independently. */
public final class SyntheticVehicleDocumentProvider extends ContentProvider {
    @Override public boolean onCreate() { return true; }

    private File fixture(Uri uri) {
        String name = uri.getLastPathSegment();
        if (name == null || !name.matches("[0-9a-f-]{36}\\.(pdf|jpg|png|bad)")) {
            throw new IllegalArgumentException("Invalid fixture name");
        }
        return new File(fixtureContext().getCacheDir(), name);
    }

    private android.content.Context fixtureContext() {
        android.content.Context context = getContext();
        if (context == null) throw new IllegalStateException("Context unavailable");
        return context;
    }

    @Override public String getType(Uri uri) {
        String name = fixture(uri).getName();
        if (name.endsWith(".pdf")) return "application/pdf";
        if (name.endsWith(".jpg")) return "image/jpeg";
        if (name.endsWith(".png")) return "image/png";
        return "application/octet-stream";
    }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File file = fixture(uri);
        int flags;
        if ("r".equals(mode)) {
            if ("1".equals(uri.getQueryParameter("slow"))) {
                try {
                    ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
                    new Thread(() -> {
                        try (FileInputStream input = new FileInputStream(file);
                             ParcelFileDescriptor.AutoCloseOutputStream output = new ParcelFileDescriptor.AutoCloseOutputStream(pipe[1])) {
                            byte[] buffer = new byte[8192];
                            int remaining = 32768;
                            while (remaining > 0) {
                                int count = input.read(buffer, 0, Math.min(buffer.length, remaining));
                                if (count < 0) return;
                                output.write(buffer, 0, count);
                                remaining -= count;
                            }
                            output.flush();
                            Thread.sleep(120000);
                            int count;
                            while ((count = input.read(buffer)) >= 0) output.write(buffer, 0, count);
                        } catch (IOException ignored) {
                            // The test may stop the importing process.
                        } catch (InterruptedException interrupted) {
                            Thread.currentThread().interrupt();
                        }
                    }, "synthetic-slow-document").start();
                    return pipe[0];
                } catch (IOException failure) {
                    throw new FileNotFoundException("Unable to open test pipe");
                }
            }
            flags = ParcelFileDescriptor.MODE_READ_ONLY;
        } else if ("w".equals(mode)) {
            File parent = file.getParentFile();
            if (parent != null) parent.mkdirs();
            flags = ParcelFileDescriptor.MODE_WRITE_ONLY | ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_TRUNCATE;
        } else {
            throw new IllegalArgumentException("Unsupported mode");
        }
        return ParcelFileDescriptor.open(file, flags);
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sortOrder) {
        MatrixCursor cursor = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME});
        cursor.addRow(new Object[]{fixture(uri).getName()});
        return cursor;
    }

    @Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] args) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri uri, String selection, String[] args) { return fixture(uri).delete() ? 1 : 0; }
}
