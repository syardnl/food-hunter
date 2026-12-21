package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;

import com.example.myapplication.model.HunterProfile;
import com.example.myapplication.model.PetState;
import com.google.firebase.firestore.util.CustomClassMapper;

import org.junit.Test;

import java.util.Map;

public class ProfileRepositoryTest {

    @Test
    public void startingProfileHasExactlyTheModelFields() {
        Map<String, Object> user = ProfileRepository.startingUser("Hunter A");
        assertEquals(fieldsOf(new HunterProfile()), user.keySet());
        assertEquals(fieldsOf(new PetState()), ((Map<?, ?>) user.get("pet")).keySet());
        assertEquals(fieldsOf(new HunterProfile.Preferences()),
                ((Map<?, ?>) user.get("preferences")).keySet());
    }

    private static Object fieldsOf(Object model) {
        return ((Map<?, ?>) CustomClassMapper.convertToPlainJavaTypes(model)).keySet();
    }
}
