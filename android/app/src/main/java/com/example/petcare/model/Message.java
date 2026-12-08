package com.example.petcare.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Message {
    private int id;
    private int senderId;
    private String senderName;
    private String text;
    private String sentAt;
    private String readAt;
    private boolean edited;
}
