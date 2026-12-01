package org.kousaka.networklocation;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.SystemClock;
import android.os.WorkSource;
import android.telephony.CellLocation;
import android.telephony.TelephonyManager;
import android.telephony.cdma.CdmaCellLocation;
import android.util.Log;


import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.KeyStore;
import java.security.cert.CertificateFactory;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;

public class NetworkLocationProviderService extends android.app.Service {
    private static final String TAG = "KousakaNetworkLocation";
    private static final String ENDPOINT = "https://api.beacondb.net/v1/geolocate";
    private NetworkProvider provider;

    @Override
    public void onCreate() {
        super.onCreate();
        provider = new NetworkProvider(this);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return provider.getBinder();
    }

    private static final class NetworkProvider extends com.android.location.provider.LocationProvider {
        private final Context context;
        private final WifiManager wifi;
        private final ConnectivityManager connectivity;
        private final TelephonyManager telephony;
        private final Handler handler = new Handler();
        private boolean enabled;
        private boolean tracking;
        private boolean requestInFlight;
        private long minTime = 60000L;
        private long lastRequest;
        private long lastStatusUpdate;
        private Location lastLocation;

        private final Runnable scanRunnable = new Runnable() {
            public void run() {
                if (!enabled || !tracking) return;
                boolean scanStarted = false;
                if (wifi != null && wifi.isWifiEnabled()) {
                    scanStarted = wifi.startScan();
                }
                // A disabled Wi-Fi radio cannot produce a scan-results broadcast. Still
                // query cell-only observations so CDMA network location keeps working.
                if (!scanStarted) requestLocation();
                handler.postDelayed(this, Math.max(60000L, minTime));
            }
        };

