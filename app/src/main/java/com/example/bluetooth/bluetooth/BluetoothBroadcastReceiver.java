package com.example.bluetooth.bluetooth;

import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class BluetoothBroadcastReceiver extends BroadcastReceiver {
    // Interfejs umożliwiający przekazanie znalezionego urządzenia
    public interface OnDeviceFoundListener {
        void onDeviceFound(BluetoothDevice device);
    }

    private OnDeviceFoundListener listener;

    public BluetoothBroadcastReceiver(OnDeviceFoundListener listener) {
        this.listener = listener;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (BluetoothDevice.ACTION_FOUND.equals(action)) {
            BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
            if (device != null && listener != null) {
                listener.onDeviceFound(device);
            }
        }

        if (BluetoothDevice.ACTION_BOND_STATE_CHANGED.equals(action)) {
            BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
            int bondState = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.ERROR);

            switch (bondState) {
                case BluetoothDevice.BOND_BONDED:
                    // Urządzenie sparowane!
                    Log.v("111","Urządzenie sparowane: " );
                    break;
                case BluetoothDevice.BOND_BONDING:
                    // W trakcie parowania...
                    Log.v("111","W trakcie parowania...");
                    break;
                case BluetoothDevice.BOND_NONE:
                    // Parowanie odrzucone lub usunięte
                    Log.v("111","Parowanie odrzucone lub usunięte");
                    break;
            }
        }

    }

}