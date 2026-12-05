package com.example.personalexpensetrackerapp.ui;

import android.animation.ValueAnimator;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.personalexpensetrackerapp.R;
import com.example.personalexpensetrackerapp.model.Transaction;
import com.example.personalexpensetrackerapp.utils.SessionManager;
import com.example.personalexpensetrackerapp.viewmodel.TransactionViewModel;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class StatsFragment extends Fragment {

    private TransactionViewModel transactionViewModel;
    private SessionManager sessionManager;

    private TextView tvNetSavings, tvSavingsRateBadge, tvEarned, tvSpent;
    private LinearProgressIndicator progressSavings;

    // Quick insight tiles
    private TextView tvAvgDaily, tvBiggestSpend, tvBiggestSpendTitle;
    private TextView tvTotalRecords, tvTopCategory, tvTopCategoryAmt;

    // Donut / Pie Chart
    private PieChartView pieChartView;
    private LinearLayout llChartLegend;

    // Category breakdown container
    private LinearLayout llCategoryContainer;
    private TextView tvNoStats;

    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.getDefault());

    // Accent colors for category bars (cycles through them)
    private static final int[] CATEGORY_COLORS = {
            0xFF4C663B, 0xFF2E7D32, 0xFF00695C, 0xFF1565C0,
            0xFF6A1B9A, 0xFF37474F, 0xFFBF360C, 0xFF558B2F
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_stats, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        currencyFormat.setMinimumFractionDigits(2);
        currencyFormat.setMaximumFractionDigits(2);

        transactionViewModel = new ViewModelProvider(requireActivity()).get(TransactionViewModel.class);
        sessionManager       = new SessionManager(requireContext());

        initViews(view);
        observeData();
    }

    private void initViews(View view) {
        tvNetSavings        = view.findViewById(R.id.tvNetSavings);
        tvSavingsRateBadge  = view.findViewById(R.id.tvSavingsRateBadge);
        tvEarned            = view.findViewById(R.id.tvEarned);
        tvSpent             = view.findViewById(R.id.tvSpent);
        progressSavings     = view.findViewById(R.id.progressSavings);
        tvAvgDaily          = view.findViewById(R.id.tvAvgDaily);
        tvBiggestSpend      = view.findViewById(R.id.tvBiggestSpend);
        tvBiggestSpendTitle = view.findViewById(R.id.tvBiggestSpendTitle);
        tvTotalRecords      = view.findViewById(R.id.tvTotalRecords);
        tvTopCategory       = view.findViewById(R.id.tvTopCategory);
        tvTopCategoryAmt    = view.findViewById(R.id.tvTopCategoryAmt);
        pieChartView        = view.findViewById(R.id.pieChartView);
        llChartLegend       = view.findViewById(R.id.llChartLegend);
        llCategoryContainer = view.findViewById(R.id.llCategoryContainer);
        tvNoStats           = view.findViewById(R.id.tvNoStats);
    }

    private void observeData() {
        int userId = sessionManager.getUserId();

        transactionViewModel.getTransactions(userId).observe(getViewLifecycleOwner(), transactions -> {
            if (transactions == null || transactions.isEmpty()) {
                showEmptyState();
                return;
            }
            computeAndRender(transactions);
        });
    }

    private void showEmptyState() {
        tvNetSavings.setText("₨ 0.00");
        tvSavingsRateBadge.setText("0%");
        tvEarned.setText("₨ 0.00");
        tvSpent.setText("₨ 0.00");
        progressSavings.setProgress(0);
        tvAvgDaily.setText("₨ 0");
        tvBiggestSpend.setText("—");
        tvBiggestSpendTitle.setText("No expenses yet");
        tvTotalRecords.setText("0");
        tvTopCategory.setText("—");
        tvTopCategoryAmt.setText("no data");
        if (pieChartView != null) {
            pieChartView.setData(null, 0);
        }
        if (llChartLegend != null) {
            llChartLegend.removeAllViews();
        }
        llCategoryContainer.removeAllViews();
        llCategoryContainer.addView(tvNoStats);
        tvNoStats.setVisibility(View.VISIBLE);
    }

    private void computeAndRender(List<Transaction> transactions) {
        // ── Aggregation ───────────────────────────────────────────────────────────
        double totalIncome  = 0;
        double totalExpense = 0;
        double maxExpenseAmt = 0;
        String maxExpenseTitle = "—";
        Map<String, Double> categoryExpense = new HashMap<>();
        Map<String, Integer> categoryCount  = new HashMap<>();
        Set<String> activeDays = new HashSet<>();

        for (Transaction tx : transactions) {
            String dayKey = String.valueOf(tx.getDate() / 86_400_000L); // millis → day bucket

            if ("INCOME".equalsIgnoreCase(tx.getType())) {
                totalIncome += tx.getAmount();
            } else {
                totalExpense += tx.getAmount();
                activeDays.add(dayKey);

                if (tx.getAmount() > maxExpenseAmt) {
                    maxExpenseAmt   = tx.getAmount();
                    maxExpenseTitle = tx.getTitle() != null ? tx.getTitle() : "—";
                }
                String cat = tx.getCategory() != null ? tx.getCategory() : "Other";
                categoryExpense.put(cat, categoryExpense.getOrDefault(cat, 0.0) + tx.getAmount());
                categoryCount.put(cat, categoryCount.getOrDefault(cat, 0) + 1);
            }
        }

        // ── Derived Metrics ───────────────────────────────────────────────────────
        double netSavings  = totalIncome - totalExpense;
        int    savingsRate = (totalIncome > 0 && netSavings > 0)
                ? (int) Math.min(100, Math.round((netSavings / totalIncome) * 100))
                : 0;

        int    activeDayCount = Math.max(1, activeDays.size());
        double avgDaily       = totalExpense / activeDayCount;

        // Top category by amount
        String topCat    = "—";
        double topCatAmt = 0;
        for (Map.Entry<String, Double> e : categoryExpense.entrySet()) {
            if (e.getValue() > topCatAmt) {
                topCatAmt = e.getValue();
                topCat    = e.getKey();
            }
        }

        // Sort categories descending by amount (manual, no stream needed)
        List<Map.Entry<String, Double>> sortedEntries = new ArrayList<>(categoryExpense.entrySet());
        Collections.sort(sortedEntries, (a, b) -> Double.compare(b.getValue(), a.getValue()));
        Map<String, Double> sortedCategories = new LinkedHashMap<>();
        for (Map.Entry<String, Double> e : sortedEntries) {
            sortedCategories.put(e.getKey(), e.getValue());
        }

        // ── Bind Summary Hero ─────────────────────────────────────────────────────
        tvNetSavings.setText("₨ " + currencyFormat.format(netSavings));
        tvSavingsRateBadge.setText(savingsRate + "%");
        tvEarned.setText("₨ " + currencyFormat.format(totalIncome));
        tvSpent.setText("₨ " + currencyFormat.format(totalExpense));
        animateProgress(progressSavings, savingsRate);

        // ── Bind Quick Insight Tiles ──────────────────────────────────────────────
        tvAvgDaily.setText("₨ " + currencyFormat.format(avgDaily));
        tvBiggestSpend.setText("₨ " + currencyFormat.format(maxExpenseAmt));
        tvBiggestSpendTitle.setText(maxExpenseTitle);
        tvTotalRecords.setText(String.valueOf(transactions.size()));
        tvTopCategory.setText(topCat.equals("—") ? "—" : topCat);
        tvTopCategoryAmt.setText(topCatAmt > 0 ? "₨ " + currencyFormat.format(topCatAmt) + " spent" : "no data");

        // ── Donut / Pie Chart Data & Legend ──────────────────────────────────────
        List<PieChartView.PieSlice> pieSlices = new ArrayList<>();
        llChartLegend.removeAllViews();
        int chartColorIdx = 0;

        for (Map.Entry<String, Double> e : sortedCategories.entrySet()) {
            int sliceColor = CATEGORY_COLORS[chartColorIdx % CATEGORY_COLORS.length];
            chartColorIdx++;
            pieSlices.add(new PieChartView.PieSlice(e.getKey(), e.getValue(), sliceColor));
        }
        pieChartView.setData(pieSlices, totalExpense);
        renderChartLegend(sortedCategories, totalExpense);

        // ── Category Breakdown Bars ───────────────────────────────────────────────
        renderCategoryBreakdown(sortedCategories, totalExpense);
    }

    private void renderChartLegend(Map<String, Double> sortedCategories, double totalExpense) {
        llChartLegend.removeAllViews();
        if (sortedCategories.isEmpty() || totalExpense <= 0) return;

        LinearLayout row = null;
        int count = 0;
        int colorIdx = 0;

        for (Map.Entry<String, Double> entry : sortedCategories.entrySet()) {
            if (count % 2 == 0) {
                row = new LinearLayout(requireContext());
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                ));
                row.setPadding(0, dpToPx(4), 0, dpToPx(4));
                llChartLegend.addView(row);
            }

            int color = CATEGORY_COLORS[colorIdx % CATEGORY_COLORS.length];
            colorIdx++;
            int percent = (int) Math.round((entry.getValue() / totalExpense) * 100);

            LinearLayout item = new LinearLayout(requireContext());
            LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            );
            item.setLayoutParams(itemParams);
            item.setGravity(android.view.Gravity.CENTER_VERTICAL);
            item.setOrientation(LinearLayout.HORIZONTAL);

            View dot = new View(requireContext());
            LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dpToPx(8), dpToPx(8));
            dotParams.rightMargin = dpToPx(6);
            dot.setLayoutParams(dotParams);
            setRoundBackground(dot, color, dpToPx(4));

            TextView tv = new TextView(requireContext());
            tv.setText(entry.getKey() + " (" + percent + "%)");
            tv.setTextSize(11f);
            tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.onSurfaceVariant));
            tv.setMaxLines(1);
            tv.setEllipsize(android.text.TextUtils.TruncateAt.END);

            item.addView(dot);
            item.addView(tv);
            if (row != null) {
                row.addView(item);
            }
            count++;
        }
    }

    private void renderCategoryBreakdown(Map<String, Double> sortedMap, double totalExpense) {
        llCategoryContainer.removeAllViews();

        if (sortedMap.isEmpty() || totalExpense <= 0) {
            tvNoStats.setText("No expense transactions recorded yet.");
            tvNoStats.setVisibility(View.VISIBLE);
            llCategoryContainer.addView(tvNoStats);
            return;
        }

        tvNoStats.setVisibility(View.GONE);
        int colorIdx = 0;

        for (Map.Entry<String, Double> entry : sortedMap.entrySet()) {
            String category = entry.getKey();
            double amount   = entry.getValue();
            int    percent  = (int) Math.round((amount / totalExpense) * 100);
            int    color    = CATEGORY_COLORS[colorIdx % CATEGORY_COLORS.length];
            colorIdx++;

            // Card
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            cardParams.bottomMargin = dpToPx(10);
            card.setLayoutParams(cardParams);
            card.setRadius(dpToPx(18));
            card.setCardElevation(dpToPx(2));
            card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.card_surface));
            card.setStrokeColor(color & 0x25FFFFFF | 0x25000000);
            card.setStrokeWidth(dpToPx(1));

            // Content
            LinearLayout content = new LinearLayout(requireContext());
            content.setOrientation(LinearLayout.VERTICAL);
            int pad = dpToPx(16);
            content.setPadding(pad, pad, pad, pad);

            // Top row: color dot + name + percentage badge
            LinearLayout topRow = new LinearLayout(requireContext());
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(android.view.Gravity.CENTER_VERTICAL);

            // Color dot
            View dot = new View(requireContext());
            LinearLayout.LayoutParams dotP = new LinearLayout.LayoutParams(dpToPx(10), dpToPx(10));
            dotP.rightMargin = dpToPx(8);
            dot.setLayoutParams(dotP);
            dot.setBackgroundColor(color);
            setRoundBackground(dot, color, dpToPx(5));

            // Category name
            TextView tvName = new TextView(requireContext());
            LinearLayout.LayoutParams nameP = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            tvName.setLayoutParams(nameP);
            tvName.setText(category);
            tvName.setTextSize(14f);
            tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.onSurface));
            tvName.setTypeface(null, android.graphics.Typeface.BOLD);

            // Percentage pill
            TextView tvPercent = new TextView(requireContext());
            tvPercent.setText(percent + "%");
            tvPercent.setTextSize(12f);
            tvPercent.setTextColor(color);
            tvPercent.setTypeface(null, android.graphics.Typeface.BOLD);
            tvPercent.setBackground(createRoundedBg(color & 0x1AFFFFFF | 0x1A000000, dpToPx(8)));
            tvPercent.setPadding(dpToPx(8), dpToPx(2), dpToPx(8), dpToPx(2));

            topRow.addView(dot);
            topRow.addView(tvName);
            topRow.addView(tvPercent);

            // Amount
            TextView tvAmt = new TextView(requireContext());
            LinearLayout.LayoutParams amtP = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            amtP.topMargin = dpToPx(4);
            tvAmt.setLayoutParams(amtP);
            tvAmt.setText("₨ " + currencyFormat.format(amount));
            tvAmt.setTextSize(13f);
            tvAmt.setTextColor(ContextCompat.getColor(requireContext(), R.color.secondary));

            // Animated progress bar
            LinearProgressIndicator bar = new LinearProgressIndicator(requireContext());
            LinearLayout.LayoutParams barP = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            barP.topMargin = dpToPx(10);
            bar.setLayoutParams(barP);
            bar.setIndicatorColor(color);
            bar.setTrackColor(ContextCompat.getColor(requireContext(), R.color.divider_color));
            bar.setTrackCornerRadius(dpToPx(4));
            bar.setTrackThickness(dpToPx(8));
            bar.setProgress(0);

            content.addView(topRow);
            content.addView(tvAmt);
            content.addView(bar);
            card.addView(content);
            llCategoryContainer.addView(card);

            // Animate bar after short delay
            bar.post(() -> animateProgress(bar, percent));
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────────

    private void animateProgress(LinearProgressIndicator indicator, int targetProgress) {
        ValueAnimator anim = ValueAnimator.ofInt(0, targetProgress);
        anim.setDuration(700);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.addUpdateListener(a -> indicator.setProgress((int) a.getAnimatedValue()));
        anim.start();
    }

    private int dpToPx(int dp) {
        float density = requireContext().getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    private void setRoundBackground(View v, int color, int radius) {
        android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
        gd.setColor(color);
        gd.setCornerRadius(radius);
        v.setBackground(gd);
    }

    private android.graphics.drawable.GradientDrawable createRoundedBg(int color, int radius) {
        android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
        gd.setColor(color);
        gd.setCornerRadius(radius);
        return gd;
    }
}
