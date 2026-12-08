package com.example.petcare.model;

import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Getter
@Setter
public class Report {
    private String actualStart;
    private String actualEnd;
    private String actionsDescription;
    private boolean wasFed;
    private double distanceWalkedKm;
    private List<Photo> photos;
    private List<Incident> incidents;

    @Getter
    @Setter
    public static class Photo {
        private int id;
        private String uploadedAt;
    }

    @Getter
    @Setter
    public static class Incident {
        private int id;
        private String description;
        private String status;
        private String regDate;
    }
}
