package com.example.tensuraagriculture.client;

/** Client-side mirror of server-synced Prodigy effect values. */
public final class ProdigyClientState {
    private static float miningSpeedMult = 1.0f;

    private ProdigyClientState() {}

    public static void setMiningSpeedMult(float mult) {
        miningSpeedMult = mult;
    }

    public static float miningSpeedMult() {
        return miningSpeedMult;
    }

    public static void clear() {
        miningSpeedMult = 1.0f;
    }
}
