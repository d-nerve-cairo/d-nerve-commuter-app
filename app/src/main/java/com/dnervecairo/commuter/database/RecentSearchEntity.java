package com.dnervecairo.commuter.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "recent_searches")
public class RecentSearchEntity {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String query; // Usually destination
    public String origin; // Optional
    public long timestamp;

    public RecentSearchEntity(String query, String origin, long timestamp) {
        this.query = query;
        this.origin = origin;
        this.timestamp = timestamp;
    }
}
