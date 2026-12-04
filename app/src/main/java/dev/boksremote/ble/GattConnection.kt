package dev.boksremote.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.UUID

/**
 * [Gatt] over Android's [BluetoothGatt]. Android drops a GATT operation issued while
 * another is in flight, so every operation runs under [opLock] and waits for its own
 * callback before the next one starts.
 */
@SuppressLint("MissingPermission") // callers obtain BLUETOOTH_CONNECT before constructing this
class GattConnection(private val context: Context, private val device: BluetoothDevice) : Gatt {

    private val _state = MutableStateFlow(Gatt.State.DISCONNECTED)
    override val state: StateFlow<Gatt.State> = _state

    private val _notifications = MutableSharedFlow<Notification>(
        extraBufferCapacity = 256, onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    override val notifications: SharedFlow<Notification> = _notifications

    private var gatt: BluetoothGatt? = null
    private val opLock = Mutex()
    private var pending: CompletableDeferred<Any?>? = null
    private var connectResult: CompletableDeferred<Unit>? = null

    override var mtu: Int = 23
        private set

    private val callback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                g.discoverServices()
            } else if (newState == BluetoothProfile.STATE_CONNECTED) {
                // Connected with an error status: fail now rather than wait out the connect timeout.
                connectResult?.completeExceptionally(GattException("connection failed (status $status)"))
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                lost(g, "connection failed (status $status)")
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) connectResult?.complete(Unit)
            else connectResult?.completeExceptionally(GattException("service discovery failed ($status)"))
        }

        override fun onMtuChanged(g: BluetoothGatt, mtu: Int, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) this@GattConnection.mtu = mtu
            pending?.complete(mtu)
        }

        override fun onCharacteristicRead(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) pending?.complete(value)
            else pending?.completeExceptionally(GattException("read ${c.uuid} failed ($status)"))
        }

        override fun onCharacteristicWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) pending?.complete(Unit)
            else pending?.completeExceptionally(GattException("write ${c.uuid} failed ($status)"))
        }

        override fun onDescriptorWrite(g: BluetoothGatt, d: BluetoothGattDescriptor, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) pending?.complete(Unit)
            else pending?.completeExceptionally(GattException("descriptor write failed ($status)"))
        }

        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray) {
            _notifications.tryEmit(Notification(c.uuid, value))
        }
    }

    private fun lost(g: BluetoothGatt, why: String) {
        _state.value = Gatt.State.DISCONNECTED
        connectResult?.completeExceptionally(GattException(why))
        pending?.completeExceptionally(GattException("disconnected"))
        g.close()
        if (gatt === g) gatt = null
    }

    // Switching Bluetooth off kills the handle without an onConnectionStateChange, so without this
    // the link would look up forever while every write fails with DeadObjectException.
    private val adapterOff = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            val s = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
            if (s == BluetoothAdapter.STATE_TURNING_OFF || s == BluetoothAdapter.STATE_OFF) gatt?.let { lost(it, "Bluetooth switched off") }
        }
    }
    private var watching = false

    override suspend fun connect(timeoutMs: Long) {
        // A stale handle from an earlier session would otherwise stay registered with the stack.
        gatt?.let { it.disconnect(); it.close() }
        if (!watching) {
            context.registerReceiver(adapterOff, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED))
            watching = true
        }
        _state.value = Gatt.State.CONNECTING
        val result = CompletableDeferred<Unit>()
        connectResult = result
        gatt = device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
        try {
            withTimeout(timeoutMs) { result.await() }
        } catch (e: Exception) {
            disconnect()
            throw e
        }
        _state.value = Gatt.State.READY
    }

    override fun disconnect() {
        if (watching) {
            context.unregisterReceiver(adapterOff)
            watching = false
        }
        gatt?.let { it.disconnect(); it.close() }
        gatt = null
        _state.value = Gatt.State.DISCONNECTED
    }

    override fun hasService(service: UUID) = gatt?.getService(service) != null
    override fun hasCharacteristic(characteristic: UUID) = find(characteristic) != null

    override suspend fun requestMtu(desired: Int): Int = op { gatt().requestMtu(desired) } as Int

    override suspend fun read(characteristic: UUID): ByteArray {
        val c = require(characteristic)
        return op { gatt().readCharacteristic(c) } as ByteArray
    }

    override suspend fun write(characteristic: UUID, value: ByteArray, withResponse: Boolean) {
        val c = require(characteristic)
        val type = if (withResponse) BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        else BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        op { gatt().writeCharacteristic(c, value, type) == BluetoothStatusCodes.SUCCESS }
    }

    override suspend fun enableNotifications(characteristic: UUID) {
        val c = require(characteristic)
        val g = gatt()
        g.setCharacteristicNotification(c, true)
        val cccd = c.getDescriptor(CCCD) ?: return
        val value = if (c.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0)
            BluetoothGattDescriptor.ENABLE_INDICATION_VALUE else BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        op { g.writeDescriptor(cccd, value) == BluetoothStatusCodes.SUCCESS }
    }

    private fun gatt() = gatt ?: throw GattException("not connected")

    // Characteristic UUIDs are unique across the speaker's services, and the legacy UART pair
    // lives under a service whose UUID differs between firmware lines, so look up by UUID alone.
    private fun find(characteristic: UUID): BluetoothGattCharacteristic? =
        gatt?.services?.firstNotNullOfOrNull { it.getCharacteristic(characteristic) }

    private fun require(characteristic: UUID) =
        find(characteristic) ?: throw GattException("characteristic $characteristic missing")

    /** Runs one GATT operation; [start] returns false if Android refused to queue it. */
    private suspend fun op(timeoutMs: Long = 5_000, start: () -> Boolean): Any? = opLock.withLock {
        val d = CompletableDeferred<Any?>()
        pending = d
        if (!start()) {
            pending = null
            throw GattException("operation rejected by stack")
        }
        // Android takes one operation at a time and refuses the next until this one's callback, so once
        // started it is waited out even if the caller is cancelled meanwhile; the cancellation lands after.
        try {
            withContext(NonCancellable) { withTimeout(timeoutMs) { d.await() } }
        } finally {
            pending = null
        }.also { currentCoroutineContext().ensureActive() }
    }

    companion object {
        val CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}
