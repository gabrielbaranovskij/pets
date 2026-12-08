package com.example.petcare;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ListView;

import com.example.petcare.model.Service;

import java.util.Arrays;
import java.util.List;

public class ServicesActivity extends BaseActivity {

    private int companyId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_services);
        companyId = getIntent().getIntExtra("company_id", 0);
        loadServices();
    }

    private void loadServices() {
        request(Utils.COMPANIES_URL + "/" + companyId + "/services", null, "GET", response -> {
            List<Service> services = Arrays.asList(Utils.GSON.fromJson(response, Service[].class));
            ListView serviceList = findViewById(R.id.serviceList);
            serviceList.setAdapter(new ServiceAdapter(this, services));
            serviceList.setOnItemClickListener((parent, view, position, id) -> {
                Intent intent = new Intent(this, ServiceDetailsActivity.class);
                intent.putExtra("service_id", services.get(position).getId());
                startActivity(intent);
            });
        });
    }

    public void openComments(View view) {
        Intent intent = new Intent(this, CompanyCommentsActivity.class);
        intent.putExtra("company_id", companyId);
        startActivity(intent);
    }
}
