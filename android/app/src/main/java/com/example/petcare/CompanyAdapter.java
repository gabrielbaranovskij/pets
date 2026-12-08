package com.example.petcare;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.petcare.model.Company;

import java.util.List;

public class CompanyAdapter extends ArrayAdapter<Company> {

    public CompanyAdapter(Context context, List<Company> companies) {
        super(context, 0, companies);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.company_unit_component, parent, false);
        }
        Company company = getItem(position);

        TextView companyName = convertView.findViewById(R.id.companyName);
        TextView companyCode = convertView.findViewById(R.id.companyCode);
        TextView companyWebsite = convertView.findViewById(R.id.companyWebsite);
        TextView companyDescription = convertView.findViewById(R.id.companyDescription);

        companyName.setText(company.getName() + "  (" + company.getRating() + ")");
        Utils.setOptionalText(companyCode, company.getCompanyCode());
        Utils.setOptionalText(companyWebsite, company.getWebsite());
        Utils.setOptionalText(companyDescription, company.getDescription());
        return convertView;
    }
}
