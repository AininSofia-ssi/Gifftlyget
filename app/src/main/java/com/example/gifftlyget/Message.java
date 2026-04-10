package com.example.gifftlyget;

public class Message {
    private String sender;
    private String receiver;
    private String message;
    private long timestamp;

    public Message() {} // Required for Firebase

    public Message(String sender, String receiver, String message, long timestamp) {
        this.sender = sender;
        this.receiver = receiver;
        this.message = message;
        this.timestamp = timestamp;
    }

    // Getters and setters
    public String getSender() { return sender; }
    public String getReceiver() { return receiver; }
    public String getMessage() { return message; }
    public long getTimestamp() { return timestamp; }
}
