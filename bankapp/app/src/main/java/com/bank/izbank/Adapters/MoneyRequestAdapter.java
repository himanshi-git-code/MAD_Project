package com.bank.izbank.Adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bank.izbank.R;
import com.bank.izbank.UserInfo.MoneyRequest;

import java.util.ArrayList;

public class MoneyRequestAdapter extends RecyclerView.Adapter<MoneyRequestAdapter.ViewHolder> {

    public interface OnActionListener {
        void onAccept(MoneyRequest request, int position);
        void onDecline(MoneyRequest request, int position);
    }

    // isSentMode = true  → humne bheja (sent tab) – no action buttons
    // isSentMode = false → humko aayi  (received tab) – accept/decline
    private final boolean isSentMode;
    private final ArrayList<MoneyRequest> list;
    private final OnActionListener listener;
    private final Context context;

    public MoneyRequestAdapter(ArrayList<MoneyRequest> list, boolean isSentMode,
                               OnActionListener listener, Context context) {
        this.list       = list;
        this.isSentMode = isSentMode;
        this.listener   = listener;
        this.context    = context;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_money_request, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        MoneyRequest req = list.get(position);

        // Title line differs by mode
        if (isSentMode) {
            // "Bheja → example@izbank"
            h.txtTitle.setText("Sent to → " + req.getToUpiId());
        } else {
            // "aayi ← Rahul (rahul@izbank)"
            h.txtTitle.setText(req.getFromUserName() + " (" + req.getFromUpiId() + ")");
        }

        h.txtAmount.setText("₹" + req.getAmount());
        h.txtDate.setText(req.getDateString());

        // Bank account (fromUpiId show karo)
        String fromUpi = req.getFromUpiId();
        if (fromUpi != null && !fromUpi.isEmpty()) {
            h.txtBankAccount.setText(fromUpi);
        } else {
            h.txtBankAccount.setText("N/A");
        }

        String note = req.getNote();
        if (note != null && !note.isEmpty()) {
            h.txtNote.setVisibility(View.VISIBLE);
            h.txtNote.setText("\"" + note + "\"");
        } else {
            h.txtNote.setVisibility(View.GONE);
        }

        // Status badge
        String status = req.getStatus();
        h.txtStatus.setText(statusLabel(status));
        h.txtStatus.setTextColor(statusColor(status));

        // Action buttons only for received + pending
        if (!isSentMode && "pending".equals(status)) {
            h.btnAccept.setVisibility(View.VISIBLE);
            h.btnDecline.setVisibility(View.VISIBLE);
            h.btnAccept.setOnClickListener(v -> listener.onAccept(req, h.getAdapterPosition()));
            h.btnDecline.setOnClickListener(v -> listener.onDecline(req, h.getAdapterPosition()));
        } else {
            h.btnAccept.setVisibility(View.GONE);
            h.btnDecline.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() { return list.size(); }

    // ─── Helpers ────────────────────────────────────────────────────────────

    private String statusLabel(String s) {
        switch (s) {
            case "accepted": return "✔ Accepted";
            case "declined": return "✘ Declined";
            default:         return "⏳ Pending";
        }
    }

    private int statusColor(String s) {
        switch (s) {
            case "accepted": return 0xFF34C759; // green
            case "declined": return 0xFFFF3B30; // red
            default:         return 0xFFFF9500; // orange
        }
    }

    // ─── ViewHolder ─────────────────────────────────────────────────────────

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView txtTitle, txtAmount, txtDate, txtNote, txtStatus, txtBankAccount;
        Button   btnAccept, btnDecline;

        ViewHolder(@NonNull View v) {
            super(v);
            txtTitle       = v.findViewById(R.id.txt_req_title);
            txtAmount      = v.findViewById(R.id.txt_req_amount);
            txtDate        = v.findViewById(R.id.txt_req_date);
            txtNote        = v.findViewById(R.id.txt_req_note);
            txtStatus      = v.findViewById(R.id.txt_req_status);
            txtBankAccount = v.findViewById(R.id.txt_req_bank_account);
            btnAccept      = v.findViewById(R.id.btn_req_accept);
            btnDecline     = v.findViewById(R.id.btn_req_decline);
        }
    }
}