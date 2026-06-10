package com.example.bluetooth.receiver;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BluetoothBroadcastReceiver extends BroadcastReceiver {

    private final OnBluetoothEventListener listener;

    public interface OnBluetoothEventListener {
        void onDeviceFound(BluetoothDevice device);
        void onBondStateChanged(BluetoothDevice device, int bondState);
        void onConnectionStateChanged(BluetoothDevice device, boolean connected);
        void onDiscoveryFinished();
    }

    public BluetoothBroadcastReceiver(OnBluetoothEventListener listener) {
        this.listener = listener;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (action == null || listener == null) return;

        if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action)) {
            listener.onDiscoveryFinished();
            return;
        }

        BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
        if (device == null) return;

        switch (action) {
            case BluetoothDevice.ACTION_FOUND:
                listener.onDeviceFound(device);
                break;
            case BluetoothDevice.ACTION_BOND_STATE_CHANGED:
                int bondState = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.ERROR);
                listener.onBondStateChanged(device, bondState);
                break;
            case BluetoothDevice.ACTION_ACL_CONNECTED:
                listener.onConnectionStateChanged(device, true);
                break;
            case BluetoothDevice.ACTION_ACL_DISCONNECTED:
                listener.onConnectionStateChanged(device, false);
                break;
        }
    }
}
