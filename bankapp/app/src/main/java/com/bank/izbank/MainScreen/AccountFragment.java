package com.bank.izbank.MainScreen;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.bank.izbank.Adapters.AnalysisCarouselAdapter;
import com.bank.izbank.Adapters.HistoryAdapter;
import com.bank.izbank.Adapters.MyBankAccountAdapter;
import com.bank.izbank.Adapters.MyCreditCardAdapter;
import com.bank.izbank.R;
import com.bank.izbank.UserInfo.BankAccount;
import com.bank.izbank.UserInfo.CreditCard;
import com.bank.izbank.Sign.SignIn;
import com.bank.izbank.UserInfo.History;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.PieEntry;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.parse.FindCallback;
import com.parse.ParseException;
import com.parse.ParseObject;
import com.parse.ParseQuery;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Stack;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.bank.izbank.Sign.SignIn.mainUser;
import static com.parse.Parse.getApplicationContext;

public class AccountFragment extends Fragment {
    MaterialCardView linear_layout_request_money,linear_layout_send_money, linear_layout_history;
    ImageView add_bank_account, add_credit_card, image_view_profile_small;
    RecyclerView recyclerView;
    RecyclerView recyclerViewbankaccount, recyclerViewHistory;
    TextView text_view_name, date;
    ArrayList<CreditCard> myCreditCard;
    ArrayList<BankAccount> myBankAccount;
    private HistoryAdapter historyAdapter;

