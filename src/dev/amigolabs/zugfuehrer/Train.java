package dev.amigolabs.zugfuehrer;

import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.*;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;
import android.util.Log;
import java.util.ArrayDeque;
import java.util.UUID;

/**
 * Bluetooth-Verbindung zum DUPLO-Zug 10427/10428 (LEGO Wireless Protocol 3).
 * Der Zug ignoriert alles, bis er gekoppelt ist, und vergisst Kopplungen im Schlaf.
 * Deshalb: suchen, verbinden, koppeln, Akkustand abfragen; bleibt er stumm, Kopplung löschen und einmal neu.
 * Der gesamte Zustand gehört dem Main-Thread.
 */
class Train {
    interface Listener { void onTrain(String event, String data); }

    private static final String TAG = "Zug";
    private static final UUID SERVICE = UUID.fromString("00001623-1212-efde-1623-785feabcd123");
    private static final UUID CHARACTERISTIC = UUID.fromString("00001624-1212-efde-1623-785feabcd123");
    private static final UUID CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
    private static final byte[] BATTERY = fromHex("0500010605");
    private static final byte[] STOP = fromHex("0800813211510000");
    private static final int IDLE = 0, SCANNING = 1, CONNECTING = 2, BONDING = 3, SETUP = 4, WAITING = 5, READY = 6;
    private static final int MAX_ATTEMPTS = 3;

    private final Context ctx;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ArrayDeque<byte[]> queue = new ArrayDeque<byte[]>();
    private int state = IDLE, attempts;
    private boolean writing;
    private BluetoothLeScanner scanner;
    private BluetoothDevice device;
    private BluetoothGatt gatt;
    private BluetoothGattCharacteristic chr;

