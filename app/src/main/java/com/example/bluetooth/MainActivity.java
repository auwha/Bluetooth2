package com.example.bluetooth;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.RequiresApi;
import androidx.annotation.RequiresPermission;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.bluetooth.adapter.BluetoothDeviceAdapter;
import com.example.bluetooth.bluetooth.BluetoothBroadcastReceiver;
import com.example.bluetooth.bluetooth.BluetoothConnectionManager;
import com.example.bluetooth.databinding.ActivityMainBinding;
import com.example.bluetooth.model.DeviceModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

@RequiresApi(api = Build.VERSION_CODES.S)
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "Mar";
    ActivityMainBinding b;
    private final String[] PERMISSIONS = {
//            Manifest.permission.BLUETOOTH,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN,
//            Manifest.permission.BLUETOOTH_ADMIN,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION
    };


//    private BluetoothDeviceViewModel viewModel;
    private BluetoothDeviceAdapter adapter;
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothConnectionManager bluetoothConnectionManager;

    // Rejestracja callbacku dla wyniku zapytania o włączenie Bluetooth
    private final ActivityResultLauncher<Intent> enableBluetoothLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    Log.d(TAG, "onActivityResult() called with: result = [" + result + "Użytkownik kliknął zezwól");
                    Toast.makeText(MainActivity.this, "Włączono Bluetooth", Toast.LENGTH_SHORT).show();
                } else {
                    // Użytkownik kliknął "Odmów" - nie uruchamiamy skanowania Bluetooth
                    Log.d(TAG, "onActivityResult() called with: result = [" + result + "]Użytkownik kliknął odmów");
                    Toast.makeText(MainActivity.this, "Nie włączono Bluetooth", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<String[]> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), permissions -> {
                AtomicBoolean allGranted = new AtomicBoolean(true);
                permissions.forEach((permission, isGranted) -> {
                    if (!isGranted) {
                        allGranted.set(false);
                        Log.d(TAG, permission + " denied");
                    }
                });

                if (allGranted.get()) {
                    Toast.makeText(this, "Wszystkie uprawnienia przyznane!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Niektóre uprawnienia zostały odrzucone.", Toast.LENGTH_SHORT).show();
                }
            });

    List<DeviceModel> dataset;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityMainBinding.inflate(getLayoutInflater());

        EdgeToEdge.enable(this);
        setContentView(b.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(b.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        BluetoothManager bluetoothManager = (BluetoothManager) getSystemService(BLUETOOTH_SERVICE);
        bluetoothAdapter = bluetoothManager.getAdapter();

        if (bluetoothAdapter == null) {
            Log.d(TAG, "onCreate: Urządzenie nie wspiera bluetooth.");
            return;
        }

        for (int i = 0; i < PERMISSIONS.length; i++) {
            if (ActivityCompat.checkSelfPermission(this, PERMISSIONS[i]) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(PERMISSIONS);
            }
        }

        if (!bluetoothAdapter.isEnabled()) {
            Intent intent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
            enableBluetoothLauncher.launch(intent);
        }

        bluetoothConnectionManager = new BluetoothConnectionManager(MainActivity.this, device -> Log.d(TAG, "onDeviceFound: " + device.getName()));

        b.btnStartScan.setOnClickListener(v -> {
            if (bluetoothConnectionManager != null) {
                bluetoothConnectionManager.startScan();
            }
            b.btnStartScan.setEnabled(false);
            b.btnStopScan.setEnabled(true);
        });

        dataset = new ArrayList<>();

        Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();

        if (!pairedDevices.isEmpty()) {
            // There are paired devices. Get the name and address of each paired device.
            for (BluetoothDevice device : pairedDevices) {
                DeviceModel model = new DeviceModel(
                        device.getName(),
                        device.getAddress(),
                        R.drawable.android
                );
                dataset.add(model);
            }
        } else {
            Toast.makeText(MainActivity.this, "Brak podłączonych urządzeń", Toast.LENGTH_SHORT).show();
        }

        // Register for broadcasts when a device is discovered.
        IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_FOUND);
        registerReceiver(receiver, filter);

//        adapter = new BluetoothDeviceAdapter(this, dataset, device -> Log.d(TAG, "onItemClick:"));

        // Inicjalizacja adaptera, obsługa kliknięć na urządzenia, parowanie
        adapter = new BluetoothDeviceAdapter(MainActivity.this, new ArrayList<>(), device -> {

            // Zatrzymaj skanowanie Bluetooth
            if (bluetoothConnectionManager != null) {
                bluetoothConnectionManager.stopScan();
            }

            if (bluetoothAdapter != null) {
                // 2. Pobieramy zdalne urządzenie po adresie MAC
                BluetoothDevice remoteDevice = bluetoothAdapter.getRemoteDevice(device.getAddress());

                // 3. Rozpoczynamy parowanie
                if (ActivityCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {
                    int bondState = remoteDevice.getBondState();

                    if (bondState == BluetoothDevice.BOND_NONE) {
                        // Urządzenie nie jest sparowane - parujemy
                        boolean success = remoteDevice.createBond();
                        if (success) {
                            Toast.makeText(getApplicationContext(), "Parowanie z: " + device.getName(), Toast.LENGTH_SHORT).show();
                        }
                    } else if (bondState == BluetoothDevice.BOND_BONDED) {
                        // Urządzenie już jest sparowane - możesz spróbować się połączyć (Connect)
                        Toast.makeText(getApplicationContext(), "Urządzenie już jest sparowane!", Toast.LENGTH_SHORT).show();
                    }
                }
            }
        });

        b.recyclerView.setAdapter(adapter);

    }

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                // Discovery has found a device. Get the BluetoothDevice
                // object and its info from the Intent.
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                String deviceName = device.getName();
                String deviceHardwareAddress = device.getAddress(); // MAC address
                dataset.add(new DeviceModel(
                        deviceName,
                        deviceHardwareAddress,
                        R.drawable.android
                ));
            }
        }
    };

    @Override
    protected void onDestroy() {
        super.onDestroy();

        // Don't forget to unregister the ACTION_FOUND receiver.
        unregisterReceiver(receiver);
    }

