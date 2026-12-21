package com.example.myapplication.util;

import androidx.annotation.NonNull;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Writes a moment as Malaysian date and time, whatever the phone's time zone is. */
public final class MalaysiaTime {

    private MalaysiaTime() {
    }

    @NonNull
    public static String format(@NonNull Date moment) {
        SimpleDateFormat format = new SimpleDateFormat("d MMM yyyy, h:mm a", Locale.ENGLISH);
        format.setTimeZone(TimeZone.getTimeZone("Asia/Kuala_Lumpur"));
        return format.format(moment);
    }
}