    Train(Context ctx, Listener listener) {
        this.ctx = ctx;
        this.listener = listener;
        ctx.registerReceiver(bondReceiver, new IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED));
    }

    static byte[] fromHex(String s) {
        byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        return b;
    }

    static String toHex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format("%02x", x & 0xff));
        return s.toString();
    }

    void connect() {
        if (state != IDLE) return;
        attempts = 0;
        scan();
    }

    void send(byte[] frame) {
        if (state != READY && state != WAITING) return;
        queue.add(frame);
        pump();
    }

    void halt() { if (state == READY) { queue.clear(); send(STOP); } }

    void disconnect() {
        if (state != READY) { close(); listener.onTrain("closed", ""); return; }
        halt();
        final BluetoothGatt g = gatt;
        main.postDelayed(new Runnable() { public void run() {
            if (gatt == g) { close(); listener.onTrain("closed", ""); }
        } }, 250);
    }

    void shutdown() {
        close();
        ctx.unregisterReceiver(bondReceiver);
    }

    // Suchen --------------------------------------------------------------

    private void scan() {
        attempts++;
        scanner = BluetoothAdapter.getDefaultAdapter().getBluetoothLeScanner();
        if (scanner == null) { fail("Bluetooth ist ausgeschaltet."); return; }
        enter(SCANNING, "Suche Zug …", 20000);
        scanner.startScan(null, new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), scanCallback);
    }

    private final ScanCallback scanCallback = new ScanCallback() {
        @Override public void onScanResult(int type, final ScanResult r) {
            ScanRecord rec = r.getScanRecord();
            if (rec == null) return;
            boolean lego = rec.getManufacturerSpecificData(0x0397) != null
                || (rec.getServiceUuids() != null && rec.getServiceUuids().contains(new ParcelUuid(SERVICE)));
            if (!lego) return;
            main.post(new Runnable() { public void run() {
                if (state != SCANNING) return;
                stopScan();
                device = r.getDevice();
                enter(CONNECTING, "Verbinde …", 15000);
                gatt = device.connectGatt(ctx, false, gattCallback, BluetoothDevice.TRANSPORT_LE);
            } });
        }
        @Override public void onScanFailed(final int code) {
            main.post(new Runnable() { public void run() { if (state == SCANNING) fail("Die Bluetooth-Suche ist fehlgeschlagen (Code " + code + ")."); } });
        }
    };

    private void stopScan() {
        if (scanner == null) return;
        try { scanner.stopScan(scanCallback); } catch (RuntimeException e) { Log.w(TAG, e); }
        scanner = null;
    }

    // Verbinden und koppeln ------------------------------------------------

    private final BluetoothGattCallback gattCallback = new BluetoothGattCallback() {
        @Override public void onConnectionStateChange(final BluetoothGatt g, final int status, final int now) {
            on(g, new Runnable() { public void run() {
                Log.i(TAG, "Verbindung status=" + status + " neu=" + now + " bond=" + device.getBondState());
                if (now == BluetoothProfile.STATE_CONNECTED) {
                    if (state != CONNECTING) return;
                    if (device.getBondState() == BluetoothDevice.BOND_BONDED) { discover(); return; }
                    enter(BONDING, "Kopple … (Abfrage bitte bestätigen)", 30000);
                    if (device.getBondState() == BluetoothDevice.BOND_NONE && !device.createBond()) retry("Das Koppeln ließ sich nicht starten.");
                } else if (now == BluetoothProfile.STATE_DISCONNECTED) {
                    if (state == READY) { close(); listener.onTrain("closed", ""); }
                    else retry("Die Verbindung ist abgebrochen (Code " + status + ").");
                }
            } });
        }
        @Override public void onServicesDiscovered(final BluetoothGatt g, final int status) {
            on(g, new Runnable() { public void run() {
                if (state != SETUP || chr != null) return;
                BluetoothGattService s = g.getService(SERVICE);
                BluetoothGattCharacteristic c = s == null ? null : s.getCharacteristic(CHARACTERISTIC);
                BluetoothGattDescriptor d = c == null ? null : c.getDescriptor(CCCD);
                if (d == null) { retry("Das gefundene Gerät sieht nicht nach dem Zug aus."); return; }
                chr = c;
                g.setCharacteristicNotification(c, true);
                d.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
                if (!g.writeDescriptor(d)) retry("Der Zug nimmt keine Anmeldung an.");
            } });
        }
        @Override public void onDescriptorWrite(final BluetoothGatt g, BluetoothGattDescriptor d, final int status) {
            on(g, new Runnable() { public void run() {
                if (state != SETUP) return;
                if (status != BluetoothGatt.GATT_SUCCESS) { retry("Der Zug lehnt die Anmeldung ab (Code " + status + ")."); return; }
                enter(WAITING, "Warte auf Antwort …", 8000);
                main.postDelayed(ask, 500);
            } });
        }
        @Override public void onCharacteristicWrite(final BluetoothGatt g, BluetoothGattCharacteristic c, int status) {
            on(g, new Runnable() { public void run() { written(); } });
        }
        @Override public void onCharacteristicChanged(final BluetoothGatt g, BluetoothGattCharacteristic c) {
            final byte[] v = c.getValue().clone();
            on(g, new Runnable() { public void run() {
                if (state == WAITING) {
                    if (v.length < 6 || v[2] != 0x01 || v[3] != 0x06) return; // erst die Akku-Antwort beweist die Kopplung
                    main.removeCallbacks(ask);
                    enter(READY, null, 0);
                    listener.onTrain("ready", "");
                }
                if (state == READY) listener.onTrain("data", toHex(v));
            } });
        }
    };

    private final Runnable ask = new Runnable() { public void run() {
        if (state != WAITING) return;
        send(BATTERY);
        main.postDelayed(this, 1000);
    } };

    private final BroadcastReceiver bondReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            BluetoothDevice d = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
            if (state != BONDING || d == null || !d.equals(device)) return;
            int now = i.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE);
            Log.i(TAG, "Kopplung neu=" + now);
            if (now == BluetoothDevice.BOND_BONDED) discover();
            else if (now == BluetoothDevice.BOND_NONE) retry("Das Koppeln hat nicht geklappt.");
        }
    };

    private void discover() {
        enter(SETUP, "Richte ein …", 12000);
        final BluetoothGatt g = gatt;
        main.postDelayed(new Runnable() { public void run() {
            if (g == gatt && state == SETUP && !g.discoverServices()) retry("Der Zug antwortet nicht.");
        } }, 600);
    }

    /** Entfernt eine veraltete Kopplung; dafür gibt es keine öffentliche Android-API. */
    private void unbond() {
        if (device == null || device.getBondState() == BluetoothDevice.BOND_NONE) return;
        try { BluetoothDevice.class.getMethod("removeBond").invoke(device); } catch (Exception e) { Log.w(TAG, "removeBond", e); }
    }

    // Senden: immer nur ein Frame gleichzeitig -------------------------------

    private void pump() {
        if (writing || chr == null || queue.isEmpty()) return;
        chr.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE);
        chr.setValue(queue.peek());
        writing = true;
        if (gatt.writeCharacteristic(chr)) { queue.poll(); main.postDelayed(written, 1000); }
        else main.postDelayed(written, 50); // belegt: denselben Frame gleich noch einmal
    }

    private final Runnable written = new Runnable() { public void run() { written(); } };

    private void written() {
        main.removeCallbacks(written);
        writing = false;
        pump();
    }

    // Zustand ----------------------------------------------------------------

    private void on(final BluetoothGatt g, final Runnable r) {
        main.post(new Runnable() { public void run() { if (g == gatt) r.run(); } });
    }

    private void enter(int next, String text, long timeout) {
        state = next;
        main.removeCallbacks(timedOut);
        if (timeout > 0) main.postDelayed(timedOut, timeout);
        if (text != null) listener.onTrain("status", text);
    }

    private final Runnable timedOut = new Runnable() { public void run() {
        if (state == SCANNING) fail("Kein Zug gefunden. Weck ihn mit dem grünen Knopf an der Unterseite und schließ die LEGO-App.");
        else {
            retry("Der Zug antwortet nicht.");
        }
    } };

    private void retry(String why) {
        Log.w(TAG, "Versuch " + attempts + ": " + why);
        if (state != CONNECTING) unbond(); // eine veraltete Kopplung würde jeden weiteren Versuch scheitern lassen
        if (attempts >= MAX_ATTEMPTS) { fail(why + " Schalte den Zug aus und wieder ein und versuch es noch einmal."); return; }
        close();
        enter(CONNECTING, "Neuer Versuch …", 0);
        main.postDelayed(rescan, 1500);
    }

    private final Runnable rescan = new Runnable() { public void run() { scan(); } };

    private void fail(String why) { close(); listener.onTrain("error", why); }

    private void close() {
        stopScan();
        main.removeCallbacks(timedOut);
        main.removeCallbacks(ask);
        main.removeCallbacks(written);
        main.removeCallbacks(rescan);
        BluetoothGatt g = gatt;
        gatt = null; chr = null; writing = false; queue.clear(); state = IDLE;
        if (g != null) { g.disconnect(); g.close(); }
    }
}
