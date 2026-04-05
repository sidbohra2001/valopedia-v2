# Application Theme Alterations

- I want you to change the theme of the application to a dark-colored visual, using proper use of different 
shades of colors
- The theme should be the same for both day and night type
- The usage of colors should depict modernistic approach

---
# Bottom Nav Bar Generation Prompt

- I want you to generate a Bottom Navigation Bar which has the following navigations:
  - Matches
  - Events
  - News
  - Rankings
  - Stats
- Keep the design of the Bottom Navigation Bar modernistic
- The selected button should be distinguishable
- When a particular button is selected it should prompt a toast that "'X' Button is Selected"
- Use strings.xml for hard-coded string values
- Use proper color combinations

---
# Welcome Screen Animation 

- I want you to edit the MainActivity.java
- When the user opens a welcome screen should animate with the message "Welcome to Valopedia"
- After 3 seconds the user should be directed to the activity_dashboard.xml
- activity_dashboard.xml will contain the BottomNavBar which we generated earlier
- The default tab selected from the bottom nav bar will be News
- When user tries to go back from the activity_dashboard.xml he shouldn't be able to do so
- Keep the appearance of the page modern
- For hard-coded strings in java classes use a StringConstants.java class

---
# Fragment Creation

- I want you to create fragments for each menu in the bottom navigation bar with a suitable name
eg. "fragment_news.xml"
- Whenever the user selects any option from the bottom nav bar that particular fragment should be displayed
- For now, limit the contents of the fragment to the title of each selected option from bottom nav bar
- On selection the fragment should animate from downwards to upwards with a fade in effect
- Store the hard-coded strings in XML files in strings.xml and that of Java classes in StringConstants.java
- Keep the design modern
- The fragments should be scrollable
- The fragments should have curved top edges with some margin from top, left and right
- The bottom should feel endless
- The bottom nav bar should animate out whenever we scroll the fragments upwards and should animate in when
we scroll the fragments downwards
- Provide proper android:id to each component in all the XML files

---
# Display News in the News Fragment

- I want you to add a recycler view to the fragment_news.xml with proper android:id
- Each element of RecyclerView should be a MaterialCard
- Card should appear as follows:
  - On Centre-Top: News Title (Bold)
  - Middle: News Summary (Slightly smaller text than Title)
  - Bottom Left: Date
  - Bottom Right: Author (Green Color and Bold)
- On Clicking the card, a Toast pops up telling the BASE_URL + newsPageRef

---
# Display single news on a Full Screen News Fragment

- I want that when the user clicks on a given news card, a full-screen news article should popup
- The page should contain data scraped from the newsPageRef
- Make suitable model class to have the scraped data as Java Object
- Use proper packaging structure
- The fragment should close when the user presses back button
- The fragment should have the following layout:
  - On Center-Top: Title (Bold)
  - Below Title: Date (Slightly smaller text than Title)
  - Below Date: Author (Green Color and Bold)
  - Below Author: News Article Body
- You can use the link: https://www.vlr.gg/650669/gen-g-announces-new-gc-roster-headlined-by-ninetails-core as reference for scraping
- Keep the UI modern and use proper color contrast
- Put hard-coded string in the designated StringConstants.java class

---
# Shared Preferences to store Scraped Data

- I want you to generate a SharedPreferences java class through which we can store the scraped data
- The expiry for the data will be different, and will be as follows:
  - fragment_news: 1 hour
  - fragment_news_detail: 24 hours
  - fragment_matches: 1 minute
  - fragment_events: 6 hours
  - fragment_rankings: 24 hours
  - fragment_stats: 24 hours
- Provide proper naming to SharedPreferences key and data
- Whenever we try to get any data first we'll check if it is available under SharedPreferences and is not expired
- If available and not expired, we'll render that data
- If available but expired, we'll scrape new data and will update the SharedPreferences