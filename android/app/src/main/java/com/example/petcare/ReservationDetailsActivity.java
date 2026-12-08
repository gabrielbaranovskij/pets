package com.example.petcare;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.petcare.model.Reservation;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

public class ReservationDetailsActivity extends BaseActivity {

    private int reservationId;
    private String role;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_reservation_details);
        reservationId = getIntent().getIntExtra("reservation_id", 0);
        role = new SessionManager(this).getCurrentUser().getRole();
    }

    @Override
    protected void onStart() {
        super.onStart();
        request(Utils.RESERVATIONS_URL + "/" + reservationId, null, "GET", response ->
                showReservation(Utils.GSON.fromJson(response, Reservation.class)));
    }

    private void showReservation(Reservation r) {
        TextView info = findViewById(R.id.reservationInfo);
        info.setText(r.getServiceTitle() + " (" + r.getCompanyName() + ")\n"
                + getString(R.string.pet_owner_line, r.getPetName(), r.getOwnerName()) + "\n"
                + getString(R.string.caretaker_line, r.getCaretakerName()) + "\n"
                + r.getStartTime().replace("T", " ") + " - " + r.getEndTime().replace("T", " ") + "\n"
                + r.getPrice() + " EUR\n"
                + getString(R.string.status_line, r.getStatus()) + "\n"
                + (r.getComment() == null ? "" : r.getComment()));

        LinearLayout statusButtons = findViewById(R.id.statusButtons);
        statusButtons.removeAllViews();
        for (String newStatus : allowedStatuses(r.getStatus())) {
            statusButtons.addView(createStatusButton(newStatus));
        }
    }

    // Leidžiami perėjimai pagal API sutartį
    private List<String> allowedStatuses(String status) {
        List<String> allowed = new ArrayList<>();
        boolean isCaretaker = Utils.ROLE_CARETAKER.equals(role);
        if (status.equals("PENDING") && isCaretaker) {
            allowed.add("CONFIRMED");
            allowed.add("REJECTED");
        }
        if (status.equals("PENDING") || status.equals("CONFIRMED")) {
            allowed.add("CANCELLED");
        }
        if (status.equals("CONFIRMED") && isCaretaker) {
            allowed.add("IN_PROGRESS");
        }
        if (status.equals("IN_PROGRESS") && isCaretaker) {
            allowed.add("COMPLETED");
        }
        return allowed;
    }

    private Button createStatusButton(String newStatus) {
        Button button = new Button(this);
        button.setText(getString(R.string.set_status, newStatus));
        button.setOnClickListener(v -> changeStatus(newStatus));
        return button;
    }

    private void changeStatus(String newStatus) {
        JsonObject body = new JsonObject();
        body.addProperty("status", newStatus);
        request(Utils.RESERVATIONS_URL + "/" + reservationId + "/status", body.toString(), "PUT", response ->
                showReservation(Utils.GSON.fromJson(response, Reservation.class)));
    }

    public void openChat(View view) {
        openScreen(ChatActivity.class);
    }

    public void openReport(View view) {
        openScreen(ReportActivity.class);
    }

    public void openReviews(View view) {
        openScreen(ReviewsActivity.class);
    }

    private void openScreen(Class<?> screen) {
        Intent intent = new Intent(this, screen);
        intent.putExtra("reservation_id", reservationId);
        startActivity(intent);
    }
}
