package pl.mobile.gobustergui;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.graphics.Typeface;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final int PICK_WORDLIST = 41;
    private static final int REQUEST_ALL_FILES = 42;
    EditText target, wordlist, threads, extensions;
    TextView status, output, adminPanel;
    Process process;
    Uri pickedWordlist;
    Button start, stop;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(20,16,20,16);
        root.setBackgroundColor(0xFFF4F6F8);
        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content);
        TextView title = new TextView(this);
        title.setText("Gobuster Mobile");
        title.setTextSize(27);
        title.setTextColor(0xFF12352A);
        content.addView(title);
        TextView info = new TextView(this);
        info.setText("Samodzielny silnik Gobuster ARM64 • testuj wyłącznie systemy, na których masz zgodę.");
        info.setPadding(0,8,0,14);
        content.addView(info);

        target = field(content,"Adres URL","https://example.org");
        wordlist = field(content,"Ścieżka wordlisty","/sdcard/Download/gobuster-common-pl.txt");
        Button choose = new Button(this); choose.setText("WYBIERZ WORDLISTĘ"); content.addView(choose);
        threads = field(content,"Liczba wątków (1–50)","10");
        threads.setInputType(2);
        extensions = field(content,"Rozszerzenia (opcjonalnie: php,txt)","");
        start = new Button(this); start.setText("URUCHOM"); content.addView(start);
        stop = new Button(this); stop.setText("ZATRZYMAJ"); stop.setEnabled(false); content.addView(stop);
        status = new TextView(this); status.setPadding(0,12,0,8); content.addView(status);
        output = new TextView(this); output.setTextIsSelectable(true); output.setTextSize(12); output.setTypeface(Typeface.MONOSPACE); content.addView(output);

        Button files = new Button(this); files.setText("USTAWIENIA DOSTĘPU DO PLIKÓW"); content.addView(files);
        Button panel = new Button(this); panel.setText("PANEL ADMINISTRACYJNY"); content.addView(panel);
        adminPanel = new TextView(this);
        adminPanel.setVisibility(View.GONE);
        adminPanel.setPadding(12,12,12,12);
        content.addView(adminPanel);

        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
        choose.setOnClickListener(v -> chooseWordlist());
        start.setOnClickListener(v -> runScan());
        stop.setOnClickListener(v -> stopScan());
        files.setOnClickListener(v -> requestAllFilesAccess());
        panel.setOnClickListener(v -> {
            boolean show = adminPanel.getVisibility() != View.VISIBLE;
            adminPanel.setVisibility(show ? View.VISIBLE : View.GONE);
            refreshPanel();
        });
        refreshStatus();
    }

    EditText field(LinearLayout parent,String label,String value) {
        TextView l=new TextView(this); l.setText(label); l.setPadding(0,10,0,0); parent.addView(l);
        EditText e=new EditText(this); e.setSingleLine(true); e.setText(value); parent.addView(e); return e;
    }

    void chooseWordlist() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("text/*");
        startActivityForResult(i, PICK_WORDLIST);
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if (resultCode != RESULT_OK || data == null) return;
        if (requestCode == PICK_WORDLIST) {
            pickedWordlist = data.getData();
            if (pickedWordlist != null) {
                getContentResolver().takePersistableUriPermission(pickedWordlist, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                wordlist.setText(pickedWordlist.toString());
                output.append("Wybrano wordlistę z systemowego selektora plików.\n");
            }
        }
        if (requestCode == REQUEST_ALL_FILES) refreshStatus();
    }

    void requestAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                i.setData(Uri.parse("package:" + getPackageName()));
                startActivityForResult(i, REQUEST_ALL_FILES);
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            }
        } else {
            output.append("Dostęp do współdzielonych plików jest już dostępny.\n");
        }
    }

    void refreshStatus() {
        boolean files = Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager();
        status.setText("Gotowy • dostęp do plików: " + (files ? "włączony" : "ograniczony; użyj wyboru wordlisty"));
        refreshPanel();
    }

    void refreshPanel() {
        if (adminPanel == null) return;
        File bin = new File(getCodeCacheDir(), "gobuster-arm64");
        adminPanel.setText("PANEL ADMINISTRACYJNY\nSilnik: " + (bin.exists() && bin.canExecute() ? "plik przygotowany" : "nieprzygotowany") +
            "\nArchitektura telefonu: " + Build.SUPPORTED_ABIS[0] +
            "\nWersja Androida: " + Build.VERSION.RELEASE +
            "\nDostęp do wszystkich plików: " + (Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager() ? "tak" : "nie") +
            "\nSilnik jest wbudowany w APK; nie wymaga Termuxa.");
    }

    File prepareBinary() throws IOException {
        File bin = new File(getCodeCacheDir(), "gobuster-arm64");
        if (bin.exists() && bin.canExecute() && bin.length() > 1000000) return bin;
        try (InputStream in = getAssets().open("gobuster-arm64");
             OutputStream out = new FileOutputStream(bin)) {
            byte[] buf = new byte[65536]; int n;
            while ((n = in.read(buf)) != -1) out.write(buf,0,n);
        }
        if (!bin.setExecutable(true, true)) throw new IOException("Nie można ustawić uprawnienia wykonywania silnika.");
        if (bin.length() < 1000000) throw new IOException("Plik silnika jest niekompletny.");
        return bin;
    }

    File resolveWordlist() throws IOException {
        String value = wordlist.getText().toString().trim();
        Uri uri = pickedWordlist;
        if (uri == null && value.startsWith("content://")) uri = Uri.parse(value);
        if (uri != null && "content".equals(uri.getScheme())) {
            File copy = new File(getCacheDir(), "selected-wordlist.txt");
            try (InputStream in = getContentResolver().openInputStream(uri);
                 OutputStream out = new FileOutputStream(copy)) {
                if (in == null) throw new IOException("Nie można otworzyć wordlisty.");
                byte[] buf = new byte[16384]; int n;
                while ((n=in.read(buf))!=-1) out.write(buf,0,n);
            }
            return copy;
        }
        File f = new File(value);
        if (!f.isFile() || !f.canRead()) throw new IOException("Nie można odczytać wordlisty. Użyj przycisku WYBIERZ WORDLISTĘ.");
        return f;
    }

    void runScan() {
        String u=target.getText().toString().trim(), ext=extensions.getText().toString().trim();
        Uri uri=Uri.parse(u);
        if(uri.getHost()==null || !("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))) {
            target.setError("Wpisz poprawny URL http(s)"); return;
        }
        int parsedThreads; try { parsedThreads=Integer.parseInt(threads.getText().toString().trim()); } catch(Exception e) { parsedThreads=0; }
        if(parsedThreads<1 || parsedThreads>50) { threads.setError("Zakres 1–50"); return; }
        final int n = parsedThreads;
        if(!ext.isEmpty() && !ext.matches("[A-Za-z0-9,._-]+")) { extensions.setError("Nieprawidłowe rozszerzenia"); return; }

        start.setEnabled(false); stop.setEnabled(true); output.setText(""); status.setText("Przygotowywanie silnika…");
        new Thread(() -> {
            try {
                File bin = prepareBinary();
                File list = resolveWordlist();
                ArrayList<String> cmd = new ArrayList<>(Arrays.asList(bin.getAbsolutePath(),"dir","-u",u,"-w",list.getAbsolutePath(),"-t",String.valueOf(n),"--no-color"));
                if(!ext.isEmpty()) { cmd.add("-x"); cmd.add(ext); }
                runOnUiThread(() -> status.setText("Skanowanie działa…"));
                process = new ProcessBuilder(cmd).redirectErrorStream(true).start();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                    String line;
                    while ((line=br.readLine())!=null) {
                        final String s=line;
                        runOnUiThread(() -> output.append(s+"\n"));
                    }
                }
                int code=process.waitFor();
                runOnUiThread(() -> status.setText("Zakończono, kod: "+code));
            } catch(Exception e) {
                runOnUiThread(() -> { status.setText("Błąd uruchamiania silnika"); output.append(e.toString()+"\n"); });
            } finally {
                process=null;
                runOnUiThread(() -> { start.setEnabled(true); stop.setEnabled(false); refreshPanel(); });
            }
        }).start();
    }

    void stopScan() {
        Process p=process;
        if(p!=null) { p.destroy(); status.setText("Wysłano żądanie zatrzymania…"); }
    }

    @Override protected void onResume() { super.onResume(); refreshStatus(); }
}
