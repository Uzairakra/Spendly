package com.example.personalexpensetrackerapp.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.personalexpensetrackerapp.db.AppDatabase;
import com.example.personalexpensetrackerapp.model.Session;
import com.example.personalexpensetrackerapp.model.User;
import com.example.personalexpensetrackerapp.utils.PasswordUtil;
import com.example.personalexpensetrackerapp.utils.SessionManager;

public class AuthViewModel extends AndroidViewModel {

    public enum AuthState {
        IDLE,
        LOADING,
        SUCCESS_LOGIN,
        SUCCESS_REGISTER,
        SUCCESS_GUEST,
        ERROR
    }

    private final AppDatabase db;
    private final SessionManager sessionManager;

    private final MutableLiveData<AuthState> authState = new MutableLiveData<>(AuthState.IDLE);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<User> loggedInUser = new MutableLiveData<>();

    public AuthViewModel(@NonNull Application application) {
        super(application);
        db = AppDatabase.getInstance(application);
        sessionManager = new SessionManager(application);
    }

    public LiveData<AuthState> getAuthState() {
        return authState;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<User> getLoggedInUser() {
        return loggedInUser;
    }

    public void register(String name, String email, String password) {
        authState.setValue(AuthState.LOADING);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                String trimmedEmail = email.trim().toLowerCase();
                User existing = db.userDao().getUserByEmail(trimmedEmail);
                if (existing != null) {
                    errorMessage.postValue("An account with this email already exists.");
                    authState.postValue(AuthState.ERROR);
                    return;
                }

                String passwordHash = PasswordUtil.hashPassword(password);
                User newUser = new User(name.trim(), trimmedEmail, passwordHash, System.currentTimeMillis());
                long newUserId = db.userDao().insertUser(newUser);
                newUser.setId((int) newUserId);

                // Transfer any existing guest transactions to the new account
                db.transactionDao().transferGuestData(SessionManager.GUEST_USER_ID, (int) newUserId);

                // Save active session in Room and SharedPreferences
                Session session = Session.createUserSession((int) newUserId, newUser.getName(), newUser.getEmail());
                db.sessionDao().saveSession(session);
                sessionManager.createLoginSession((int) newUserId, newUser.getName(), newUser.getEmail());

                loggedInUser.postValue(newUser);
                authState.postValue(AuthState.SUCCESS_REGISTER);
            } catch (Exception e) {
                errorMessage.postValue("Registration failed: " + e.getMessage());
                authState.postValue(AuthState.ERROR);
            }
        });
    }

    public void login(String email, String password) {
        authState.setValue(AuthState.LOADING);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                String trimmedEmail = email.trim().toLowerCase();
                String passwordHash = PasswordUtil.hashPassword(password);
                User user = db.userDao().login(trimmedEmail, passwordHash);

                if (user == null) {
                    errorMessage.postValue("Invalid email or password.");
                    authState.postValue(AuthState.ERROR);
                    return;
                }

                // If user was using guest mode previously, transfer data
                db.transactionDao().transferGuestData(SessionManager.GUEST_USER_ID, user.getId());

                // Save active session in Room and SharedPreferences
                Session session = Session.createUserSession(user.getId(), user.getName(), user.getEmail());
                db.sessionDao().saveSession(session);
                sessionManager.createLoginSession(user.getId(), user.getName(), user.getEmail());

                loggedInUser.postValue(user);
                authState.postValue(AuthState.SUCCESS_LOGIN);
            } catch (Exception e) {
                errorMessage.postValue("Login failed: " + e.getMessage());
                authState.postValue(AuthState.ERROR);
            }
        });
    }

    public void continueAsGuest() {
        authState.setValue(AuthState.LOADING);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                Session session = Session.createGuestSession();
                db.sessionDao().saveSession(session);
                sessionManager.createGuestSession();

                authState.postValue(AuthState.SUCCESS_GUEST);
            } catch (Exception e) {
                errorMessage.postValue("Unable to start guest session: " + e.getMessage());
                authState.postValue(AuthState.ERROR);
            }
        });
    }

    public void logout() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            db.sessionDao().clearSession();
            sessionManager.clearSession();
            authState.postValue(AuthState.IDLE);
        });
    }
}
