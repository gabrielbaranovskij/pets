package com.example.petcare;

import android.app.Application;

import com.example.petcare.model.User;

public class PetCareApp extends Application {

    // Atkuria tokeną, jei procesas buvo paleistas iš naujo
    @Override
    public void onCreate() {
        super.onCreate();
        User user = new SessionManager(this).getCurrentUser();
        if (user != null) {
            Utils.token = user.getToken();
        }
    }
}
