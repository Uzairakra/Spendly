package com.example.personalexpensetrackerapp.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.personalexpensetrackerapp.model.Transaction;

import java.util.List;

@Dao
public interface TransactionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(Transaction transaction);

    @Update
    int update(Transaction transaction);

    @Delete
    int delete(Transaction transaction);

    @Query("SELECT * FROM transactions WHERE user_id = :userId ORDER BY date DESC")
    LiveData<List<Transaction>> getTransactionsByUser(int userId);

    @Query("SELECT * FROM transactions WHERE user_id = :userId ORDER BY date DESC")
    List<Transaction> getTransactionsListByUser(int userId);

    @Query("SELECT * FROM transactions WHERE user_id = :userId AND type = :type ORDER BY date DESC")
    LiveData<List<Transaction>> getTransactionsByType(int userId, String type);

    @Query("SELECT * FROM transactions WHERE user_id = :userId AND category = :category ORDER BY date DESC")
    LiveData<List<Transaction>> getTransactionsByCategory(int userId, String category);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE user_id = :userId AND type = 'INCOME'")
    LiveData<Double> getTotalIncome(int userId);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE user_id = :userId AND type = 'EXPENSE'")
    LiveData<Double> getTotalExpense(int userId);

    @Query("SELECT * FROM transactions WHERE user_id = :userId AND title LIKE '%' || :searchQuery || '%' ORDER BY date DESC")
    LiveData<List<Transaction>> searchTransactions(int userId, String searchQuery);

    /**
     * Requirement: Transfer guest transactions (user_id = -1) to a newly registered user account.
     */
    @Query("UPDATE transactions SET user_id = :registeredUserId WHERE user_id = :guestUserId")
    int transferGuestData(int guestUserId, int registeredUserId);

    @Query("DELETE FROM transactions WHERE user_id = :userId")
    int deleteAllByUser(int userId);
}
