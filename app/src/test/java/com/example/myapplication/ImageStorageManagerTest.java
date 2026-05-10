package com.example.myapplication;

import static org.junit.Assert.assertEquals;

import com.crazycoderz.detectionapp.storage.ImageStorageManager;

import org.junit.Test;

public class ImageStorageManagerTest {

    @Test
    public void palmFileNameUsesAssignmentFormat() {
        assertEquals(
                "Left_Hand_20260510_153000_123.jpg",
                ImageStorageManager.Companion.buildPalmFileName("LEFT", "20260510_153000_123")
        );
    }

    @Test
    public void fingerFileNameUsesAssignmentFormat() {
        assertEquals(
                "Right_Hand_Index_Finger_20260510_153000_123.jpg",
                ImageStorageManager.Companion.buildFingerFileName("RIGHT", "Index", "20260510_153000_123")
        );
    }
}
