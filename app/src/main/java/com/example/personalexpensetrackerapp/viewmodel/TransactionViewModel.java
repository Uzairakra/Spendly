package com.example.personalexpensetrackerapp.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.personalexpensetrackerapp.db.AppDatabase;
import com.example.personalexpensetrackerapp.model.Transaction;

import java.util.List;

public class TransactionViewModel extends AndroidViewModel {

    private final AppDatabase db;

    public TransactionViewModel(@NonNull Application application) {
        super(application);
        db = AppDatabase.getInstance(application);
    }

    public LiveData<List<Transaction>> getTransactions(int userId) {
        return db.transactionDao().getTransactionsByUser(userId);
    }

    public LiveData<List<Transaction>> getTransactionsByType(int userId, String type) {
        return db.transactionDao().getTransactionsByType(userId, type);
    }

    public LiveData<List<Transaction>> getTransactionsByCategory(int userId, String category) {
        return db.transactionDao().getTransactionsByCategory(userId, category);
    }

    public LiveData<List<Transaction>> searchTransactions(int userId, String query) {
        return db.transactionDao().searchTransactions(userId, query);
    }

    public LiveData<Double> getTotalIncome(int userId) {
        return db.transactionDao().getTotalIncome(userId);
    }

    public LiveData<Double> getTotalExpense(int userId) {
        return db.transactionDao().getTotalExpense(userId);
    }

    public void insert(Transaction transaction) {
        AppDatabase.databaseWriteExecutor.execute(() -> db.transactionDao().insert(transaction));
    }

    public void update(Transaction transaction) {
        AppDatabase.databaseWriteExecutor.execute(() -> db.transactionDao().update(transaction));
    }

    public void delete(Transaction transaction) {
        AppDatabase.databaseWriteExecutor.execute(() -> db.transactionDao().delete(transaction));
    }
}
