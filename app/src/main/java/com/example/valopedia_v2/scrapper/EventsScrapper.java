package com.example.valopedia_v2.scrapper;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.valopedia_v2.constants.StringConstants;
import com.example.valopedia_v2.model.EventModel;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;

public class EventsScrapper {

    public interface EventsCallback {
        void onDataLoaded(List<EventModel> events);

        void onError(String message);
    }

    public void scrapeEvents(String tier, String region, EventsCallback callback) {
        new Thread(() -> {
            try {

                String url = StringConstants.EVENTS_URL + "?tier=" + tier +
                        "&region=" + region;
                Log.d("EVENTS_SCRAPPER", "Connecting to: " + url);
                Document doc = Jsoup.connect(url)
                        .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                        .timeout(15000)
                        .get();

                List<EventModel> eventsList = new ArrayList<>();

                // VLR events are in a container, we can just select all event items
                Elements cards = doc.select("a.event-item");
                Log.i("EVENTS_SCRAPPER", "Found total event cards: " + cards.size());

                for (Element card : cards) {
                    String name = card.select(".event-item-title").text().trim();

                    // Status detection
                    String statusText = card.select(".ml-status").text().trim().toUpperCase();
                    
                    // Clear some noise from name if status is inside it
                    if (name.toLowerCase().endsWith("ongoing"))
                        name = name.substring(0, name.length() - 7).trim();
                    if (name.toLowerCase().endsWith("upcoming"))
                        name = name.substring(0, name.length() - 8).trim();
                    if (name.toLowerCase().endsWith("completed"))
                        name = name.substring(0, name.length() - 9).trim();

                    if (statusText.isEmpty()) {
                        Elements descItems = card.select(".event-item-desc-item");
                        for (Element item : descItems) {
                            String text = item.text().toLowerCase();
                            if (text.contains("ongoing")) statusText = "ONGOING";
                            else if (text.contains("upcoming")) statusText = "UPCOMING";
                            else if (text.contains("completed")) statusText = "COMPLETED";
                        }
                    } else {
                        if (statusText.contains("ONGOING") || statusText.contains("LIVE"))
                            statusText = "ONGOING";
                        else if (statusText.contains("UPCOMING")) statusText = "UPCOMING";
                        else if (statusText.contains("COMPLETED")) statusText = "COMPLETED";
                    }

                    if (statusText.isEmpty()) {
                        Element parentCol = card.closest(".events-container-col");
                        if (parentCol != null) {
                            String label = parentCol.select(".wf-label").text().toUpperCase();
                            if (label.contains("COMPLETED")) statusText = "COMPLETED";
                            else if (label.contains("ONGOING")) statusText = "ONGOING";
                            else statusText = "UPCOMING";
                        } else {
                            statusText = "UPCOMING";
                        }
                    }

                    // Separation of Date and Region
                    Elements descItems = card.select(".event-item-desc-item");
                    String date = "";
                    String regionName = "";

                    Log.d("EVENTS_SCRAPPER", "Card: " + name + " has " + descItems.size() + " desc items");

                    for (Element item : descItems) {
                        String text = item.text().trim();
                        Log.d("EVENTS_SCRAPPER", "Processing item text: [" + text + "]");
                        if (text.isEmpty()) continue;
                        
                        String lowerText = text.toLowerCase();

                        // 1. Check for flag icon first and extract code like CN
                        Element flagElement = item.select("i.flag").first();
                        if (flagElement != null) {
                            String flagClass = flagElement.className();
                            String[] parts = flagClass.split(" ");
                            for (String part : parts) {
                                if (part.startsWith("mod-")) {
                                    regionName = part.replace("mod-", "").toUpperCase();
                                    Log.d("EVENTS_SCRAPPER", "Extracted region code: " + regionName);
                                    break;
                                }
                            }
                        }

                        // Try to find date in this item (look for digits, months, or dashes)
                        if (text.matches(".*[0-9].*") || text.matches(".*(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec).*") || text.contains("—") || text.contains("–") || text.contains("-")) {
                            // Avoid picking up prize pool or status as date
                            if (!lowerText.contains("prize pool") && !lowerText.contains("ongoing") && !lowerText.contains("upcoming") && !lowerText.contains("completed")) {
                                String cleanedDate = text.replaceAll("(?i)dates:?", "").trim();
                                if (!cleanedDate.isEmpty()) {
                                    date = cleanedDate;
                                    Log.d("EVENTS_SCRAPPER", "Found date: " + date);
                                }
                            }
                        }
                        
                        // Fallback for region if not found via flag and not a date/status/prize
                        if (regionName.isEmpty()) {
                            if (!lowerText.contains("prize") && !lowerText.contains("ongoing") && !lowerText.contains("upcoming") && !lowerText.contains("completed") && !lowerText.contains("dates")) {
                                 regionName = text;
                                 Log.d("EVENTS_SCRAPPER", "Fallback region: " + regionName);
                            }
                        }
                    }

                    String prize = card.select(".mod-prize").text().trim();
                    
                    // Logo
                    Element imgEl = card.select(".event-item-thumb img").first();
                    String logoUrl = "";
                    if (imgEl != null) {
                        logoUrl = imgEl.attr("src");
                        if (logoUrl.startsWith("//")) {
                            logoUrl = "https:" + logoUrl;
                        } else if (!logoUrl.startsWith("http")) {
                            logoUrl = "https://www.vlr.gg" + logoUrl;
                        }
                    }

                    String eventUrl = "https://www.vlr.gg" + card.attr("href");

                    // Final cleanup to remove labels like "Dates" or "Region" from the values
                    date = date.replaceAll("(?i)dates", "").trim();
                    regionName = regionName.replaceAll("(?i)region", "").trim();

                    eventsList.add(EventModel.builder()
                            .name(name)
                            .status(statusText)
                            .prizePool(prize)
                            .dates(date)
                            .region(regionName)
                            .logoUrl(logoUrl)
                            .eventUrl(eventUrl)
                            .build());
                }

                new Handler(Looper.getMainLooper()).post(() -> {
                    if (callback != null) callback.onDataLoaded(eventsList);
                });

            } catch (Exception e) {
                Log.e("EVENTS_SCRAPPER", "Error: ", e);
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
            }
        }).start();
    }
}
