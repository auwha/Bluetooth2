package com.example.bluetooth.bluetooth;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.IntentFilter;

import androidx.annotation.RequiresPermission;

public class BluetoothConnectionManager implements BluetoothScanInterface {

    private Context context;
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothBroadcastReceiver broadcastReceiver;
    private boolean isScanning = false;

    public BluetoothConnectionManager(Context context, BluetoothBroadcastReceiver.OnDeviceFoundListener listener) {
        this.context = context.getApplicationContext();
        // Pobranie adaptera Bluetooth
        BluetoothManager manager = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        bluetoothAdapter = manager.getAdapter();
        // Utworzenie instancji oddzielnego BroadcastReceivera
        broadcastReceiver = new BluetoothBroadcastReceiver(listener);

        IntentFilter filter = new IntentFilter();
        filter.addAction(BluetoothDevice.ACTION_FOUND);
        filter.addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        this.context.registerReceiver(broadcastReceiver, filter);
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_SCAN)
    @Override
    public void startScan() {
        bluetoothAdapter.startDiscovery();
    }

    @Override
    public void stopScan() {

    }
}