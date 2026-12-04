package com.kudopixel.nicpixel;

import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.telephony.*;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.*;
import java.util.concurrent.*;

public final class MainActivity extends AppCompatActivity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final List<Integer> samples = new ArrayList<>();
    private List<CellReading> cells = new ArrayList<>();
    private LinearLayout content;
    private TelephonyManager radio;
    private HistoryStore history;
    private android.content.SharedPreferences prefs;
    private int page = 1;
    private boolean active, pending;
    private long lastRecorded = -1;
    private String status = "Waiting for radio measurements";
    private final Runnable tick = new Runnable() {
        @Override public void run() { refresh(); if (active) handler.postDelayed(this, 5000); }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        radio = getSystemService(TelephonyManager.class);
        history = new HistoryStore(this);
        prefs = getSharedPreferences("settings", MODE_PRIVATE);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v,insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left,bars.top,bars.right,bars.bottom); return insets;
        });
        MaterialToolbar toolbar = new MaterialToolbar(this); toolbar.setTitle("NicPixel");
        root.addView(toolbar,new LinearLayout.LayoutParams(-1,dp(56)));
        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setPadding(dp(20),dp(12),dp(20),dp(24));
        scroll.addView(content); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        BottomNavigationView nav = new BottomNavigationView(this);
        nav.getMenu().add(0,1,0,"Overview").setIcon(R.drawable.ic_overview);
        nav.getMenu().add(0,2,1,"Cells").setIcon(R.drawable.ic_cells);
        nav.getMenu().add(0,3,2,"History").setIcon(R.drawable.ic_history);
        nav.getMenu().add(0,4,3,"Settings").setIcon(R.drawable.ic_settings);
        nav.setOnItemSelectedListener(item -> { page=item.getItemId(); render(); return true; });
        root.addView(nav); setContentView(root); render();
    }
    @Override protected void onStart() { super.onStart(); active=true; handler.post(tick); }
    @Override protected void onStop() { active=false; handler.removeCallbacks(tick); super.onStop(); }
    @Override protected void onDestroy() { worker.shutdown(); super.onDestroy(); }
    private boolean permitted() { return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED; }
    private void requestPermission() { requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.READ_PHONE_STATE},10); }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(request,permissions,results); refresh(); render();
    }
    private void refresh() {
        if (!permitted()) { status="Precise location permission required"; if(page<=2) render(); return; }
        if (radio==null || !getPackageManager().hasSystemFeature(PackageManager.FEATURE_TELEPHONY)) { status="Cellular radio unavailable"; if(page<=2) render(); return; }
        if(pending) return;
        pending=true;
        worker.execute(() -> {
            try {
                if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    fail("Precise location permission required");
                    return;
                }
                List<CellInfo> cached = radio.getAllCellInfo();
                if (Build.VERSION.SDK_INT < 29) { deliver(cached); return; }
                List<TelephonyManager> radios = new ArrayList<>();
                if (checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                    SubscriptionManager subscriptions = getSystemService(SubscriptionManager.class);
                    if (subscriptions != null) {
                        List<SubscriptionInfo> activeSubscriptions = subscriptions.getActiveSubscriptionInfoList();
                        if (activeSubscriptions != null) for (SubscriptionInfo sub : activeSubscriptions)
                            radios.add(radio.createForSubscriptionId(sub.getSubscriptionId()));
                    }
                }
                if (radios.isEmpty()) radios.add(radio);
                collectUpdates(radios, cached);
            } catch (SecurityException e) { fail("Location permission or radio access denied."); }
            catch(RuntimeException e) { fail("Radio information unavailable. Check location services."); }
        });
    }
    @androidx.annotation.RequiresApi(29)
    private void collectUpdates(List<TelephonyManager> radios, List<CellInfo> cached) {
        List<CellInfo> merged = new ArrayList<>();
        if (cached != null) merged.addAll(cached);
        int[] remaining = {radios.size()};
        boolean[] finished = {false};
        Runnable finish = () -> {
            if (finished[0]) return;
            finished[0] = true;
            deliver(merged);
        };
        handler.postDelayed(() -> {
            if (!worker.isShutdown()) worker.execute(finish);
        }, 4000);
        for (TelephonyManager manager : radios) {
            try {
                if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    if (--remaining[0] == 0) finish.run();
                    continue;
                }
                manager.requestCellInfoUpdate(worker, new TelephonyManager.CellInfoCallback() {
                    @Override public void onCellInfo(List<CellInfo> info) {
                        if (finished[0]) return;
                        if (info != null) merged.addAll(info);
                        if (--remaining[0] == 0) finish.run();
                    }
                    @Override public void onError(int code, Throwable detail) {
                        if (!finished[0] && --remaining[0] == 0) finish.run();
                    }
                });
            } catch (SecurityException e) {
                if (--remaining[0] == 0) finish.run();
            } catch (RuntimeException e) {
                if (--remaining[0] == 0) finish.run();
            }
        }
    }
    private void fail(String message) { handler.post(() -> { pending=false; status=message; if(active && page<=2) render(); }); }
    private void deliver(List<CellInfo> info) {
        List<CellReading> next = new ArrayList<>();
        Map<String, CellReading> unique = new LinkedHashMap<>();
        if (info != null) for (CellInfo cell : info) {
            CellReading reading = new CellReading(cell);
            String key = reading.technology + "|" + reading.identity + "|" + cellIdentityKey(cell);
            CellReading previous = unique.get(key);
            if (previous == null || reading.timestamp > previous.timestamp ||
                    (reading.timestamp == previous.timestamp && reading.registered && !previous.registered))
                unique.put(key, reading);
        }
        next.addAll(unique.values());
        Collections.sort(next, (a,b)->Boolean.compare(b.registered,a.registered));
        handler.post(() -> {
            pending=false; if(!active) return;
            cells=next; status=next.isEmpty()?"No cells reported. Check location services.":"Radio-reported cells · "+next.size();
            for(CellReading r:next) if(r.registered && r.hasSignal()) {
                if(r.timestamp!=lastRecorded) {
                    lastRecorded=r.timestamp; samples.add(r.dbm); if(samples.size()>60) samples.remove(0);
                    if(prefs.getBoolean("record",false)) worker.execute(()->history.add(r));
                }
                break;
            }
            if(page<=2) render();
        });
    }
    private String cellIdentityKey(CellInfo cell) {
        if (Build.VERSION.SDK_INT >= 30) return cell.getCellIdentity().toString();
        if (cell instanceof CellInfoLte) return ((CellInfoLte) cell).getCellIdentity().toString();
        if (cell instanceof CellInfoGsm) return ((CellInfoGsm) cell).getCellIdentity().toString();
        if (cell instanceof CellInfoWcdma) return ((CellInfoWcdma) cell).getCellIdentity().toString();
        if (cell instanceof CellInfoCdma) return ((CellInfoCdma) cell).getCellIdentity().toString();
        if (Build.VERSION.SDK_INT >= 29 && cell instanceof CellInfoNr) return ((CellInfoNr) cell).getCellIdentity().toString();
        if (Build.VERSION.SDK_INT >= 29 && cell instanceof CellInfoTdscdma) return ((CellInfoTdscdma) cell).getCellIdentity().toString();
        return cell.toString();
    }
    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    private TextView text(String value,int size) {
        TextView t=new TextView(this); t.setText(value); t.setTextSize(size); t.setPadding(0,dp(5),0,dp(5)); content.addView(t); return t;
    }
    private void heading(String value) { text(value,22).setTypeface(null,android.graphics.Typeface.BOLD); }
    private void button(String title,Runnable action) { MaterialButton b=new MaterialButton(this); b.setText(title); b.setOnClickListener(v->action.run()); content.addView(b); }
    private void separator() { View v=new View(this); v.setBackgroundColor(com.google.android.material.color.MaterialColors.getColor(v,com.google.android.material.R.attr.colorOutlineVariant)); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(1)); p.setMargins(0,dp(8),0,dp(8)); content.addView(v,p); }
    private void render() {
        content.removeAllViews();
        if(page==1 || page==2) {
            heading(page==1?"Network overview":"Observed cells"); text(status,14);
            if(!permitted()) { button("Grant location permission",this::requestPermission); return; }
            if (checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
                button("Enable multi-SIM monitoring", this::requestPermission);
            }
            int registeredCount = 0;
            for (CellReading reading : cells) if (reading.registered) registeredCount++;
            text("Registered: " + registeredCount + " · Other observed: " + (cells.size() - registeredCount), 14);
            if(page==1) {
                CellReading serving=null; for(CellReading r:cells) if(r.registered){serving=r;break;}
                text(serving==null?"No registered cell":serving.technology+" · "+CellReading.value(serving.dbm)+" dBm",30);
                if(serving!=null) { text(serving.identity,14); text(serving.details,14); }
                separator(); heading("Signal history"); text("Recent registered-cell readings (dBm)",14);
                SignalChart chart=new SignalChart(this); chart.setSamples(samples); content.addView(chart,new LinearLayout.LayoutParams(-1,dp(200)));
                text("Measurements may be cached by the modem.",12);
            } else {
                for(CellReading r:cells) {
                    text(r.technology+" · "+(r.registered?"Registered":"Not registered")+" · "+CellReading.value(r.dbm)+" dBm",18);
                    text(r.identity,14); if(!r.details.isEmpty()) text(r.details,14);
                    text("Age: "+Math.max(0,(SystemClock.elapsedRealtime()-r.timestamp)/1000)+" s",12); separator();
                }
            }
            button("Refresh",this::refresh);
        } else if(page==3) {
            heading("History"); text("Recent locally recorded measurements",14);
            LinearLayout target=content;
            worker.execute(()->{ List<String> rows=history.recent(); handler.post(()->{
                if(page!=3 || content!=target || !active) return;
                if(rows.isEmpty()) text("No saved measurements. Enable recording in Settings.",14);
                for(String row:rows){text(row,14);separator();}
            }); });
        } else {
            heading("Settings");
            MaterialSwitch record=new MaterialSwitch(this); record.setText("Record signal history"); record.setChecked(prefs.getBoolean("record",false));
            record.setOnCheckedChangeListener((v,checked)->prefs.edit().putBoolean("record",checked).apply()); content.addView(record);
            text("Recording runs only while the app is visible. Up to 5,000 readings are retained.",14);
            button("Clear history",()->new MaterialAlertDialogBuilder(this).setTitle("Clear history?").setMessage("Saved measurements will be deleted.").setNegativeButton("Cancel",null).setPositiveButton("Clear",(d,w)->worker.execute(()->history.clear())).show());
            button("Location settings",()->startActivity(new Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS)));
            separator(); heading("About"); text("NicPixel 0.1.0",16); text("Cellular network monitor. No internet permission is requested. Available cells depend on the device and modem.",14);
        }
    }
}
