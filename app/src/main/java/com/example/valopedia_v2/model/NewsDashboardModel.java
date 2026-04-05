package com.example.valopedia_v2.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@AllArgsConstructor
@Builder
@NoArgsConstructor
@ToString
public class NewsDashboardModel {
    private String newsTitle;
    private String newsPageRef;
    private String newsSummary;
    private String newsDate;
    private String newsAuthor;
}
