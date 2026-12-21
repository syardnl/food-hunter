package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;

import com.example.myapplication.model.HunterProfile;
import com.example.myapplication.model.PetState;
import com.google.firebase.firestore.util.CustomClassMapper;

import org.junit.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class ProfileRepositoryTest {

    @Test
    public void startingProfileHasExactlyTheModelFields() {
        Map<String, Object> user = ProfileRepository.startingUser("Hunter A");
        Set<Object> fields = new HashSet<>(fieldsOf(new HunterProfile()));
        fields.remove("lastEventId"); // Added by the first reward.
        assertEquals(fields, user.keySet());
        assertEquals(fieldsOf(new PetState()), ((Map<?, ?>) user.get("pet")).keySet());
        assertEquals(fieldsOf(new HunterProfile.Preferences()),
                ((Map<?, ?>) user.get("preferences")).keySet());
    }

    private static Set<?> fieldsOf(Object model) {
        return ((Map<?, ?>) CustomClassMapper.convertToPlainJavaTypes(model)).keySet();
    }
}
