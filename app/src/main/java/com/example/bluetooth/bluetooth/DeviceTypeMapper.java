package com.example.bluetooth.bluetooth;

import android.Manifest;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.content.Context;
import android.content.pm.PackageManager;

import androidx.core.app.ActivityCompat;

import com.example.bluetooth.R;

public class DeviceTypeMapper {

    public static int getIconForDevice(Context context, BluetoothDevice device) {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED) {
            return R.drawable.bluetooth;
        }

        BluetoothClass btClass = device.getBluetoothClass();
        if (btClass != null) {
            int deviceClass = btClass.getDeviceClass();

            switch (deviceClass) {
                case BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER:
                case BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO:
                case BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES:
                case BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET:
                    return R.drawable.headphones;

                case BluetoothClass.Device.PERIPHERAL_KEYBOARD:
                    return R.drawable.keyboard;

                case BluetoothClass.Device.PERIPHERAL_POINTING:
                    return R.drawable.mouse;

                case BluetoothClass.Device.COMPUTER_LAPTOP:
                case BluetoothClass.Device.COMPUTER_DESKTOP:
                    return R.drawable.laptop_mac;
            }
        }

        return R.drawable.bluetooth;
    }
}