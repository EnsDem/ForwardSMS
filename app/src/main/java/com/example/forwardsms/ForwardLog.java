package com.example.forwardsms;

public class ForwardLog {

    public static final String STATUS_SENT = "SENT";
    public static final String STATUS_FAILED = "FAILED";

    private final long id;
    private final String sender;
    private final String recipient;
    private final String message;
    private final long timestamp;
    private final String status;
    private final String detail;

    public ForwardLog(long id, String sender, String recipient, String message,
                      long timestamp, String status, String detail) {
        this.id = id;
        this.sender = sender != null ? sender : "";
        this.recipient = recipient != null ? recipient : "";
        this.message = message != null ? message : "";
        this.timestamp = timestamp;
        this.status = status != null ? status : STATUS_SENT;
        this.detail = detail != null ? detail : "";
    }

    public ForwardLog(String sender, String recipient, String message,
                      long timestamp, String status, String detail) {
        this(0L, sender, recipient, message, timestamp, status, detail);
    }

    public long getId() {
        return id;
    }

    public String getSender() {
        return sender;
    }

    public String getRecipient() {
        return recipient;
    }

    public String getMessage() {
        return message;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getStatus() {
        return status;
    }

    public String getDetail() {
        return detail;
    }

    public boolean isSuccess() {
        return STATUS_SENT.equals(status);
    }
}