        private final BroadcastReceiver scanReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                requestLocation();
            }
        };

        NetworkProvider(Context context) {
            this.context = context;
            wifi = (WifiManager) context.getSystemService(Context.WIFI_SERVICE);
            connectivity = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            telephony = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
            IntentFilter filter = new IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION);
            context.registerReceiver(scanReceiver, filter);
        }

        public boolean onRequiresNetwork() { return true; }
        public boolean onRequiresSatellite() { return false; }
        public boolean onRequiresCell() { return false; }
        public boolean onHasMonetaryCost() { return false; }
        public boolean onSupportsAltitude() { return false; }
        public boolean onSupportsSpeed() { return false; }
        public boolean onSupportsBearing() { return false; }
        public int onGetPowerRequirement() { return Criteria.POWER_LOW; }
        public boolean onMeetsCriteria(Criteria criteria) { return criteria.getAccuracy() != Criteria.ACCURACY_FINE; }
        public int onGetAccuracy() { return Criteria.ACCURACY_COARSE; }
        public int onGetStatus(Bundle extras) {
            NetworkInfo info = connectivity == null ? null : connectivity.getActiveNetworkInfo();
            return info != null && info.isConnected() ? android.location.LocationProvider.AVAILABLE : android.location.LocationProvider.TEMPORARILY_UNAVAILABLE;
        }
        public long onGetStatusUpdateTime() { return lastStatusUpdate; }
        public String onGetInternalState() {
            return "enabled=" + enabled + ", tracking=" + tracking + ", requestInFlight=" + requestInFlight
                    + ", lastLocation=" + (lastLocation == null ? "none" : lastLocation.toString());
        }

        public synchronized void onEnable() {
            enabled = true;
            lastStatusUpdate = SystemClock.elapsedRealtime();
            if (tracking) scheduleScan();
        }

        public synchronized void onDisable() {
            enabled = false;
            tracking = false;
            handler.removeCallbacks(scanRunnable);
            lastStatusUpdate = SystemClock.elapsedRealtime();
        }

        public synchronized void onEnableLocationTracking(boolean enable) {
            tracking = enable;
            if (enable && enabled) scheduleScan();
            else handler.removeCallbacks(scanRunnable);
        }

        public synchronized void onSetMinTime(long time, WorkSource source) {
            minTime = Math.max(60000L, time);
            if (enabled && tracking) scheduleScan();
        }

        public void onUpdateNetworkState(int state, NetworkInfo info) {
            if (state == android.location.LocationProvider.AVAILABLE && enabled && tracking && wifi != null && wifi.isWifiEnabled()) {
                if (!wifi.startScan()) requestLocation();
            }
        }

        public void onUpdateLocation(Location location) { }
        public boolean onSendExtraCommand(String command, Bundle extras) { return false; }
        public void onAddListener(int uid, WorkSource source) { }
        public void onRemoveListener(int uid, WorkSource source) { }

        private void scheduleScan() {
            handler.removeCallbacks(scanRunnable);
            handler.post(scanRunnable);
        }

        private void requestLocation() {
            final JSONArray accessPoints = new JSONArray();
            try {
                List<ScanResult> results = wifi == null || !wifi.isWifiEnabled()
                        ? null : wifi.getScanResults();
                if (results != null) {
                    Set<String> seen = new HashSet<String>();
                    for (ScanResult result : results) {
                        if (result.BSSID == null || !seen.add(result.BSSID)) continue;
                        JSONObject ap = new JSONObject();
                        ap.put("macAddress", result.BSSID);
                        ap.put("signalStrength", result.level);
                        accessPoints.put(ap);
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "Unable to read Wi-Fi scan results", e);
                return;
            }
            final JSONArray cellTowers = getCdmaCellObservation();
            if (accessPoints.length() == 0 && cellTowers.length() == 0) return;

            synchronized (this) {
                long now = System.currentTimeMillis();
                if (!enabled || !tracking || requestInFlight || now - lastRequest < 60000L) return;
                requestInFlight = true;
                lastRequest = now;
            }

            final String body;
            try {
                JSONObject request = new JSONObject();
                request.put("wifiAccessPoints", accessPoints);
                request.put("cellTowers", cellTowers);
                if (cellTowers.length() > 0) request.put("radioType", "cdma");
                body = request.toString();
            } catch (Exception e) {
                synchronized (this) { requestInFlight = false; }
                Log.w(TAG, "Unable to encode Wi-Fi observation", e);
                return;
            }

            new Thread(new Runnable() {
                public void run() {
                    HttpURLConnection connection = null;
                    try {
                        installTlsProvider();
                        connection = (HttpURLConnection) new URL(ENDPOINT).openConnection();
                        if (connection instanceof HttpsURLConnection) {
                            ((HttpsURLConnection) connection).setSSLSocketFactory(createBeaconDbSocketFactory());
                        }
                        connection.setConnectTimeout(15000);
                        connection.setReadTimeout(15000);
                        connection.setRequestMethod("POST");
                        connection.setRequestProperty("Content-Type", "application/json");
                        connection.setRequestProperty("User-Agent", "Project-Kousaka/CM9");
                        connection.setDoOutput(true);
                        OutputStream output = connection.getOutputStream();
                        output.write(body.getBytes("UTF-8"));
                        output.close();
                        int status = connection.getResponseCode();
                        if (status < 200 || status >= 300) {
                            Log.w(TAG, "BeaconDB returned HTTP " + status);
                            return;
                        }
                        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                        InputStream input = connection.getInputStream();
                        byte[] buffer = new byte[1024];
                        int count;
                        while ((count = input.read(buffer)) != -1) bytes.write(buffer, 0, count);
                        input.close();
                        JSONObject response = new JSONObject(new String(bytes.toByteArray(), "UTF-8"));
                        JSONObject coordinates = response.getJSONObject("location");
                        Location location = new Location(LocationManager.NETWORK_PROVIDER);
                        location.setLatitude(coordinates.getDouble("lat"));
                        location.setLongitude(coordinates.getDouble("lng"));
                        location.setAccuracy((float) response.optDouble("accuracy", 25000.0));
                        location.setTime(System.currentTimeMillis());
                        synchronized (NetworkProvider.this) {
                            if (enabled && tracking) {
                                lastLocation = location;
                                lastStatusUpdate = SystemClock.elapsedRealtime();
                                reportLocation(location);
                                Log.i(TAG, "Reported BeaconDB network location " + location);
                            }
                        }
                    } catch (Exception e) {
                        Log.w(TAG, "BeaconDB network location request failed", e);
                    } finally {
                        if (connection != null) connection.disconnect();
                        synchronized (NetworkProvider.this) { requestInFlight = false; }
                    }
                }
            }, "BeaconDB-location").start();
        }

        private JSONArray getCdmaCellObservation() {
            JSONArray towers = new JSONArray();
            if (telephony == null) return towers;
            try {
                CellLocation current = telephony.getCellLocation();
                if (!(current instanceof CdmaCellLocation)) return towers;
                CdmaCellLocation cell = (CdmaCellLocation) current;
                String operator = telephony.getNetworkOperator();
                if (operator == null || operator.length() < 3) return towers;
                int mcc = Integer.parseInt(operator.substring(0, 3));
                if (cell.getSystemId() < 0 || cell.getNetworkId() < 0 || cell.getBaseStationId() < 0) return towers;

                JSONObject tower = new JSONObject();
                tower.put("radioType", "cdma");
                tower.put("mobileCountryCode", mcc);
                tower.put("mobileNetworkCode", cell.getSystemId());
                tower.put("locationAreaCode", cell.getNetworkId());
                tower.put("cellId", cell.getBaseStationId());
                towers.put(tower);
            } catch (Exception e) {
                Log.w(TAG, "Unable to read CDMA cell observation", e);
            }
            return towers;
        }

        private void installTlsProvider() {
            try {
                Context gms = context.createPackageContext("com.google.android.gms",
                        Context.CONTEXT_INCLUDE_CODE | Context.CONTEXT_IGNORE_SECURITY);
                Class<?> installer = gms.getClassLoader().loadClass(
                        "com.google.android.gms.common.security.ProviderInstallerImpl");
                installer.getMethod("insertProvider", Context.class).invoke(null, context);
            } catch (Exception e) {
                Log.w(TAG, "Could not install the bundled GmsCore TLS provider", e);
            }
        }

        private javax.net.ssl.SSLSocketFactory createBeaconDbSocketFactory() throws Exception {
            CertificateFactory certificates = CertificateFactory.getInstance("X.509");
            KeyStore trustStore = KeyStore.getInstance(KeyStore.getDefaultType());
            trustStore.load(null, null);
            InputStream root = context.getResources().openRawResource(R.raw.isrg_root_x1);
            try {
                trustStore.setCertificateEntry("ISRG Root X1", certificates.generateCertificate(root));
            } finally {
                root.close();
            }
            TrustManagerFactory managers = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            managers.init(trustStore);
            SSLContext ssl = SSLContext.getInstance("TLS");
            ssl.init(null, managers.getTrustManagers(), null);
            return ssl.getSocketFactory();
        }
    }
}
