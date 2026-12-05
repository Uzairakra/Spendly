package com.example.personalexpensetrackerapp.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.personalexpensetrackerapp.model.Session;

@Dao
public interface SessionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void saveSession(Session session);

    @Query("SELECT * FROM session WHERE id = 1 LIMIT 1")
    Session getActiveSession();

    @Query("SELECT * FROM session WHERE id = 1 LIMIT 1")
    LiveData<Session> getActiveSessionLiveData();

    @Query("DELETE FROM session")
    void clearSession();
}
