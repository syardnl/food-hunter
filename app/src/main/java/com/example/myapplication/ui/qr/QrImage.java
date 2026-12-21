package com.example.myapplication.ui.qr;

import android.graphics.Bitmap;
import android.graphics.Color;

import androidx.annotation.NonNull;

import com.example.myapplication.util.QrPayloadCodec;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.util.Collections;

/** Draws the QR code of a spot. It contains the spot's ID and nothing about the user. */
final class QrImage {

    /** White edge in modules, which scanners need to find the code. */
    private static final int MARGIN = 4;

    private QrImage() {
    }

    @NonNull
    static BitMatrix matrix(@NonNull String spotKey, int size) {
        try {
            return new QRCodeWriter().encode(QrPayloadCodec.encode(spotKey),
                    BarcodeFormat.QR_CODE, size, size,
                    Collections.singletonMap(EncodeHintType.MARGIN, MARGIN));
        } catch (WriterException e) {
            // Keys have at most 500 characters and a QR code holds more than 2,000.
            throw new IllegalStateException(e);
        }
    }

    @NonNull
    static Bitmap bitmap(@NonNull String spotKey, int size) {
        BitMatrix matrix = matrix(spotKey, size);
        int width = matrix.getWidth();
        int height = matrix.getHeight();
        int[] pixels = new int[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                pixels[y * width + x] = matrix.get(x, y) ? Color.BLACK : Color.WHITE;
            }
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888);
    }
}
