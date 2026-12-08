package com.example.petcare;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import com.example.petcare.model.Pet;
import com.example.petcare.model.Service;
import com.example.petcare.model.Slot;
import com.google.gson.JsonObject;

import java.util.Arrays;
import java.util.List;

public class ServiceDetailsActivity extends BaseActivity {

    private int serviceId;
    private List<Slot> slots;
    private ListView slotList;
    private Spinner petSpinner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_service_details);
        serviceId = getIntent().getIntExtra("service_id", 0);
        slotList = findViewById(R.id.slotList);
        slotList.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
        petSpinner = findViewById(R.id.petSpinner);
        loadService();
        loadPets();
    }

    private void loadService() {
        request(Utils.SERVICES_URL + "/" + serviceId, null, "GET", response -> {
            Service service = Utils.GSON.fromJson(response, Service.class);
            TextView info = findViewById(R.id.serviceInfo);
            info.setText(describe(service));
        });
    }

    private String describe(Service service) {
        return service.getTitle() + "\n"
                + service.getCompanyName() + ", " + service.getCity() + "\n"
                + service.getServiceType() + " / " + service.getLocation() + "\n"
                + service.getPrice() + " EUR, " + service.getDurationMinutes() + " min\n"
                + getString(R.string.species_sizes, service.getAllowedSpecies(), service.getAllowedSizes()) + "\n"
                + getString(R.string.rating_value, service.getRating()) + "\n"
                + service.getDescription();
    }

    private void loadPets() {
        request(Utils.PETS_URL, null, "GET", response -> {
            List<Pet> pets = Arrays.asList(Utils.GSON.fromJson(response, Pet[].class));
            petSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, pets));
        });
    }

    public void loadSlots(View view) {
        EditText date = findViewById(R.id.dateField);
        String url = Utils.SERVICES_URL + "/" + serviceId + "/free-slots?date=" + date.getText().toString().trim();
        request(url, null, "GET", response -> {
            slots = Arrays.asList(Utils.GSON.fromJson(response, Slot[].class));
            slotList.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_single_choice, slots));
            if (slots.isEmpty()) {
                showMessage(getString(R.string.no_free_slots));
            }
        });
    }

    public void book(View view) {
        int position = slotList.getCheckedItemPosition();
        Pet pet = (Pet) petSpinner.getSelectedItem();
        if (slots == null || position < 0) {
            showMessage(getString(R.string.choose_slot));
            return;
        }
        if (pet == null) {
            showMessage(getString(R.string.choose_pet));
            return;
        }
        Slot slot = slots.get(position);
        EditText comment = findViewById(R.id.commentField);
        JsonObject body = new JsonObject();
        body.addProperty("serviceId", serviceId);
        body.addProperty("petId", pet.getId());
        body.addProperty("startTime", slot.getStart());
        body.addProperty("caretakerId", slot.getCaretakerId());
        body.addProperty("comment", comment.getText().toString());
        request(Utils.RESERVATIONS_URL, body.toString(), "POST", response -> {
            showMessage(getString(R.string.reservation_created));
            finish();
        });
    }
}
