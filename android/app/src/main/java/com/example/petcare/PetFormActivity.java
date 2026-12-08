package com.example.petcare;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Spinner;

import com.example.petcare.model.Pet;
import com.google.gson.JsonObject;

public class PetFormActivity extends BaseActivity {

    private Pet pet;
    private EditText nameField;
    private EditText breedField;
    private EditText birthDateField;
    private EditText notesField;
    private Spinner speciesSpinner;
    private Spinner sizeSpinner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_pet_form);
        nameField = findViewById(R.id.nameField);
        breedField = findViewById(R.id.breedField);
        birthDateField = findViewById(R.id.birthDateField);
        notesField = findViewById(R.id.notesField);
        speciesSpinner = findViewById(R.id.speciesSpinner);
        sizeSpinner = findViewById(R.id.sizeSpinner);
        fillSpinner(speciesSpinner, R.array.species, false);
        fillSpinner(sizeSpinner, R.array.sizes, false);

        String petJson = getIntent().getStringExtra("pet_json");
        if (petJson == null) {
            findViewById(R.id.deleteButton).setVisibility(View.GONE);
        } else {
            pet = Utils.GSON.fromJson(petJson, Pet.class);
            showPet();
        }
    }

    private void showPet() {
        nameField.setText(pet.getName());
        breedField.setText(pet.getBreed());
        birthDateField.setText(pet.getBirthDate());
        notesField.setText(pet.getNotes());
        speciesSpinner.setSelection(indexOf(R.array.species, pet.getSpecies()));
        sizeSpinner.setSelection(indexOf(R.array.sizes, pet.getSize()));
    }

    private int indexOf(int arrayId, String value) {
        String[] values = getResources().getStringArray(arrayId);
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(value)) {
                return i;
            }
        }
        return 0;
    }

    public void save(View view) {
        JsonObject body = new JsonObject();
        body.addProperty("name", nameField.getText().toString().trim());
        body.addProperty("species", selectedOrNull(speciesSpinner));
        body.addProperty("size", selectedOrNull(sizeSpinner));
        body.addProperty("breed", breedField.getText().toString().trim());
        body.addProperty("birthDate", emptyToNull(birthDateField.getText().toString().trim()));
        body.addProperty("notes", notesField.getText().toString().trim());

        boolean isNew = pet == null;
        String url = isNew ? Utils.PETS_URL : Utils.PETS_URL + "/" + pet.getId();
        request(url, body.toString(), isNew ? "POST" : "PUT", response -> {
            showMessage(getString(R.string.saved));
            finish();
        });
    }

    private String emptyToNull(String text) {
        return text.isEmpty() ? null : text;
    }

    public void delete(View view) {
        request(Utils.PETS_URL + "/" + pet.getId(), null, "DELETE", response -> {
            showMessage(getString(R.string.deleted));
            finish();
        });
    }
}
