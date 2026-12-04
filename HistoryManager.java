package com.example.calculator;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * HistoryManager saves the past calculations on the phone using
 * SharedPreferences (a tiny key-value storage built into Android).
 * The history is kept even after the app is closed.
 *
 * Each entry is one line of text, for example:  12×3 = 36
 * The newest calculation is always first in the list.
 */
public class HistoryManager {

    private static final String PREFS_NAME = "calculator_history";
    private static final String KEY_HISTORY = "history";
    private static final int MAX_ITEMS = 50;

    private final SharedPreferences prefs;

    public HistoryManager(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** Adds a new calculation at the top of the history. */
    public void add(String entry) {
        List<String> items = getAll();
        items.add(0, entry);
        while (items.size() > MAX_ITEMS) {
            items.remove(items.size() - 1);   // remove the oldest
        }
        prefs.edit().putString(KEY_HISTORY, TextUtils.join("\n", items)).apply();
    }

    /** Returns all saved calculations, newest first. */
    public List<String> getAll() {
        List<String> list = new ArrayList<>();
        String saved = prefs.getString(KEY_HISTORY, "");
        if (saved == null || saved.isEmpty()) {
            return list;
        }
        for (String line : saved.split("\n")) {
            if (!line.isEmpty()) {
                list.add(line);
            }
        }
        return list;
    }

    /** Deletes the whole history. */
    public void clear() {
        prefs.edit().remove(KEY_HISTORY).apply();
    }
}
