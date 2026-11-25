# Home Screen Research: Little Bloom

_Desk research, Nov 2026. Reddit blocks fetches and search tools, so parent voice comes from app-store review snippets, review aggregators and blog comparisons. Several comparison blogs are written by competing apps (BabyLog, Pebbi, Robin Baby, MamaBee, Nubo), so treat them as possibly biased. The research found nothing usable on Onward or Feed Baby's in-app home screen; the only Feed Baby evidence covers its widget._

## 1. Competitor home screen patterns

| App | What's on Home | Where breastfeeding starts | Customisation and default tab |
|---|---|---|---|
| **Huckleberry** | Dense, colourful cards, one per activity, each showing the last entry ("time since"). SweetSpot nap prediction sits at the top. Logging is a quick timer first, with optional detail after. | From the activity card on Home. Last side is shown. Live Activity shows "last fed". | Users can choose which tracking widgets appear on Home (screensdesign). OS widgets are configurable. Paid tiers. No default-tab setting found. |
| **Baby Tracker (Nighp)** | Category buttons, a "time since" display (the "time lapse" setting) and an optional "What's Next" card. | Takes 3 taps: Nursing, then Nursing, then L/R (review). | "What's Next" can be hidden. No default-tab setting found. |
| **Baby Daybook** | Favourite trackers, quick logging, today's timeline and sleep predictions, all on one screen. A separate Timeline tab holds multi-day history. | Favourite tracker on Home. | Custom trackers, predictions on or off, widgets in 3 sizes. |
| **Nara Baby** | Large calm cards with the most recent entry and time since. The last nursing side is visible. History is on a separate tab. | Feed card on Home. The timer keeps running while you use other screens. | Unused activities can be hidden. Criticised because only 3 or 4 cards fit on screen, so you scroll. |
| **Sprout Baby** | Trackers redesigned so all timers and log buttons sit at the bottom for one-handed use. Swipe up for a summary. | Feeding tracker with bottom-anchored controls. | The new layout is switched on in Settings. |
| **Glow Baby** | Quick-log widgets and a daily log, mixed with forecasts, articles and ads. | Widget on Home. | Widely called cluttered. |
| **BabyConnect** | A row of activity buttons, "time since" for each category, a summary panel and a list of recent entries. | Button on Home, which opens a form. | User picks which buttons appear on Home; the rest go behind "More…". Fewer buttons leave more room for the summary. |
| **Hatch Baby** | Today summary (diapers, feed amount, sleep), recent log and articles. | Tap to switch sides; remembers the last side. | Users asked to customise the shortcuts and hide unused sections. |
| **PiyoLog** | A 24-hour vertical time bar with entries, a summary bar of the day's totals at the top, and one-tap log buttons at the bottom. | L/R nursing timer from a bottom button. | Customisable icons and widget. Ads on Home. |
| **ParentLove** | A Favourites screen (log in 2 taps), a Glance summary with next-due estimates, and a Journal of recent events. Day and night modes. | Favourites tile. | Add or hide trackers. |
| **Ovia Parenting** | Dashboard buttons (bottle, breastfeeding, sleep, diaper), a summary of time since fed and time since woke, a diaper count, and a "+" button. | Dashboard button. | None found. |
| **Kinedu** | Development content first. A 2026 redesign added Baby Tracker shortcuts to the Home tab and next sleep and feed predictions. | Shortcut on Home, with a full tracker in its own section. | Home adapts to age. |
| **Garmin "Baby Routine Tracker"** | Feeding screen: Left / Bottle / Right. | Start screen. | **The only app found with "pick your default start screen".** |

**Pattern:** every mainstream tracker puts quick logging and "time since last X" on Home. Detail and history live in a separate tab. None of the major phone apps had a documented default-tab setting. They use show/hide or favourite trackers instead.

## 2. What parents need, ranked

1. **Time since the last feed, plus which side.** This is the most-praised feature across Huckleberry, Nara, Nighp and Hatch reviews ("really helpful for remembering which breast side I fed him from last, how long ago"). When Nighp 4.0 hid "time since" in 2019, it triggered "TERRIBLE update" reviews.
2. **Starting a feed (L/R timer) in one tap, one-handed.** Sprout's bottom-anchored redesign and Huckleberry's large buttons are praised for this. Nighp's 3-tap path drew a complaint.
3. **Last diaper and last sleep (or awake time).** A Nara review asked for awake time on Home. Ovia, BabyConnect and Hatch all show these.
4. **Today's totals** (feeds, wet and dirty diapers, sleep). Reviewers called PiyoLog's summary bar and Hatch's daily summary helpful.
5. **The running timer kept visible.** Nara users asked for active sessions pinned to the top. Huckleberry, Nara and Daybook all use Live Activities or persistent notifications for this.

