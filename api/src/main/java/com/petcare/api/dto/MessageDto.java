package com.petcare.api.dto;

import com.petcare.api.model.Message;
import com.petcare.api.utils.Format;

public record MessageDto(int id, int senderId, String senderName, String text, String sentAt, String readAt,
                         boolean edited) {

    public static MessageDto from(Message message) {
        return new MessageDto(message.getId(), message.getSender().getId(), Format.fullName(message.getSender()),
                message.getText(), Format.dateTime(message.getSentAt()), Format.dateTime(message.getReadAt()),
                message.isEdited());
    }
}
