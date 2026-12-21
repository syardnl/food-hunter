package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ImageCompressorTest {

    @Test
    public void samplingNeverGoesBelowTheTargetSize() {
        assertEquals(1, ImageCompressor.sampleSize(800, 1280));
        assertEquals(1, ImageCompressor.sampleSize(2559, 1280));
        assertEquals(2, ImageCompressor.sampleSize(2560, 1280));
        assertEquals(2, ImageCompressor.sampleSize(4000, 1280));
        assertEquals(4, ImageCompressor.sampleSize(8000, 1280));
    }
}
