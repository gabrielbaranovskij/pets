package com.example.petcare;

import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;

import com.example.petcare.model.Comment;
import com.example.petcare.model.Company;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CompanyCommentsActivity extends BaseActivity {

    private int companyId;
    private int currentUserId;
    private List<Comment> flatComments;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_company_comments);
        companyId = getIntent().getIntExtra("company_id", 0);
        currentUserId = new SessionManager(this).getCurrentUser().getId();
        ListView commentList = findViewById(R.id.commentList);
        commentList.setOnItemClickListener((parent, view, position, id) ->
                writeComment(flatComments.get(position).getId()));
        commentList.setOnItemLongClickListener((parent, view, position, id) -> {
            editComment(flatComments.get(position));
            return true;
        });
        loadCompany();
        loadComments();
    }

    private void loadCompany() {
        request(Utils.COMPANIES_URL + "/" + companyId, null, "GET", response -> {
            Company company = Utils.GSON.fromJson(response, Company.class);
            TextView profile = findViewById(R.id.companyProfile);
            profile.setText(company.getName() + "  (" + company.getRating() + ")\n"
                    + company.getCity() + "\n" + company.getDescription());
        });
    }

    private void loadComments() {
        request(Utils.COMPANIES_URL + "/" + companyId + "/comments", null, "GET", response -> {
            Comment[] topLevel = Utils.GSON.fromJson(response, Comment[].class);
            flatComments = new ArrayList<>();
            addWithReplies(Arrays.asList(topLevel), 0);
            ListView commentList = findViewById(R.id.commentList);
            commentList.setAdapter(new CommentAdapter(this, flatComments));
        });
    }

    // Medis -> sąrašas: komentaras, tada jo atsakymai su didesniu gyliu
    private void addWithReplies(List<Comment> comments, int depth) {
        for (Comment comment : comments) {
            comment.setDepth(depth);
            flatComments.add(comment);
            if (comment.getReplies() != null) {
                addWithReplies(comment.getReplies(), depth + 1);
            }
        }
    }

    public void newComment(View view) {
        writeComment(null);
    }

    private void writeComment(Integer parentId) {
        showTextDialog(R.string.write_comment, "", text -> {
            JsonObject body = new JsonObject();
            body.addProperty("text", text);
            if (parentId != null) {
                body.addProperty("parentId", parentId);
            }
            request(Utils.COMPANIES_URL + "/" + companyId + "/comments", body.toString(), "POST",
                    response -> loadComments());
        });
    }

    private void editComment(Comment comment) {
        if (comment.getAuthorId() != currentUserId) {
            showMessage(getString(R.string.only_own_comment));
            return;
        }
        showTextDialog(R.string.edit_comment, comment.getText(), text -> {
            JsonObject body = new JsonObject();
            body.addProperty("text", text);
            request(Utils.COMMENTS_URL + "/" + comment.getId(), body.toString(), "PUT", response -> loadComments());
        });
    }
}
