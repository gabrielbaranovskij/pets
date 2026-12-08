package com.example.petcare;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;

import com.example.petcare.model.Company;
import com.example.petcare.model.User;

import java.util.Arrays;
import java.util.List;

public class MainActivity extends BaseActivity {

    private ListView companyList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_main);
        companyList = findViewById(R.id.companyList);
    }

    @Override
    protected void onStart() {
        super.onStart();
        User user = new SessionManager(this).getCurrentUser();
        if (user == null) {
            openLogin();
            return;
        }
        TextView welcome = findViewById(R.id.welcomeText);
        welcome.setText(getString(R.string.welcome, user.getName(), user.getSurname()));
        if (Utils.ROLE_PET_OWNER.equals(user.getRole())) {
            loadCompanies();
        } else {
            showCaretakerMenu();
        }
    }

    private void showCaretakerMenu() {
        companyList.setVisibility(View.GONE);
        findViewById(R.id.buttonSearch).setVisibility(View.GONE);
        findViewById(R.id.buttonPets).setVisibility(View.GONE);
    }

    private void loadCompanies() {
        request(Utils.COMPANIES_URL, null, "GET", response -> {
            List<Company> companies = Arrays.asList(Utils.GSON.fromJson(response, Company[].class));
            companyList.setAdapter(new CompanyAdapter(this, companies));
            companyList.setOnItemClickListener((parent, view, position, id) -> {
                Intent intent = new Intent(this, ServicesActivity.class);
                intent.putExtra("company_id", companies.get(position).getId());
                startActivity(intent);
            });
        });
    }

    public void openSearch(View view) {
        startActivity(new Intent(this, SearchActivity.class));
    }

    public void openPets(View view) {
        startActivity(new Intent(this, PetsActivity.class));
    }

    public void openReservations(View view) {
        startActivity(new Intent(this, ReservationsActivity.class));
    }

    public void logout(View view) {
        new SessionManager(this).clearSession();
        openLogin();
    }

    private void openLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
