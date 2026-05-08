package com.bank.izbank.MainScreen;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bank.izbank.Adapters.HistoryAdapter;
import com.bank.izbank.Adapters.MoneyRequestAdapter;
import com.bank.izbank.R;
import com.bank.izbank.Sign.SignIn;
import com.bank.izbank.UserInfo.BankAccount;
import com.bank.izbank.UserInfo.History;
import com.bank.izbank.UserInfo.MoneyRequest;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.HybridBinarizer;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;
import com.parse.ParseObject;
import com.parse.ParseQuery;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.Stack;

public class UPIFragment extends Fragment {

    // ─── Payment section ─────────────────────────────────────────────────────
    private RecyclerView recyclerViewRecent;
    private HistoryAdapter historyAdapter;
    private TextView txtViewAll;

    // ─── Request Inbox section ────────────────────────────────────────────────
    private RecyclerView recyclerSent, recyclerReceived;
    private MoneyRequestAdapter sentAdapter, receivedAdapter;
    private ArrayList<MoneyRequest> sentList     = new ArrayList<>();
    private ArrayList<MoneyRequest> receivedList = new ArrayList<>();

    // Tab views
    private TextView tabSent, tabReceived;
    private LinearLayout sectionSent, sectionReceived;

    private ActivityResultLauncher<String> galleryLauncher;

