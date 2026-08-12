package com.dnervecairo.commuter.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
public interface RouteDao {

    @Query("SELECT * FROM routes ORDER BY savedTimestamp DESC")
    List<RouteEntity> getAllRoutes();

    /** Insert or replace on same origin+destination */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(RouteEntity route);

    @Query("DELETE FROM routes WHERE id = :id")
    void deleteById(int id);

    @Query("SELECT * FROM routes WHERE origin = :origin AND destination = :destination LIMIT 1")
    RouteEntity findRoute(String origin, String destination);
}
