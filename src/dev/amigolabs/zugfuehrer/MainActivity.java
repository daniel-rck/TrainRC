package dev.amigolabs.zugfuehrer;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import org.json.JSONObject;

public class MainActivity extends Activity implements Train.Listener {
    private WebView web;
    private Train train;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        train = new Train(this, this);
        web = new WebView(this);
        web.setBackgroundColor(0xff17352b);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setTextZoom(100);
        web.addJavascriptInterface(new Bridge(), "Zug");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    /** Aufrufe aus der Oberfläche; kommen auf einem eigenen Thread an. */
    private class Bridge {
        @JavascriptInterface public void connect() { ui(new Runnable() { public void run() { begin(); } }); }
        @JavascriptInterface public void disconnect() { ui(new Runnable() { public void run() { train.disconnect(); } }); }
        @JavascriptInterface public void send(final String hex) { ui(new Runnable() { public void run() { train.send(Train.fromHex(hex)); } }); }
    }

    private void ui(Runnable r) { runOnUiThread(r); }

    private void begin() {
        String[] need = Build.VERSION.SDK_INT >= 31
            ? new String[]{"android.permission.BLUETOOTH_SCAN", "android.permission.BLUETOOTH_CONNECT"}
            : new String[]{"android.permission.ACCESS_FINE_LOCATION"};
        for (String p : need) {
            if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) { requestPermissions(need, 1); return; }
        }
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        if (adapter == null) { onTrain("error", "Dieses Handy hat kein Bluetooth."); return; }
        if (!adapter.isEnabled()) { startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), 2); return; }
        train.connect();
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        boolean ok = results.length > 0;
        for (int r : results) ok &= r == PackageManager.PERMISSION_GRANTED;
        if (ok) begin();
        else onTrain("error", "Ohne die Bluetooth-Berechtigung findet die App den Zug nicht. Du kannst sie in den App-Einstellungen erlauben.");
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        if (code != 2) return;
        if (result == RESULT_OK) begin(); else onTrain("error", "Bluetooth ist ausgeschaltet.");
    }

    @Override public void onTrain(String event, String data) {
        if (web != null) web.evaluateJavascript("onTrain(" + JSONObject.quote(event) + "," + JSONObject.quote(data) + ")", null);
    }

    /** Ist die App nicht mehr zu sehen, soll der Zug nicht allein weiterfahren. */
    @Override protected void onStop() { super.onStop(); train.halt(); }

    @Override protected void onDestroy() {
        train.shutdown();
        WebView w = web; web = null;
        w.destroy();
        super.onDestroy();
    }
}
