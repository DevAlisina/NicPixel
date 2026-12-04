package com.kudopixel.nicpixel;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import java.util.*;

final class HistoryStore extends SQLiteOpenHelper {
    HistoryStore(Context context) { super(context, "measurements.db", null, 1); }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE readings (id INTEGER PRIMARY KEY, time INTEGER, tech TEXT, identity TEXT, dbm INTEGER)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) { }
    void add(CellReading r) {
        ContentValues v = new ContentValues();
        v.put("time", System.currentTimeMillis()); v.put("tech", r.technology);
        v.put("identity", r.identity); v.put("dbm", r.dbm);
        SQLiteDatabase db = getWritableDatabase();
        db.insert("readings", null, v);
        db.execSQL("DELETE FROM readings WHERE id NOT IN (SELECT id FROM readings ORDER BY id DESC LIMIT 5000)");
    }
    List<String> recent() {
        List<String> result = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT time,tech,identity,dbm FROM readings ORDER BY id DESC LIMIT 100", null)) {
            while (c.moveToNext()) result.add(java.text.DateFormat.getDateTimeInstance().format(new Date(c.getLong(0))) + "\n" + c.getString(1) + " · " + c.getInt(3) + " dBm\n" + c.getString(2));
        }
        return result;
    }
    void clear() { getWritableDatabase().delete("readings", null, null); }
}
