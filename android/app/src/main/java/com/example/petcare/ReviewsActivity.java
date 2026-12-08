package com.example.petcare;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;

import com.example.petcare.model.Review;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

public class ReviewsActivity extends BaseActivity {

    private int reservationId;
    private boolean isCaretaker;
    private Spinner targetSpinner;
    private Spinner ratingSpinner;
    private Spinner behaviorSpinner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_reviews);
        reservationId = getIntent().getIntExtra("reservation_id", 0);
        isCaretaker = Utils.ROLE_CARETAKER.equals(new SessionManager(this).getCurrentUser().getRole());

        targetSpinner = findViewById(R.id.targetSpinner);
        ratingSpinner = findViewById(R.id.ratingSpinner);
        behaviorSpinner = findViewById(R.id.behaviorSpinner);
        fillSpinner(targetSpinner, isCaretaker ? R.array.targets_caretaker : R.array.targets_owner, false);
        fillSpinner(ratingSpinner, R.array.ratings, false);
        fillSpinner(behaviorSpinner, R.array.ratings, false);
        if (!isCaretaker) {
            findViewById(R.id.behaviorGroup).setVisibility(View.GONE);
        }
        loadReviews();
    }

    private String reviewsUrl() {
        return Utils.RESERVATIONS_URL + "/" + reservationId + "/reviews";
    }

    private void loadReviews() {
        request(reviewsUrl(), null, "GET", response -> {
            Review[] reviews = Utils.GSON.fromJson(response, Review[].class);
            List<String> rows = new ArrayList<>();
            for (Review review : reviews) {
                rows.add(describe(review));
            }
            ListView reviewList = findViewById(R.id.reviewList);
            reviewList.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, rows));
        });
    }

    private String describe(Review review) {
        String text = review.getAuthorName() + " -> " + review.getTarget() + ": " + review.getRating() + "/5";
        if (review.getPetBehaviorRating() != null) {
            text += ", " + getString(R.string.pet_behavior, review.getPetBehaviorRating());
        }
        return text + "\n" + review.getComment();
    }

    public void submitReview(View view) {
        EditText comment = findViewById(R.id.commentField);
        JsonObject body = new JsonObject();
        body.addProperty("target", selectedOrNull(targetSpinner));
        body.addProperty("rating", Integer.parseInt(selectedOrNull(ratingSpinner)));
        body.addProperty("comment", comment.getText().toString().trim());
        if (isCaretaker) {
            body.addProperty("petBehaviorRating", Integer.parseInt(selectedOrNull(behaviorSpinner)));
        }
        request(reviewsUrl(), body.toString(), "POST", response -> {
            showMessage(getString(R.string.review_saved));
            comment.setText("");
            loadReviews();
        });
    }
}
