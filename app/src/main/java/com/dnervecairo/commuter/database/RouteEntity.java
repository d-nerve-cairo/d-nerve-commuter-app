package com.dnervecairo.commuter.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "routes")
public class RouteEntity {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public String origin;
    public String destination;
    public String duration;
    public String distance;
    public double fare;
    public String routeName;
    public long savedTimestamp;


    public RouteEntity(String origin, String destination, String duration, String distance, double fare, String routeName, long savedTimestamp) {
        this.origin = origin;
        this.destination = destination;
        this.duration = duration;
        this.distance = distance;
        this.fare = fare;
        this.routeName = routeName;
        this.savedTimestamp = savedTimestamp;
    }
}
