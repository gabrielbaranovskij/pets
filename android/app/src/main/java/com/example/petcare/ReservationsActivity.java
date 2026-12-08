package com.example.petcare;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ListView;

import com.example.petcare.model.Reservation;

import java.util.Arrays;
import java.util.List;

public class ReservationsActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_reservations);
    }

    @Override
    protected void onStart() {
        super.onStart();
        loadReservations();
    }

    private void loadReservations() {
        request(Utils.RESERVATIONS_URL, null, "GET", response -> {
            List<Reservation> reservations = Arrays.asList(Utils.GSON.fromJson(response, Reservation[].class));
            ListView reservationList = findViewById(R.id.reservationList);
            reservationList.setAdapter(new ReservationAdapter(this, reservations));
            reservationList.setOnItemClickListener((parent, view, position, id) -> {
                Intent intent = new Intent(this, ReservationDetailsActivity.class);
                intent.putExtra("reservation_id", reservations.get(position).getId());
                startActivity(intent);
            });
        });
    }
}
