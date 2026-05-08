package com.bank.izbank.MainScreen;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bank.izbank.R;
import com.bank.izbank.Sign.SignIn;
import com.bank.izbank.UserInfo.BankAccount;
import com.parse.ParseObject;
import com.parse.ParseQuery;

import java.util.Date;

public class RequestMoneyActivity extends AppCompatActivity {

    private EditText edtPayerUpiId, edtAmount, edtNote;
    private Button  btnSendRequest;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_request_money);

        edtPayerUpiId  = findViewById(R.id.edt_payer_upi_id);
        edtAmount      = findViewById(R.id.edt_request_amount);
        edtNote        = findViewById(R.id.edt_request_note);
        btnSendRequest = findViewById(R.id.btn_send_request);

        ImageButton btnBack = findViewById(R.id.btn_back_request);
        btnBack.setOnClickListener(v -> finish());

        btnSendRequest.setOnClickListener(v -> validateAndSend());
    }

    // ─── Validation ─────────────────────────────────────────────────────────

    private void validateAndSend() {
        String payerUpi = edtPayerUpiId.getText().toString().trim().toLowerCase();
        String amtStr   = edtAmount.getText().toString().trim();
        String note     = edtNote.getText().toString().trim();

        if (payerUpi.isEmpty()) {
            edtPayerUpiId.setError("Please enter a UPI ID");
            return;
        }
        if (!payerUpi.contains("@")) {
            edtPayerUpiId.setError("Invalid UPI ID format");
            return;
        }
        if (amtStr.isEmpty()) {
            edtAmount.setError("Please enter an amount");
            return;
        }

        int amount;
        try {
            amount = Integer.parseInt(amtStr);
        } catch (NumberFormatException e) {
            edtAmount.setError("Numbers only");
            return;
        }
        if (amount <= 0) {
            edtAmount.setError("Amount must be greater than 0");
            return;
        }

        // Find my UPI ID
        if (SignIn.mainUser == null || SignIn.mainUser.getBankAccounts().isEmpty()) {
            Toast.makeText(this, "Please add a bank account first", Toast.LENGTH_SHORT).show();
            return;
        }

        // Use UPI ID from first eligible account
        BankAccount myAccount = null;
        for (BankAccount ba : SignIn.mainUser.getBankAccounts()) {
            if (ba.getUpiId() != null && !ba.getUpiId().isEmpty()) {
                myAccount = ba;
                break;
            }
        }
        if (myAccount == null) {
            Toast.makeText(this, "No UPI ID found on your account", Toast.LENGTH_SHORT).show();
            return;
        }

        final String myUpiId = myAccount.getUpiId();
        if (payerUpi.equals(myUpiId)) {
            Toast.makeText(this, "You cannot send a request to yourself", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSendRequest.setEnabled(false);
        btnSendRequest.setText("Sending...");
        verifyPayerAndSend(payerUpi, myUpiId, amount, note);
    }

    // ─── Step 1: Verify payer exists ─────────────────────────────────────

    private void verifyPayerAndSend(String payerUpi, String myUpiId, int amount, String note) {
        ParseQuery<ParseObject> q = ParseQuery.getQuery("BankAccount");
        q.whereEqualTo("upiId", payerUpi);
        q.getFirstInBackground((payerAccObj, e) -> {
            if (e != null || payerAccObj == null) {
                runOnUiThread(() -> {
                    Toast.makeText(this, "UPI ID not found: " + payerUpi, Toast.LENGTH_LONG).show();
                    resetButton();
                });
                return;
            }
            String payerUserId = payerAccObj.getString("userId");
            saveRequest(myUpiId, payerUpi, payerUserId, amount, note);
        });
    }

    // ─── Step 2: Save MoneyRequest to Parse ────────────────────────────

    private void saveRequest(String myUpiId, String payerUpi, String payerUserId, int amount, String note) {
        String myUserId   = SignIn.mainUser.getId();
        String myUserName = SignIn.mainUser.getName();

        ParseObject req = new ParseObject("MoneyRequest");
        req.put("fromUserId",   myUserId);
        req.put("fromUserName", myUserName);
        req.put("fromUpiId",    myUpiId);
        req.put("toUserId",     payerUserId);
        req.put("toUpiId",      payerUpi);
        req.put("amount",       amount);
        req.put("status",       "pending");
        req.put("note",         note);
        req.put("date",         new Date());

        req.saveInBackground(e -> runOnUiThread(() -> {
            if (e == null) {
                Toast.makeText(this,
                        "₹" + amount + " request sent to " + payerUpi + " ✔",
                        Toast.LENGTH_LONG).show();
                finish();
            } else {
                Toast.makeText(this, "Failed to send request: " + e.getMessage(), Toast.LENGTH_LONG).show();
                resetButton();
            }
        }));
    }

    private void resetButton() {
        btnSendRequest.setEnabled(true);
        btnSendRequest.setText("Send Request");
    }
}