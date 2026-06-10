package com.example.bluetooth;

import android.Manifest;
import android.bluetooth.BluetoothA2dp;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.bluetooth.adapter.BluetoothDeviceAdapter;
import com.example.bluetooth.receiver.BluetoothBroadcastReceiver;
import com.example.bluetooth.bluetooth.BluetoothConnectionManager;
import com.example.bluetooth.bluetooth.DeviceTypeMapper;
import com.example.bluetooth.databinding.ActivityMainBinding;
import com.example.bluetooth.model.DeviceModel;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@RequiresApi(api = Build.VERSION_CODES.S)
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "Mar";
    private ActivityMainBinding b;
    private final String[] PERMISSIONS = {
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.ACCESS_FINE_LOCATION
    };

    private BluetoothDeviceAdapter adapter;
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothConnectionManager bluetoothConnectionManager;
    private final List<DeviceModel> dataset = new ArrayList<>();
    private BluetoothA2dp bluetoothA2dpProfile;

    private final ActivityResultLauncher<Intent> enableBluetoothLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK)
                    loadPairedDevices();
            });

    private final ActivityResultLauncher<String[]> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), permissions -> {
                if (permissions.values().stream().allMatch(granted -> granted))
                    startBluetooth();
                else
                    Toast.makeText(this, "Brak wymaganych uprawnień", Toast.LENGTH_SHORT).show();
            });

    private void toggleScan(boolean start) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) return;

        if (start) {
            adapter.clearDevices();
            loadPairedDevices();
            bluetoothConnectionManager.startScan();
            checkConnectedDevices();
            Toast.makeText(MainActivity.this, "Szukanie urządzeń...", Toast.LENGTH_SHORT).show();
        }
        else {
            bluetoothConnectionManager.stopScan();
        }
        b.btnStartScan.setEnabled(!start);
        b.btnStopScan.setEnabled(start);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        EdgeToEdge.enable(this);
        ViewCompat.setOnApplyWindowInsetsListener(b.main, (v, insets) -> {
            Insets s = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(s.left, s.top, s.right, s.bottom);
            return insets;
        });

        adapter = new BluetoothDeviceAdapter(this, dataset, model -> {
            toggleScan(false);

            BluetoothDevice device = bluetoothAdapter.getRemoteDevice(model.getAddress());

            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return;
            if (device.getBondState() == BluetoothDevice.BOND_NONE) {
                device.createBond();
                Toast.makeText(MainActivity.this, "Parowanie z urządzeniem...", Toast.LENGTH_SHORT).show();
            }
            else if (!model.isConnected()) {
                Toast.makeText(MainActivity.this, "Urządzenie sparowane. Łączenie z urządzeniem...", Toast.LENGTH_SHORT).show();
                connectToDevice(device);
            }
        });

        b.recyclerView.setAdapter(adapter);
        b.btnStartScan.setOnClickListener(v -> toggleScan(true));
        b.btnStopScan.setOnClickListener(v -> toggleScan(false));
        b.btnClear.setOnClickListener(v -> adapter.clearDevices());

        initBluetooth();
        startBluetooth();
    }

    private void initBluetooth() {
        BluetoothManager m = (BluetoothManager) getSystemService(BLUETOOTH_SERVICE);
        bluetoothAdapter = (m != null) ? m.getAdapter() : null;
        if (bluetoothAdapter == null) {
            Toast.makeText(MainActivity.this, "Bluetooth nie jest wspierany", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        bluetoothConnectionManager = new BluetoothConnectionManager(this, new BluetoothBroadcastReceiver.OnBluetoothEventListener() {
            @Override public void onDeviceFound(BluetoothDevice device) {
                addDevice(device);
            }
            @Override public void onBondStateChanged(BluetoothDevice device, int bondState) {
                if (bondState == BluetoothDevice.BOND_BONDED) {
                    connectToDevice(device);
                    Toast.makeText(MainActivity.this, "Urządzenie sparowane. Łączenie z urządzeniem...", Toast.LENGTH_SHORT).show();
                }
            }
            @Override public void onConnectionStateChanged(BluetoothDevice device, boolean connected) {
                updateDeviceStatus(device.getAddress(), connected);
            }
            @Override public void onDiscoveryFinished() {
                runOnUiThread(() -> {
                    b.btnStartScan.setEnabled(true);
                    b.btnStopScan.setEnabled(false);
                });
            }
        });

        bluetoothAdapter.getProfileProxy(this, new BluetoothProfile.ServiceListener() {
            @Override public void onServiceConnected(int profile, BluetoothProfile proxy) {
                if (profile == BluetoothProfile.A2DP) {
                    bluetoothA2dpProfile = (BluetoothA2dp) proxy;
                    checkConnectedDevices();
                }
            }
            @Override public void onServiceDisconnected(int profile) {
                if (profile == BluetoothProfile.A2DP)
                    bluetoothA2dpProfile = null;
            }
        }, BluetoothProfile.A2DP);
    }

    private void checkConnectedDevices() {
        if (bluetoothA2dpProfile == null || ActivityCompat.checkSelfPermission(MainActivity.this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return;

        for (BluetoothDevice device : bluetoothA2dpProfile.getConnectedDevices())
            updateDeviceStatus(device.getAddress(), true);
    }

    private void startBluetooth() {
        List<String> missing = new ArrayList<>();
        for (String p : PERMISSIONS)
            if (ActivityCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED)
                missing.add(p);

        if (!missing.isEmpty())
            requestPermissionLauncher.launch(missing.toArray(new String[0]));
        else if (!bluetoothAdapter.isEnabled())
            enableBluetoothLauncher.launch(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE));
        else
            loadPairedDevices();
    }

    private void addDevice(BluetoothDevice device) {
        runOnUiThread(() -> {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return;

            String name = device.getName() != null ? device.getName() : "Nieznane";
            DeviceModel model = new DeviceModel(name, device.getAddress(), DeviceTypeMapper.getIconForDevice(this, device));
            adapter.addDevice(model);
        });
    }

    private void loadPairedDevices() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return;

        Set<BluetoothDevice> paired = bluetoothAdapter.getBondedDevices();
        if (paired != null)
            for (BluetoothDevice device : paired)
                addDevice(device);
    }

    private void updateDeviceStatus(String address, boolean connected) {
        runOnUiThread(() -> {
            for (int i = 0; i < dataset.size(); i++) {
                DeviceModel model = dataset.get(i);

                if (model.getAddress().equals(address)) {
                    model.setConnected(connected);
                    adapter.notifyItemChanged(i);

                    if (connected) {
                        Toast.makeText(MainActivity.this, "Połączono z "+model.getName(), Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(MainActivity.this, "Rozłączono z "+model.getName(), Toast.LENGTH_SHORT).show();
                    }
                    break;
                }
            }
        });
    }

    private void connectToDevice(BluetoothDevice device) {
        if (bluetoothA2dpProfile == null) return;

        new Thread(() -> {
            try {
                if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return;

                Method m = bluetoothA2dpProfile.getClass().getMethod("connect", BluetoothDevice.class);
                m.invoke(bluetoothA2dpProfile, device);
            } catch (Exception e) {
                Log.e(TAG, "Błąd A2DP", e);
            }
        }).start();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (bluetoothConnectionManager != null)
            bluetoothConnectionManager.unregister();

        if (bluetoothAdapter != null && bluetoothA2dpProfile != null)
            bluetoothAdapter.closeProfileProxy(BluetoothProfile.A2DP, bluetoothA2dpProfile);
    }
}
