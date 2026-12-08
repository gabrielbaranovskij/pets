package com.example.petcare;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.petcare.model.Message;

import java.util.List;

public class MessageAdapter extends ArrayAdapter<Message> {

    private final int currentUserId;

    public MessageAdapter(Context context, List<Message> messages, int currentUserId) {
        super(context, 0, messages);
        this.currentUserId = currentUserId;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.message_unit_component, parent, false);
        }
        Message message = getItem(position);

        TextView sender = convertView.findViewById(R.id.messageSender);
        TextView text = convertView.findViewById(R.id.messageText);
        TextView time = convertView.findViewById(R.id.messageTime);

        sender.setText(message.getSenderName());
        text.setText(message.getText());
        String sentAt = message.getSentAt().replace("T", " ");
        time.setText(message.isEdited() ? sentAt + " " + getContext().getString(R.string.edited) : sentAt);

        boolean isUnread = message.getReadAt() == null && message.getSenderId() != currentUserId;
        int style = isUnread ? Typeface.BOLD : Typeface.NORMAL;
        sender.setTypeface(null, style);
        text.setTypeface(null, style);
        convertView.setBackgroundColor(isUnread ? Color.parseColor("#FFF3C4") : Color.TRANSPARENT);
        return convertView;
    }
}
