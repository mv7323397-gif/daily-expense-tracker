package com.example.expensetracker;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.json.JSONArray;
import org.json.JSONException;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "expense_tracker_prefs";
    private static final String KEY_EXPENSES = "saved_expenses_json";
    private static final String KEY_DAILY_BUDGET = "daily_budget_amount";

    private double dailyBudget = 500.0;
    private final List<ExpenseItem> expenses = new ArrayList<>();
    private final String[] categories = {"Khana / Chai", "Travel / Fuel", "Study / Books", "Misc"};

    private TextView tvBudgetLimit, tvTodaySpent, tvRemaining, tvWeeklyTotal, tvWeeklyLimit, tvMonthlyTotal, tvMonthlyLimit, tvEmpty;
    private ProgressBar progressToday;
    private ExpenseAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvBudgetLimit = findViewById(R.id.tvBudgetLimit);
        tvTodaySpent = findViewById(R.id.tvTodaySpent);
        tvRemaining = findViewById(R.id.tvRemaining);
        tvWeeklyTotal = findViewById(R.id.tvWeeklyTotal);
        tvWeeklyLimit = findViewById(R.id.tvWeeklyLimit);
        tvMonthlyTotal = findViewById(R.id.tvMonthlyTotal);
        tvMonthlyLimit = findViewById(R.id.tvMonthlyLimit);
        tvEmpty = findViewById(R.id.tvEmpty);
        progressToday = findViewById(R.id.progressToday);

        Button btnEditBudget = findViewById(R.id.btnEditBudget);
        btnEditBudget.setOnClickListener(v -> showBudgetDialog());

        FloatingActionButton fabAdd = findViewById(R.id.fabAddExpense);
        fabAdd.setOnClickListener(v -> showAddExpenseDialog());

        RecyclerView rvExpenses = findViewById(R.id.rvExpenses);
        rvExpenses.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ExpenseAdapter(expenses, this::deleteExpense);
        rvExpenses.setAdapter(adapter);

        loadOfflineData();
        refreshSummaryUI();
    }

    private void loadOfflineData() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        float savedBudget = prefs.getFloat(KEY_DAILY_BUDGET, 500f);
        if (savedBudget > 0f) {
            dailyBudget = savedBudget;
        }

        String jsonStr = prefs.getString(KEY_EXPENSES, "[]");
        expenses.clear();
        try {
            JSONArray array = new JSONArray(jsonStr);
            for (int i = 0; i < array.length(); i++) {
                expenses.add(ExpenseItem.fromJson(array.getJSONObject(i)));
            }
        } catch (JSONException ignored) {
        }
    }

    private void saveOfflineData() {
        JSONArray array = new JSONArray();
        for (ExpenseItem item : expenses) {
            try {
                array.put(item.toJson());
            } catch (JSONException ignored) {
            }
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit()
                .putString(KEY_EXPENSES, array.toString())
                .putFloat(KEY_DAILY_BUDGET, (float) dailyBudget)
                .apply();
    }

    private void addExpense(String title, double amount, String category) {
        ExpenseItem item = new ExpenseItem(
                String.valueOf(System.currentTimeMillis()),
                title,
                amount,
                category,
                System.currentTimeMillis()
        );
        expenses.add(0, item);
        saveOfflineData();
        adapter.notifyItemInserted(0);
        refreshSummaryUI();
    }

    private void deleteExpense(String id) {
        for (int i = 0; i < expenses.size(); i++) {
            if (expenses.get(i).id.equals(id)) {
                expenses.remove(i);
                adapter.notifyItemRemoved(i);
                break;
            }
        }
        saveOfflineData();
        refreshSummaryUI();
    }

    private void refreshSummaryUI() {
        Calendar now = Calendar.getInstance();
        int curYear = now.get(Calendar.YEAR);
        int curMonth = now.get(Calendar.MONTH);
        int curDayOfYear = now.get(Calendar.DAY_OF_YEAR);

        Calendar startOfToday = Calendar.getInstance();
        startOfToday.set(Calendar.HOUR_OF_DAY, 0);
        startOfToday.set(Calendar.MINUTE, 0);
        startOfToday.set(Calendar.SECOND, 0);
        startOfToday.set(Calendar.MILLISECOND, 0);

        Calendar weekStart = (Calendar) startOfToday.clone();
        weekStart.add(Calendar.DAY_OF_YEAR, -6);
        long weekStartMillis = weekStart.getTimeInMillis();

        double todayTotal = 0.0;
        double weeklyTotal = 0.0;
        double monthlyTotal = 0.0;

        Calendar itemCal = Calendar.getInstance();
        for (ExpenseItem item : expenses) {
            itemCal.setTimeInMillis(item.timestampMillis);
            int y = itemCal.get(Calendar.YEAR);
            int m = itemCal.get(Calendar.MONTH);
            int doy = itemCal.get(Calendar.DAY_OF_YEAR);

            if (y == curYear && doy == curDayOfYear) {
                todayTotal += item.amount;
            }
            if (item.timestampMillis >= weekStartMillis) {
                weeklyTotal += item.amount;
            }
            if (y == curYear && m == curMonth) {
                monthlyTotal += item.amount;
            }
        }

        double remaining = dailyBudget - todayTotal;
        boolean overBudget = todayTotal > dailyBudget;

        tvBudgetLimit.setText(String.format(Locale.getDefault(), "Limit: ₹%.0f", dailyBudget));
        tvTodaySpent.setText(String.format(Locale.getDefault(), "Kharch: ₹%.0f", todayTotal));
        tvTodaySpent.setTextColor(overBudget ? Color.parseColor("#C62828") : Color.parseColor("#00796B"));

        if (overBudget) {
            tvRemaining.setText(String.format(Locale.getDefault(), "Budget se ₹%.0f zyada kharch!", todayTotal - dailyBudget));
            tvRemaining.setTextColor(Color.parseColor("#C62828"));
        } else {
            tvRemaining.setText(String.format(Locale.getDefault(), "Bacha hua: ₹%.0f", remaining));
            tvRemaining.setTextColor(Color.parseColor("#212121"));
        }

        int pct = dailyBudget > 0 ? (int) Math.min(100, Math.round((todayTotal / dailyBudget) * 100)) : 0;
        progressToday.setProgress(pct);

        tvWeeklyTotal.setText(String.format(Locale.getDefault(), "₹%.0f", weeklyTotal));
        tvWeeklyLimit.setText(String.format(Locale.getDefault(), "Est. Limit: ₹%.0f", dailyBudget * 7));

        tvMonthlyTotal.setText(String.format(Locale.getDefault(), "₹%.0f", monthlyTotal));
        tvMonthlyLimit.setText(String.format(Locale.getDefault(), "Est. Limit: ₹%.0f", dailyBudget * 30));

        tvEmpty.setVisibility(expenses.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showAddExpenseDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_expense, null);
        EditText etTitle = dialogView.findViewById(R.id.etTitle);
        EditText etAmount = dialogView.findViewById(R.id.etAmount);
        Spinner spCategory = dialogView.findViewById(R.id.spCategory);

        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, categories);
        spCategory.setAdapter(catAdapter);

        new AlertDialog.Builder(this)
                .setTitle("Naya Kharch Jodein")
                .setView(dialogView)
                .setPositiveButton("Save", (dialog, which) -> {
                    String title = etTitle.getText().toString().trim();
                    String amtStr = etAmount.getText().toString().trim();
                    if (title.isEmpty() || amtStr.isEmpty()) return;
                    try {
                        double amount = Double.parseDouble(amtStr);
                        if (amount > 0) {
                            String selectedCat = (String) spCategory.getSelectedItem();
                            addExpense(title, amount, selectedCat);
                        }
                    } catch (NumberFormatException ignored) {
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showBudgetDialog() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setText(String.format(Locale.getDefault(), "%.0f", dailyBudget));

        new AlertDialog.Builder(this)
                .setTitle("Daily Budget Set Karein (₹)")
                .setView(input)
                .setPositiveButton("Update", (dialog, which) -> {
                    String val = input.getText().toString().trim();
                    if (val.isEmpty()) return;
                    try {
                        double newBudget = Double.parseDouble(val);
                        if (newBudget > 0) {
                            dailyBudget = newBudget;
                            saveOfflineData();
                            refreshSummaryUI();
                        }
                    } catch (NumberFormatException ignored) {
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    interface OnDeleteClick {
        void onDelete(String id);
    }

    static class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.Holder> {
        private final List<ExpenseItem> list;
        private final OnDeleteClick onDeleteClick;
        private final SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

        ExpenseAdapter(List<ExpenseItem> list, OnDeleteClick onDeleteClick) {
            this.list = list;
            this.onDeleteClick = onDeleteClick;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_expense, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            ExpenseItem item = list.get(position);
            holder.tvTitle.setText(item.title);
            holder.tvMeta.setText(item.category + " • " + sdf.format(new Date(item.timestampMillis)));
            holder.tvAmount.setText(String.format(Locale.getDefault(), "₹%.0f", item.amount));
            holder.btnDelete.setOnClickListener(v -> onDeleteClick.onDelete(item.id));
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class Holder extends RecyclerView.ViewHolder {
            TextView tvTitle, tvMeta, tvAmount;
            ImageButton btnDelete;

            Holder(@NonNull View itemView) {
                super(itemView);
                tvTitle = itemView.findViewById(R.id.tvItemTitle);
                tvMeta = itemView.findViewById(R.id.tvItemMeta);
                tvAmount = itemView.findViewById(R.id.tvItemAmount);
                btnDelete = itemView.findViewById(R.id.btnDeleteItem);
            }
        }
    }
}
