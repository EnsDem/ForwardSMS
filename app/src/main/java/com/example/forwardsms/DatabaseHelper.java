package com.example.forwardsms;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "Phonedatav2.db";
    private static final int DATABASE_VERSION = 2;

    private static final String TABLE_RULES = "Phonenumbers";
    private static final String COL_RULE_ID = "id";
    private static final String COL_RECEIVE_NO = "receiveno";
    private static final String COL_FORWARD_NO = "forwardno";
    private static final String COL_KEYWORD = "keyword";
    private static final String COL_ENABLED = "enabled";
    private static final String COL_INCLUDE_SENDER = "include_sender";
    private static final String COL_LABEL = "label";

    private static final String TABLE_LOGS = "ForwardLogs";
    private static final String COL_LOG_ID = "id";
    private static final String COL_SENDER = "sender";
    private static final String COL_RECIPIENT = "recipient";
    private static final String COL_MESSAGE = "message";
    private static final String COL_TIMESTAMP = "timestamp";
    private static final String COL_STATUS = "status";
    private static final String COL_DETAIL = "detail";

    private static final int MAX_STORED_LOGS = 300;
    private static final int DISPLAY_LOGS_LIMIT = 200;

    private static final String CREATE_TABLE_RULES =
            "CREATE TABLE " + TABLE_RULES + " ("
                    + COL_RULE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_RECEIVE_NO + " TEXT NOT NULL, "
                    + COL_FORWARD_NO + " TEXT NOT NULL, "
                    + COL_KEYWORD + " TEXT DEFAULT '', "
                    + COL_ENABLED + " INTEGER NOT NULL DEFAULT 1, "
                    + COL_INCLUDE_SENDER + " INTEGER NOT NULL DEFAULT 1, "
                    + COL_LABEL + " TEXT DEFAULT ''"
                    + ")";

    private static final String CREATE_TABLE_LOGS =
            "CREATE TABLE IF NOT EXISTS " + TABLE_LOGS + " ("
                    + COL_LOG_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_SENDER + " TEXT NOT NULL, "
                    + COL_RECIPIENT + " TEXT NOT NULL, "
                    + COL_MESSAGE + " TEXT NOT NULL, "
                    + COL_TIMESTAMP + " INTEGER NOT NULL, "
                    + COL_STATUS + " TEXT NOT NULL, "
                    + COL_DETAIL + " TEXT DEFAULT ''"
                    + ")";

    public DatabaseHelper(@Nullable Context context) {
        super(context != null ? context.getApplicationContext() : null, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_RULES);
        db.execSQL(CREATE_TABLE_LOGS);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + TABLE_RULES + " ADD COLUMN " + COL_KEYWORD + " TEXT DEFAULT ''");
            db.execSQL("ALTER TABLE " + TABLE_RULES + " ADD COLUMN " + COL_ENABLED + " INTEGER NOT NULL DEFAULT 1");
            db.execSQL("ALTER TABLE " + TABLE_RULES + " ADD COLUMN " + COL_INCLUDE_SENDER + " INTEGER NOT NULL DEFAULT 1");
            db.execSQL("ALTER TABLE " + TABLE_RULES + " ADD COLUMN " + COL_LABEL + " TEXT DEFAULT ''");
            db.execSQL(CREATE_TABLE_LOGS);
        }
    }

    public long insertRule(ForwardRule rule) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = toRuleValues(rule);
        long id = db.insert(TABLE_RULES, null, values);
        if (id != -1) {
            rule.setId(id);
        }
        return id;
    }

    public boolean updateRule(ForwardRule rule) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = toRuleValues(rule);
        int rows = db.update(TABLE_RULES, values, COL_RULE_ID + "=?",
                new String[]{String.valueOf(rule.getId())});
        return rows > 0;
    }

    public boolean setRuleEnabled(long id, boolean enabled) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_ENABLED, enabled ? 1 : 0);
        int rows = db.update(TABLE_RULES, values, COL_RULE_ID + "=?",
                new String[]{String.valueOf(id)});
        return rows > 0;
    }

    public boolean deleteRule(long id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rows = db.delete(TABLE_RULES, COL_RULE_ID + "=?",
                new String[]{String.valueOf(id)});
        return rows > 0;
    }

    public List<ForwardRule> getAllRules() {
        return queryRules(null, null, COL_RULE_ID + " DESC");
    }

    public List<ForwardRule> getEnabledRules() {
        return queryRules(COL_ENABLED + " = ?", new String[]{"1"}, COL_RULE_ID + " ASC");
    }

    private List<ForwardRule> queryRules(@Nullable String selection,
                                         @Nullable String[] selectionArgs,
                                         @Nullable String orderBy) {
        List<ForwardRule> rules = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_RULES, null, selection, selectionArgs, null, null, orderBy)) {
            int idIdx = cursor.getColumnIndexOrThrow(COL_RULE_ID);
            int receiveIdx = cursor.getColumnIndexOrThrow(COL_RECEIVE_NO);
            int forwardIdx = cursor.getColumnIndexOrThrow(COL_FORWARD_NO);
            int keywordIdx = cursor.getColumnIndexOrThrow(COL_KEYWORD);
            int enabledIdx = cursor.getColumnIndexOrThrow(COL_ENABLED);
            int includeSenderIdx = cursor.getColumnIndexOrThrow(COL_INCLUDE_SENDER);
            int labelIdx = cursor.getColumnIndexOrThrow(COL_LABEL);

            while (cursor.moveToNext()) {
                rules.add(new ForwardRule(
                        cursor.getLong(idIdx),
                        cursor.getString(receiveIdx),
                        cursor.getString(forwardIdx),
                        cursor.getString(keywordIdx),
                        cursor.getInt(enabledIdx) == 1,
                        cursor.getInt(includeSenderIdx) == 1,
                        cursor.getString(labelIdx)
                ));
            }
        }
        return rules;
    }

    public long insertLog(ForwardLog log) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_SENDER, log.getSender());
        values.put(COL_RECIPIENT, log.getRecipient());
        values.put(COL_MESSAGE, log.getMessage());
        values.put(COL_TIMESTAMP, log.getTimestamp());
        values.put(COL_STATUS, log.getStatus());
        values.put(COL_DETAIL, log.getDetail());

        long id = db.insert(TABLE_LOGS, null, values);
        db.execSQL("DELETE FROM " + TABLE_LOGS + " WHERE " + COL_LOG_ID + " NOT IN ("
                + "SELECT " + COL_LOG_ID + " FROM " + TABLE_LOGS
                + " ORDER BY " + COL_TIMESTAMP + " DESC, " + COL_LOG_ID + " DESC"
                + " LIMIT " + MAX_STORED_LOGS + ")");
        return id;
    }

    public List<ForwardLog> getAllLogs() {
        List<ForwardLog> logs = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_LOGS,
                null,
                null,
                null,
                null,
                null,
                COL_TIMESTAMP + " DESC, " + COL_LOG_ID + " DESC",
                String.valueOf(DISPLAY_LOGS_LIMIT))) {
            int idIdx = cursor.getColumnIndexOrThrow(COL_LOG_ID);
            int senderIdx = cursor.getColumnIndexOrThrow(COL_SENDER);
            int recipientIdx = cursor.getColumnIndexOrThrow(COL_RECIPIENT);
            int messageIdx = cursor.getColumnIndexOrThrow(COL_MESSAGE);
            int timestampIdx = cursor.getColumnIndexOrThrow(COL_TIMESTAMP);
            int statusIdx = cursor.getColumnIndexOrThrow(COL_STATUS);
            int detailIdx = cursor.getColumnIndexOrThrow(COL_DETAIL);

            while (cursor.moveToNext()) {
                logs.add(new ForwardLog(
                        cursor.getLong(idIdx),
                        cursor.getString(senderIdx),
                        cursor.getString(recipientIdx),
                        cursor.getString(messageIdx),
                        cursor.getLong(timestampIdx),
                        cursor.getString(statusIdx),
                        cursor.getString(detailIdx)
                ));
            }
        }
        return logs;
    }

    public void clearLogs() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_LOGS, null, null);
    }

    private static ContentValues toRuleValues(ForwardRule rule) {
        ContentValues values = new ContentValues();
        values.put(COL_RECEIVE_NO, rule.getReceiveNo());
        values.put(COL_FORWARD_NO, rule.getForwardNo());
        values.put(COL_KEYWORD, rule.getKeyword());
        values.put(COL_ENABLED, rule.isEnabled() ? 1 : 0);
        values.put(COL_INCLUDE_SENDER, rule.isIncludeSender() ? 1 : 0);
        values.put(COL_LABEL, rule.getLabel());
        return values;
    }
}
