package com.example.myapplication.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;

/** Checks rules that hold for every layout file (step 20.3). */
public class LayoutAccessibilityTest {

    private final List<String> problems = new ArrayList<>();

    @Test
    public void everyLayoutFollowsTheRules() throws Exception {
        File[] files = new File("src/main/res/layout").listFiles();
        assertTrue(files != null && files.length > 20);
        for (File file : files) {
            NodeList views = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                    .parse(file).getElementsByTagName("*");
            for (int i = 0; i < views.getLength(); i++) {
                check(file.getName(), (Element) views.item(i));
            }
        }
        assertEquals(Collections.emptyList(), problems);
    }

    private void check(String file, Element view) {
        String type = view.getTagName().substring(view.getTagName().lastIndexOf('.') + 1);
        String where = file + " " + type + " " + view.getAttribute("android:id");
        boolean described = view.hasAttribute("android:contentDescription");
        if ((type.equals("ImageButton") || type.equals("FloatingActionButton")) && !described) {
            problems.add(where + ": button without a description");
        }
        // tools:ignore marks pictures whose description is set in Java.
        if (type.equals("ImageView") && !described
                && !view.getAttribute("android:importantForAccessibility").equals("no")
                && !view.getAttribute("tools:ignore").contains("ContentDescription")) {
            problems.add(where + ": picture without a description");
        }
        if ((type.endsWith("Button") && !type.equals("FloatingActionButton")
                || type.endsWith("Switch") || type.endsWith("CheckBox"))
                && !view.getAttribute("android:minHeight").equals("@dimen/touch_target_min")
                && !view.getAttribute("android:layout_height")
                        .equals("@dimen/touch_target_min")) {
            problems.add(where + ": smaller than 48 dp");
        }
        for (String name : new String[]{"android:text", "android:hint",
                "android:contentDescription"}) {
            String value = view.getAttribute(name);
            if (!value.isEmpty() && !value.startsWith("@string/")) {
                problems.add(where + ": text outside strings.xml");
            }
        }
        for (String name : new String[]{"android:textColor", "android:background"}) {
            if (view.getAttribute(name).startsWith("#")) {
                problems.add(where + ": colour outside colors.xml");
            }
        }
    }
}
