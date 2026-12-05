package com.example.personalexpensetrackerapp.adapter;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalexpensetrackerapp.R;
import com.example.personalexpensetrackerapp.model.Transaction;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder> {

    public interface OnTransactionActionListener {
        void onEdit(Transaction transaction);
        void onDelete(Transaction transaction);
    }

    private final List<Transaction> transactionList = new ArrayList<>();
    private final OnTransactionActionListener actionListener;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.getDefault());

    public TransactionAdapter(OnTransactionActionListener actionListener) {
        this.actionListener = actionListener;
        currencyFormat.setMinimumFractionDigits(2);
        currencyFormat.setMaximumFractionDigits(2);
    }

    public void setTransactions(List<Transaction> transactions) {
        this.transactionList.clear();
        if (transactions != null) this.transactionList.addAll(transactions);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TransactionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaction, parent, false);
        return new TransactionViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull TransactionViewHolder h, int position) {
        h.bind(transactionList.get(position));
    }

    @Override
    public int getItemCount() { return transactionList.size(); }

    class TransactionViewHolder extends RecyclerView.ViewHolder {
        final FrameLayout flIconContainer;
        final ImageView   ivTypeIcon;
        final TextView    tvTitle, tvCategory, tvDate, tvNote, tvAmount;
        final ImageButton btnEdit, btnDelete;

        TransactionViewHolder(@NonNull View v) {
            super(v);
            flIconContainer = v.findViewById(R.id.flIconContainer);
            ivTypeIcon      = v.findViewById(R.id.ivTypeIcon);
            tvTitle         = v.findViewById(R.id.tvTitle);
            tvCategory      = v.findViewById(R.id.tvCategory);
            tvDate          = v.findViewById(R.id.tvDate);
            tvNote          = v.findViewById(R.id.tvNote);
            tvAmount        = v.findViewById(R.id.tvAmount);
            btnEdit         = v.findViewById(R.id.btnEdit);
            btnDelete       = v.findViewById(R.id.btnDelete);
        }

        void bind(Transaction tx) {
            boolean isIncome = "INCOME".equalsIgnoreCase(tx.getType());
            android.content.Context ctx = itemView.getContext();

            // Icon & category colors from dynamic theme resources
            int iconColor = ContextCompat.getColor(ctx, isIncome ? R.color.income_green : R.color.expense_red);
            int bubbleBg  = ContextCompat.getColor(ctx, isIncome ? R.color.income_bg : R.color.expense_bg);
            int catBg     = bubbleBg;

            GradientDrawable bubble = new GradientDrawable();
            bubble.setShape(GradientDrawable.OVAL);
            bubble.setColor(bubbleBg);
            flIconContainer.setBackground(bubble);

            ivTypeIcon.setImageResource(isIncome ? R.drawable.ic_arrow_upward : R.drawable.ic_arrow_downward);
            ivTypeIcon.setColorFilter(iconColor);

            // Texts
            tvTitle.setText(tx.getTitle());
            tvDate.setText(dateFormat.format(new Date(tx.getDate())));

            // Category badge background
            GradientDrawable catBadge = new GradientDrawable();
            catBadge.setColor(catBg);
            catBadge.setCornerRadius(20f);
            tvCategory.setBackground(catBadge);
            tvCategory.setText(tx.getCategory());
            tvCategory.setTextColor(iconColor);

            // Note
            if (!TextUtils.isEmpty(tx.getNote())) {
                tvNote.setText(tx.getNote());
                tvNote.setVisibility(View.VISIBLE);
            } else {
                tvNote.setVisibility(View.GONE);
            }

            // Amount with currency symbol
            String prefix = isIncome ? "+ ₨ " : "- ₨ ";
            tvAmount.setText(prefix + currencyFormat.format(tx.getAmount()));
            tvAmount.setTextColor(iconColor);

            btnEdit.setOnClickListener(v -> { if (actionListener != null) actionListener.onEdit(tx); });
            btnDelete.setOnClickListener(v -> { if (actionListener != null) actionListener.onDelete(tx); });
        }
    }
}
