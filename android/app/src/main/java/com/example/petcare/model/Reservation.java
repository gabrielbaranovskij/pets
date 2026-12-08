package com.example.petcare.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Reservation {
    private int id;
    private String startTime;
    private String endTime;
    private double price;
    private String status;
    private String comment;
    private int petId;
    private String petName;
    private int ownerId;
    private String ownerName;
    private int serviceId;
    private String serviceTitle;
    private int companyId;
    private String companyName;
    private int caretakerId;
    private String caretakerName;
    private int unreadMessages;
}
