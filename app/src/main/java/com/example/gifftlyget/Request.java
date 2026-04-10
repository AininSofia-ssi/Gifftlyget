package com.example.gifftlyget;

import java.io.Serializable;
public class Request {
    private String requestId;
    private String receiverId;
    private String itemId;
    private String status;

    private String pickupDateTime; // ✅ Add this new field


    // 🔹 Default constructor (required for Firebase)
    public Request() {}

    // 🔹 Constructor with all fields
    public Request(String requestId, String receiverId, String itemId, String status, String pickupDateTime) {
        this.requestId = requestId;
        this.receiverId = receiverId;
        this.itemId = itemId;
        this.status = status;
        this.pickupDateTime = pickupDateTime; // ✅ add this
    }

    // 🔹 Getters and setters
    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    public String getReceiverId() { return receiverId; }
    public void setReceiverId(String receiverId) { this.receiverId = receiverId; }

    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }



    public String getPickupDateTime() {
        return pickupDateTime;
    }

    public void setPickupDateTime(String pickupDateTime) {
        this.pickupDateTime = pickupDateTime;
    }
}
