package com.example.tensuraagriculture.client;

/** Client-side mirror of the Plant Size adjust session. */
public final class PlantSizeClientState {
    private static boolean adjusting;
    private static float scale = 1.0f;

    private PlantSizeClientState() {}

    public static void update(boolean newAdjusting, float newScale) {
        adjusting = newAdjusting;
        scale = newScale;
    }

    public static void clear() {
        adjusting = false;
        scale = 1.0f;
    }

    public static boolean isAdjusting() {
        return adjusting;
    }

    public static float scale() {
        return scale;
    }
}
