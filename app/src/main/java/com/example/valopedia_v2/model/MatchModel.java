package com.example.valopedia_v2.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MatchModel {
    private String eventName;
    private String round;
    private String dateTime;
    private String teamA;
    private String teamACountry;
    private String teamB;
    private String teamBCountry;
    private String scoreA;
    private String scoreB;
    private String status; // LIVE, UPCOMING, COMPLETED
    private String statusDetail; // Countdown or time passed
    private String eventLogoUrl;
    private String matchPageRef;
}
