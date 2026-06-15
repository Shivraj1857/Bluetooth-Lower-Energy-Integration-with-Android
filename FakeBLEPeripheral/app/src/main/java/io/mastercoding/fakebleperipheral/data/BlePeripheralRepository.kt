package io.mastercoding.fakebleperipheral.data

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.content.Context
import android.os.ParcelUuid
import android.util.Log
import androidx.annotation.RequiresPermission
import io.mastercoding.fakebleperipheral.BleConstants
import java.util.Random
import java.util.UUID

class BlePeripheralRepository(private val context: Context) {

    private var gattServer: BluetoothGattServer? = null

    @SuppressLint("MissingPermission")
    @RequiresPermission(allOf = [
        Manifest.permission.BLUETOOTH_CONNECT,
        Manifest.permission.BLUETOOTH_ADVERTISE
    ])
    fun startServer(callback: (String) -> Unit) {
        Log.d("REPO", "repo.startServer called")

        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val adapter = manager.adapter

        gattServer = manager.openGattServer(context, object : BluetoothGattServerCallback() {

            @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
            override fun onCharacteristicReadRequest(
                device: BluetoothDevice,
                requestId: Int,
                offset: Int,
                characteristic: BluetoothGattCharacteristic
            ) {
                val value = "Temp: ${Random().nextInt(30)}°C"

                characteristic.value = value.toByteArray()

                if (device.bondState != BluetoothDevice.BOND_BONDED) {

                    gattServer?.sendResponse(
                        device,
                        requestId,
                        BluetoothGatt.GATT_INSUFFICIENT_AUTHENTICATION,
                        0,
                        null
                    )
                    return
                }

                gattServer?.sendResponse(
                    device,
                    requestId,
                    BluetoothGatt.GATT_SUCCESS,
                    0,
                    characteristic.value
                )

                callback(value)
            }
        }
        )
        addDeviceInfoService()

        val service = BluetoothGattService(
            BleConstants.SERVICE_UUID,
            BluetoothGattService.SERVICE_TYPE_PRIMARY
        )

        val characteristic = BluetoothGattCharacteristic(
            BleConstants.CHAR_UUID,
            BluetoothGattCharacteristic.PROPERTY_READ,
            BluetoothGattCharacteristic.PERMISSION_READ_ENCRYPTED
        )
        val commandChar = BluetoothGattCharacteristic(
            UUID.fromString("0000FFF1-0000-1000-8000-00805F9B34FB"),
            BluetoothGattCharacteristic.PROPERTY_WRITE,
            BluetoothGattCharacteristic.PERMISSION_WRITE
        )


        service.addCharacteristic(characteristic)
        gattServer?.addService(service)


        val advertiser = adapter.bluetoothLeAdvertiser

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setConnectable(true)
            .setTimeout(0)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .build()

        adapter.name = "Bhau_BLE"
        Log.d("BLE", "Device name = ${adapter.name}")

        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(true)
            .addServiceUuid(ParcelUuid(BleConstants.SERVICE_UUID))
            .build()

        advertiser.startAdvertising(
            settings,
            data,
            object : AdvertiseCallback() {

                override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
                    android.util.Log.d("BLE", "Advertising started ")
                }

                override fun onStartFailure(errorCode: Int) {
                    android.util.Log.e("BLE", "Advertising failed code=$errorCode")
                }
            }
        )

    }
    @SuppressLint("MissingPermission")
    private fun addDeviceInfoService() {

        val deviceInfoService = BluetoothGattService(
            UUID.fromString("0000180A-0000-1000-8000-00805F9B34FB"),
            BluetoothGattService.SERVICE_TYPE_PRIMARY
        )

        // Manufacturer Name (0x2A29)
        val manufacturerChar = BluetoothGattCharacteristic(
            UUID.fromString("00002A29-0000-1000-8000-00805F9B34FB"),
            BluetoothGattCharacteristic.PROPERTY_READ,
            BluetoothGattCharacteristic.PERMISSION_READ
        )

        // Model Number (0x2A24)
        val modelNumberChar = BluetoothGattCharacteristic(
            UUID.fromString("00002A24-0000-1000-8000-00805F9B34FB"),
            BluetoothGattCharacteristic.PROPERTY_READ,
            BluetoothGattCharacteristic.PERMISSION_READ
        )

        // Firmware Revision (0x2A26)
        val firmwareChar = BluetoothGattCharacteristic(
            UUID.fromString("00002A26-0000-1000-8000-00805F9B34FB"),
            BluetoothGattCharacteristic.PROPERTY_READ,
            BluetoothGattCharacteristic.PERMISSION_READ
        )

        // Hardware Revision (0x2A27)
        val hardwareChar = BluetoothGattCharacteristic(
            UUID.fromString("00002A27-0000-1000-8000-00805F9B34FB"),
            BluetoothGattCharacteristic.PROPERTY_READ,
            BluetoothGattCharacteristic.PERMISSION_READ
        )

        // Software Revision (0x2A28)
        val softwareChar = BluetoothGattCharacteristic(
            UUID.fromString("00002A28-0000-1000-8000-00805F9B34FB"),
            BluetoothGattCharacteristic.PROPERTY_READ,
            BluetoothGattCharacteristic.PERMISSION_READ
        )

        val commandChar = BluetoothGattCharacteristic(
            UUID.fromString("0000FFF1-0000-1000-8000-00805F9B34FB"),
            BluetoothGattCharacteristic.PROPERTY_WRITE,
            BluetoothGattCharacteristic.PERMISSION_WRITE
        )

        val responseChar = BluetoothGattCharacteristic(
            UUID.fromString("0000FFF2-0000-1000-8000-00805F9B34FB"),
            BluetoothGattCharacteristic.PROPERTY_NOTIFY,
            BluetoothGattCharacteristic.PERMISSION_READ
        )

        manufacturerChar.value = "MasterCoding".toByteArray()
        modelNumberChar.value = "BLE-Nexus".toByteArray()
        firmwareChar.value = "1.0.0".toByteArray()
        hardwareChar.value = "v1".toByteArray()
        softwareChar.value = "v1.2".toByteArray()

        deviceInfoService.addCharacteristic(manufacturerChar)
        deviceInfoService.addCharacteristic(modelNumberChar)
        deviceInfoService.addCharacteristic(firmwareChar)
        deviceInfoService.addCharacteristic(hardwareChar)
        deviceInfoService.addCharacteristic(softwareChar)
        deviceInfoService.addCharacteristic(commandChar)
        deviceInfoService.addCharacteristic(responseChar)



        gattServer?.addService(deviceInfoService)
    }
}