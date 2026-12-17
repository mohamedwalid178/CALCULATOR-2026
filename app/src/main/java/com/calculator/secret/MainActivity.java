
package com.calculator.secret;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private LinearLayout root;
    private TextView display;
    private String expression = "";
    private boolean fresh = true;

    private final int GREEN = Color.rgb(35, 220, 115);
    private final int BLACK = Color.rgb(12, 14, 13);

    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences("secret_calc", MODE_PRIVATE);
        buildCalculator();
    }

    private void buildCalculator() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(18, 25, 18, 15);
        root.setBackgroundColor(BLACK);

        TextView title = new TextView(this);
        title.setText("CALCULATOR");
        title.setTextColor(GREEN);
        title.setTextSize(22);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(
                -1, 65));

        display = new TextView(this);
        display.setText("0");
        display.setTextColor(Color.WHITE);
        display.setTextSize(38);
        display.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        display.setPadding(10, 10, 10, 10);

        root.addView(display, new LinearLayout.LayoutParams(
                -1, 0, 1));

        String[][] keys = {
                {"AC", "⌫", "%", "÷"},
                {"7", "8", "9", "×"},
                {"4", "5", "6", "-"},
                {"1", "2", "3", "+"},
                {"0", ".", "00", "="}
        };

        for (String[] row : keys) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);

            for (String key : row) {
                Button button = new Button(this);
                button.setText(key);
                button.setTextSize(22);
                button.setTextColor(
                        isOperator(key) ? GREEN : Color.WHITE);
                button.setAllCaps(false);
                button.setBackground(makeBackground(
                        isOperator(key) ? 0xFF202B24 : 0xFF252525));

                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(0, 72, 1);
                params.setMargins(4, 4, 4, 4);

                line.addView(button, params);

                button.setOnClickListener(v -> press(key));
            }

            root.addView(line);
        }

        Button change = new Button(this);
        change.setText("تغيير التطبيق المختار");
        change.setTextColor(GREEN);
        change.setTextSize(14);
        change.setAllCaps(false);
        change.setBackgroundColor(BLACK);
        change.setOnClickListener(v -> showAppPicker());

        root.addView(change, new LinearLayout.LayoutParams(
                -1, 52));

        setContentView(root);
    }

    private GradientDrawable makeBackground(int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(20);
        return bg;
    }

    private boolean isOperator(String key) {
        return key.equals("+") || key.equals("-")
                || key.equals("×") || key.equals("÷")
                || key.equals("=") || key.equals("AC")
                || key.equals("⌫") || key.equals("%");
    }

    private void press(String key) {
        if (key.equals("AC")) {
            expression = "";
            fresh = true;
            display.setText("0");
            return;
        }

        if (key.equals("⌫")) {
            if (!expression.isEmpty()) {
                expression = expression.substring(
                        0, expression.length() - 1);
            }
            updateDisplay();
            return;
        }

        if (key.equals("=")) {
            calculate();
            return;
        }

        if (fresh && !isOperator(key)) {
            expression = "";
            fresh = false;
        }

        expression += key;

        if (expression.equals("2026")) {
            expression = "";
            fresh = true;
            openSecretApp();
            return;
        }

        updateDisplay();
    }

    private void updateDisplay() {
        display.setText(expression.isEmpty() ? "0" : expression);
    }

    private void calculate() {
        try {
            String result = new CalculatorParser(
                    expression.replace("×", "*")
                            .replace("÷", "/")).parse();

            expression = result;
            display.setText(result);
            fresh = true;

        } catch (Exception e) {
            display.setText("Error");
            expression = "";
            fresh = true;
        }
    }

    private void openSecretApp() {
        String saved = prefs.getString("selected_app", "");

        if (saved.isEmpty()) {
            showAppPicker();
            return;
        }

        launchApp(saved);
    }

    private void launchApp(String packageName) {
        try {
            Intent intent = getPackageManager()
                    .getLaunchIntentForPackage(packageName);

            if (intent != null) {
                startActivity(intent);
            } else {
                Toast.makeText(this,
                        "التطبيق غير متاح",
                        Toast.LENGTH_SHORT).show();
                showAppPicker();
            }
        } catch (Exception e) {
            showAppPicker();
        }
    }

    private void showAppPicker() {
        PackageManager pm = getPackageManager();

        Intent query = new Intent(Intent.ACTION_MAIN);
        query.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> results =
                pm.queryIntentActivities(query, 0);

        List<String> names = new ArrayList<>();
        List<String> packages = new ArrayList<>();

        for (ResolveInfo info : results) {
            String pkg = info.activityInfo.packageName;

            if (pkg.equals(getPackageName())) continue;

            String name = info.loadLabel(pm).toString();

            if (!packages.contains(pkg)) {
                names.add(name);
                packages.add(pkg);
            }
        }

        String[] appNames = names.toArray(new String[0]);

        new AlertDialog.Builder(this)
                .setTitle("اختر التطبيق")
                .setItems(appNames, (dialog, which) -> {
                    String selected = packages.get(which);

                    prefs.edit()
                            .putString("selected_app", selected)
                            .apply();

                    Toast.makeText(this,
                            "تم حفظ التطبيق المختار",
                            Toast.LENGTH_SHORT).show();

                    launchApp(selected);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private static class CalculatorParser {
        private final String input;
        private int pos = 0;

        CalculatorParser(String input) {
            this.input = input;
        }

        String parse() {
            double value = expression();
            if (pos != input.length()) {
                throw new IllegalArgumentException();
            }

            if (!Double.isFinite(value)) {
                throw new ArithmeticException();
            }

            if (value == Math.floor(value)
                    && Math.abs(value) < 1e15) {
                return String.valueOf((long) value);
            }

            return String.valueOf(value);
        }

        double expression() {
            double value = term();

            while (pos < input.length()) {
                char op = input.charAt(pos);
                if (op != '+' && op != '-') break;
                pos++;
                double next = term();
                value = op == '+' ? value + next : value - next;
            }
            return value;
        }

        double term() {
            double value = number();

            while (pos < input.length()) {
                char op = input.charAt(pos);
                if (op != '*' && op != '/') break;
                pos++;
                double next = number();

                if (op == '/' && next == 0) {
                    throw new ArithmeticException();
                }

                value = op == '*' ? value * next : value / next;
            }
            return value;
        }

        double number() {
            int start = pos;

            if (pos < input.length()
                    && (input.charAt(pos) == '-')) {
                pos++;
            }

            while (pos < input.length()
                    && (Character.isDigit(input.charAt(pos))
                    || input.charAt(pos) == '.')) {
                pos++;
            }

            if (start == pos) throw new IllegalArgumentException();

            return Double.parseDouble(input.substring(start, pos));
        }
    }
}
