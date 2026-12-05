package com.example.personalexpensetrackerapp.model;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "session")
public class Session {

    @PrimaryKey
    private int id = 1;

    @ColumnInfo(name = "user_id")
    private int userId; // -1 for Guest, or user's registered ID

    @ColumnInfo(name = "user_name")
    private String userName;

    @ColumnInfo(name = "user_email")
    private String userEmail;

    @ColumnInfo(name = "is_guest")
    private boolean isGuest;

    @ColumnInfo(name = "is_logged_in")
    private boolean isLoggedIn;

    public Session(int id, int userId, String userName, String userEmail, boolean isGuest, boolean isLoggedIn) {
        this.id = id;
        this.userId = userId;
        this.userName = userName;
        this.userEmail = userEmail;
        this.isGuest = isGuest;
        this.isLoggedIn = isLoggedIn;
    }

    public static Session createGuestSession() {
        return new Session(1, -1, "Guest User", "", true, true);
    }

    public static Session createUserSession(int userId, String name, String email) {
        return new Session(1, userId, name, email, false, true);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public boolean isGuest() {
        return isGuest;
    }

    public void setGuest(boolean guest) {
        isGuest = guest;
    }

    public boolean isLoggedIn() {
        return isLoggedIn;
    }

    public void setLoggedIn(boolean loggedIn) {
        isLoggedIn = loggedIn;
    }
}
