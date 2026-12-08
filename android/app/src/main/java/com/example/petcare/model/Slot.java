package com.example.petcare.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Slot {
    private String start;
    private String end;
    private int caretakerId;
    private String caretakerName;

    @Override
    public String toString() {
        return start.replace("T", " ") + "  -  " + caretakerName;
    }
}
