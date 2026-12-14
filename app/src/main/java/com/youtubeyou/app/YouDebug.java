package com.youtubeyou.app;

import android.app.Application;
import android.util.Log;

public class YouDebug extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        Thread.UncaughtExceptionHandler old =
            Thread.getDefaultUncaughtExceptionHandler();

        Thread.setDefaultUncaughtExceptionHandler(
            (thread, error) -> {

                getSharedPreferences("you_debug", 0)
                    .edit()
                    .putString("crash",
                        Log.getStackTraceString(error))
                    .commit();

                if (old != null)
                    old.uncaughtException(thread, error);
            });
    }
}
