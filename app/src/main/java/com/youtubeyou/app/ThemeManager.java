package com.youtubeyou.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

public class ThemeManager {

    private final SharedPreferences prefs;

    public ThemeManager(Context context) {
        prefs = context.getSharedPreferences(
            "you_colors", Context.MODE_PRIVATE
        );
    }

    public int getAccent() {
        return prefs.getInt(
            "accent", Color.parseColor("#20B986")
        );
    }

    public int getBackground() {
        return prefs.getInt(
            "background", Color.parseColor("#101014")
        );
    }

    public void setAccent(int color) {
        prefs.edit().putInt("accent", color).apply();
    }

    public void setBackground(int color) {
        prefs.edit().putInt("background", color).apply();
    }

    public void reset() {
        prefs.edit().clear().apply();
    }
}
