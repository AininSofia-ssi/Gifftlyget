package com.example.gifftlyget;

public class NotificationModel {
    private String title;
    private String message;
    private String timestamp;
    private boolean read;  // ✅ Add this

    public NotificationModel() {
        // Required empty constructor for Firebase
    }

    public NotificationModel(String title, String message, String timestamp, boolean read) {
        this.title = title;
        this.message = message;
        this.timestamp = timestamp;
        this.read = read;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public String getTimestamp() {
        return timestamp;
    }
}
