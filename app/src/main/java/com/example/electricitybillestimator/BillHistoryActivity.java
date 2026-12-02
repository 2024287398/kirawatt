package com.example.electricitybillestimator;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.Locale;

public class BillHistoryActivity extends AppCompatActivity {

    private ListView listBills;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_bill_history);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        listBills = findViewById(R.id.listBills);
        listBills.setEmptyView(findViewById(R.id.emptyBillHistory));

        listBills.setOnItemClickListener((parent, view, position, id) -> {
            BillRow bill = (BillRow) parent.getItemAtPosition(position);

            Intent intent = new Intent(this, BillDetailsActivity.class);
            intent.putExtra(BillDetailsActivity.EXTRA_BILL_ID, bill.id);
            startActivity(intent);
        });

        findViewById(R.id.buttonHistoryCalculator).setOnClickListener(view -> openCalculator());
        findViewById(R.id.buttonEmptyHistoryCalculator).setOnClickListener(view -> openCalculator());

        findViewById(R.id.buttonHistoryAbout).setOnClickListener(view -> {
            startActivity(new Intent(this, AboutActivity.class));
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBills();
    }

    private void openCalculator() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void loadBills() {
        String[] months = getResources().getStringArray(R.array.months);
        ArrayList<BillRow> rows = new ArrayList<>();
        BillDatabaseHelper databaseHelper = new BillDatabaseHelper(this);

        try (Cursor cursor = databaseHelper.getReadableDatabase().query(
                "bills",
                new String[]{"id", "month", "final_cost"},
                null, null, null, null,
                "month ASC, id DESC")) {

            int idColumn = cursor.getColumnIndexOrThrow("id");
            int monthColumn = cursor.getColumnIndexOrThrow("month");
            int costColumn = cursor.getColumnIndexOrThrow("final_cost");

            while (cursor.moveToNext()) {
                long id = cursor.getLong(idColumn);
                String month = months[cursor.getInt(monthColumn) - 1];
                String cost = String.format(
                        Locale.ROOT, "RM%.2f", cursor.getDouble(costColumn));

                rows.add(new BillRow(id, month, cost));
            }
        } finally {
            databaseHelper.close();
        }

        listBills.setAdapter(new ArrayAdapter<BillRow>(
                this, R.layout.item_bill_history, rows) {

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View row = convertView;
                if (row == null) {
                    row = getLayoutInflater().inflate(
                            R.layout.item_bill_history, parent, false);
                }

                BillRow bill = rows.get(position);
                TextView monthView = row.findViewById(R.id.textHistoryMonth);
                TextView costView = row.findViewById(R.id.textHistoryCost);

                monthView.setText(bill.month);
                costView.setText(bill.cost);
                return row;
            }
        });
    }

    private static final class BillRow {
        final long id;
        final String month;
        final String cost;

        BillRow(long id, String month, String cost) {
            this.id = id;
            this.month = month;
            this.cost = cost;
        }
    }
}