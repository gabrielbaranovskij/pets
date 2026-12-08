package com.example.petcare;

import static com.example.petcare.Utils.VALIDATE_USER_URL;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.example.petcare.model.User;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class LoginActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_login);
    }

    public void validateUser(View view) {

        TextView login = findViewById(R.id.loginField);
        TextView password = findViewById(R.id.passwordField);

        Gson gson = new Gson();
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("login", login.getText().toString());
        jsonObject.addProperty("password", password.getText().toString());
        String info = gson.toJson(jsonObject);

        Executor executor = Executors.newSingleThreadExecutor();
        Handler handler = new Handler(Looper.getMainLooper());

        executor.execute(() -> {
            try {
                String response = Utils.sendRequest(VALIDATE_USER_URL, info, "POST");
                handler.post(() -> handleLogin(response));
            } catch (IOException e) {
                handler.post(() -> Toast.makeText(LoginActivity.this,
                        getString(R.string.login_failed) + ": " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    private void handleLogin(String response) {
        User user = Utils.GSON.fromJson(response, User.class);
        if (!isMobileRole(user.getRole())) {
            Toast.makeText(this, R.string.use_desktop_app, Toast.LENGTH_LONG).show();
            return;
        }
        new SessionManager(this).saveUser(response);
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
    }

    private boolean isMobileRole(String role) {
        return Utils.ROLE_PET_OWNER.equals(role) || Utils.ROLE_CARETAKER.equals(role);
    }
}
