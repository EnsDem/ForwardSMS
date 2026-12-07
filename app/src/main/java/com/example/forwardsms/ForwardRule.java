package com.example.forwardsms;

public class ForwardRule {

    private long id;
    private String receiveNo;
    private String forwardNo;
    private String keyword;
    private boolean enabled;
    private boolean includeSender;
    private String label;

    public ForwardRule() {
        this.enabled = true;
        this.includeSender = true;
        this.keyword = "";
        this.label = "";
    }

    public ForwardRule(long id, String receiveNo, String forwardNo, String keyword,
                       boolean enabled, boolean includeSender, String label) {
        this.id = id;
        this.receiveNo = receiveNo != null ? receiveNo.trim() : "";
        this.forwardNo = forwardNo != null ? forwardNo.trim() : "";
        this.keyword = keyword != null ? keyword.trim() : "";
        this.enabled = enabled;
        this.includeSender = includeSender;
        this.label = label != null ? label.trim() : "";
    }

    public ForwardRule(String receiveNo, String forwardNo, String keyword,
                       boolean enabled, boolean includeSender, String label) {
        this(0L, receiveNo, forwardNo, keyword, enabled, includeSender, label);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getReceiveNo() {
        return receiveNo;
    }

    public void setReceiveNo(String receiveNo) {
        this.receiveNo = receiveNo != null ? receiveNo.trim() : "";
    }

    public String getForwardNo() {
        return forwardNo;
    }

    public void setForwardNo(String forwardNo) {
        this.forwardNo = forwardNo != null ? forwardNo.trim() : "";
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword != null ? keyword.trim() : "";
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isIncludeSender() {
        return includeSender;
    }

    public void setIncludeSender(boolean includeSender) {
        this.includeSender = includeSender;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label != null ? label.trim() : "";
    }

    public boolean isWildcard() {
        return "*".equals(receiveNo != null ? receiveNo.trim() : "");
    }
}
