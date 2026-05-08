package com.bank.izbank.Adapters;

import android.app.Activity;
import android.content.DialogInterface;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bank.izbank.R;
import com.bank.izbank.Sign.SignIn;
import com.bank.izbank.UserInfo.BankAccount;
import com.bank.izbank.UserInfo.CreditCard;
import com.bank.izbank.UserInfo.History;
import com.google.android.material.button.MaterialButton;
import com.parse.FindCallback;
import com.parse.ParseException;
import com.parse.ParseObject;
import com.parse.ParseQuery;
import com.parse.SaveCallback;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import static com.bank.izbank.Sign.SignIn.mainUser;
import static com.parse.Parse.getApplicationContext;

public class MyCreditCardAdapter extends RecyclerView.Adapter<MyCreditCardAdapter.ViewHolder> {
    ArrayList<BankAccount> MyBankAccounts;
    ArrayList<CreditCard> MyCreditCards;
    Activity context;
    RecyclerView recyclerViewbankaccount;

    public MyCreditCardAdapter(ArrayList<CreditCard> myCreditCardData, Activity activity, ArrayList<BankAccount> MyBankAccounts, RecyclerView recyclerViewbankaccount) {
        this.MyCreditCards = myCreditCardData;
        this.context = activity;
        this.MyBankAccounts = MyBankAccounts;
        this.recyclerViewbankaccount = recyclerViewbankaccount;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.credit_car_cardview, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final CreditCard creditCard = MyCreditCards.get(position);

        String rawNo = creditCard.getCreditCardNo();
        if (rawNo != null && rawNo.length() == 16) {
            String formatted = rawNo.substring(0, 4) + " " + rawNo.substring(4, 8) + " "
                    + rawNo.substring(8, 12) + " " + rawNo.substring(12, 16);
            holder.textCreditCardNo.setText(formatted);
        } else {
            holder.textCreditCardNo.setText(rawNo);
        }

        holder.textCreditCardLimit.setText("₹" + creditCard.getLimit());

        if (mainUser != null) {
            holder.textCardHolderName.setText(mainUser.getName().toUpperCase());
        }

        holder.itemView.setOnClickListener(v -> showCardDetailDialog(creditCard, position, holder));
    }

    private void showCardDetailDialog(CreditCard creditCard, int position, ViewHolder holder) {
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_credit_card_details, null);

        TextView tvCardNo     = dialogView.findViewById(R.id.detail_credit_card_no);
        TextView tvHolder     = dialogView.findViewById(R.id.detail_credit_card_holder);
        TextView tvLimit      = dialogView.findViewById(R.id.detail_credit_card_limit);
        MaterialButton btnPay   = dialogView.findViewById(R.id.btn_pay_credit_card);
        MaterialButton btnClose = dialogView.findViewById(R.id.btn_close_credit_details);

