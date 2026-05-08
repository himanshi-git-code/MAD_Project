package com.bank.izbank.UserInfo;

import java.text.SimpleDateFormat;
import java.util.Date;

public class MoneyRequest {
    private String requestId;       // Parse objectId
    private String fromUserId;      // Jo request bhej raha hai (requester)
    private String fromUserName;
    private String fromUpiId;
    private String toUserId;        // Jisse paise maange (payer)
    private String toUpiId;
    private int amount;
    private String status;          // "pending", "accepted", "declined"
    private Date date;
    private String note;

    public MoneyRequest() {}

    public MoneyRequest(String fromUserId, String fromUserName, String fromUpiId,
                        String toUserId, String toUpiId, int amount, String note) {
        this.fromUserId   = fromUserId;
        this.fromUserName = fromUserName;
        this.fromUpiId    = fromUpiId;
        this.toUserId     = toUserId;
        this.toUpiId      = toUpiId;
        this.amount        = amount;
        this.status        = "pending";
        this.date          = new Date();
        this.note          = note;
    }

    // ─── Getters / Setters ───────────────────────────────────────────────────

    public String getRequestId()               { return requestId; }
    public void   setRequestId(String id)      { this.requestId = id; }

    public String getFromUserId()              { return fromUserId; }
    public void   setFromUserId(String v)      { this.fromUserId = v; }

    public String getFromUserName()            { return fromUserName; }
    public void   setFromUserName(String v)    { this.fromUserName = v; }

    public String getFromUpiId()               { return fromUpiId; }
    public void   setFromUpiId(String v)       { this.fromUpiId = v; }

    public String getToUserId()                { return toUserId; }
    public void   setToUserId(String v)        { this.toUserId = v; }

    public String getToUpiId()                 { return toUpiId; }
    public void   setToUpiId(String v)         { this.toUpiId = v; }

    public int    getAmount()                  { return amount; }
    public void   setAmount(int v)             { this.amount = v; }

    public String getStatus()                  { return status; }
    public void   setStatus(String v)          { this.status = v; }

    public Date   getDate()                    { return date; }
    public void   setDate(Date v)              { this.date = v; }

    public String getNote()                    { return note; }
    public void   setNote(String v)            { this.note = v; }

    public String getDateString() {
        if (date == null) return "";
        return new SimpleDateFormat("dd/MM/yyyy").format(date);
    }
}