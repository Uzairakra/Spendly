package com.example.personalexpensetrackerapp.db;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.personalexpensetrackerapp.dao.SessionDao;
import com.example.personalexpensetrackerapp.dao.TransactionDao;
import com.example.personalexpensetrackerapp.dao.UserDao;
import com.example.personalexpensetrackerapp.model.Session;
import com.example.personalexpensetrackerapp.model.Transaction;
import com.example.personalexpensetrackerapp.model.User;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = {User.class, Session.class, Transaction.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;
    private static final String DATABASE_NAME = "expense_tracker.db";

    public abstract UserDao userDao();
    public abstract SessionDao sessionDao();
    public abstract TransactionDao transactionDao();

    public static final ExecutorService databaseWriteExecutor =
            Executors.newFixedThreadPool(4);

    public static AppDatabase getInstance(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            DATABASE_NAME
                    )
                    .fallbackToDestructiveMigration()
                    .build();
                }
            }
        }
        return INSTANCE;
    }
}