Predictions such as SweetSpot are valued but paywalled, and they are sleep-focused. They matter less in the newborn and feeding-difficulty phase.

## 3. Top complaints

- **Clutter, ads and content mixed into the log.** Glow: "very busy… hunting and then having to deal with an advertisement before I can actually log the feeding". Tinylog: "upgrade prompts compete for attention at 3 AM". PiyoLog: ad audio on Home.
- **Too many taps.** Nighp needs 3 taps to start nursing. BabyConnect users wanted true one-tap logging instead of opening a form.
- **Scrolling to reach things.** Nara's large cards fit only 3 or 4 on screen, and users had to scroll to the end to find the active session.
- **Moving or hiding glanceable info in a redesign.** Nighp "time since" was hidden, then made "small and much more difficult to read". A 2026 navigation change caused "considerable friction".
- **Hard-to-read times.** PiyoLog shows ":20" under "8:05". A Huckleberry user wanted actual clock times, not just durations.
- **Lag and lost timers.** Huckleberry: "delay to load", "timer… reset".

## 4. Design guidance

- **Progressive disclosure** (NN/g): defer rarely used features to secondary screens. Whatever appears on the first screen signals importance.
- **Dashboards** (NN/g, via secondary sources): an operational dashboard answers key questions at a glance with minimal interaction. Exploration belongs in analytics screens.
- **Customisation** (NN/g): users rarely customise, so the default experience must work well on its own. Show the most-used options first.
- **Thumb zone** (Hoober 2013, 1,333 observations): 49% of users hold the phone one-handed and about 75% of interactions are thumb-driven. Put primary actions low on the screen.
- **Bottom navigation** (Material): use 3 to 5 top-level destinations of equal importance. Each tab must lead to a distinct destination. It is not meant for settings or single tasks.
- **Sleep-deprived parents** are in a "situational disability" (Strydom). Use large text and targets, little clutter, dark mode, and silence. Napper surfaces "the next actionable step without overwhelm". Nara's design keeps the most recent entry always visible. A JMIR 2026 pilot (with insomnia patients, not parents) found night-mode, simpler interfaces reduced attentional dispersion.

## 5. Answers

**(a) Where should "Start feeding Left/Right" live?** **Both, but as one component.** Home shows two big L/R buttons in the thumb zone, with the suggested next side highlighted. Tapping one starts the same timer the Feeding tab uses and opens it. The Feeding tab keeps the full timer, history and bottle and pump options. This is shared state, not a duplicated feature. Every competitor allows starting a feed from Home. The 3-tap path is a documented complaint. *Confidence: high.*

**(b) A default start-tab setting?** **Don't build it now.** None of the major phone competitors offer one; only a Garmin watch app does. NN/g notes users rarely customise. If Home is right (feeding start plus status), the need goes away. A cheaper alternative is to reopen straight into a running timer when one is active. Revisit if user feedback asks for it. *Confidence: medium.*

**(c) Top things to show at a glance** (in order):
1. Time since the last feed, plus the side to start next.
2. The active timer, if one is running.
3. Time since the last diaper, with today's wet and dirty counts (a key intake signal for weight-gain worries).
4. Last sleep or awake time.
5. Next feeding reminder, as a countdown.

*Confidence: high for 1 to 3, medium for 4 and 5.*

**(d) Timeline, cards, or both on Home?** **Use status cards on Home plus a short "Recent" list of the last 3 to 5 entries.** Leave the full timeline to a History or Timeline tab, as Daybook, Nara and BabyConnect do. A full timeline on Home pushes the actions down and causes scrolling, which was the Nara complaint. *Confidence: medium-high.*

**(e) Customisable home widgets?** **Offer a light version only.** Add a single "show/hide trackers" setting (for example, hide pumping or bottle), which is the BabyConnect, Nara and ParentLove pattern. Avoid drag-to-rearrange dashboards: NN/g says few users customise, and it adds complexity and testing cost. Put the effort into OS widgets and lock-screen and notification timers instead; competitors treat those as the fastest night path. *Confidence: medium.*

## 6. Recommended Home IA for Little Bloom

Use a single scroll that fits on one screen without scrolling on a typical phone. Use dark or night styling and large type. Primary actions sit in the lower half.

