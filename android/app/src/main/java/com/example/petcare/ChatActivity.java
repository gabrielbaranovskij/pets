package com.example.petcare;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ListView;

import com.example.petcare.model.Message;
import com.google.gson.JsonObject;

import java.util.Arrays;
import java.util.List;

public class ChatActivity extends BaseActivity {

    private int reservationId;
    private int currentUserId;
    private ListView messageList;
    private List<Message> messages;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(R.layout.activity_chat);
        reservationId = getIntent().getIntExtra("reservation_id", 0);
        currentUserId = new SessionManager(this).getCurrentUser().getId();
        messageList = findViewById(R.id.messageList);
        messageList.setOnItemLongClickListener((parent, view, position, id) -> {
            editMessage(messages.get(position));
            return true;
        });
        loadMessages();
    }

    private String messagesUrl() {
        return Utils.RESERVATIONS_URL + "/" + reservationId + "/messages";
    }

    private void loadMessages() {
        request(messagesUrl(), null, "GET", response -> {
            messages = Arrays.asList(Utils.GSON.fromJson(response, Message[].class));
            messageList.setAdapter(new MessageAdapter(this, messages, currentUserId));
            messageList.setSelection(messages.size() - 1);
        });
    }

    public void sendMessage(View view) {
        EditText input = findViewById(R.id.messageInput);
        String text = input.getText().toString().trim();
        if (text.isEmpty()) {
            return;
        }
        request(messagesUrl(), jsonWithText(text), "POST", response -> {
            input.setText("");
            loadMessages();
        });
    }

    private void editMessage(Message message) {
        if (message.getSenderId() != currentUserId) {
            showMessage(getString(R.string.only_own_message));
            return;
        }
        showTextDialog(R.string.edit_message, message.getText(), text ->
                request(Utils.MESSAGES_URL + "/" + message.getId(), jsonWithText(text), "PUT", response -> loadMessages()));
    }

    private String jsonWithText(String text) {
        JsonObject body = new JsonObject();
        body.addProperty("text", text);
        return body.toString();
    }
}
