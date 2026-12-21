package com.example.myapplication.ui.qr;

import static org.junit.Assert.assertEquals;

import com.example.myapplication.util.QrPayloadCodec;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

import org.junit.Test;

public class QrImageTest {

    @Test
    public void communityCodeCanBeScanned() throws Exception {
        assertEquals("foodhunter:spot:v1:community:abc_1", scan("community_abc_1"));
    }

    @Test
    public void longestGeoapifyCodeCanBeScanned() throws Exception {
        StringBuilder key = new StringBuilder("geoapify_");
        while (key.length() < 500) {
            key.append("51a9f");
        }
        key.setLength(500);
        assertEquals(key.toString(), QrPayloadCodec.decode(scan(key.toString())));
    }

    private static String scan(String spotKey) throws Exception {
        BitMatrix matrix = QrImage.matrix(spotKey, 1024);
        int size = matrix.getWidth();
        int[] pixels = new int[size * size];
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = matrix.get(i % size, i / size) ? 0xFF000000 : 0xFFFFFFFF;
        }
        return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(
                new RGBLuminanceSource(size, size, pixels)))).getText();
    }
}
