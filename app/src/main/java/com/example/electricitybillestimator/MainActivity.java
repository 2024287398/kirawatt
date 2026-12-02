package com.example.electricitybillestimator;

import android.content.Intent;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.view.MotionEvent;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private Spinner spinnerMonth;
    private EditText editTextUnits;
    private SeekBar seekBarRebate;
    private TextView textTotalCharges;
    private TextView textFinalCost;
    private TextView textSaveStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        spinnerMonth = findViewById(R.id.spinnerMonth);
        editTextUnits = findViewById(R.id.editTextUnits);
        seekBarRebate = findViewById(R.id.seekBarRebate);
        textTotalCharges = findViewById(R.id.textTotalCharges);
        textFinalCost = findViewById(R.id.textFinalCost);
        textSaveStatus = findViewById(R.id.textSaveStatus);

        TextView textRebate = findViewById(R.id.textRebate);
        textRebate.setText("Rebate " + seekBarRebate.getProgress() + "%");

        seekBarRebate.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                textRebate.setText("Rebate " + progress + "%");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        findViewById(R.id.buttonCalculate).setOnClickListener(view -> calculateBill());

        findViewById(R.id.buttonHistory).setOnClickListener(view ->
                startActivity(new Intent(this, BillHistoryActivity.class)));

        findViewById(R.id.buttonAbout).setOnClickListener(view ->
                startActivity(new Intent(this, AboutActivity.class)));

        clearResults();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN
                && editTextUnits != null && editTextUnits.hasFocus()) {
            int[] location = new int[2];
            editTextUnits.getLocationOnScreen(location);

            float x = event.getRawX();
            float y = event.getRawY();

            if (x < location[0] || x >= location[0] + editTextUnits.getWidth()
                    || y < location[1] || y >= location[1] + editTextUnits.getHeight()) {
                hideKeyboard();
            }
        }

        return super.dispatchTouchEvent(event);
    }

    private void hideKeyboard() {
        WindowCompat.getInsetsController(getWindow(), editTextUnits)
                .hide(WindowInsetsCompat.Type.ime());
    }

    private void clearResults() {
        textFinalCost.setText("--");
        textTotalCharges.setText("Total charges before rebate: --");
        textSaveStatus.setText("Each calculation is saved to Bill History.");
    }

    private void calculateBill() {
        hideKeyboard();
        clearResults();

        String input = editTextUnits.getText().toString().trim();
        int units;

        try {
            units = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            editTextUnits.setError("Enter a whole number from 1 to 1000.");
            return;
        }

        if (units < 1 || units > 1000) {
            editTextUnits.setError("Enter a value from 1 to 1000 kWh.");
            return;
        }

        editTextUnits.setError(null);

        int month = spinnerMonth.getSelectedItemPosition() + 1;
        int rebate = seekBarRebate.getProgress();
        BillAmounts amounts = BillAmounts.calculate(units, rebate);

        textFinalCost.setText(String.format(Locale.ROOT, "RM%.2f", amounts.finalCost));
        textTotalCharges.setText(String.format(
                Locale.ROOT, "Total charges before rebate: RM%.2f", amounts.totalCharges));

        BillDatabaseHelper databaseHelper = new BillDatabaseHelper(this);

        try {
            databaseHelper.insertBill(
                    month, units, rebate, amounts.totalCharges, amounts.finalCost);
            textSaveStatus.setText("Saved to Bill History");
            Toast.makeText(this, "Bill saved to History", Toast.LENGTH_SHORT).show();
        } catch (SQLiteException e) {
            textSaveStatus.setText("Could not save the bill. Tap Calculate to try again.");
        } finally {
            databaseHelper.close();
        }
    }
}