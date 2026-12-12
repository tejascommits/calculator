package dev.calscumator;

import android.app.Application;

public class CalculatorApplication extends Application {
    @Override public void onCreate() {
        super.onCreate();
        ThemedActivity.Appearance.load(this).syncLaunchTheme(this);
    }
}
