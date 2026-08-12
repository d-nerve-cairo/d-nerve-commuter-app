package com.dnervecairo.commuter.database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
public interface RecentSearchDao {
    @Query("SELECT * FROM recent_searches ORDER BY timestamp DESC LIMIT 10")
    List<RecentSearchEntity> getRecentSearches();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(RecentSearchEntity pSearch);

    @Delete
    void delete(RecentSearchEntity search);
    
    @Query("DELETE FROM recent_searches")
    void clearAll();
}
