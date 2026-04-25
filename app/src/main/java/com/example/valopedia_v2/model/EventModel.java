package com.example.valopedia_v2.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class EventModel {
    private String name;
    private String status; // ONGOING, UPCOMING, COMPLETED
    private String prizePool;
    private String dates;
    private String region;
    private String logoUrl;
    private String eventUrl;
}
