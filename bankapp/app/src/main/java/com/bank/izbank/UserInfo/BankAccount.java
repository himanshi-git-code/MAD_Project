package com.bank.izbank.UserInfo;

import com.bank.izbank.Sign.SignIn;
import java.util.Random;

public class BankAccount {

    public enum AccountType { SAVINGS, CURRENT }

    public static final int MIN_BALANCE_SAVINGS = 1000;
    public static final int MIN_BALANCE_CURRENT = 5000;

    private int cash;
    private String accountno;
    private String upiId;
    private String ownerId;
    private AccountType accountType;
    private String upiPin; // 4-digit PIN (stored as hashed string in DB)

    // ── Constructors ──────────────────────────────────────────────────────────

    public BankAccount(int cash) {
        this.cash = cash;
        this.accountno = generateAccountNo();
        this.accountType = AccountType.SAVINGS;
        this.ownerId = (SignIn.mainUser != null) ? SignIn.mainUser.getId() : null;
        this.upiId = generateUpiId();
    }

    public BankAccount(String no, int cash) {
        this.cash = cash;
        this.accountno = no;
        this.accountType = AccountType.SAVINGS;
        this.ownerId = (SignIn.mainUser != null) ? SignIn.mainUser.getId() : null;
        this.upiId = generateUpiId();
    }

    public BankAccount(String no, int cash, String upiId) {
        this.cash = cash;
        this.accountno = no;
        this.upiId = upiId;
        this.accountType = AccountType.SAVINGS;
    }

    public BankAccount(String no, int cash, String upiId, String ownerId) {
        this.cash = cash;
        this.accountno = no;
        this.ownerId = ownerId;
        this.accountType = AccountType.SAVINGS;
        this.upiId = (upiId == null || upiId.isEmpty()) ? generateUpiId() : upiId;
    }

    public BankAccount(String no, int cash, String upiId, String ownerId, String accountType, String upiPin) {
        this.cash = cash;
        this.accountno = no;
        this.ownerId = ownerId;
        this.upiPin = upiPin;
        this.accountType = "CURRENT".equals(accountType) ? AccountType.CURRENT : AccountType.SAVINGS;
        this.upiId = (upiId == null || upiId.isEmpty()) ? generateUpiId() : upiId;
    }

    // ── Account Number: IZB + 10 digits ──────────────────────────────────────

    private String generateAccountNo() {
        StringBuilder no = new StringBuilder("IZB");
        Random rnd = new Random();
        for (int i = 0; i < 10; i++) no.append(rnd.nextInt(10));
        return no.toString();
    }

    // ── UPI ID ────────────────────────────────────────────────────────────────

    public String generateUpiId() {
        String idToUse = ownerId;
        if (idToUse == null && SignIn.mainUser != null) idToUse = SignIn.mainUser.getId();
        if (idToUse != null && accountno != null) {
            String suffix = accountno.length() > 4 ? accountno.substring(accountno.length() - 4) : accountno;
            return idToUse + "." + suffix + "@izbank";
        }
        return (accountno != null ? accountno : "user") + "@izbank";
    }

    // ── Min Balance & Payment Check ───────────────────────────────────────────

    public int getMinBalance() {
        return accountType == AccountType.CURRENT ? MIN_BALANCE_CURRENT : MIN_BALANCE_SAVINGS;
    }

    public boolean canDebit(int amount) {
        return (cash - amount) >= getMinBalance();
    }

    public String getAccountTypeName() {
        return accountType == AccountType.CURRENT ? "Current Account" : "Savings Account";
    }

    // ── PIN ───────────────────────────────────────────────────────────────────

    public boolean hasPin() {
        return upiPin != null && !upiPin.isEmpty();
    }

    public boolean verifyPin(String enteredPin) {
        return upiPin != null && upiPin.equals(enteredPin);
    }

    // ── QR URI ───────────────────────────────────────────────────────────────

    public String getUpiUri(String name) {
        return "upi://pay?pa=" + upiId + "&pn=" + name.replace(" ", "%20") + "&cu=INR";
    }

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public String getAccountno() { return accountno; }
    public int getCash() { return cash; }
    public void setCash(int cash) { this.cash = cash; }
    public String getUpiId() { return upiId; }
    public void setUpiId(String upiId) { this.upiId = upiId; }
    public String getOwnerId() { return ownerId; }
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; }
    public AccountType getAccountType() { return accountType; }
    public void setAccountType(AccountType accountType) { this.accountType = accountType; }
    public String getUpiPin() { return upiPin; }
    public void setUpiPin(String upiPin) { this.upiPin = upiPin; }

    // Legacy
    public String setBankAccountNo() { return generateAccountNo(); }
}