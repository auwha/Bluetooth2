package com.example.bluetooth.model;

public class DeviceModel {
    String name;
    String address;
    int imageId;
    boolean isConnected;

    public DeviceModel(String name, String address, int imageId) {
        this.name = name;
        this.address = address;
        this.imageId = imageId;
        this.isConnected = false;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public int getImageId() {
        return imageId;
    }

    public boolean isConnected() {
        return isConnected;
    }

    public void setConnected(boolean connected) {
        isConnected = connected;
    }
}
