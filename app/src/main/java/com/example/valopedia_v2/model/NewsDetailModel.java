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
public class NewsDetailModel {
    private String title;
    private String date;
    private String author;
    private String content;
}