//
//        ListView listViewPairedDevices = b.listPairedDevices;
//
//        listPD = new ArrayList<>();
//        ArrayAdapter<String> arrayAdapterPD = new ArrayAdapter<String>(this, R.layout.list_view_items, R.id.row, listPD);
//        listViewPairedDevices.setAdapter(arrayAdapterPD);
//
//
//        ListView listViewNewDevices = b.listNewDevices;
//
//        ArrayList<String> listND = new ArrayList<>();
//        ArrayAdapter<String> arrayAdapterND = new ArrayAdapter<String>(this, R.layout.list_view_items, R.id.row, listND);
//        listViewNewDevices.setAdapter(arrayAdapterND);
//
//        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
//
//        updateBluetooth();

//    private void listAllPairedDevices() {
//
//        checkAllPermissions();
//        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return;
//        Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();
//
//        if (!pairedDevices.isEmpty()) {
//            for (BluetoothDevice device : pairedDevices) {
//                String deviceName = device.getName();
//                String deviceHardwareAddress = device.getAddress();
//                Log.d(TAG, "listAllPairedDevices: ");
//                listPD.add(deviceName + " " + deviceHardwareAddress);
//            }
//        } else {
//            Log.d(TAG, "listAllPairedDevices: " + pairedDevices.size());
//            listPD.add("no devices found");
//        }
//    }
//
//    private void checkAllPermissions() {
//    }
//
//    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
//    private void updateBluetooth() {
//        checkBluetoothAvailable();
//
//        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED)
//            finish();
//
//        if (bluetoothAdapter == null) {
//            Toast.makeText(this, "Bluetooth nie jest wspierany na tym urządzeniu", Toast.LENGTH_SHORT).show();
//            return;
//        }
//
//        if (!bluetoothAdapter.isEnabled()) {
//            Log.d(TAG, "onCreate: Bluetooth is OFF");
//            b.textBluetooth.setText("BLUETOOTH OFF");
//            b.textBluetooth.setBackgroundColor(getColor(R.color.red));
//
//            Intent enableBtIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
//            enableBluetoothLauncher.launch(enableBtIntent);
//        } else {
//            Log.d(TAG, "onCreate: Bluetooth is ON");
//            b.textBluetooth.setText("BLUETOOTH ON");
//            b.textBluetooth.setBackgroundColor(getColor(R.color.green));
//        }
//    }
//
//    private void checkBluetoothAvailable() {
//        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_BLUETOOTH)) {
//            Toast.makeText(this, "Bluetooth not supported", Toast.LENGTH_SHORT).show();
//        }
//    }
//
//    @Override
//    protected void onResume() {
//        super.onResume();
//        Log.d(TAG, "onResume: ");
//    }
//
//    @Override
//    protected void onStop() {
//        super.onStop();
//        Log.d(TAG, "onStop: ");
//    }
//
//    @Override
//    protected void onStart() {
//        super.onStart();
//        Log.d(TAG, "onStart: ");
//    }
//
//    @Override
//    protected void onDestroy() {
//        super.onDestroy();
//        Log.d(TAG, "onDestroy: ");
////        unregisterReceiver();
////        unregisterReceiver();
////        unregisterReceiver();
//
//        if (bluetoothAdapter != null) {
//            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
//                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
//                    requestPermissionLauncher.launch(Manifest.permission.BLUETOOTH_SCAN);
//                }
//                return;
//            }
//            bluetoothAdapter.cancelDiscovery();
//        }
//    }
}