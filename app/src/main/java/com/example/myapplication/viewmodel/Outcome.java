package com.example.myapplication.viewmodel;

import androidx.annotation.Nullable;

/** One attempt to save or delete something. */
public final class Outcome {

    public static final Outcome WORKING = new Outcome(true, null);
    public static final Outcome SUCCESS = new Outcome(false, null);

    public final boolean working;
    /** Null if it worked, or if it is still working. */
    @Nullable
    public final Exception problem;

    private Outcome(boolean working, @Nullable Exception problem) {
        this.working = working;
        this.problem = problem;
    }

    public static Outcome failed(Exception problem) {
        return new Outcome(false, problem);
    }
}
