package com.example.gifftlyget;

import java.io.Serializable;

public class Item implements Serializable {
    private String title;
    private String description;
    private String type;
    private String imageBase64;
    private double latitude;
    private double longitude;
    public String donorId;  // Add this to store the username of the donor

    private String itemId;

    private String address;


    // Constructors
    public Item() {}

    public Item(String itemId, String title, String description, String type, String imageBase64, double latitude, double longitude, String address, String donorId) {
        this.itemId = itemId;
        this.title = title;
        this.description = description;
        this.type = type;
        this.imageBase64 = imageBase64;
        this.latitude = latitude;
        this.longitude = longitude;
        this.address = address;
        this.donorId = donorId;
    }



    // Getters and setters
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getImageBase64() { return imageBase64; }
    public void setImageBase64(String imageBase64) { this.imageBase64 = imageBase64; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    // Optional: Add getters and setters for donorId
    public String getDonorId() {
        return donorId;
    }


    public void setDonorId(String donorId) {
        this.donorId = donorId;
    }

    public String getItemId() {
        return itemId;
    }

    public void setItemId(String itemId) {
        this.itemId = itemId;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }


}
