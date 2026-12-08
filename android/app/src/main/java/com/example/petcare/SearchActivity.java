package com.example.petcare;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;

import com.example.petcare.model.Service;

import java.util.Arrays;
import java.util.List;

public class SearchActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_search);
        fillSpinner(findViewById(R.id.typeSpinner), R.array.service_types, true);
        fillSpinner(findViewById(R.id.speciesSpinner), R.array.species, true);
        fillSpinner(findViewById(R.id.sizeSpinner), R.array.sizes, true);
        fillSpinner(findViewById(R.id.locationSpinner), R.array.locations, true);
        fillSpinner(findViewById(R.id.sortSpinner), R.array.sort_options, true);
    }

    public void search(View view) {
        request(buildSearchUrl(), null, "GET", this::showResults);
    }

    private String buildSearchUrl() {
        Uri.Builder builder = Uri.parse(Utils.SERVICES_URL + "/search").buildUpon();
        addParam(builder, "type", selectedOrNull(findViewById(R.id.typeSpinner)));
        addParam(builder, "minPrice", textOf(R.id.minPrice));
        addParam(builder, "maxPrice", textOf(R.id.maxPrice));
        addParam(builder, "city", textOf(R.id.city));
        addParam(builder, "lat", textOf(R.id.lat));
        addParam(builder, "lon", textOf(R.id.lon));
        addParam(builder, "maxDistanceKm", textOf(R.id.maxDistanceKm));
        addParam(builder, "date", textOf(R.id.date));
        addParam(builder, "time", textOf(R.id.time));
        addParam(builder, "species", selectedOrNull(findViewById(R.id.speciesSpinner)));
        addParam(builder, "size", selectedOrNull(findViewById(R.id.sizeSpinner)));
        addParam(builder, "maxDuration", textOf(R.id.maxDuration));
        addParam(builder, "minRating", textOf(R.id.minRating));
        addParam(builder, "location", selectedOrNull(findViewById(R.id.locationSpinner)));
        addParam(builder, "sort", selectedOrNull(findViewById(R.id.sortSpinner)));
        CheckBox availableOnly = findViewById(R.id.availableOnly);
        builder.appendQueryParameter("availableOnly", String.valueOf(availableOnly.isChecked()));
        return builder.build().toString();
    }

    private void addParam(Uri.Builder builder, String name, String value) {
        if (value != null && !value.isEmpty()) {
            builder.appendQueryParameter(name, value);
        }
    }

    private String textOf(int editTextId) {
        EditText editText = findViewById(editTextId);
        return editText.getText().toString().trim();
    }

    private void showResults(String response) {
        List<Service> services = Arrays.asList(Utils.GSON.fromJson(response, Service[].class));
        ListView resultList = findViewById(R.id.resultList);
        resultList.setAdapter(new ServiceAdapter(this, services));
        resultList.setOnItemClickListener((parent, view, position, id) -> {
            Intent intent = new Intent(this, ServiceDetailsActivity.class);
            intent.putExtra("service_id", services.get(position).getId());
            startActivity(intent);
        });
        if (services.isEmpty()) {
            showMessage(getString(R.string.nothing_found));
        }
    }
}
