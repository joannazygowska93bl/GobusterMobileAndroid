package pl.mobile.gobustergui;

import android.app.IntentService;
import android.content.Intent;
import android.os.Bundle;

public class PluginResultsService extends IntentService {
    public static final String EXTRA_EXECUTION_ID = "execution_id";
    public static final String ACTION_RESULT = "pl.mobile.gobustergui.RESULT";

    public PluginResultsService() {
        super("GobusterResultReceiver");
    }

    @Override protected void onHandleIntent(Intent intent) {
        if (intent == null) return;
        Bundle bundle = intent.getBundleExtra("result");
        String stdout = "";
        String stderr = "";
        int exitCode = -1;
        String internalError = "";
        if (bundle != null) {
            stdout = bundle.getString("stdout", "");
            stderr = bundle.getString("stderr", "");
            exitCode = bundle.getInt("exitCode", -1);
            internalError = bundle.getString("errmsg", "");
            int errorCode = bundle.getInt("err", -1);
            if (errorCode != -1) {
                internalError = "Błąd wewnętrzny Termux (kod " + errorCode + ")" +
                        (internalError.isEmpty() ? "" : ": " + internalError);
            }
        } else {
            internalError = "Termux nie zwrócił pakietu wyników. Sprawdź wersję Termux (co najmniej 0.109) i konfigurację RUN_COMMAND.";
        }

        StringBuilder text = new StringBuilder();
        if (!stdout.isEmpty()) text.append(stdout.trim());
        if (!stderr.isEmpty()) {
            if (text.length() > 0) text.append("\n\n");
            text.append("BŁĘDY / STDERR:\n").append(stderr.trim());
        }
        if (!internalError.isEmpty()) {
            if (text.length() > 0) text.append("\n\n");
            text.append(internalError);
        }

        Intent result = new Intent(ACTION_RESULT);
        result.setPackage(getPackageName());
        result.putExtra("output", text.length() == 0 ? "(Brak wyjścia z polecenia.)" : text.toString());
        result.putExtra("exitCode", exitCode);
        sendBroadcast(result);
    }
}