    // ─── onCreateView ─────────────────────────────────────────────────────────

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> { if (uri != null) decodeQRFromUri(uri); });
        return inflater.inflate(R.layout.fragment_upi, container, false);
    }

    // ─── onViewCreated ────────────────────────────────────────────────────────

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // ── Payment cards ──
        view.findViewById(R.id.card_scan_qr).setOnClickListener(v -> startScanning());
        view.findViewById(R.id.card_gallery_qr).setOnClickListener(v -> galleryLauncher.launch("image/*"));

        view.findViewById(R.id.card_my_qr).setOnClickListener(v ->
                startActivity(new Intent(getActivity(), MyQRCodeActivity.class)));

        view.findViewById(R.id.card_pay_upi_id).setOnClickListener(v ->
                startActivity(new Intent(getActivity(), PayToUpiActivity.class)));

        // ── NEW: Request Money card ──
        view.findViewById(R.id.card_request_money).setOnClickListener(v ->
                startActivity(new Intent(getActivity(), RequestMoneyActivity.class)));

        // ── Recent UPI history ──
        txtViewAll = view.findViewById(R.id.txt_view_all_upi);
        txtViewAll.setOnClickListener(v ->
                startActivity(new Intent(getActivity(), UPIHistoryActivity.class)));

        recyclerViewRecent = view.findViewById(R.id.recycler_upi_recent);
        recyclerViewRecent.setLayoutManager(new LinearLayoutManager(getContext()));

        // ── Request Inbox ──
        tabSent     = view.findViewById(R.id.tab_sent);
        tabReceived = view.findViewById(R.id.tab_received);
        sectionSent     = view.findViewById(R.id.section_sent);
        sectionReceived = view.findViewById(R.id.section_received);

        recyclerSent     = view.findViewById(R.id.recycler_sent_requests);
        recyclerReceived = view.findViewById(R.id.recycler_received_requests);
        recyclerSent.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerReceived.setLayoutManager(new LinearLayoutManager(getContext()));

        // Tab switching
        tabSent.setOnClickListener(v -> showTab(true));
        tabReceived.setOnClickListener(v -> showTab(false));
        showTab(true); // default: show sent tab

        refreshHistory();
        loadMoneyRequests();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshHistory();
        loadMoneyRequests();
    }

    // ─── Tab logic ────────────────────────────────────────────────────────────

    private void showTab(boolean showSent) {
        if (showSent) {
            tabSent.setTextColor(0xFF007AFF);
            tabReceived.setTextColor(0xFF8E8E93);
            sectionSent.setVisibility(View.VISIBLE);
            sectionReceived.setVisibility(View.GONE);
        } else {
            tabReceived.setTextColor(0xFF007AFF);
            tabSent.setTextColor(0xFF8E8E93);
            sectionSent.setVisibility(View.GONE);
            sectionReceived.setVisibility(View.VISIBLE);
        }
    }

    // ─── Load requests from Parse ─────────────────────────────────────────────

    private void loadMoneyRequests() {
        if (SignIn.mainUser == null) return;
        String myId = SignIn.mainUser.getId();

        // ── Sent: requests I sent (fromUserId = me) ──
        ParseQuery<ParseObject> sentQ = ParseQuery.getQuery("MoneyRequest");
        sentQ.whereEqualTo("fromUserId", myId);
        sentQ.orderByDescending("createdAt");
        sentQ.findInBackground((objects, e) -> {
            if (e == null) {
                sentList.clear();
                for (ParseObject o : objects) sentList.add(parseToRequest(o));
                requireActivity().runOnUiThread(() -> {
                    sentAdapter = new MoneyRequestAdapter(sentList, true, null, getContext());
                    recyclerSent.setAdapter(sentAdapter);
                    updateEmptyState(view().findViewById(R.id.txt_empty_sent), sentList);
                });
            }
        });

        // ── Received: requests I received (toUserId = me) ──
        ParseQuery<ParseObject> recvQ = ParseQuery.getQuery("MoneyRequest");
        recvQ.whereEqualTo("toUserId", myId);
        recvQ.orderByDescending("createdAt");
        recvQ.findInBackground((objects, e) -> {
            if (e == null) {
                receivedList.clear();
                for (ParseObject o : objects) receivedList.add(parseToRequest(o));
                requireActivity().runOnUiThread(() -> {
                    receivedAdapter = new MoneyRequestAdapter(
                            receivedList, false, requestActionListener, getContext());
                    recyclerReceived.setAdapter(receivedAdapter);
                    updateEmptyState(view().findViewById(R.id.txt_empty_received), receivedList);
                });
            }
        });
    }

    private View view() {
        return requireView();
    }

    private void updateEmptyState(TextView emptyTxt, ArrayList<MoneyRequest> list) {
        if (emptyTxt == null) return;
        emptyTxt.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private MoneyRequest parseToRequest(ParseObject o) {
        MoneyRequest r = new MoneyRequest();
        r.setRequestId(o.getObjectId());
        r.setFromUserId(o.getString("fromUserId"));
        r.setFromUserName(o.getString("fromUserName") != null ? o.getString("fromUserName") : "");
        r.setFromUpiId(o.getString("fromUpiId") != null ? o.getString("fromUpiId") : "");
        r.setToUserId(o.getString("toUserId"));
        r.setToUpiId(o.getString("toUpiId") != null ? o.getString("toUpiId") : "");
        r.setAmount(o.getInt("amount"));
        r.setStatus(o.getString("status") != null ? o.getString("status") : "pending");
        r.setNote(o.getString("note") != null ? o.getString("note") : "");
        r.setDate(o.getDate("date") != null ? o.getDate("date") : new Date());
        return r;
    }

    // ─── Accept / Decline listener ────────────────────────────────────────────

    private final MoneyRequestAdapter.OnActionListener requestActionListener =
            new MoneyRequestAdapter.OnActionListener() {

                @Override
                public void onAccept(MoneyRequest request, int position) {
                    // Payer ka balance check karo phir transfer karo
                    processAccept(request, position);
                }

                @Override
                public void onDecline(MoneyRequest request, int position) {
                    updateRequestStatus(request, "declined", () -> {
                        receivedList.get(position).setStatus("declined");
                        receivedAdapter.notifyItemChanged(position);
                        Toast.makeText(getContext(), "Request declined", Toast.LENGTH_SHORT).show();
                    });
                }
            };

    private void processAccept(MoneyRequest request, int position) {
        // Payer = current user (toUserId = me)
        // Step 1: Check balance
        if (SignIn.mainUser == null || SignIn.mainUser.getBankAccounts().isEmpty()) {
            Toast.makeText(getContext(), "Bank account not found", Toast.LENGTH_SHORT).show();
            return;
        }

        BankAccount payerAcc = null;
        for (BankAccount ba : SignIn.mainUser.getBankAccounts()) {
            if (ba.getUpiId() != null && ba.getUpiId().equals(request.getToUpiId())) {
                payerAcc = ba;
                break;
            }
        }
        if (payerAcc == null) payerAcc = SignIn.mainUser.getBankAccounts().get(0);
        final BankAccount finalPayerAcc = payerAcc;

        if (finalPayerAcc.getCash() < request.getAmount()) {
            Toast.makeText(getContext(), "Insufficient balance", Toast.LENGTH_SHORT).show();
            return;
        }

        // Step 2: Deduct from payer
        final int amt = request.getAmount();
        ParseQuery<ParseObject> payerQ = ParseQuery.getQuery("BankAccount");
        payerQ.whereEqualTo("userId", SignIn.mainUser.getId());
        payerQ.whereEqualTo("accountNo", finalPayerAcc.getAccountno());
        payerQ.getFirstInBackground((payerObj, e) -> {
            if (e != null || payerObj == null) {
                showToast("Payer account error");
                return;
            }
            int newBal = Integer.parseInt(payerObj.getString("cash")) - amt;
            payerObj.put("cash", String.valueOf(newBal));
            payerObj.saveInBackground(e1 -> {
                if (e1 != null) { showToast("Failed to deduct balance"); return; }
                finalPayerAcc.setCash(newBal);
                // Step 3: Credit the requester
                creditRequester(request, position, amt);
            });
        });
    }

    private void creditRequester(MoneyRequest request, int position, int amt) {
        ParseQuery<ParseObject> recvQ = ParseQuery.getQuery("BankAccount");
        recvQ.whereEqualTo("upiId", request.getFromUpiId());
        recvQ.getFirstInBackground((recvObj, e) -> {
            if (e != null || recvObj == null) { showToast("Requester account not found"); return; }
            int newBal = Integer.parseInt(recvObj.getString("cash")) + amt;
            recvObj.put("cash", String.valueOf(newBal));
            recvObj.saveInBackground(e1 -> {
                if (e1 != null) { showToast("Failed to credit recipient"); return; }
                // Step 4: Log history
                logAcceptHistory(request, amt);
                // Step 5: Update request status
                updateRequestStatus(request, "accepted", () -> {
                    receivedList.get(position).setStatus("accepted");
                    requireActivity().runOnUiThread(() -> {
                        receivedAdapter.notifyItemChanged(position);
                        Toast.makeText(getContext(),
                                "₹" + amt + " " + "sent to" +request.getFromUserName() + "✔",
                                Toast.LENGTH_LONG).show();
                    });
                });
            });
        });
    }

    private void logAcceptHistory(MoneyRequest request, int amt) {
        // Payer history entry
        String payerProcess = "UPI Request Accepted - " + request.getFromUserName()
                + " (-₹" + amt + ")";
        ParseObject ph = new ParseObject("History");
        ph.put("userId",   SignIn.mainUser.getId());
        ph.put("process",  payerProcess);
        ph.put("date",     new Date());
        ph.put("isIncome", false);
        ph.saveInBackground();
        SignIn.mainUser.getHistory().push(
                new History(SignIn.mainUser.getId(), payerProcess, new Date(), false));

        // Requester history entry
        String reqProcess = "UPI Request Accepted by " + SignIn.mainUser.getName()
                + " (+₹" + amt + ")";
        ParseObject rh = new ParseObject("History");
        rh.put("userId",   request.getFromUserId());
        rh.put("process",  reqProcess);
        rh.put("date",     new Date());
        rh.put("isIncome", true);
        rh.saveInBackground();
    }

    private void updateRequestStatus(MoneyRequest request, String status, Runnable onDone) {
        ParseQuery<ParseObject> q = ParseQuery.getQuery("MoneyRequest");
        q.getInBackground(request.getRequestId(), (obj, e) -> {
            if (e != null || obj == null) { showToast("Failed to update request status"); return; }
            obj.put("status", status);
            obj.saveInBackground(e1 -> {
                if (e1 == null) requireActivity().runOnUiThread(onDone);
                else showToast("Failed to save status");
            });
        });
    }

    private void showToast(String msg) {
        if (getActivity() != null)
            getActivity().runOnUiThread(() ->
                    Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show());
    }

    // ─── UPI History ──────────────────────────────────────────────────────────

    private void refreshHistory() {
        if (SignIn.mainUser != null) {
            ArrayList<History> upiHistory = filterUPIHistory(SignIn.mainUser.getHistory());
            ArrayList<History> recentUpi  = new ArrayList<>();
            for (int i = 0; i < Math.min(upiHistory.size(), 5); i++) recentUpi.add(upiHistory.get(i));
            historyAdapter = new HistoryAdapter(recentUpi, getActivity(), getContext());
            recyclerViewRecent.setAdapter(historyAdapter);
        }
    }

    private ArrayList<History> filterUPIHistory(Stack<History> historyStack) {
        ArrayList<History> filtered = new ArrayList<>();
        Stack<History> temp = new Stack<>();
        while (!historyStack.isEmpty()) {
            History h = historyStack.pop();
            if (h.getProcess() != null &&
                    (h.getProcess().toLowerCase().contains("upi") ||
                            h.getProcess().toLowerCase().contains("scan")))
                filtered.add(h);
            temp.push(h);
        }
        Stack<History> restore = new Stack<>();
        while (!temp.isEmpty()) restore.push(temp.pop());
        while (!restore.isEmpty()) historyStack.push(restore.pop());
        return filtered;
    }

    // ─── QR scanning ─────────────────────────────────────────────────────────

    private void decodeQRFromUri(Uri uri) {
        try {
            InputStream is = requireContext().getContentResolver().openInputStream(uri);
            Bitmap bmp     = BitmapFactory.decodeStream(is);
            int[] pixels   = new int[bmp.getWidth() * bmp.getHeight()];
            bmp.getPixels(pixels, 0, bmp.getWidth(), 0, 0, bmp.getWidth(), bmp.getHeight());
            RGBLuminanceSource src = new RGBLuminanceSource(bmp.getWidth(), bmp.getHeight(), pixels);
            Result result = new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(src)));
            handleScannedData(result.getText());
        } catch (Exception e) {
            Toast.makeText(getContext(), "No QR code found in image", Toast.LENGTH_SHORT).show();
        }
    }

    private void startScanning() {
        ScanOptions options = new ScanOptions();
        options.setPrompt("Scan a UPI QR Code");
        options.setBeepEnabled(true);
        options.setOrientationLocked(true);
        options.setCaptureActivity(CaptureActivityPortrait.class);
        barcodeLauncher.launch(options);
    }

    private final androidx.activity.result.ActivityResultLauncher<ScanOptions> barcodeLauncher =
            registerForActivityResult(new ScanContract(), result -> {
                if (result.getContents() == null)
                    Toast.makeText(getContext(), "Cancelled", Toast.LENGTH_LONG).show();
                else
                    handleScannedData(result.getContents());
            });

    private void handleScannedData(String data) {
        if (data.startsWith("upi://pay")) {
            Intent intent = new Intent(getActivity(), ConfirmPaymentActivity.class);
            intent.putExtra("upi_uri", data);
            startActivity(intent);
        } else {
            Toast.makeText(getContext(), "Invalid UPI QR Code", Toast.LENGTH_SHORT).show();
        }
    }
}