    private ViewPager2 viewPagerAnalysis;
    private TabLayout tabLayoutIndicator;
    private AnalysisCarouselAdapter carouselAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_1,container,false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        refreshDataFromServer();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshDataFromServer();
    }

    private void refreshDataFromServer() {
        if (mainUser == null) return;

        // Fetch Credit Cards and Bank Accounts together, update UI after both complete
        final boolean[] creditCardsDone = {false};
        final boolean[] bankAccountsDone = {false};

        // Fetch Credit Cards from DB
        ParseQuery<ParseObject> queryCreditCard = ParseQuery.getQuery("CreditCard");
        queryCreditCard.whereEqualTo("userId", mainUser.getId());
        queryCreditCard.findInBackground((ccObjects, ccE) -> {
            if (ccE == null && ccObjects != null) {
                ArrayList<CreditCard> cards = new ArrayList<>();
                for (ParseObject obj : ccObjects) {
                    String cardNo = obj.getString("creditCardNo");
                    String limit = obj.getString("limit");
                    if (cardNo != null && limit != null) {
                        cards.add(new CreditCard(cardNo, Integer.parseInt(limit)));
                    }
                }
                mainUser.setCreditCards(cards);
            }
            creditCardsDone[0] = true;
            if (bankAccountsDone[0]) updateUI();
        });

        // Fetch Bank Accounts from DB
        ParseQuery<ParseObject> queryBank = ParseQuery.getQuery("BankAccount");
        queryBank.whereEqualTo("userId", mainUser.getId());
        queryBank.findInBackground((objects, e) -> {
            if (e == null && objects != null) {
                ArrayList<BankAccount> accounts = new ArrayList<>();
                for (ParseObject obj : objects) {
                    accounts.add(new BankAccount(
                            obj.getString("accountNo"),
                            Integer.parseInt(obj.getString("cash")),
                            obj.getString("upiId")
                    ));
                }
                mainUser.setBankAccounts(accounts);
            }
            bankAccountsDone[0] = true;
            if (creditCardsDone[0]) updateUI();
        });

        // Fetch latest History from DB
        ParseQuery<ParseObject> queryHistory = ParseQuery.getQuery("History");
        queryHistory.whereEqualTo("userId", mainUser.getId());
        queryHistory.orderByDescending("date");
        queryHistory.findInBackground((objects, e) -> {
            if (e == null && objects != null) {
                Stack<History> historyStack = new Stack<>();
                for (ParseObject obj : objects) {
                    historyStack.push(new History(
                            mainUser.getId(),
                            obj.getString("process"),
                            obj.getDate("date"),
                            obj.getBoolean("isIncome")
                    ));
                }
                mainUser.setHistory(historyStack);
                updateUI();
            }
        });

        // Refresh User Info (for Profile Photo)
        ParseQuery<ParseObject> queryInfo = ParseQuery.getQuery("UserInfo");
        queryInfo.whereEqualTo("username", mainUser.getId());
        queryInfo.findInBackground((objects, e) -> {
            if (e == null && !objects.isEmpty()) {
                com.parse.ParseFile file = (com.parse.ParseFile) objects.get(0).get("images");
                if (file != null) {
                    file.getDataInBackground((data, e1) -> {
                        if (e1 == null && data != null) {
                            android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeByteArray(data, 0, data.length);
                            mainUser.setPhoto(bmp);
                            if (image_view_profile_small != null) {
                                image_view_profile_small.setImageBitmap(bmp);
                            }
                        }
                    });
                }
            }
        });
    }

    private void updateUI() {
        if (!isAdded() || getView() == null) return;

        myCreditCard = mainUser.getCreditCards();
        myBankAccount = mainUser.getBankAccounts();

        define();
        setDate();
        click();
        setupCarousel();

        text_view_name.setText("Hello, " + mainUser.getName());

        if (mainUser.getPhoto() != null) {
            image_view_profile_small.setImageBitmap(mainUser.getPhoto());
        }

        recyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));
        recyclerViewbankaccount.setLayoutManager(new LinearLayoutManager(getActivity()));

        MyCreditCardAdapter myCreditCardAdapter = new MyCreditCardAdapter(myCreditCard, getActivity(), myBankAccount, recyclerViewbankaccount);
        recyclerView.setAdapter(myCreditCardAdapter);

        MyBankAccountAdapter myBankAccountAdapter = new MyBankAccountAdapter(myBankAccount, getActivity());
        recyclerViewbankaccount.setAdapter(myBankAccountAdapter);
    }

    public void define(){
        if (getView() == null) return;
        text_view_name = getView().findViewById(R.id.text_view_name);
        date = getView().findViewById(R.id.text_view_date_main);
        recyclerView = getView().findViewById(R.id.recyclerview_credit_card);
        recyclerViewbankaccount = getView().findViewById(R.id.recyclerview_bank_account);
        add_bank_account = getView().findViewById(R.id.image_view_add_bank_account);
        add_credit_card = getView().findViewById(R.id.image_view_add_credit_card);
        linear_layout_request_money = getView().findViewById(R.id.linear_layout_request_money);
        linear_layout_send_money = getView().findViewById(R.id.linear_layout_send_money);
        linear_layout_history = getView().findViewById(R.id.linear_layout_history);
        image_view_profile_small = getView().findViewById(R.id.image_view_profile_small);

        viewPagerAnalysis = getView().findViewById(R.id.viewPager_analysis);
        tabLayoutIndicator = getView().findViewById(R.id.tabLayout_indicator);
    }

    private void setupCarousel() {
        if (viewPagerAnalysis == null) return;

        // Total balance
        int totalBalance = 0;
        if (myBankAccount != null)
            for (BankAccount acc : myBankAccount) totalBalance += acc.getCash();

        // Total debt
        int totalDebt = 0;
        if (mainUser.getCredits() != null)
            for (com.bank.izbank.Credit.Credit c : mainUser.getCredits())
                totalDebt += c.getPayAmount();

        // Total bills
        int totalBills = 0;
        if (mainUser.getUserbills() != null)
            for (com.bank.izbank.Bill.Bill b : mainUser.getUserbills())
                totalBills += b.getAmount();

        // Page 1 — Line Chart (har account ka balance)
        AnalysisCarouselAdapter.AnalysisPage page1 = new AnalysisCarouselAdapter.AnalysisPage("Balance Activity", 0);
        List<Entry> lineEntries = new ArrayList<>();
        if (myBankAccount != null && !myBankAccount.isEmpty()) {
            for (int i = 0; i < myBankAccount.size(); i++)
                lineEntries.add(new Entry(i, myBankAccount.get(i).getCash()));
        } else {
            lineEntries.add(new Entry(0, 0));
        }
        page1.lineEntries = lineEntries;

        // Page 2 — Pie Chart (balance vs debt vs bills)
        AnalysisCarouselAdapter.AnalysisPage page2 = new AnalysisCarouselAdapter.AnalysisPage("Spend Analysis", 1);
        List<PieEntry> pieEntries = new ArrayList<>();
        if (totalBalance > 0) pieEntries.add(new PieEntry(totalBalance, "Balance"));
        if (totalDebt > 0)    pieEntries.add(new PieEntry(totalDebt, "Debt"));
        if (totalBills > 0)   pieEntries.add(new PieEntry(totalBills, "Bills"));
        if (pieEntries.isEmpty()) pieEntries.add(new PieEntry(1, "No Data"));
        page2.pieEntries = pieEntries;

        // Page 3 — Net Summary text
        AnalysisCarouselAdapter.AnalysisPage page3 = new AnalysisCarouselAdapter.AnalysisPage("Net Summary", 2);
        int netWorth = totalBalance - totalDebt;
        page3.mainStat   = String.format("₹%,d", netWorth);
        page3.statLabel  = netWorth >= 0 ? "Net Worth" : "Net Deficit";
        page3.subDetails = "Cash: ₹" + totalBalance + " | Debt: ₹" + totalDebt + " | Bills: ₹" + totalBills;

        List<AnalysisCarouselAdapter.AnalysisPage> pages = new ArrayList<>();
        pages.add(page1);
        pages.add(page2);
        pages.add(page3);

        carouselAdapter = new AnalysisCarouselAdapter(pages);
        viewPagerAnalysis.setAdapter(carouselAdapter);
        new TabLayoutMediator(tabLayoutIndicator, viewPagerAnalysis, (tab, position) -> {}).attach();
    }

    public void click(){
        if (linear_layout_history == null) return;

        linear_layout_history.setOnClickListener(v -> {
            AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), android.R.style.Theme_Material_Light_NoActionBar_Fullscreen);
            LayoutInflater inflater = getActivity().getLayoutInflater();
            View dialogView = inflater.inflate(R.layout.history_popup, null);
            builder.setView(dialogView);
            AlertDialog dialog = builder.create();
            dialogView.findViewById(R.id.btn_close_history).setOnClickListener(view -> dialog.dismiss());
            recyclerViewHistory = dialogView.findViewById(R.id.history_recycler_view);
            recyclerViewHistory.setLayoutManager(new LinearLayoutManager(getActivity()));
            historyAdapter = new HistoryAdapter(stackToArrayList(mainUser.getHistory()), getActivity(), getContext());
            recyclerViewHistory.setAdapter(historyAdapter);
            dialog.show();
        });

        add_bank_account.setOnClickListener(v -> showAddAccountDialog());

        // Add Credit Card
        if (add_credit_card != null) {
            add_credit_card.setOnClickListener(v -> {
                if (myBankAccount == null || myBankAccount.isEmpty()) {
                    Toast.makeText(getContext(), "Pehle ek bank account banao.", Toast.LENGTH_SHORT).show();
                    return;
                }
                showModernInputDialog("Add Credit Card", "Credit card limit enter karo (Min: ₹1000)", "ADD", limitStr -> {
                    int limit;
                    try { limit = Integer.parseInt(limitStr); }
                    catch (NumberFormatException e) {
                        Toast.makeText(getContext(), "Valid number enter karo", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (limit < 1000) {
                        Toast.makeText(getContext(), "Minimum limit ₹1000 honi chahiye", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    CreditCard card = new CreditCard(limit);
                    myCreditCard.add(card);

                    ParseObject obj = new ParseObject("CreditCard");
                    obj.put("creditCardNo", card.getCreditCardNo());
                    obj.put("userId", mainUser.getId());
                    obj.put("limit", String.valueOf(card.getLimit()));
                    obj.saveInBackground();

                    recyclerView.setAdapter(new MyCreditCardAdapter(myCreditCard, getActivity(), myBankAccount, recyclerViewbankaccount));
                    Toast.makeText(getContext(), "Credit card add ho gaya! Limit: ₹" + limit, Toast.LENGTH_SHORT).show();
                });
            });
        }

        image_view_profile_small.setOnClickListener(v -> {
            if (getActivity() != null) {
                BottomNavigationView bottomNavigationView = getActivity().findViewById(R.id.bottom_navigation);
                if (bottomNavigationView != null) {
                    bottomNavigationView.setSelectedItemId(R.id.menu5);
                }
            }
        });

        linear_layout_send_money.setOnClickListener(v -> {
            if (getActivity() != null) {
                BottomNavigationView bottomNavigationView = getActivity().findViewById(R.id.bottom_navigation);
                if (bottomNavigationView != null) {
                    bottomNavigationView.setSelectedItemId(R.id.menu_upi);
                }
            }
        });

        linear_layout_request_money.setOnClickListener(v -> {
            if (getActivity() != null) {
                BottomNavigationView bottomNavigationView = getActivity().findViewById(R.id.bottom_navigation);
                if (bottomNavigationView != null) {
                    bottomNavigationView.setSelectedItemId(R.id.menu_upi);
                    // Optionally trigger a specific state in UPIFragment if needed
                }
            }
        });
    }

    private void showAddAccountDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View v = getLayoutInflater().inflate(R.layout.dialog_add_account, null);
        builder.setView(v);

        android.widget.RadioButton radioSavings = v.findViewById(R.id.radio_savings);
        android.widget.RadioButton radioCurrent = v.findViewById(R.id.radio_current);
        android.widget.RadioGroup radioGroup   = v.findViewById(R.id.radio_account_type);
        EditText etBalance = v.findViewById(R.id.dialog_input_balance);
        TextView minHint   = v.findViewById(R.id.text_min_balance_hint);
        MaterialButton btnAdd = v.findViewById(R.id.dialog_btn_add);

        // Update min balance hint when type changes
        radioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (minHint != null) {
                boolean isCurrent = checkedId == R.id.radio_current;
                minHint.setText("Minimum balance: ₹" + (isCurrent ? "5,000 (Current)" : "1,000 (Savings)"));
            }
        });

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null)
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));

        btnAdd.setOnClickListener(cv -> {
            String amtStr = etBalance.getText().toString().trim();
            int amount = amtStr.isEmpty() ? 0 : Integer.parseInt(amtStr);

            boolean isCurrent = radioGroup.getCheckedRadioButtonId() == R.id.radio_current;
            BankAccount.AccountType type = isCurrent ? BankAccount.AccountType.CURRENT : BankAccount.AccountType.SAVINGS;
            int minBal = isCurrent ? BankAccount.MIN_BALANCE_CURRENT : BankAccount.MIN_BALANCE_SAVINGS;

            if (amount < minBal) {
                etBalance.setError("Minimum balance ₹" + minBal + " required");
                return;
            }

            BankAccount newAcc = new BankAccount(amount);
            newAcc.setAccountType(type);
            myBankAccount.add(newAcc);
            saveBankAccountToDb(newAcc);
            dialog.dismiss();
            updateUI();
            Toast.makeText(getContext(),
                    newAcc.getAccountTypeName() + " created! Acc: " + newAcc.getAccountno(),
                    Toast.LENGTH_LONG).show();
        });

        dialog.show();
    }

    private void saveBankAccountToDb(BankAccount acc) {
        ParseObject obj = new ParseObject("BankAccount");
        obj.put("accountNo", acc.getAccountno());
        obj.put("userId", mainUser.getId());
        obj.put("cash", String.valueOf(acc.getCash()));
        obj.put("upiId", acc.getUpiId());
        obj.put("accountType", acc.getAccountType().name());
        obj.saveInBackground();
    }

    private void showModernInputDialog(String title, String message, String actionText, ModernInputListener listener) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), R.style.ModernDialog);
        View view = getLayoutInflater().inflate(R.layout.dialog_modern_input, null);
        builder.setView(view);
        ((TextView)view.findViewById(R.id.dialog_title)).setText(title);
        ((TextView)view.findViewById(R.id.dialog_message)).setText(message);
        EditText input = view.findViewById(R.id.dialog_input);
        MaterialButton btn = view.findViewById(R.id.dialog_btn_action);
        btn.setText(actionText);
        AlertDialog dialog = builder.create();
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        btn.setOnClickListener(v -> {
            listener.onInput(input.getText().toString());
            dialog.dismiss();
        });
        dialog.show();
    }

    public ArrayList<History> stackToArrayList(Stack<History> stack){
        ArrayList<History> list = new ArrayList<>();
        Stack<History> temp = new Stack<>();
        while (!stack.isEmpty()) {
            History h = stack.pop();
            list.add(h);
            temp.push(h);
        }
        while (!temp.isEmpty()) stack.push(temp.pop());
        return list;
    }

    public void setDate(){
        if (date == null) return;
        date.setText(new SimpleDateFormat("EEEE, dd MMMM").format(new Date()));
    }

    interface ModernInputListener { void onInput(String input); }
}