        tvCardNo.setText(creditCard.getCreditCardNo());
        tvHolder.setText(mainUser != null ? mainUser.getName().toUpperCase() : "CARD HOLDER");
        tvLimit.setText("₹" + creditCard.getLimit());

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(dialogView)
                .create();
        if (dialog.getWindow() != null)
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));

        btnClose.setOnClickListener(v -> dialog.dismiss());
        btnPay.setOnClickListener(v -> {
            dialog.dismiss();
            showPayDialog(creditCard, position, holder);
        });

        dialog.show();
    }

    private void showPayDialog(CreditCard creditCard, int position, ViewHolder holder) {
        if (MyBankAccounts == null || MyBankAccounts.isEmpty()) {
            new AlertDialog.Builder(context)
                    .setTitle("No Bank Account")
                    .setMessage("Please add a bank account before paying credit card debt.")
                    .setPositiveButton("OK", null)
                    .create().show();
            return;
        }

        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_credit_card_pay, null);

        EditText amountInput   = dialogView.findViewById(R.id.pay_amount_input);
        RecyclerView rvAccounts = dialogView.findViewById(R.id.rv_bank_accounts_pay);
        MaterialButton btnConfirm = dialogView.findViewById(R.id.btn_confirm_pay);
        MaterialButton btnCancel  = dialogView.findViewById(R.id.btn_cancel_pay);

        // Bank account selector
        final int[] selectedIndex = {0};
        PayAccountAdapter accountAdapter = new PayAccountAdapter(MyBankAccounts, selectedIndex);
        rvAccounts.setLayoutManager(new LinearLayoutManager(context));
        rvAccounts.setAdapter(accountAdapter);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(dialogView)
                .create();
        if (dialog.getWindow() != null)
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnConfirm.setOnClickListener(v -> {
            String amtStr = amountInput.getText().toString().trim();
            if (amtStr.isEmpty()) {
                amountInput.setError("Enter amount");
                return;
            }
            try {
                int payAmount = Integer.parseInt(amtStr);
                if (payAmount <= 0) {
                    amountInput.setError("Enter valid amount");
                    return;
                }
                int idx = selectedIndex[0];
                MyCreditCards.get(position).setLimit(creditCard.getLimit() + payAmount);
                holder.textCreditCardLimit.setText("₹" + creditCard.getLimit());
                MyBankAccounts.get(idx).setCash(MyBankAccounts.get(idx).getCash() - payAmount);
                updateBankAccount(MyBankAccounts.get(idx));
                updateCreditCards(MyCreditCards.get(position));
                MyBankAccountAdapter myBankAccountAdapter = new MyBankAccountAdapter(MyBankAccounts, context);
                recyclerViewbankaccount.setAdapter(myBankAccountAdapter);
                History hs = new History(mainUser.getId(), "Credit Card Paid: ₹" + payAmount, getDate());
                mainUser.getHistory().push(hs);
                historyToDatabase(hs);
                Toast.makeText(context, "₹" + payAmount + " paid successfully!", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            } catch (NumberFormatException e) {
                amountInput.setError("Invalid amount");
            }
        });

        dialog.show();
    }

    // Simple inline adapter for bank account selection in pay dialog
    private static class PayAccountAdapter extends RecyclerView.Adapter<PayAccountAdapter.VH> {
        ArrayList<BankAccount> accounts;
        int[] selectedIndex;

        PayAccountAdapter(ArrayList<BankAccount> accounts, int[] selectedIndex) {
            this.accounts = accounts;
            this.selectedIndex = selectedIndex;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(android.R.layout.simple_list_item_single_choice, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            BankAccount acc = accounts.get(position);
            holder.text.setText(acc.getAccountno() + "  •  ₹" + acc.getCash());
            holder.text.setChecked(position == selectedIndex[0]);
            holder.text.setOnClickListener(v -> {
                selectedIndex[0] = position;
                notifyDataSetChanged();
            });
        }

        @Override
        public int getItemCount() { return accounts.size(); }

        static class VH extends RecyclerView.ViewHolder {
            android.widget.CheckedTextView text;
            VH(View v) {
                super(v);
                text = v.findViewById(android.R.id.text1);
            }
        }
    }

    @Override
    public int getItemCount() { return MyCreditCards.size(); }

    public void accountsToDatabase(BankAccount bankAc) {
        ParseObject object = new ParseObject("BankAccount");
        object.put("accountNo", bankAc.getAccountno());
        object.put("userId", mainUser.getId());
        object.put("cash", String.valueOf(bankAc.getCash()));
        object.saveInBackground(e -> {
            if (e != null) Toast.makeText(getApplicationContext(), e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
        });
    }

    public void cardsToDatabase(CreditCard card) {
        ParseObject object = new ParseObject("CreditCard");
        object.put("creditCardNo", card.getCreditCardNo());
        object.put("userId", mainUser.getId());
        object.put("limit", String.valueOf(card.getLimit()));
        object.saveInBackground(e -> {
            if (e != null) Toast.makeText(getApplicationContext(), e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
        });
    }

    public void updateCreditCards(CreditCard card) {
        ParseQuery<ParseObject> query = ParseQuery.getQuery("CreditCard");
        query.whereEqualTo("creditCardNo", card.getCreditCardNo());
        query.findInBackground((objects, e) -> {
            if (e == null && objects != null && objects.size() > 0)
                for (ParseObject object : objects) { object.deleteInBackground(); cardsToDatabase(card); }
        });
    }

    public void updateBankAccount(BankAccount bankac) {
        ParseQuery<ParseObject> query = ParseQuery.getQuery("BankAccount");
        query.whereEqualTo("accountNo", bankac.getAccountno());
        query.findInBackground((objects, e) -> {
            if (e == null && objects != null && objects.size() > 0)
                for (ParseObject object : objects) { object.deleteInBackground(); accountsToDatabase(bankac); }
        });
    }

    public void historyToDatabase(History history) {
        ParseObject object = new ParseObject("History");
        object.put("process", history.getProcess());
        object.put("userId", mainUser.getId());
        object.put("date", history.getDateDate());
        object.saveInBackground(e -> {
            if (e != null) Toast.makeText(getApplicationContext(), e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
        });
    }

    public Date getDate() { return Calendar.getInstance().getTime(); }

    public class ViewHolder extends RecyclerView.ViewHolder {
        TextView textCreditCardLimit, textCreditCardNo, textCardHolderName;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            textCreditCardLimit = itemView.findViewById(R.id.text_view_credit_card_limit);
            textCreditCardNo    = itemView.findViewById(R.id.text_view_credit_card_no);
            textCardHolderName  = itemView.findViewById(R.id.text_view_card_holder_name);
        }
    }
}