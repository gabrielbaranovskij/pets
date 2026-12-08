package com.example.petcare;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.example.petcare.model.Report;
import com.google.gson.JsonObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class ReportActivity extends BaseActivity {

    private int reservationId;
    private String actualStart;
    private String actualEnd;
    private TextView startText;
    private TextView endText;
    private EditText descriptionField;
    private CheckBox fedCheck;
    private EditText distanceField;

    private final ActivityResultLauncher<String> pickImage =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::uploadPhoto);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_report);
        reservationId = getIntent().getIntExtra("reservation_id", 0);
        startText = findViewById(R.id.startText);
        endText = findViewById(R.id.endText);
        descriptionField = findViewById(R.id.descriptionField);
        fedCheck = findViewById(R.id.fedCheck);
        distanceField = findViewById(R.id.distanceField);
        if (!Utils.ROLE_CARETAKER.equals(new SessionManager(this).getCurrentUser().getRole())) {
            makeReadOnly();
        }
        loadReport(true);
    }

    private void makeReadOnly() {
        int[] caretakerOnly = {R.id.buttonStart, R.id.buttonEnd, R.id.buttonSave, R.id.buttonPhoto, R.id.buttonIncident};
        for (int id : caretakerOnly) {
            findViewById(id).setVisibility(View.GONE);
        }
        descriptionField.setEnabled(false);
        fedCheck.setEnabled(false);
        distanceField.setEnabled(false);
    }

    private String reportUrl() {
        return Utils.RESERVATIONS_URL + "/" + reservationId + "/report";
    }

    private void loadReport(boolean withFields) {
        request(reportUrl(), null, "GET", response -> {
            Report report = Utils.GSON.fromJson(response, Report.class);
            if (withFields) {
                showFields(report);
            }
            showAttachments(report);
        });
    }

    private void showFields(Report report) {
        setStart(report.getActualStart());
        setEnd(report.getActualEnd());
        descriptionField.setText(report.getActionsDescription());
        fedCheck.setChecked(report.isWasFed());
        distanceField.setText(String.valueOf(report.getDistanceWalkedKm()));
    }

    private void setStart(String value) {
        actualStart = value;
        startText.setText(getString(R.string.actual_start, value == null ? "-" : value.replace("T", " ")));
    }

    private void setEnd(String value) {
        actualEnd = value;
        endText.setText(getString(R.string.actual_end, value == null ? "-" : value.replace("T", " ")));
    }

    private String nowText() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES).toString();
    }

    public void markStart(View view) {
        setStart(nowText());
    }

    public void markEnd(View view) {
        setEnd(nowText());
    }

    public void saveReport(View view) {
        JsonObject body = new JsonObject();
        body.addProperty("actualStart", actualStart);
        body.addProperty("actualEnd", actualEnd);
        body.addProperty("actionsDescription", descriptionField.getText().toString());
        body.addProperty("wasFed", fedCheck.isChecked());
        body.addProperty("distanceWalkedKm", parseDistance());
        request(reportUrl(), body.toString(), "PUT", response -> showMessage(getString(R.string.saved)));
    }

    private double parseDistance() {
        String text = distanceField.getText().toString().trim();
        return text.isEmpty() ? 0 : Double.parseDouble(text);
    }

    private void showAttachments(Report report) {
        LinearLayout photos = findViewById(R.id.photosContainer);
        photos.removeAllViews();
        for (Report.Photo photo : nullToEmpty(report.getPhotos())) {
            photos.addView(createPhotoView(photo.getId()));
        }
        LinearLayout incidents = findViewById(R.id.incidentsContainer);
        incidents.removeAllViews();
        for (Report.Incident incident : nullToEmpty(report.getIncidents())) {
            TextView row = new TextView(this);
            row.setText(incident.getDescription() + " (" + incident.getStatus() + ", " + incident.getRegDate() + ")");
            incidents.addView(row);
        }
    }

    private <T> List<T> nullToEmpty(List<T> list) {
        return list == null ? new ArrayList<>() : list;
    }

    private ImageView createPhotoView(int photoId) {
        ImageView imageView = new ImageView(this);
        imageView.setAdjustViewBounds(true);
        requestBytes(Utils.PHOTOS_URL + "/" + photoId, bytes ->
                imageView.setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.length)));
        return imageView;
    }

    public void addPhoto(View view) {
        pickImage.launch("image/*");
    }

    private void uploadPhoto(Uri uri) {
        if (uri == null) {
            return;
        }
        try {
            JsonObject body = new JsonObject();
            body.addProperty("base64", toBase64Jpeg(uri));
            request(reportUrl() + "/photos", body.toString(), "POST", response -> loadReport(false));
        } catch (IOException e) {
            showError(e);
        }
    }

    // Sumažinam (1/4) ir suspaudžiam į JPEG, kad užklausa būtų nedidelė
    private String toBase64Jpeg(Uri uri) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 4;
        Bitmap bitmap;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            bitmap = BitmapFactory.decodeStream(in, null, options);
        }
        if (bitmap == null) {
            throw new IOException(getString(R.string.image_read_failed));
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out);
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
    }

    public void addIncident(View view) {
        showTextDialog(R.string.add_incident, "", description -> {
            JsonObject body = new JsonObject();
            body.addProperty("description", description);
            request(reportUrl() + "/incidents", body.toString(), "POST", response -> loadReport(false));
        });
    }
}
