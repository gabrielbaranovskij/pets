package com.example.petcare;

import android.app.AlertDialog;
import android.os.Handler;
import android.os.Looper;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

// Bendri dalykai visiems ekranams: lango nustatymas, užklausa fone, Toast, dialogas
public abstract class BaseActivity extends AppCompatActivity {

    private static final Executor executor = Executors.newSingleThreadExecutor();
    private static final Handler handler = new Handler(Looper.getMainLooper());

    public interface OnResponse {
        void done(String response);
    }

    public interface OnBytes {
        void done(byte[] bytes);
    }

    public interface OnText {
        void done(String text);
    }

    protected void setScreen(int layoutId) {
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(layoutId);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    protected void request(String url, String body, String method, OnResponse onResponse) {
        executor.execute(() -> {
            try {
                String response = Utils.sendRequest(url, body, method);
                handler.post(() -> onResponse.done(response));
            } catch (IOException e) {
                showError(e);
            }
        });
    }

    protected void requestBytes(String url, OnBytes onBytes) {
        executor.execute(() -> {
            try {
                byte[] bytes = Utils.downloadBytes(url);
                handler.post(() -> onBytes.done(bytes));
            } catch (IOException e) {
                showError(e);
            }
        });
    }

    protected void showError(Exception e) {
        boolean noConnection = e instanceof ConnectException || e instanceof SocketTimeoutException
                || e instanceof UnknownHostException;
        String message = noConnection ? getString(R.string.connection_failed) + ": " + e.getMessage() : e.getMessage();
        handler.post(() -> Toast.makeText(this, message, Toast.LENGTH_LONG).show());
    }

    protected void showMessage(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    protected void showTextDialog(int titleId, String initialText, OnText onText) {
        EditText input = new EditText(this);
        input.setText(initialText);
        new AlertDialog.Builder(this)
                .setTitle(titleId)
                .setView(input)
                .setPositiveButton(R.string.ok, (dialog, which) -> onText.done(input.getText().toString().trim()))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // Spinner iš string-array; withAny prideda "Any" pirmu elementu
    protected void fillSpinner(Spinner spinner, int arrayId, boolean withAny) {
        List<String> items = new ArrayList<>();
        if (withAny) {
            items.add(getString(R.string.any));
        }
        for (String value : getResources().getStringArray(arrayId)) {
            items.add(value);
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, items);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    // null, jei pasirinkta "Any"
    protected String selectedOrNull(Spinner spinner) {
        String value = (String) spinner.getSelectedItem();
        if (value == null || value.equals(getString(R.string.any))) {
            return null;
        }
        return value;
    }
}
