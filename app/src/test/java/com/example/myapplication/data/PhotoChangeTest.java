package com.example.myapplication.data;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertSame;

import org.junit.Test;

public class PhotoChangeTest {

    @Test
    public void savedChangeComesBackUnchanged() {
        assertSame(PhotoChange.KEEP, PhotoChange.fromSaved(PhotoChange.KEEP.toSaved()));
        assertSame(PhotoChange.REMOVE, PhotoChange.fromSaved(PhotoChange.REMOVE.toSaved()));
        byte[] jpeg = {1, 2, 3};
        assertArrayEquals(jpeg,
                PhotoChange.fromSaved(PhotoChange.replaceWith(jpeg).toSaved()).jpeg);
    }
}
