package dev.calscumator;

import android.app.Activity;
import android.app.UiModeManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Build;

abstract class ThemedActivity extends Activity {
    enum Appearance {
        DARK("Dark", Configuration.UI_MODE_NIGHT_YES),
        LIGHT("White", Configuration.UI_MODE_NIGHT_NO),
        SYSTEM("System", Configuration.UI_MODE_NIGHT_UNDEFINED);

        final String label;
        final int nightMode;

        Appearance(String label, int nightMode) {
            this.label = label;
            this.nightMode = nightMode;
        }

        private static SharedPreferences preferences(Context context) {
            return context.getSharedPreferences("appearance", Context.MODE_PRIVATE);
        }

        static Appearance load(Context context) {
            String saved = preferences(context).getString("mode", DARK.name());
            for (Appearance option : values()) {
                if (option.name().equals(saved)) return option;
            }
            return DARK;
        }

        void save(Context context) {
            preferences(context).edit().putString("mode", name()).apply();
            syncLaunchTheme(context);
        }

        void syncLaunchTheme(Context context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return;
            int mode = this == DARK ? UiModeManager.MODE_NIGHT_YES
                    : this == LIGHT ? UiModeManager.MODE_NIGHT_NO : UiModeManager.MODE_NIGHT_AUTO;
            context.getSystemService(UiModeManager.class).setApplicationNightMode(mode);
        }
    }

    private Appearance appliedAppearance;

    @Override protected void attachBaseContext(Context base) {
        appliedAppearance = Appearance.load(base);
        if (appliedAppearance == Appearance.SYSTEM) {
            super.attachBaseContext(base);
            return;
        }
        Configuration appearanceOverride = new Configuration();
        int currentUiMode = base.getResources().getConfiguration().uiMode;
        appearanceOverride.uiMode = (currentUiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                | appliedAppearance.nightMode;
        super.attachBaseContext(base.createConfigurationContext(appearanceOverride));
    }

    @Override protected void onResume() {
        super.onResume();
        if (Appearance.load(this) != appliedAppearance) recreate();
    }
}
