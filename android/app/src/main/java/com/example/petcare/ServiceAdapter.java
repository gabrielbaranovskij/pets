package com.example.petcare;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.petcare.model.Service;

import java.util.List;

public class ServiceAdapter extends ArrayAdapter<Service> {

    public ServiceAdapter(Context context, List<Service> services) {
        super(context, 0, services);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.service_unit_component, parent, false);
        }
        Service service = getItem(position);

        TextView serviceTitle = convertView.findViewById(R.id.serviceTitle);
        TextView serviceType = convertView.findViewById(R.id.serviceType);
        TextView servicePrice = convertView.findViewById(R.id.servicePrice);
        TextView serviceDuration = convertView.findViewById(R.id.serviceDuration);
        TextView serviceRating = convertView.findViewById(R.id.serviceRating);
        TextView serviceCompany = convertView.findViewById(R.id.serviceCompany);

        serviceTitle.setText(service.getTitle());
        serviceType.setText(service.getServiceType());
        servicePrice.setText(service.getPrice() + " EUR");
        serviceDuration.setText(service.getDurationMinutes() + " min");
        serviceRating.setText(getContext().getString(R.string.rating_value, service.getRating()));
        Utils.setOptionalText(serviceCompany, companyLine(service));
        return convertView;
    }

    private String companyLine(Service service) {
        String line = service.getCompanyName();
        if (service.getCity() != null) {
            line += ", " + service.getCity();
        }
        if (service.getDistanceKm() != null) {
            line += ", " + service.getDistanceKm() + " km";
        }
        return line;
    }
}
