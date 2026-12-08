package com.example.petcare;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;

import com.example.petcare.model.Pet;

import java.util.Arrays;
import java.util.List;

public class PetsActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_pets);
    }

    @Override
    protected void onStart() {
        super.onStart();
        loadPets();
    }

    private void loadPets() {
        request(Utils.PETS_URL, null, "GET", response -> {
            List<Pet> pets = Arrays.asList(Utils.GSON.fromJson(response, Pet[].class));
            ListView petList = findViewById(R.id.petList);
            petList.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, pets));
            petList.setOnItemClickListener((parent, view, position, id) -> {
                Intent intent = new Intent(this, PetFormActivity.class);
                intent.putExtra("pet_json", Utils.GSON.toJson(pets.get(position)));
                startActivity(intent);
            });
        });
    }

    public void addPet(View view) {
        startActivity(new Intent(this, PetFormActivity.class));
    }
}
