package com.bank.izbank.Adapters;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.bank.izbank.R;
import com.bank.izbank.UserInfo.BankAccount;
import com.bank.izbank.UserInfo.History;
import com.google.android.material.button.MaterialButton;
import com.parse.ParseObject;
import com.parse.ParseQuery;

import java.util.ArrayList;
import java.util.Calendar;

import static com.bank.izbank.Sign.SignIn.mainUser;

public class MyBankAccountAdapter extends RecyclerView.Adapter<MyBankAccountAdapter.ViewHolder> {

    ArrayList<BankAccount> MyBankAccounts;
    Activity context;

    public MyBankAccountAdapter(ArrayList<BankAccount> myMovieData, Activity activity) {
        this.MyBankAccounts = myMovieData;
        this.context = activity;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.bank_account_cardview, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final BankAccount account = MyBankAccounts.get(position);

        holder.textviewmoney.setText("₹" + String.format("%,d", account.getCash()));
        holder.textviewbankno.setText(account.getAccountno());
        holder.textviewtype.setText(account.getAccountTypeName());
        holder.textviewupi.setText(account.getUpiId());

        // Card click → Account detail popup
        holder.itemView.setOnClickListener(v -> showAccountDetailsDialog(account));

        // Delete button
        holder.btnDelete.setOnClickListener(v -> confirmDelete(account, position));
    }

    // ── Account Detail Dialog ─────────────────────────────────────────────────

