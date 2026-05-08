package com.bank.izbank.Adapters;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bank.izbank.R;
import com.bank.izbank.UserInfo.History;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.PostHolder> {
    private Context context;
    private ArrayList<History> historyArrayList;
    private Activity activity;

    public class PostHolder extends RecyclerView.ViewHolder {
        private Context context;
        private TextView textViewDate, textViewProcess;
        private ImageView imageViewHistory, imageViewCopy;

        public PostHolder(@NonNull @NotNull View itemView, Context context) {
            super(itemView);
            this.context = context;
            textViewDate     = itemView.findViewById(R.id.text_view_history_date);
            textViewProcess  = itemView.findViewById(R.id.text_view_history_process);
            imageViewHistory = itemView.findViewById(R.id.image_view_history);
            imageViewCopy    = itemView.findViewById(R.id.image_view_copy_upi);
        }
    }

    public HistoryAdapter(ArrayList<History> history, Activity activity, Context context) {
        this.historyArrayList = history;
        this.activity = activity;
        this.context = context;
    }

    @NonNull
    @NotNull
    @Override
    public HistoryAdapter.PostHolder onCreateViewHolder(@NonNull @NotNull ViewGroup parent, int viewType) {
        LayoutInflater layoutInflater = LayoutInflater.from(parent.getContext());
        View view = layoutInflater.inflate(R.layout.history_card_view, parent, false);
        return new HistoryAdapter.PostHolder(view, context);
    }

    @Override
    public void onBindViewHolder(@NonNull @NotNull PostHolder holder, int position) {
        History item = historyArrayList.get(position);
        holder.textViewProcess.setText(item.getProcess());
        holder.textViewDate.setText(item.getDateString());

        // UPI ID extract karo process string se
        String upiId = extractUpiId(item.getProcess());

        if (upiId != null && holder.imageViewCopy != null) {
            holder.imageViewCopy.setVisibility(View.VISIBLE);
            holder.imageViewCopy.setOnClickListener(v -> {
                ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("UPI ID", upiId);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(clip);
                    Toast.makeText(context, "Copied: " + upiId, Toast.LENGTH_SHORT).show();
                }
            });
        } else if (holder.imageViewCopy != null) {
            holder.imageViewCopy.setVisibility(View.GONE);
        }
    }

    // UPI ID pattern: kuch@kuch extract karo
    private String extractUpiId(String process) {
        if (process == null) return null;
        Pattern pattern = Pattern.compile("[a-zA-Z0-9._-]+@[a-zA-Z0-9]+");
        Matcher matcher = pattern.matcher(process);
        if (matcher.find()) return matcher.group();
        return null;
    }

    @Override
    public int getItemCount() {
        return historyArrayList.size();
    }
}