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

---
# Pagination in the News Page

- I want to add the feature of pagination to the News Fragment
- The url for the news page is as follows: `https://www.vlr.gg/news/?page=1`
- You can refer the above link for reference for scrapping
- At the bottom of the page you'll find page numbers mentioned like `1 2 3 ... 199`
- The starting page number is `1` but you'll need to figure out the maximum page number by scrapping
- On the layout I want the following changes:
  - News (on top, center)
  - Page number buttons in a horizontal scroll view (1 to max)
  - A separate scroll view which contains the news cards, the Page Number section should not scroll up and down with it.
- Whatever page number button is pressed it should be added to the news page url
- Keep the button number's width and height uniform
- The selected page button should be distinguishable
- Default page number is always 1
- Change the existing URL for the news page from `https://www.vlr.gg/news/` to `https://www.vlr.gg/news/?page=1`
- Do not break any other business logic

--- 
# Display Events in Events Fragment

- I want that when user clicks the events menu from the bottom navbar, the fragment_events.xml should animate in.
- In the fragment_events.xml, I want the following:
  - On top, a spinner to select the tier from the tier list scraped from the VLR website
  - Below that a spinner to select the region from the region list scraped from the VLR website
  - Below that a line separating the filters mentioned above from the list scrollView containing list of events, scrapped from the VLR website
  - At the bottom just above the bottom navbar, I want a filter bar hovering over the scroll view where user can choose from, `ONGOING`, `UPCOMING` and `COMPLETED`
  - The events in the scrollView should be viewed in the form of RecyclerView, each item should be a card, with the following visuals:
    - On top, left aligned, Events Name in bold
    - Below that event status (ONGOING/UPCOMING/COMLPETED) and prize pool (gravity: start and end respectively)
    - Below that date and region (gravity: start and end respectively)
    - On the extreme right hand side, covering the complete height of the card, the event logo, in a square box
    - The card should have proper margins and alignments and visual appearance
  - The appearance of the layout should be modern and should match the overall project theme
  - The spinners on top for tier and region should be static and non-scrollable with the events list
  - The tier and region filter are related to each other, first filter with tier and then with the region
  - The floating filter bar with the event status should fade away when the events are scrolled down and fade back when the events are scrolled up
  - The floating filter bar should be capsule shaped, with only text and no icons
- Use the given url for reference for scrapping: `https://www.vlr.gg/events`

---
# Corrections

- The floating filter bar is hiding behind the main bottom navbar
- Change the design of the main bottom navbar to capsule type too
- While applying filters based on tier and region the url becomes something like: https://www.vlr.gg/events/?tier=all&region=all
  - TIER filter in query parameter:
    - ALL: tier=all
    - VCT: tier=60
    - VCL: tier=61
    - T3: tier=62
    - GC: tier=63
    - CG: tier=64
    - OFFSEASON: tier=67
  - REGION filter in query parameter:
    - ALL: region=all
    - AMER: region=26
    - EMEA: region=27
    - PAC: region=28
    - CN: region=24
- The Ongoing status is showing as UPCOMING too
- In place of event date in the event card we are getting `ongoing status` or `upcoming status` or `completed status` text
- The Region in the event card is a flag image so make necessary changes
- The floating filter should filter events after the scrapping is done based on the value in EventModel.getStatus()
- Provide proper android:id to each component in the newly created layouts
- Put all the hardcoded strings in the XML files in strings.xml
- Put all the hardcoded strings in the Java classes in StringConstants.java

---
# Matches fragment implementation

- Let's work on the `fragment_matches`, the url for the page is `https://www.vlr.gg/matches/schedule/?page=1`
- You can refer the mentioned URL for scrapping
- The layout will follow pagination with default page as `1` and maximum available page number you'll need to scrape from the page
- There will be two sections: `SCHEDULE` (containing UPCOMING and LIVE matches) and `RESULTS` (containing past matches)
- These section filter will be present at the bottom vertically above bottom nav bar, like the floating capsule of event filter (in `fragment_events`) following the same design
- I want the page layout as follows:
  - Remove the `Matches`heading 
  - Page number buttons (On top, horizontal scroll view)
  - Matches list in Recycler View and scroll View (should not scroll the page button section)
  - `SCHEDULE` and `RESULTS` floating filter in capsule form (vertically above bottom nav bar, fades in and out based on the scroll of the matches list)
  - Floating filter should highlight the selected filter value
- Based on the filter or the page number selected the value should be omitted in the URL, like:
  - `SCHEDULE` + page: `3` => `https://www.vlr.gg/matches/schedule/?page=3`
  - `RESULTS` + page: `4` => `https://www.vlr.gg/matches/results/?page=4`
- Filters will work in the order of `SCHEDULE/RESULT` then `page number`
- The matches should be shown in the form of cards
- Each match card should have the following layout:
  - Event Name (on top, center-bold) example: `VCT 2026 EMEA Stage 1`
  - Round (below event name, center, slighlty smaller than event name) example: `Group Stage Week 5`
  - Date and Time (below Round, center)
  - Team A (Extreme left, bold, multiline/word wrap)
  - Country Code Team A (below team A, lighter text, smaller font) scrapped from country flag
  - Team B (Extreme right, bold, multiline/word wrap)
  - Country Code Team B (below team B, lighter text, smaller font) scrapped from country flag
  - Score Team A : Score Team B (between Team A and Team B, large font, bold) replace with `- : -` if match is `UPCOMING`
  - Status (bottom, center, bold) example: `LIVE` (RED), `UPCOMING\n<remaining_time (HH : MM remaining)>` (GREEN), `COMPLETED\n<passed_time (HH : MM ago)>` (GREY)
  - Event Logo (Extreme right, even outside Team B, square, covering complete card height)
- Keep the design similar to existing project 