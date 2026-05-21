package com.hbgadget.rfid.model;

public class TagRecord {
    private final String epc;
    private int count;
    private int antenna;
    private int rssi;
    private String lastSeen;
    private String userMemoryStatus = "Not checked";
    private String userData = "";

    public TagRecord(String epc, int antenna, int rssi, String lastSeen) {
        this.epc = epc;
        this.antenna = antenna;
        this.rssi = rssi;
        this.lastSeen = lastSeen;
        this.count = 1;
    }

    public void seenAgain(int antenna, int rssi, String lastSeen) {
        count++;
        this.antenna = antenna;
        this.rssi = rssi;
        this.lastSeen = lastSeen;
    }

    public String getEpc() {
        return epc;
    }

    public int getCount() {
        return count;
    }

    public int getAntenna() {
        return antenna;
    }

    public int getRssi() {
        return rssi;
    }

    public String getLastSeen() {
        return lastSeen;
    }

    public String getUserMemoryStatus() {
        return userMemoryStatus;
    }

    public void setUserMemoryStatus(String userMemoryStatus) {
        this.userMemoryStatus = userMemoryStatus;
    }

    public String getUserData() {
        return userData;
    }

    public void setUserData(String userData) {
        this.userData = userData;
    }
}
