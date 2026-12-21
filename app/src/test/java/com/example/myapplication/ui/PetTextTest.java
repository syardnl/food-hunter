package com.example.myapplication.ui;

import static org.junit.Assert.assertEquals;

import com.example.myapplication.model.PetMood;
import com.example.myapplication.model.PetStage;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

public class PetTextTest {

    @Test
    public void everyStageAndMoodHasItsOwnPicture() {
        Set<Integer> pictures = new HashSet<>();
        for (PetStage stage : PetStage.values()) {
            for (PetMood mood : PetMood.values()) {
                pictures.add(PetText.picture(stage, mood));
            }
        }
        assertEquals(9, pictures.size());
    }
}