1. **Header (thin):** baby name and age in weeks, a quiet **Emergency** icon top-right (always visible, needs a confirm or long-press so it isn't hit by accident), and Settings.
2. **Active-timer banner (only while a timer runs):** side, elapsed time, Switch side, Stop. This is the same timer object as the Feeding tab.
3. **Status cards (2×2 glance grid):** Last feed (time since, the actual clock time, and the side) · Last diaper (time since, today's wet and dirty counts) · Sleep (asleep for X or awake for Y) · Next feed reminder (countdown). Tapping a card opens that tab.
4. **Recent (last 3 to 5 entries)**, with a "See all" link to History.
5. **Quick actions (bottom, thumb zone, above the nav bar):** two large buttons, **Feed L** and **Feed R** (the suggested side is highlighted), then a row with **Diaper** (one tap, then wet/dirty/both), **Sleep**, and **Note** (an observation with photo, audio or video, for capturing a breathing episode quickly).

**Moves elsewhere:**
- Growth charts and weight go to a Growth tab or screen. Show a weight card on Home only if a weigh-in is due.
- Full timeline and statistics go to History.
- The observations journal browse view goes to its own tab.
- Bottle, pump and solids detail go to the Feeding tab.
- Reminder setup goes to Settings or the Feeding tab.

**Remove:** daily tips and articles, charts, predictions, any upsell, and duplicated navigation (no grid of "go to tab X" tiles that mirrors the bottom bar). Keep the bottom bar to 4 or 5 tabs: Home · Feeding · Journal · History/Growth · More.

**Also do:** make "time since" a non-optional default; never hide it. Offer a persistent notification or Live Activity for the running timer, and later a widget with L/R and last feed.

## Sources

- https://screensdesign.com/showcase/huckleberry-baby-child
- https://apps.apple.com/us/app/huckleberry-baby-tracker/id1169136078
- https://huckleberry.zendesk.com/hc/en-us/articles/15265962112787-iOS-Widgets-Frequently-Asked-Questions-FAQ
- https://huckleberry.zendesk.com/hc/en-us/articles/18411865969427-Lock-Screen-Updates-Frequently-Asked-Questions-FAQ
- https://justuseapp.com/en/app/1169136078/huckleberry-baby-child/reviews
- https://www.robinbaby.com/blog/best-breastfeeding-tracker-apps/
- https://babylog.com.au/blog/huckleberry-vs-nara-baby
- https://pebbi.co/blog/nara-vs-huckleberry-2026
- https://apps.apple.com/us/app/nara-baby-pregnancy-tracker/id1444639029
- https://everydayindustries.com/casestudy/mobile-app-ui-design-case-study/
- https://appgrooves.com/app/baby-tracker-feed-timer-sleep-diaper-log-by-nighp-software-llc
- https://justuseapp.com/en/app/779656557/baby-tracker-newborn-log/reviews
- https://www.healthappinsider.com/en/parenting/baby-tracker-by-nighp-review
- https://apps.apple.com/us/app/baby-tracker-newborn-log/id779656557
- https://babydaybook.app/blog/best-baby-tracking-apps-tested-and-compared-2026/
- https://babydaybook.app/apple-widgets-watch-app/
- https://apps.apple.com/us/app/sprout-baby-baby-tracker/id551448817
- https://apps.apple.com/us/app/glow-baby-tracker-growth-app/id1077177456?see-all=reviews&platform=ipad
- https://tinylog.app/guides/best-baby-tracker-app-2026
- https://babyconnect.wordpress.com/
- https://www.slashgear.com/1864409/best-baby-tracking-apps-parents-2025/
- https://justuseapp.com/en/app/976334466/hatch-baby/reviews
- https://www.reviewed.com/parenting/features/hatch-baby-grow-review-smart-changing-pad-and-scale
- https://www.realmlabs.app/mamabee/articles/best-baby-tracker-apps-compared
- https://justuseapp.com/en/app/1252857347/baby-feeding-tracker-piyolog/reviews
- https://parentlove.me/
- https://ovuline.helpshift.com/hc/en/11-ovia-parenting-ios/section/71-using-ovia-parenting/
- https://www.kinedu.com/blog/the-baby-development-tracker-app
- https://apps.garmin.com/en-US/apps/1668307c-8455-466e-8dfd-ae30a4a37915
- https://apps.apple.com/us/app/id868611155 (Feed Baby)
- https://www.nngroup.com/articles/progressive-disclosure/
- https://www.nngroup.com/articles/customization/
- https://m2.material.io/components/bottom-navigation
- https://www.smashingmagazine.com/2016/09/the-thumb-zone-designing-for-mobile-users/
- https://alistapart.com/article/how-we-hold-our-gadgets/
- https://medium.com/design-bootcamp/designing-for-new-parents-0e9316b95442
- https://moststudios.com/casestudy/napper
- https://humanfactors.jmir.org/2026/1/e79883/
