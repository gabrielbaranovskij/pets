package com.example.petcare;

import android.widget.TextView;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;

public class Utils {
    // 10.0.2.2 = kompiuteris iš emuliatoriaus. Tikram telefonui reikia kompiuterio LAN IP, pvz. http://192.168.1.201:8080
    public static final String HOME_URL = "http://10.0.2.2:8080";
    public static final String VALIDATE_USER_URL = HOME_URL + "/validateUser";
    public static final String COMPANIES_URL = HOME_URL + "/companies";
    public static final String COMMENTS_URL = HOME_URL + "/comments";
    public static final String SERVICES_URL = HOME_URL + "/services";
    public static final String PETS_URL = HOME_URL + "/pets";
    public static final String RESERVATIONS_URL = HOME_URL + "/reservations";
    public static final String MESSAGES_URL = HOME_URL + "/messages";
    public static final String PHOTOS_URL = HOME_URL + "/photos";

    public static final String ROLE_PET_OWNER = "PET_OWNER";
    public static final String ROLE_CARETAKER = "CARETAKER";

    public static final Gson GSON = new Gson();

    // Nustatomas po prisijungimo (SessionManager)
    public static String token;

    public static String sendRequest(String requestUrl, String requestBody, String requestMethod) throws IOException {
        HttpURLConnection httpURLConnection = openConnection(requestUrl, requestMethod);
        httpURLConnection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        httpURLConnection.setRequestProperty("Accept", "application/json");

        if (requestBody != null) {
            httpURLConnection.setDoInput(true);
            httpURLConnection.setDoOutput(true);
            OutputStream outputStream = httpURLConnection.getOutputStream();
            BufferedWriter bufferedWriter = new BufferedWriter(new OutputStreamWriter(outputStream, "UTF-8"));
            bufferedWriter.write(requestBody);
            bufferedWriter.close();
            outputStream.close();
        }

        int code = httpURLConnection.getResponseCode();
        if (code >= 200 && code < 300) {
            return readText(httpURLConnection.getInputStream());
        }
        throw new IOException(readErrorMessage(httpURLConnection, code));
    }

    public static byte[] downloadBytes(String requestUrl) throws IOException {
        HttpURLConnection httpURLConnection = openConnection(requestUrl, "GET");
        int code = httpURLConnection.getResponseCode();
        if (code < 200 || code >= 300) {
            throw new IOException(readErrorMessage(httpURLConnection, code));
        }
        InputStream in = httpURLConnection.getInputStream();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        in.close();
        return out.toByteArray();
    }

    private static HttpURLConnection openConnection(String requestUrl, String requestMethod) throws IOException {
        URL url = new URL(requestUrl);
        HttpURLConnection httpURLConnection = (HttpURLConnection) url.openConnection();
        httpURLConnection.setRequestMethod(requestMethod);
        httpURLConnection.setReadTimeout(15000);
        httpURLConnection.setConnectTimeout(15000);
        if (token != null) {
            httpURLConnection.setRequestProperty("Authorization", token);
        }
        return httpURLConnection;
    }

    private static String readText(InputStream inputStream) throws IOException {
        BufferedReader in = new BufferedReader(new InputStreamReader(inputStream, "UTF-8"));
        String line;
        StringBuilder response = new StringBuilder();
        while ((line = in.readLine()) != null) {
            response.append(line);
        }
        in.close();
        return response.toString();
    }

    // Serverio klaida: {"message": "..."}
    private static String readErrorMessage(HttpURLConnection httpURLConnection, int code) {
        try {
            String body = readText(httpURLConnection.getErrorStream());
            JsonObject json = GSON.fromJson(body, JsonObject.class);
            return json.get("message").getAsString();
        } catch (Exception e) {
            return "HTTP error " + code;
        }
    }

    public static void setOptionalText(TextView textView, String text) {
        if (text == null || text.isEmpty()) {
            textView.setVisibility(android.view.View.GONE);
        } else {
            textView.setVisibility(android.view.View.VISIBLE);
            textView.setText(text);
        }
    }
}
