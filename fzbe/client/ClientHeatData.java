package com.fzbe.client;

public class ClientHeatData {
    private static float stamina = 100f;
    private static boolean exhausted = false;
    private static int cooldown = 0;

    public static void setStamina(float s, boolean e, int c) {
        stamina = s;
        exhausted = e;
        cooldown = c;
    }

    public static float getStamina() { return stamina; }
    public static boolean isExhausted() { return exhausted; }
    public static int getCooldown() { return cooldown; }
}