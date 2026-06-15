package io.mastercoding.fakeblecentral

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import io.mastercoding.fakeblecentral.ui.viewmodel.BleViewModel
import io.mastercoding.fakeblecentral.viewmodel.CentralViewModel
import kotlinx.coroutines.launch
import androidx.activity.viewModels
import androidx.core.app.ActivityCompat


class MainActivity : AppCompatActivity() {

    private lateinit var vm: CentralViewModel
    private val viewModel: BleViewModel by viewModels()
    private lateinit var connectionText: TextView
    private lateinit var btnReadDeviceInfo: Button
    private lateinit var txt: TextView
    private lateinit var devinfotxt: TextView
    private var pendingDevice: BluetoothDevice? = null
    private lateinit var btnSendCommand: Button
    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(
            gatt: BluetoothGatt,
            status: Int,
            newState: Int
        ) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                Log.d("BLE", "GATT Connected")
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                Log.d("BLE", "GATT Disconnected")
            }
        }

    }

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { result ->

            val granted = result.values.all { it }

            if (granted) {
                //vm.scan()
                viewModel.startConnection(this)
            }
        }

    private val bondReceiver = object : BroadcastReceiver() {

        override fun onReceive(
            context: Context,
            intent: Intent
        ) {
            val device: BluetoothDevice? =
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            if (intent.action ==
                BluetoothDevice.ACTION_BOND_STATE_CHANGED
            ) {

                val state =
                    intent.getIntExtra(
                        BluetoothDevice.EXTRA_BOND_STATE,
                        BluetoothDevice.ERROR
                    )

                when (state) {

                    BluetoothDevice.BOND_BONDING ->
                        Log.d("BLE", "Bonding...")

                    BluetoothDevice.BOND_BONDED -> {

                        Log.d("BLE", "Bonded")
                        if (ActivityCompat.checkSelfPermission(
                                context,
                                Manifest.permission.BLUETOOTH_CONNECT
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            return
                        }

                        pendingDevice?.connectGatt(
                            this@MainActivity,
                            false,
                            gattCallback
                        )
                    }


                    BluetoothDevice.BOND_NONE ->
                        Log.d("BLE", "Bond Failed")
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        vm = ViewModelProvider(this)[CentralViewModel::class.java]

        val btn = findViewById<Button>(R.id.btnScan)
        txt = findViewById<TextView>(R.id.txtData)
        connectionText = findViewById(R.id.connectionText)
        btnReadDeviceInfo=findViewById(R.id.btnReadInfo)
        devinfotxt=findViewById(R.id.txtDeviceInfo)
        btnSendCommand = findViewById(R.id.btnSendCommand)


        //observeUiState()
        registerReceiver(
            bondReceiver,
            IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        )


        btn.setOnClickListener {

            if (hasBlePermissions()) {
                //vm.scan()
                viewModel.startConnection(this)
            } else {
                requestBlePermissions()
            }

            //viewModel.startConnection(this)

        }
        btnReadDeviceInfo.setOnClickListener {
            viewModel.readDeviceInfo()
            Log.d("CENTRAL", "Read Button Clicked")
        }

        btnSendCommand.setOnClickListener {
            viewModel.sendCommand("TOGGLE_LED")
        }

        observeUiState()

        vm.data.observe(this) {
            Log.d("CentralVM", "observer: $it")
            txt.text = it
        }

    }

    private fun hasBlePermissions(): Boolean {

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED &&

                    ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.BLUETOOTH_CONNECT
                    ) == PackageManager.PERMISSION_GRANTED

        } else {
            true
        }
    }

    private fun requestBlePermissions() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT
                )
            )
        }
    }

    private fun observeUiState() {
        lifecycleScope.launch {
            viewModel.uiState.collect { state ->

                btnSendCommand.isEnabled = state.connectionState == "Connected"
                Log.d("state", "conn state: ${state.connectionState}")
                connectionText.text = state.connectionState
                Log.d("info device", "Device Detail: ${state.deviceInfo}")
                //taking a device info
                devinfotxt.text =
                    """
                    📱 Device Information
                    Manufacturer: ${state.deviceInfo.manufacturer}
                    Model: ${state.deviceInfo.modelNumber}
                    Firmware: ${state.deviceInfo.firmware}
                    Hardware: ${state.deviceInfo.hardware}
                    Software: ${state.deviceInfo.software}
                    """.trimIndent()

            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(bondReceiver)
    }
}