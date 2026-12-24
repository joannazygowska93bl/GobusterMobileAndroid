package pl.mobile.gobustergui;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    EditText target, wordlist, threads, extensions;
    TextView status, output;
    Process process;
    DevicePolicyManager devicePolicyManager;
    ComponentName deviceAdmin;
    static final int REQUEST_DEVICE_ADMIN = 1001;
    static final int REQUEST_ALL_FILES = 1002;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24,24,24,24);
        root.setBackgroundColor(0xFFF4F6F8);
        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content);
        TextView title = new TextView(this);
        title.setText("Gobuster Mobile");
        title.setTextSize(26);
        title.setTextColor(0xFF12352A);
        content.addView(title);
        TextView info = new TextView(this);
        info.setText("Samodzielny silnik Gobuster ARM64 w APK. Testuj wyłącznie systemy, na których masz zgodę.");
        info.setPadding(0,8,0,16);
        content.addView(info);
        target = field(content,"Adres URL","https://example.org");
        wordlist = field(content,"Pełna ścieżka do wordlisty","/sdcard/Download/wordlist.txt");
        threads = field(content,"Liczba wątków (1–50)","10");
        threads.setInputType(2);
        extensions = field(content,"Rozszerzenia (opcjonalnie: php,txt)","");
        Button start = new Button(this); start.setText("URUCHOM"); content.addView(start);
        Button stop = new Button(this); stop.setText("ZATRZYMAJ"); content.addView(stop);
        status = new TextView(this); status.setText("Gotowy"); status.setPadding(0,12,0,8); content.addView(status);
        output = new TextView(this); output.setTextIsSelectable(true); output.setTextSize(12); output.setTypeface(android.graphics.Typeface.MONOSPACE); content.addView(output);
        Button allFiles = new Button(this); allFiles.setText("DOSTĘP DO WSZYSTKICH PLIKÓW"); content.addView(allFiles);
        Button deviceAdminButton = new Button(this); deviceAdminButton.setText("AKTYWUJ ADMINISTRACJĘ URZĄDZENIA"); content.addView(deviceAdminButton);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
        start.setOnClickListener(v -> runScan(start,stop));
        stop.setOnClickListener(v -> { if(process!=null) process.destroy(); status.setText("Zatrzymywanie…"); });
        allFiles.setOnClickListener(v -> requestAllFilesAccess());
        devicePolicyManager = (DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE);
        deviceAdmin = new ComponentName(this, GobusterDeviceAdminReceiver.class);
        deviceAdminButton.setOnClickListener(v -> requestDeviceAdmin());
        updateSystemAccessStatus();
    }

    EditText field(LinearLayout parent,String label,String value) {
        TextView l=new TextView(this); l.setText(label); l.setPadding(0,12,0,2); parent.addView(l);
        EditText e=new EditText(this); e.setSingleLine(true); e.setText(value); parent.addView(e); return e;
    }

    void requestAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            try {
                Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivityForResult(intent, REQUEST_ALL_FILES);
            } catch (Exception e) {
                startActivityForResult(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION), REQUEST_ALL_FILES);
            }
        } else {
            output.append("\nDostęp do plików już aktywny.\n");
        }
    }

    void requestDeviceAdmin() {
        if (devicePolicyManager.isAdminActive(deviceAdmin)) {
            output.append("\nAdministracja urządzeniem już aktywna.\n");
            return;
        }
        Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
        intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, deviceAdmin);
        intent.putExtra(
            DevicePolicyManager.EXTRA_ADD_EXPLANATION,
            "Aktywuj administrację, aby aplikacja mogła blokować urządzenie i zarządzać polityką bezpieczeństwa.");
        startActivityForResult(intent, REQUEST_DEVICE_ADMIN);
    }

    void updateSystemAccessStatus() {
        boolean admin = devicePolicyManager != null && devicePolicyManager.isAdminActive(deviceAdmin);
        boolean allFiles = Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager();
        status.setText("Gotowy | Pliki: " + (allFiles ? "tak" : "brak") + " | Admin: " + (admin ? "tak" : "brak"));
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateSystemAccessStatus();
    }

    void runScan(Button start, Button stop) {
        String u=target.getText().toString().trim(), w=wordlist.getText().toString().trim(), ext=extensions.getText().toString().trim();
        Uri uri=Uri.parse(u);
        if(uri.getHost()==null || !("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))) { target.setError("Wpisz poprawny URL http(s)"); return; }
        File list=new File(w);
        if(!list.isFile() || !list.canRead()) { wordlist.setError("Plik nie istnieje lub nie można go odczytać"); return; }
        int n; try { n=Integer.parseInt(threads.getText().toString().trim()); } catch(Exception e) { n=0; }
        if(n<1 || n>50) { threads.setError("Zakres 1–50"); return; }
        File bin=new File(getApplicationInfo().nativeLibraryDir,"libgobuster.so");
        if(!bin.exists()) { status.setText("Brak silnika w APK dla tej architektury."); return; }
        ArrayList<String> cmd=new ArrayList<>(Arrays.asList(bin.getAbsolutePath(),"dir","-u",u,"-w",w,"-t",String.valueOf(n),"--no-color"));
        if(!ext.isEmpty()) { if(!ext.matches("[A-Za-z0-9,._-]+")) { extensions.setError("Nieprawidłowe rozszerzenia"); return; } cmd.add("-x"); cmd.add(ext); }
        start.setEnabled(false); stop.setEnabled(true); output.setText(""); status.setText("Uruchamianie silnika…");
        new Thread(() -> {
            try {
                process=new ProcessBuilder(cmd).redirectErrorStream(true).start();
                try(BufferedReader br=new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                    String line; while((line=br.readLine())!=null) { final String s=line; runOnUiThread(() -> output.append(s+"\n")); }
                }
                int code=process.waitFor(); runOnUiThread(() -> status.setText("Zakończono, kod: "+code));
            } catch(Exception e) { runOnUiThread(() -> { status.setText("Błąd uruchamiania"); output.append(e.toString()+"\n"); }); }
            finally { process=null; runOnUiThread(() -> { start.setEnabled(true); stop.setEnabled(false); }); }
        }).start();
    }
}