    private void showAccountDetailsDialog(BankAccount account) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_account_details, null);
        builder.setView(dialogView);

        TextView typeTv     = dialogView.findViewById(R.id.detail_account_type);
        TextView noTv       = dialogView.findViewById(R.id.detail_account_number);
        TextView upiTv      = dialogView.findViewById(R.id.detail_upi_id);
        TextView balanceTv  = dialogView.findViewById(R.id.detail_balance);
        TextView minBalTv   = dialogView.findViewById(R.id.detail_min_balance);
        ImageView copyNoBtn = dialogView.findViewById(R.id.btn_copy_acc_no);
        ImageView copyUpiBtn= dialogView.findViewById(R.id.btn_copy_upi_id);
        MaterialButton closeBtn = dialogView.findViewById(R.id.btn_close_details);

        // Pin button (if exists in layout)
        MaterialButton pinBtn = dialogView.findViewById(R.id.btn_set_pin);

        typeTv.setText(account.getAccountTypeName());
        noTv.setText(account.getAccountno());
        upiTv.setText(account.getUpiId());
        balanceTv.setText("₹" + String.format("%,d", account.getCash()));
        if (minBalTv != null)
            minBalTv.setText("Min Balance: ₹" + String.format("%,d", account.getMinBalance()));

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null)
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        copyNoBtn.setOnClickListener(v -> copyToClipboard("Account Number", account.getAccountno()));
        copyUpiBtn.setOnClickListener(v -> copyToClipboard("UPI ID", account.getUpiId()));
        closeBtn.setOnClickListener(v -> dialog.dismiss());

        if (pinBtn != null) {
            pinBtn.setText(account.hasPin() ? "Change UPI PIN" : "Set UPI PIN");
            pinBtn.setOnClickListener(v -> {
                dialog.dismiss();
                showSetPinDialog(account);
            });
        }

        dialog.show();
    }

    // ── UPI PIN Dialog ────────────────────────────────────────────────────────

    public static void showSetPinDialog(Activity context, BankAccount account) {
        new MyBankAccountAdapter(null, context).showSetPinDialog(account);
    }

    private void showSetPinDialog(BankAccount account) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View v = LayoutInflater.from(context).inflate(R.layout.dialog_set_upi_pin, null);
        builder.setView(v);

        EditText etPin     = v.findViewById(R.id.et_upi_pin);
        EditText etConfirm = v.findViewById(R.id.et_upi_pin_confirm);
        MaterialButton btnSet    = v.findViewById(R.id.btn_set_pin_confirm);
        MaterialButton btnCancel = v.findViewById(R.id.btn_set_pin_cancel);

        // If existing PIN, show old PIN field too
        EditText etOld = v.findViewById(R.id.et_upi_pin_old);
        if (etOld != null) {
            etOld.setVisibility(account.hasPin() ? View.VISIBLE : View.GONE);
        }

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null)
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        if (btnCancel != null) btnCancel.setOnClickListener(cv -> dialog.dismiss());

        btnSet.setOnClickListener(cv -> {
            String pin     = etPin.getText().toString().trim();
            String confirm = etConfirm.getText().toString().trim();

            // Validate old PIN if changing
            if (account.hasPin() && etOld != null && etOld.getVisibility() == View.VISIBLE) {
                String oldPin = etOld.getText().toString().trim();
                if (!account.verifyPin(oldPin)) {
                    etOld.setError("Incorrect current PIN");
                    return;
                }
            }

            if (pin.length() != 4) { etPin.setError("PIN must be 4 digits"); return; }
            if (!pin.equals(confirm)) { etConfirm.setError("PINs don't match"); return; }

            // Save PIN to DB and local
            account.setUpiPin(pin);
            ParseQuery<ParseObject> q = ParseQuery.getQuery("BankAccount");
            q.whereEqualTo("accountNo", account.getAccountno());
            q.getFirstInBackground((obj, e) -> {
                if (e == null && obj != null) {
                    obj.put("upiPin", pin);
                    obj.saveInBackground(e1 -> {
                        context.runOnUiThread(() -> {
                            if (e1 == null)
                                Toast.makeText(context, "UPI PIN set successfully!", Toast.LENGTH_SHORT).show();
                            else
                                Toast.makeText(context, "Failed to save PIN", Toast.LENGTH_SHORT).show();
                        });
                    });
                }
            });
            dialog.dismiss();
        });

        dialog.show();
    }

    // ── Verify PIN before payment ─────────────────────────────────────────────

    public interface OnPinVerifiedListener { void onVerified(); }

    public static void verifyPinBeforePayment(Activity context, BankAccount account,
                                              OnPinVerifiedListener listener) {
        if (!account.hasPin()) {
            // No PIN set — ask to set one first
            new AlertDialog.Builder(context)
                    .setTitle("UPI PIN not set")
                    .setMessage("Please set a UPI PIN before making payments.")
                    .setPositiveButton("Set PIN", (d, w) ->
                            new MyBankAccountAdapter(null, context).showSetPinDialog(account))
                    .setNegativeButton("Cancel", null)
                    .show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View v = LayoutInflater.from(context).inflate(R.layout.dialog_enter_upi_pin, null);
        builder.setView(v);

        EditText etPin = v.findViewById(R.id.et_enter_pin);
        MaterialButton btnOk     = v.findViewById(R.id.btn_enter_pin_ok);
        MaterialButton btnCancel = v.findViewById(R.id.btn_enter_pin_cancel);
        TextView txtAccName = v.findViewById(R.id.txt_paying_from);
        if (txtAccName != null)
            txtAccName.setText("Paying from: " + account.getAccountno());

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null)
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        if (btnCancel != null) btnCancel.setOnClickListener(cv -> dialog.dismiss());

        btnOk.setOnClickListener(cv -> {
            String entered = etPin.getText().toString().trim();
            if (account.verifyPin(entered)) {
                dialog.dismiss();
                listener.onVerified();
            } else {
                etPin.setText("");
                etPin.setError("Incorrect PIN");
            }
        });

        dialog.show();
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    private void confirmDelete(BankAccount account, int position) {
        new AlertDialog.Builder(context)
                .setTitle("Delete Account")
                .setMessage("Delete " + account.getAccountTypeName() + "?\n\n" +
                        account.getAccountno() + "\n" + account.getUpiId())
                .setPositiveButton("Delete", (d, w) -> deleteAccount(account, position))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteAccount(BankAccount account, int position) {
        ParseQuery<ParseObject> query = ParseQuery.getQuery("BankAccount");
        query.whereEqualTo("accountNo", account.getAccountno());
        query.findInBackground((objects, e) -> {
            if (e == null && objects != null && !objects.isEmpty()) {
                objects.get(0).deleteInBackground(de -> {
                    if (de == null) {
                        MyBankAccounts.remove(position);
                        context.runOnUiThread(() -> {
                            notifyItemRemoved(position);
                            notifyItemRangeChanged(position, MyBankAccounts.size());
                        });
                        History hs = new History(mainUser.getId(),
                                "Account Deleted | " + account.getUpiId(),
                                Calendar.getInstance().getTime());
                        mainUser.getHistory().push(hs);
                        context.runOnUiThread(() ->
                                Toast.makeText(context, "Account deleted!", Toast.LENGTH_SHORT).show());
                    } else {
                        context.runOnUiThread(() ->
                                Toast.makeText(context, "Delete failed: " + de.getMessage(), Toast.LENGTH_SHORT).show());
                    }
                });
            } else {
                context.runOnUiThread(() ->
                        Toast.makeText(context, "Account not found.", Toast.LENGTH_SHORT).show());
            }
        });
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void copyToClipboard(String label, String text) {
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text));
        Toast.makeText(context, label + " copied!", Toast.LENGTH_SHORT).show();
    }

    @Override
    public int getItemCount() {
        return MyBankAccounts == null ? 0 : MyBankAccounts.size();
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        TextView textviewbankno, textviewmoney, textviewupi, textviewtype;
        ImageView btnDelete;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            textviewbankno = itemView.findViewById(R.id.text_view_bank_account_no);
            textviewmoney  = itemView.findViewById(R.id.text_view_bank_account_money);
            textviewupi    = itemView.findViewById(R.id.text_view_upi_id);
            textviewtype   = itemView.findViewById(R.id.text_view_bank_account_type);
            btnDelete      = itemView.findViewById(R.id.btn_delete_account);
        }
    }
}