package com.example.personalexpensetrackerapp.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalexpensetrackerapp.R;
import com.example.personalexpensetrackerapp.adapter.TransactionAdapter;
import com.example.personalexpensetrackerapp.model.Transaction;
import com.example.personalexpensetrackerapp.utils.SessionManager;
import com.example.personalexpensetrackerapp.viewmodel.TransactionViewModel;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HomeFragment extends Fragment implements TransactionAdapter.OnTransactionActionListener {

    private TransactionViewModel transactionViewModel;
    private SessionManager sessionManager;
    private TransactionAdapter adapter;

    private TextView tvGreeting, tvUserName, tvTotalBalance, tvTotalIncome, tvTotalExpense,
            tvTxCount, tvQuickCount, tvQuickMaxExpense, tvQuickTopCat;
    private TextInputEditText etSearch;
    private ChipGroup chipGroupType, chipGroupMonth;
    private AutoCompleteTextView actvFilterCategory;
    private LinearLayout llEmptyState;
    private RecyclerView rvTransactions;
    private ExtendedFloatingActionButton fabAdd;

    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.getDefault());
    private List<Transaction> allTransactions = new ArrayList<>();
    private String currentTypeFilter = "ALL";
    private String currentCategoryFilter = "All Categories";
    private boolean isCurrentMonthOnly = true;
    private String currentSearchQuery = "";

    private static final String[] FILTER_CATEGORIES = {
            "All Categories", "Food & Dining", "Transportation", "Shopping",
            "Bills & Utilities", "Entertainment", "Health & Medical", "Salary",
            "Freelance", "Business", "Pocket Money", "Other"
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        currencyFormat.setMinimumFractionDigits(2);
        currencyFormat.setMaximumFractionDigits(2);

        transactionViewModel = new ViewModelProvider(requireActivity()).get(TransactionViewModel.class);
        sessionManager = new SessionManager(requireContext());

        initViews(view);
        setupRecyclerView();
        setupCategoryFilterDropdown();
        setupListeners();
        observeData();
    }

    private void initViews(View view) {
        tvGreeting         = view.findViewById(R.id.tvGreeting);
        tvUserName         = view.findViewById(R.id.tvUserName);
        tvTotalBalance     = view.findViewById(R.id.tvTotalBalance);
        tvTotalIncome      = view.findViewById(R.id.tvTotalIncome);
        tvTotalExpense     = view.findViewById(R.id.tvTotalExpense);
        tvTxCount          = view.findViewById(R.id.tvTxCount);
        tvQuickCount       = view.findViewById(R.id.tvQuickCount);
        tvQuickMaxExpense  = view.findViewById(R.id.tvQuickMaxExpense);
        tvQuickTopCat      = view.findViewById(R.id.tvQuickTopCat);
        etSearch           = view.findViewById(R.id.etSearch);
        chipGroupType      = view.findViewById(R.id.chipGroupType);
        chipGroupMonth     = view.findViewById(R.id.chipGroupMonth);
        actvFilterCategory = view.findViewById(R.id.actvFilterCategory);
        llEmptyState       = view.findViewById(R.id.llEmptyState);
        rvTransactions     = view.findViewById(R.id.rvTransactions);
        fabAdd             = view.findViewById(R.id.fabAdd);

        // Time-based greeting
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String timeGreet;
        if (hour < 12)      timeGreet = "Good morning ☀️";
        else if (hour < 17) timeGreet = "Good afternoon 🌤";
        else if (hour < 21) timeGreet = "Good evening 🌆";
        else                timeGreet = "Good night 🌙";

        if (sessionManager.isGuest()) {
            tvGreeting.setText(timeGreet);
            tvUserName.setText("Guest User");
        } else {
            tvGreeting.setText(timeGreet);
            tvUserName.setText(sessionManager.getUserName());
        }
    }

    private void setupRecyclerView() {
        adapter = new TransactionAdapter(this);
        rvTransactions.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvTransactions.setAdapter(adapter);
    }

    private void setupCategoryFilterDropdown() {
        if (actvFilterCategory != null) {
            ArrayAdapter<String> catAdapter = new ArrayAdapter<>(
                    requireContext(),
                    android.R.layout.simple_dropdown_item_1line,
                    FILTER_CATEGORIES
            );
            actvFilterCategory.setAdapter(catAdapter);
            actvFilterCategory.setText(FILTER_CATEGORIES[0], false);
            actvFilterCategory.setOnItemClickListener((parent, view, position, id) -> {
                currentCategoryFilter = FILTER_CATEGORIES[position];
                filterAndDisplayTransactions();
            });
        }
    }

    private void setupListeners() {
        View flAvatar = requireView().findViewById(R.id.flAvatar);
        if (flAvatar != null) {
            flAvatar.setOnClickListener(v -> {
                if (getActivity() != null) {
                    com.google.android.material.bottomnavigation.BottomNavigationView bnv =
                            getActivity().findViewById(R.id.bottomNavigationView);
                    if (bnv != null) {
                        bnv.setSelectedItemId(R.id.nav_profile);
                    }
                }
            });
        }

        fabAdd.setOnClickListener(v -> {
            TransactionBottomSheet sheet = TransactionBottomSheet.newInstance(null);
            sheet.show(getChildFragmentManager(), "add_transaction");
        });

        // Type Filter Chips: All, Income, Expense
        chipGroupType.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if      (id == R.id.chipAll)     currentTypeFilter = "ALL";
            else if (id == R.id.chipIncome)  currentTypeFilter = "INCOME";
            else if (id == R.id.chipExpense) currentTypeFilter = "EXPENSE";
            filterAndDisplayTransactions();
        });

        // Month Filter Chips (MVP #9: Monthly Summary)
        if (chipGroupMonth != null) {
            chipGroupMonth.setOnCheckedStateChangeListener((group, checkedIds) -> {
                if (checkedIds.isEmpty()) return;
                int id = checkedIds.get(0);
                isCurrentMonthOnly = (id == R.id.chipThisMonth);
                filterAndDisplayTransactions();
            });
        }

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = (s != null) ? s.toString().trim().toLowerCase() : "";
                filterAndDisplayTransactions();
            }
        });
    }

    private void observeData() {
        int userId = sessionManager.getUserId();

        transactionViewModel.getTransactions(userId).observe(getViewLifecycleOwner(), transactions -> {
            allTransactions = (transactions != null) ? transactions : new ArrayList<>();
            filterAndDisplayTransactions();
            updateQuickStats();
        });
    }

    /** Checks whether a timestamp falls into current calendar month */
    private boolean isTimestampInCurrentMonth(long timestamp) {
        Calendar calNow = Calendar.getInstance();
        Calendar calTx = Calendar.getInstance();
        calTx.setTimeInMillis(timestamp);
        return (calNow.get(Calendar.YEAR) == calTx.get(Calendar.YEAR)) &&
                (calNow.get(Calendar.MONTH) == calTx.get(Calendar.MONTH));
    }

    /** Fills the 3 quick-stat cards above the search bar */
    private void updateQuickStats() {
        tvQuickCount.setText(String.valueOf(allTransactions.size()));

        double maxExpense = 0;
        Map<String, Double> catTotals = new HashMap<>();

        for (Transaction tx : allTransactions) {
            if ("EXPENSE".equalsIgnoreCase(tx.getType())) {
                if (tx.getAmount() > maxExpense) maxExpense = tx.getAmount();
                String cat = tx.getCategory() != null ? tx.getCategory() : "Other";
                catTotals.put(cat, catTotals.getOrDefault(cat, 0.0) + tx.getAmount());
            }
        }

        if (maxExpense > 0) {
            tvQuickMaxExpense.setText("₨ " + currencyFormat.format(maxExpense));
        } else {
            tvQuickMaxExpense.setText("—");
        }

        String topCat = "—";
        double topAmt = 0;
        for (Map.Entry<String, Double> e : catTotals.entrySet()) {
            if (e.getValue() > topAmt) {
                topAmt = e.getValue();
                topCat = e.getKey();
            }
        }
        tvQuickTopCat.setText(topCat);
    }

    private void filterAndDisplayTransactions() {
        List<Transaction> filtered = new ArrayList<>();
        double activeIncome = 0;
        double activeExpense = 0;

        for (Transaction tx : allTransactions) {
            boolean matchesMonth = !isCurrentMonthOnly || isTimestampInCurrentMonth(tx.getDate());
            boolean matchesType = "ALL".equals(currentTypeFilter) || currentTypeFilter.equalsIgnoreCase(tx.getType());
            boolean matchesCategory = "All Categories".equals(currentCategoryFilter) ||
                    (tx.getCategory() != null && tx.getCategory().equalsIgnoreCase(currentCategoryFilter));
            boolean matchesSearch = TextUtils.isEmpty(currentSearchQuery)
                    || (tx.getTitle() != null && tx.getTitle().toLowerCase().contains(currentSearchQuery))
                    || (tx.getCategory() != null && tx.getCategory().toLowerCase().contains(currentSearchQuery));

            // Accumulate monthly / selected period totals
            if (matchesMonth) {
                if ("INCOME".equalsIgnoreCase(tx.getType())) {
                    activeIncome += tx.getAmount();
                } else {
                    activeExpense += tx.getAmount();
                }
            }

            if (matchesMonth && matchesType && matchesCategory && matchesSearch) {
                filtered.add(tx);
            }
        }

        // Update strong bold totals for the selected period (MVP #9: Monthly Summary)
        double activeBalance = activeIncome - activeExpense;
        tvTotalBalance.setText(currencyFormat.format(activeBalance));
        tvTotalIncome.setText("₨ " + currencyFormat.format(activeIncome));
        tvTotalExpense.setText("₨ " + currencyFormat.format(activeExpense));

        adapter.setTransactions(filtered);
        tvTxCount.setText(filtered.size() + " item" + (filtered.size() == 1 ? "" : "s"));

        if (filtered.isEmpty()) {
            llEmptyState.setVisibility(View.VISIBLE);
            rvTransactions.setVisibility(View.GONE);
        } else {
            llEmptyState.setVisibility(View.GONE);
            rvTransactions.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onEdit(Transaction transaction) {
        TransactionBottomSheet sheet = TransactionBottomSheet.newInstance(transaction);
        sheet.show(getChildFragmentManager(), "edit_transaction");
    }

    @Override
    public void onDelete(Transaction transaction) {
        if ("INCOME".equalsIgnoreCase(transaction.getType())) {
            // Calculate total overall balance across all recorded transactions
            double totalIncome = 0;
            double totalExpense = 0;
            for (Transaction tx : allTransactions) {
                if ("INCOME".equalsIgnoreCase(tx.getType())) totalIncome += tx.getAmount();
                else if ("EXPENSE".equalsIgnoreCase(tx.getType())) totalExpense += tx.getAmount();
            }
            double overallBalance = totalIncome - totalExpense;
            double projectedBalance = overallBalance - transaction.getAmount();

            if (projectedBalance < -0.001) {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Cannot Delete Income")
                        .setMessage("You cannot delete \"" + transaction.getTitle() + "\" (₨ "
                                + currencyFormat.format(transaction.getAmount())
                                + ") because you have already spent those funds.\n\nDeleting it would result in a negative balance of -₨ "
                                + currencyFormat.format(Math.abs(projectedBalance))
                                + ".\n\nPlease delete or reduce your expenses first.")
                        .setPositiveButton("Understood", null)
                        .show();
                return;
            }
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Delete Transaction")
                .setMessage("Are you sure you want to delete \"" + transaction.getTitle() + "\"?")
                .setPositiveButton("Delete", (d, w) -> {
                    transactionViewModel.delete(transaction);
                    Toast.makeText(requireContext(), "Deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
