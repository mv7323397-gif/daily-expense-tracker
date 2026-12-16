package com.example.expensetracker;

import org.json.JSONException;
import org.json.JSONObject;

public class ExpenseItem {
    public final String id;
    public final String title;
    public final double amount;
    public final String category;
    public final long timestampMillis;

    public ExpenseItem(String id, String title, double amount, String category, long timestampMillis) {
        this.id = id;
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.timestampMillis = timestampMillis;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("title", title);
        obj.put("amount", amount);
        obj.put("category", category);
        obj.put("timestampMillis", timestampMillis);
        return obj;
    }

    public static ExpenseItem fromJson(JSONObject obj) throws JSONException {
        return new ExpenseItem(
                obj.getString("id"),
                obj.getString("title"),
                obj.getDouble("amount"),
                obj.getString("category"),
                obj.getLong("timestampMillis")
        );
    }
}
