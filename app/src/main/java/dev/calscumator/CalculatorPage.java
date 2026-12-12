package dev.calscumator;

import android.os.Bundle;
import android.util.TypedValue;
import android.widget.LinearLayout;
import android.widget.Toolbar;

abstract class CalculatorPage extends ThemedActivity {
    LinearLayout content;
    Toolbar toolbar;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(pageBackground());
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });

        toolbar = new Toolbar(this);
        toolbar.setTitle(getTitle());
        TypedValue up = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.homeAsUpIndicator, up, true);
        toolbar.setNavigationIcon(up.resourceId);
        toolbar.setNavigationContentDescription("Navigate up");
        toolbar.setNavigationOnClickListener(view -> finish());
        root.addView(toolbar, -1, -2);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(16);
        content.setPadding(padding, padding, padding, padding);
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    int pageBackground() {
        return getColor(R.color.calculator_background);
    }
}
