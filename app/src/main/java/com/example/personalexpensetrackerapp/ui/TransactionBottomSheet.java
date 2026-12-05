package com.example.personalexpensetrackerapp.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.personalexpensetrackerapp.R;
import com.example.personalexpensetrackerapp.model.Transaction;
import com.example.personalexpensetrackerapp.utils.SessionManager;
import com.example.personalexpensetrackerapp.viewmodel.TransactionViewModel;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class TransactionBottomSheet extends BottomSheetDialogFragment {

    private TransactionViewModel transactionViewModel;
    private SessionManager sessionManager;

    private TextView tvSheetTitle;
    private MaterialButtonToggleGroup toggleType;
    private MaterialCardView cardAvailableBalance;
    private TextView tvAvailableBalance, tvAvailableBalanceLabel;
    private TextInputLayout tilAmount, tilTitle, tilCategory, tilDate, tilNote;
    private TextInputEditText etAmount, etTitle, etDate, etNote;
    private AutoCompleteTextView actvCategory;
    private MaterialButton btnSave;

    private final Calendar selectedDate = Calendar.getInstance();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.getDefault());

    private double currentTotalIncome = 0.0;
    private double currentTotalExpense = 0.0;
    private double currentBalance = 0.0;

    private static final String[] EXPENSE_CATEGORIES = {
            "Food & Dining", "Transportation", "Shopping", "Bills & Utilities",
            "Entertainment", "Health & Medical", "Education", "Other Expense"
    };

    private static final String[] INCOME_CATEGORIES = {
            "Salary", "Freelance", "Business", "Pocket Money",
            "Investments", "Gifts", "Other Income"
    };

    private Transaction existingTransaction = null;

    public static TransactionBottomSheet newInstance(@Nullable Transaction transaction) {
        TransactionBottomSheet sheet = new TransactionBottomSheet();
        sheet.existingTransaction = transaction;
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        currencyFormat.setMinimumFractionDigits(2);
        currencyFormat.setMaximumFractionDigits(2);
        return inflater.inflate(R.layout.bottomsheet_transaction, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        transactionViewModel = new ViewModelProvider(requireActivity()).get(TransactionViewModel.class);
        sessionManager = new SessionManager(requireContext());

        initViews(view);
        setupDatePicker();
        setupCategoryDropdown("EXPENSE");
        setupTypeToggle();
        setupInputWatchers();
        observeBalance();

        if (existingTransaction != null) {
            populateExistingData();
        } else {
            etDate.setText(dateFormat.format(selectedDate.getTime()));
        }

        btnSave.setOnClickListener(v -> saveTransaction());
    }

    private void initViews(View view) {
        tvSheetTitle = view.findViewById(R.id.tvSheetTitle);
        toggleType = view.findViewById(R.id.toggleType);
        cardAvailableBalance = view.findViewById(R.id.cardAvailableBalance);
        tvAvailableBalanceLabel = view.findViewById(R.id.tvAvailableBalanceLabel);
        tvAvailableBalance = view.findViewById(R.id.tvAvailableBalance);
        tilAmount = view.findViewById(R.id.tilAmount);
        tilTitle = view.findViewById(R.id.tilTitle);
        tilCategory = view.findViewById(R.id.tilCategory);
        tilDate = view.findViewById(R.id.tilDate);
        tilNote = view.findViewById(R.id.tilNote);
        etAmount = view.findViewById(R.id.etAmount);
        etTitle = view.findViewById(R.id.etTitle);
        actvCategory = view.findViewById(R.id.actvCategory);
        etDate = view.findViewById(R.id.etDate);
        etNote = view.findViewById(R.id.etNote);
        btnSave = view.findViewById(R.id.btnSave);
    }

    private void observeBalance() {
        int userId = sessionManager.getUserId();
        transactionViewModel.getTotalIncome(userId).observe(getViewLifecycleOwner(), income -> {
            currentTotalIncome = (income != null) ? income : 0.0;
            currentBalance = currentTotalIncome - currentTotalExpense;
            updateBalanceCard();
        });

        transactionViewModel.getTotalExpense(userId).observe(getViewLifecycleOwner(), expense -> {
            currentTotalExpense = (expense != null) ? expense : 0.0;
            currentBalance = currentTotalIncome - currentTotalExpense;
            updateBalanceCard();
        });
    }

    private void updateBalanceCard() {
        if (!isAdded() || getContext() == null) return;

        boolean isIncome = (toggleType.getCheckedButtonId() == R.id.btnTypeIncome);

        if (isIncome) {
            tvAvailableBalanceLabel.setText("Current Net Balance:");
            tvAvailableBalance.setText("₨ " + currencyFormat.format(currentBalance));
            tvAvailableBalance.setTextColor(ContextCompat.getColor(requireContext(), R.color.income_green));
        } else {
            // Expense mode
            double effectiveAvailable;
            if (existingTransaction == null) {
                effectiveAvailable = currentBalance;
                tvAvailableBalanceLabel.setText("Available to Spend:");
            } else {
                // If editing existing transaction, remove its previous effect to calculate true available pool
                String oldType = existingTransaction.getType();
                double oldAmount = existingTransaction.getAmount();
                effectiveAvailable = currentBalance + ("EXPENSE".equalsIgnoreCase(oldType) ? oldAmount : -oldAmount);
                tvAvailableBalanceLabel.setText("Available for this Expense:");
            }

            double displayVal = Math.max(0.0, effectiveAvailable);
            tvAvailableBalance.setText("₨ " + currencyFormat.format(displayVal));

            if (effectiveAvailable <= 0.001) {
                tvAvailableBalance.setTextColor(ContextCompat.getColor(requireContext(), R.color.expense_red));
            } else {
                tvAvailableBalance.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary));
            }
        }
    }

    private void setupTypeToggle() {
        toggleType.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                tilAmount.setError(null);
                if (checkedId == R.id.btnTypeExpense) {
                    setupCategoryDropdown("EXPENSE");
                } else if (checkedId == R.id.btnTypeIncome) {
                    setupCategoryDropdown("INCOME");
                }
                updateBalanceCard();
            }
        });
    }

    private void setupCategoryDropdown(String type) {
        String[] categories = "INCOME".equalsIgnoreCase(type) ? INCOME_CATEGORIES : EXPENSE_CATEGORIES;
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                categories
        );
        actvCategory.setAdapter(adapter);
        if (existingTransaction == null || !type.equalsIgnoreCase(existingTransaction.getType())) {
            actvCategory.setText(categories[0], false);
        }
    }

    private void setupDatePicker() {
        View.OnClickListener clickListener = v -> {
            DatePickerDialog datePicker = new DatePickerDialog(
                    requireContext(),
                    (view, year, month, dayOfMonth) -> {
                        selectedDate.set(Calendar.YEAR, year);
                        selectedDate.set(Calendar.MONTH, month);
                        selectedDate.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                        etDate.setText(dateFormat.format(selectedDate.getTime()));
                        tilDate.setError(null);
                    },
                    selectedDate.get(Calendar.YEAR),
                    selectedDate.get(Calendar.MONTH),
                    selectedDate.get(Calendar.DAY_OF_MONTH)
            );
            // Restrict date picker to today or earlier (prevent future dates)
            datePicker.getDatePicker().setMaxDate(System.currentTimeMillis());
            datePicker.show();
        };

        etDate.setOnClickListener(clickListener);
        tilDate.setEndIconOnClickListener(clickListener);
    }

    private void setupInputWatchers() {
        etAmount.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tilAmount.setError(null);
            }
        });

        etTitle.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tilTitle.setError(null);
            }
        });

        etNote.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tilNote.setError(null);
            }
        });
    }

    private void populateExistingData() {
        tvSheetTitle.setText("Edit Transaction");
        btnSave.setText("Update Transaction");

        boolean isIncome = "INCOME".equalsIgnoreCase(existingTransaction.getType());
        toggleType.check(isIncome ? R.id.btnTypeIncome : R.id.btnTypeExpense);
        setupCategoryDropdown(existingTransaction.getType());

        // Display clean formatted amount without scientific notation
        double existingAmount = existingTransaction.getAmount();
        if (existingAmount == (long) existingAmount) {
            etAmount.setText(String.format(Locale.US, "%d", (long) existingAmount));
        } else {
            etAmount.setText(String.format(Locale.US, "%.2f", existingAmount));
        }

        etTitle.setText(existingTransaction.getTitle());
        actvCategory.setText(existingTransaction.getCategory(), false);
        selectedDate.setTimeInMillis(existingTransaction.getDate());
        etDate.setText(dateFormat.format(selectedDate.getTime()));
        etNote.setText(existingTransaction.getNote() != null ? existingTransaction.getNote() : "");

        updateBalanceCard();
    }

    private void saveTransaction() {
        tilAmount.setError(null);
        tilTitle.setError(null);
        tilCategory.setError(null);
        tilDate.setError(null);
        tilNote.setError(null);

        String amountStr = etAmount.getText() != null ? etAmount.getText().toString().trim() : "";
        String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
        String category = actvCategory.getText() != null ? actvCategory.getText().toString().trim() : "";
        String note = etNote.getText() != null ? etNote.getText().toString().trim() : "";

        boolean hasError = false;

        // 1. Amount Validation
        if (TextUtils.isEmpty(amountStr)) {
            tilAmount.setError("Please enter an amount");
            hasError = true;
        }

        double amount = 0.0;
        if (!hasError) {
            try {
                amount = Double.parseDouble(amountStr);
                if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
                    tilAmount.setError("Amount must be greater than ₨ 0");
                    hasError = true;
                } else if (amount > 100_000_000.0) {
                    tilAmount.setError("Amount cannot exceed ₨ 100,000,000");
                    hasError = true;
                } else if (amountStr.contains(".") && amountStr.substring(amountStr.indexOf(".") + 1).length() > 2) {
                    tilAmount.setError("Maximum 2 decimal places allowed");
                    hasError = true;
                } else {
                    // Normalize to 2 decimal places
                    amount = Math.round(amount * 100.0) / 100.0;
                }
            } catch (NumberFormatException e) {
                tilAmount.setError("Please enter a valid numeric amount");
                hasError = true;
            }
        }

        // 2. Title Validation
        if (TextUtils.isEmpty(title)) {
            tilTitle.setError("Please enter a title");
            hasError = true;
        } else if (title.length() < 2) {
            tilTitle.setError("Title must be at least 2 characters");
            hasError = true;
        } else if (title.length() > 50) {
            tilTitle.setError("Title cannot exceed 50 characters");
            hasError = true;
        }

        // 3. Category Validation
        if (TextUtils.isEmpty(category)) {
            tilCategory.setError("Please select a category");
            hasError = true;
        }

        // 4. Date Validation (Must not be in the future)
        Calendar endOfToday = Calendar.getInstance();
        endOfToday.set(Calendar.HOUR_OF_DAY, 23);
        endOfToday.set(Calendar.MINUTE, 59);
        endOfToday.set(Calendar.SECOND, 59);
        endOfToday.set(Calendar.MILLISECOND, 999);
        if (selectedDate.after(endOfToday)) {
            tilDate.setError("Transaction date cannot be in the future");
            hasError = true;
        }

        // 5. Note Validation
        if (note.length() > 250) {
            tilNote.setError("Note cannot exceed 250 characters");
            hasError = true;
        }

        // 6. Overspending & Negative Balance Validation (Strict Protection)
        String type = (toggleType.getCheckedButtonId() == R.id.btnTypeIncome) ? "INCOME" : "EXPENSE";

        if (!hasError) {
            if (existingTransaction == null) {
                // NEW TRANSACTION
                if ("EXPENSE".equalsIgnoreCase(type)) {
                    if (currentBalance <= 0.001) {
                        tilAmount.setError("Insufficient balance! You have ₨ 0.00 available. Please add income first.");
                        hasError = true;
                    } else if (amount > currentBalance) {
                        tilAmount.setError("Insufficient balance! Available balance is ₨ " + currencyFormat.format(currentBalance)
                                + ". You cannot spend ₨ " + currencyFormat.format(amount) + ".");
                        hasError = true;
                    }
                }
            } else {
                // EDITING EXISTING TRANSACTION
                String oldType = existingTransaction.getType();
                double oldAmount = existingTransaction.getAmount();

                // Baseline balance if the old transaction were completely removed
                double baselineBalance = currentBalance - ("INCOME".equalsIgnoreCase(oldType) ? oldAmount : -oldAmount);
                // Projected balance with the updated values
                double projectedBalance = baselineBalance + ("INCOME".equalsIgnoreCase(type) ? amount : -amount);

                if (projectedBalance < -0.001) {
                    if ("EXPENSE".equalsIgnoreCase(type)) {
                        double maxAllowed = Math.max(0.0, baselineBalance);
                        tilAmount.setError("Insufficient balance! Maximum allowable expense is ₨ " + currencyFormat.format(maxAllowed) + ".");
                    } else {
                        // User reduced an income below what was already spent
                        tilAmount.setError("Cannot reduce income to ₨ " + currencyFormat.format(amount)
                                + "! Funds already spent (Projected balance: -₨ " + currencyFormat.format(Math.abs(projectedBalance)) + ").");
                    }
                    hasError = true;
                }
            }
        }

        if (hasError) return;

        int currentUserId = sessionManager.getUserId();

        if (existingTransaction != null) {
            existingTransaction.setAmount(amount);
            existingTransaction.setTitle(title);
            existingTransaction.setCategory(category);
            existingTransaction.setType(type);
            existingTransaction.setDate(selectedDate.getTimeInMillis());
            existingTransaction.setNote(note);

            transactionViewModel.update(existingTransaction);
            Toast.makeText(requireContext(), "Transaction updated successfully", Toast.LENGTH_SHORT).show();
        } else {
            Transaction newTx = new Transaction(
                    currentUserId,
                    title,
                    amount,
                    type,
                    category,
                    selectedDate.getTimeInMillis(),
                    note
            );
            transactionViewModel.insert(newTx);
            Toast.makeText(requireContext(), "Transaction saved successfully", Toast.LENGTH_SHORT).show();
        }

        dismiss();
    }

    private abstract static class SimpleTextWatcher implements TextWatcher {
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void afterTextChanged(Editable s) {}
    }
}
