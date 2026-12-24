package pl.mobile.gobustergui;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;

public class MainActivity extends Activity {
    private EditText targetInput, wordlistInput, threadsInput, extensionsInput;
    private TextView statusView, outputView;
    private BroadcastReceiver resultReceiver;

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
        registerResultsReceiver();
    }

    private void buildUi() {
        int pad = dp(16);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(0xFFF4F6F8);

        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(18));
        scroll.addView(content);

        TextView title = new TextView(this);
        title.setText("Gobuster Mobile");
        title.setTextSize(25);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(0xFF12352A);
        content.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Interfejs PL • oryginalny silnik Gobuster przez Termux");
        subtitle.setTextSize(13);
        subtitle.setPadding(0, dp(4), 0, dp(16));
        content.addView(subtitle);

        targetInput = field("Adres URL, np. https://example.org");
        targetInput.setText("https://example.org");
        content.addView(label("Adres testowanego serwera"));
        content.addView(targetInput);

        wordlistInput = field("Ścieżka do listy słów w Termux");
        wordlistInput.setText("/data/data/com.termux/files/home/wordlists/common.txt");
        content.addView(label("Lista słów (pełna ścieżka)"));
        content.addView(wordlistInput);

        threadsInput = field("Liczba równoległych żądań (1–50)");
        threadsInput.setInputType(2);
        threadsInput.setText("10");
        content.addView(label("Wątki"));
        content.addView(threadsInput);

        extensionsInput = field("Np. php,html,txt (opcjonalnie)");
        content.addView(label("Rozszerzenia plików (opcjonalnie)"));
        content.addView(extensionsInput);

        Button start = new Button(this);
        start.setText("ROZPOCZNIJ SKANOWANIE");
        start.setOnClickListener(v -> startScan());
        content.addView(start, new LinearLayout.LayoutParams(-1, -2));

        Button setup = new Button(this);
        setup.setText("Instrukcja konfiguracji Termux");
        setup.setOnClickListener(v -> showSetup());
        content.addView(setup);

        statusView = new TextView(this);
        statusView.setText("Status: gotowy");
        statusView.setTextSize(14);
        statusView.setPadding(0, dp(12), 0, dp(6));
        content.addView(statusView);

        content.addView(label("Wyniki / log"));
        outputView = new TextView(this);
        outputView.setText("Tutaj pojawi się wynik po zakończeniu polecenia. Długie skany mogą trwać kilka minut.");
        outputView.setTextIsSelectable(true);
        outputView.setTextSize(12);
        outputView.setTypeface(Typeface.MONOSPACE);
        outputView.setPadding(dp(10), dp(10), dp(10), dp(10));
        outputView.setBackgroundColor(0xFFFFFFFF);
        content.addView(outputView, new LinearLayout.LayoutParams(-1, -2));

        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private TextView label(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(14);
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setPadding(0, dp(10), 0, dp(4));
        return t;
    }

    private EditText field(String hint) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setHint(hint);
        e.setTextSize(14);
        e.setPadding(dp(10), dp(8), dp(10), dp(8));
        e.setBackgroundColor(0xFFFFFFFF);
        return e;
    }

    private int dp(int value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void startScan() {
        String url = targetInput.getText().toString().trim();
        String wordlist = wordlistInput.getText().toString().trim();
        String threadsText = threadsInput.getText().toString().trim();
        String ext = extensionsInput.getText().toString().trim();

        Uri uri = Uri.parse(url);
        if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                || uri.getHost() == null) {
            targetInput.setError("Podaj poprawny adres http:// lub https://");
            return;
        }
        if (wordlist.isEmpty() || wordlist.startsWith("-") || wordlist.contains("\n")) {
            wordlistInput.setError("Podaj prawidłową ścieżkę do listy słów");
            return;
        }

        int threads;
        try {
            threads = Integer.parseInt(threadsText);
        } catch (NumberFormatException ex) {
            threadsInput.setError("Wpisz liczbę od 1 do 50");
            return;
        }
        if (threads < 1 || threads > 50) {
            threadsInput.setError("Dozwolony zakres: 1–50");
            return;
        }

        ArrayList<String> args = new ArrayList<>();
        args.add("dir");
        args.add("-u"); args.add(url);
        args.add("-w"); args.add(wordlist);
        args.add("-t"); args.add(String.valueOf(threads));
        args.add("--no-color");
        if (!ext.isEmpty()) {
            if (!ext.matches("[A-Za-z0-9,._-]+")) {
                extensionsInput.setError("Użyj tylko liter, cyfr, przecinków, kropek, _ i -");
                return;
            }
            args.add("-x"); args.add(ext);
        }

        Intent intent = new Intent();
        intent.setClassName("com.termux", "com.termux.app.RunCommandService");
        intent.setAction("com.termux.RUN_COMMAND");
        intent.putExtra("com.termux.RUN_COMMAND_PATH",
                "/data/data/com.termux/files/usr/bin/gobuster");
        intent.putExtra("com.termux.RUN_COMMAND_ARGUMENTS", args.toArray(new String[0]));
        intent.putExtra("com.termux.RUN_COMMAND_WORKDIR",
                "/data/data/com.termux/files/home");
        intent.putExtra("com.termux.RUN_COMMAND_BACKGROUND", true);
        intent.putExtra("com.termux.RUN_COMMAND_COMMAND_LABEL", "Gobuster Mobile scan");
        intent.putExtra("com.termux.RUN_COMMAND_COMMAND_DESCRIPTION",
                "Skanowanie katalogów na wskazanym serwerze. Uruchamiaj wyłącznie za zgodą właściciela.");

        int id = (int)(System.currentTimeMillis() & 0x7fffffff);
        Intent callback = new Intent(this, PluginResultsService.class);
        callback.putExtra(PluginResultsService.EXTRA_EXECUTION_ID, id);
        int flags = PendingIntent.FLAG_ONE_SHOT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) flags |= PendingIntent.FLAG_MUTABLE;
        PendingIntent pending = PendingIntent.getService(this, id, callback, flags);
        intent.putExtra("com.termux.RUN_COMMAND_PENDING_INTENT", pending);

        try {
            startService(intent);
            statusView.setText("Status: polecenie wysłane do Termux. Wynik pojawi się po zakończeniu.");
            outputView.setText("Uruchomiono Gobustera…\nCel: " + url + "\nWątki: " + threads);
        } catch (Exception ex) {
            new AlertDialog.Builder(this)
                    .setTitle("Nie udało się uruchomić")
                    .setMessage("Sprawdź instalację Termux, zgodę „Uruchamianie poleceń w Termux” oraz allow-external-apps.\n\nSzczegóły: " + ex.getMessage())
                    .setPositiveButton("OK", null).show();
        }
    }

    private void registerResultsReceiver() {
        resultReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                String output = intent.getStringExtra("output");
                int code = intent.getIntExtra("exitCode", -1);
                statusView.setText(code == 0 ? "Status: zakończono poprawnie" : "Status: zakończono z kodem " + code);
                outputView.setText(output == null || output.isEmpty() ? "(Brak wyjścia. Sprawdź log Termux.)" : output);
            }
        };
        IntentFilter filter = new IntentFilter(PluginResultsService.ACTION_RESULT);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(resultReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(resultReceiver, filter);
    }

    private void showSetup() {
        new AlertDialog.Builder(this)
                .setTitle("Konfiguracja silnika")
                .setMessage("1. Zainstaluj Termux z F-Droid lub oficjalnego GitHub.\n"
                        + "2. W Termux uruchom:\n"
                        + "pkg update && pkg upgrade\n"
                        + "pkg install golang git\n"
                        + "go install github.com/OJ/gobuster/v3@latest\n"
                        + "mkdir -p ~/wordlists\n"
                        + "printf 'admin\\nlogin\\nrobots.txt\\nbackup\\n' > ~/wordlists/common.txt\n\n"
                        + "3. W ~/.termux/termux.properties dodaj:\nallow-external-apps=true\n"
                        + "4. Zamknij i uruchom ponownie Termux.\n"
                        + "5. W ustawieniach Androida nadaj Gobuster Mobile dodatkowe uprawnienie „Run commands in Termux environment”.\n\n"
                        + "Używaj tylko wobec systemów, na których testy są dozwolone.")
                .setPositiveButton("OK", null).show();
    }

    @Override protected void onDestroy() {
        if (resultReceiver != null) {
            try { unregisterReceiver(resultReceiver); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }
}