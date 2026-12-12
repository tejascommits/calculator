package dev.calscumator;

import android.app.Dialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.util.ArrayList;

public class HistoryActivity extends CalculatorPage {
    static final String SELECTED = "selected";
    private static final String SEPARATOR = " = ";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ArrayList<String> entries = HistoryStore.load(this);

        content.setPadding(dp(16), 0, dp(16), dp(16));
        MenuItem clear = toolbar.getMenu().add("Clear history");
        clear.setIcon(R.drawable.ic_clear_history);
        clear.setIconTintList(ColorStateList.valueOf(getColor(R.color.calculator_secondary_text)));
        clear.setContentDescription("Clear history");
        clear.setTooltipText("Clear history");
        clear.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        clear.setVisible(!entries.isEmpty());

        ListView results = new ListView(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, entries) {
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                HistoryRow row = convertView instanceof HistoryRow ? (HistoryRow) convertView : new HistoryRow();
                row.bind(getItem(position));
                return row;
            }
        };
        results.setAdapter(adapter);
        results.setDivider(new ColorDrawable(getColor(R.color.calculator_surface)));
        results.setDividerHeight(dp(1));

        TextView empty = new TextView(this);
        empty.setText("No calculations yet");
        empty.setTextSize(16);
        empty.setTextColor(getColor(R.color.calculator_secondary_text));
        empty.setGravity(Gravity.CENTER);
        content.addView(results, new LinearLayout.LayoutParams(-1, 0, 1));
        content.addView(empty, new LinearLayout.LayoutParams(-1, 0, 1));
        results.setEmptyView(empty);

        results.setOnItemClickListener((parent, row, position, id) -> {
            setResult(RESULT_OK, new Intent().putExtra(SELECTED, resultOf(adapter.getItem(position))));
            finish();
        });
        clear.setOnMenuItemClickListener(item -> {
            confirmClear(() -> {
                adapter.clear();
                HistoryStore.save(this, entries);
                clear.setVisible(false);
            });
            return true;
        });
    }

    private static String resultOf(String entry) {
        int separator = entry.lastIndexOf(SEPARATOR);
        return separator < 0 ? entry : entry.substring(separator + SEPARATOR.length());
    }

    private final class HistoryRow extends LinearLayout {
        private final TextView expression;
        private final TextView result;

        HistoryRow() {
            super(HistoryActivity.this);
            setOrientation(VERTICAL);
            setPadding(dp(8), dp(12), dp(8), dp(12));

            expression = new TextView(getContext());
            expression.setGravity(Gravity.END);
            expression.setTextSize(15);
            expression.setTextColor(getContext().getColor(R.color.calculator_secondary_text));
            addView(expression, -1, -2);

            result = new TextView(getContext());
            result.setGravity(Gravity.END);
            result.setTextSize(24);
            result.setTextColor(getContext().getColor(R.color.calculator_text));
            result.setTypeface(result.getTypeface(), Typeface.BOLD);
            addView(result, -1, -2);
        }

        void bind(String entry) {
            int separator = entry.lastIndexOf(SEPARATOR);
            expression.setVisibility(separator < 0 ? GONE : VISIBLE);
            expression.setText(separator < 0 ? "" : entry.substring(0, separator));
            result.setText(resultOf(entry));
        }
    }

    private void confirmClear(Runnable clearEntries) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(18), dp(12), dp(8));
        GradientDrawable surface = new GradientDrawable();
        surface.setColor(getColor(R.color.calculator_surface));
        surface.setCornerRadius(dp(22));
        card.setBackground(surface);

        TextView question = new TextView(this);
        question.setText("Clear all calculations?");
        question.setTextSize(19);
        question.setTextColor(getColor(R.color.calculator_text));
        question.setAccessibilityHeading(true);
        card.addView(question, -1, -2);

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.END);
        LinearLayout.LayoutParams actionLayout = new LinearLayout.LayoutParams(-1, -2);
        actionLayout.topMargin = dp(10);
        card.addView(actions, actionLayout);
        Button cancel = dialogButton("Cancel", R.color.calculator_text);
        Button clear = dialogButton("Clear", R.color.calculator_accent);
        actions.addView(cancel, -2, -2);
        actions.addView(clear, -2, -2);
        cancel.setOnClickListener(view -> dialog.dismiss());
        clear.setOnClickListener(view -> {
            clearEntries.run();
            dialog.dismiss();
        });

        dialog.setContentView(card);
        dialog.setCanceledOnTouchOutside(true);
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setDimAmount(0.45f);
        dialog.show();
        window.setLayout(Math.min(dp(340), content.getWidth() - dp(16)),
                WindowManager.LayoutParams.WRAP_CONTENT);
    }

    private Button dialogButton(String label, int color) {
        Button button = new Button(this, null, android.R.attr.borderlessButtonStyle);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(getColor(color));
        button.setMinHeight(dp(48));
        return button;
    }
}
