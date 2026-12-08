package com.example.petcare;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.petcare.model.Reservation;

import java.util.List;

public class ReservationAdapter extends ArrayAdapter<Reservation> {

    public ReservationAdapter(Context context, List<Reservation> reservations) {
        super(context, 0, reservations);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.reservation_unit_component, parent, false);
        }
        Reservation reservation = getItem(position);

        TextView service = convertView.findViewById(R.id.reservationService);
        TextView pet = convertView.findViewById(R.id.reservationPet);
        TextView time = convertView.findViewById(R.id.reservationTime);
        TextView status = convertView.findViewById(R.id.reservationStatus);
        TextView unread = convertView.findViewById(R.id.reservationUnread);

        service.setText(reservation.getServiceTitle());
        pet.setText(reservation.getPetName() + " / " + reservation.getOwnerName());
        time.setText(reservation.getStartTime().replace("T", " "));
        status.setText(reservation.getStatus());
        if (reservation.getUnreadMessages() > 0) {
            unread.setVisibility(View.VISIBLE);
            unread.setText(getContext().getString(R.string.unread_count, reservation.getUnreadMessages()));
        } else {
            unread.setVisibility(View.GONE);
        }
        return convertView;
    }
}
