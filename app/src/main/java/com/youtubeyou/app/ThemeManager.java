package com.youtubeyou.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;

public class ThemeManager {

    private final SharedPreferences prefs;
    private final Context context;

    public ThemeManager(Context context) {
        this.context = context;
        prefs = context.getSharedPreferences(
                "you_colors", Context.MODE_PRIVATE);
    }

    public int getAccent() {
        return prefs.getInt("accent", 0xFF20B986);
    }

    public void setAccent(int color) {
        prefs.edit().putInt("accent", color).apply();
    }

    public String getMode() {
        return prefs.getString("mode", "AMOLED");
    }

    public void setMode(String mode) {
        prefs.edit().putString("mode", mode).apply();
    }

    public boolean isLight() {
        if (getMode().equals("Системная")) {
            return (context.getResources()
                .getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK)
                != Configuration.UI_MODE_NIGHT_YES;
        }
        return getMode().equals("Светлая");
    }

    public int getBackground() {
        if (isLight()) return 0xFFF4F4F8;
        if (getMode().equals("AMOLED")) return Color.BLACK;
        return prefs.getInt("background", 0xFF101014);
    }

    public void setBackground(int color) {
        prefs.edit().putInt("background", color).apply();
    }

    public int getText() {
        return isLight() ? Color.BLACK : Color.WHITE;
    }

    public int getSecondary() {
        return isLight() ? 0xFF606068 : 0xFFBBBBBB;
    }

    public boolean isGlass() {
        return prefs.getBoolean("glass", true);
    }

    public void setGlass(boolean enabled) {
        prefs.edit().putBoolean("glass", enabled).apply();
    }

    public int getOpacity() {
        return prefs.getInt("opacity", 65);
    }

    public void setOpacity(int value) {
        prefs.edit().putInt("opacity", value).apply();
    }

    public int getSurface() {
        if (!isGlass()) {
            return isLight() ? 0xFFE5E5EB : 0xFF25252D;
        }

        int alpha = 15 + getOpacity() * 100 / 100;

        return isLight()
            ? Color.argb(alpha, 130, 130, 150)
            : Color.argb(alpha, 150, 150, 180);
    }

    public void reset() {
        prefs.edit().clear().apply();
    }
}
