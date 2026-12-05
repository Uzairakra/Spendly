package com.example.personalexpensetrackerapp.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.personalexpensetrackerapp.R;
import com.example.personalexpensetrackerapp.db.AppDatabase;
import com.example.personalexpensetrackerapp.utils.SessionManager;
import com.example.personalexpensetrackerapp.viewmodel.TransactionViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.NumberFormat;
import java.util.Locale;

public class ProfileFragment extends Fragment {

    private SessionManager sessionManager;
    private TransactionViewModel transactionViewModel;

    private TextView tvAvatarInitials, tvProfileName, tvProfileEmail, tvBadge;
    private TextView tvProfileBalance, tvProfileTxCount;
    private MaterialCardView cardGuestUpgrade;
    private MaterialButton btnCreateAccount, btnLogout;

    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.getDefault());
    private double currentIncome = 0;
    private double currentExpense = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        currencyFormat.setMinimumFractionDigits(2);
        currencyFormat.setMaximumFractionDigits(2);

        sessionManager = new SessionManager(requireContext());
        transactionViewModel = new ViewModelProvider(requireActivity()).get(TransactionViewModel.class);

        initViews(view);
        populateProfile();
        setupListeners();
        observeFinancialSummary();
    }

    private void initViews(View view) {
        tvAvatarInitials = view.findViewById(R.id.tvAvatarInitials);
        tvProfileName = view.findViewById(R.id.tvProfileName);
        tvProfileEmail = view.findViewById(R.id.tvProfileEmail);
        tvBadge = view.findViewById(R.id.tvBadge);
        tvProfileBalance = view.findViewById(R.id.tvProfileBalance);
        tvProfileTxCount = view.findViewById(R.id.tvProfileTxCount);
        cardGuestUpgrade = view.findViewById(R.id.cardGuestUpgrade);
        btnCreateAccount = view.findViewById(R.id.btnCreateAccount);
        btnLogout = view.findViewById(R.id.btnLogout);
    }

    private void populateProfile() {
        if (sessionManager.isGuest()) {
            tvAvatarInitials.setText("GU");
            tvProfileName.setText("Guest User");
            tvProfileEmail.setText("guest@device.local");
            tvBadge.setText("GUEST MODE (LOCAL)");
            cardGuestUpgrade.setVisibility(View.VISIBLE);
        } else {
            String name = sessionManager.getUserName();
            tvAvatarInitials.setText(extractInitials(name));
            tvProfileName.setText(name);
            tvProfileEmail.setText(sessionManager.getUserEmail());
            tvBadge.setText("✦ REGISTERED ACCOUNT");
            cardGuestUpgrade.setVisibility(View.GONE);
        }
    }

    private String extractInitials(String name) {
        if (TextUtils.isEmpty(name)) return "U";
        String[] parts = name.trim().split("\\s+");
        if (parts.length >= 2 && !TextUtils.isEmpty(parts[0]) && !TextUtils.isEmpty(parts[1])) {
            return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase();
        } else if (!TextUtils.isEmpty(parts[0])) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return "U";
    }

    private void observeFinancialSummary() {
        int userId = sessionManager.getUserId();

        transactionViewModel.getTotalIncome(userId).observe(getViewLifecycleOwner(), income -> {
            currentIncome = (income != null) ? income : 0.0;
            updateBalance();
        });

        transactionViewModel.getTotalExpense(userId).observe(getViewLifecycleOwner(), expense -> {
            currentExpense = (expense != null) ? expense : 0.0;
            updateBalance();
        });

        transactionViewModel.getTransactions(userId).observe(getViewLifecycleOwner(), transactions -> {
            int count = (transactions != null) ? transactions.size() : 0;
            tvProfileTxCount.setText(String.valueOf(count));
        });
    }

    private void updateBalance() {
        double balance = currentIncome - currentExpense;
        tvProfileBalance.setText("₨ " + currencyFormat.format(balance));
    }

    private void setupListeners() {
        btnCreateAccount.setOnClickListener(v -> {
            Intent intent = new Intent(requireActivity(), AuthActivity.class);
            startActivity(intent);
        });

        btnLogout.setOnClickListener(v -> {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Log Out")
                    .setMessage("Are you sure you want to log out?")
                    .setPositiveButton("Log Out", (dialog, which) -> performLogout())
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    private void performLogout() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(requireContext());
            db.sessionDao().clearSession();
            sessionManager.clearSession();

            if (isAdded()) {
                requireActivity().runOnUiThread(() -> {
                    Intent intent = new Intent(requireActivity(), AuthActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    requireActivity().finish();
                });
            }
        });
    }
}
