package com.example.bluetooth.model;

public class DeviceModel {
    String name;
    String address;
    int imageId;

    public DeviceModel() {}

    public DeviceModel(String name, String address, int imageId) {
        this.name = name;
        this.address = address;
        this.imageId = imageId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public int getImageId() {
        return imageId;
    }

    public void setImageId(int imageId) {
        this.imageId = imageId;
    }
}
