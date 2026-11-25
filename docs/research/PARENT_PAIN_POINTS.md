# Parent pain points — research notes

Desk research, 2026-11-25. Sources: published studies on laryngomalacia caregivers,
clinical/parent-information sheets, parent blogs, and baby-tracker app reviews.
Feeds the post-MVP roadmap (PRD §9a). Not medical guidance.

## Findings (ranked by evidence + relevance)

| # | Pain point | Evidence |
|---|---|---|
| 1 | **Constant fear about breathing** | All caregivers reported anxiety, 64 % "completely anxious" (n = 434, support-group survey). 84 % frequent fear about breathing (earlier survey). Burnout rises with severity, falls with age. |
| 2 | **Not being believed — stridor is absent at the appointment** | Feeling brushed off ⇒ significantly more anxiety. Stridor is intermittent (worse with feeding, crying, lying on back). Clinicians call parents' phone video/audio recordings "invaluable". Parents label sounds poorly (38.5 % correctly identified wheeze). |
| 3 | **Long, exhausting, stressful feeds** | Feeding difficulty in 86 %; pausing to breathe, choking/coughing, reflux. Advice: paced feeds, upright position, upright 15–30 min after feeds, thickening only if advised. |
| 4 | **Weight gain drives treatment decisions, trend is hard to see** | Failure to thrive / sustained poor weight gain is a main indication for supraglottoplasty. Fewer wet diapers is a listed warning sign of feeding trouble. |
| 5 | **Reflux and medication routines** | Acid suppression is common; "silent reflux". |
| 6 | **Generic tracker friction at 3 am** | Top app-review complaints: no shared record with partner, account sign-ups, fiddly time pickers, too many fields, paywalls. |

## Mapping to Little Bloom

| Pain | MVP coverage | Planned feature |
|---|---|---|
| 2 | Symptom journal with attachments | FR-17 Breathing-episode capture, FR-19 Visit report |
| 3 | Feeding timer, reminders | FR-18 Feed quick-tags |
| 4 | Growth charts, diaper counts | FR-19 Visit report (weight + feeds + wet diapers side by side, facts only) |
| 5 | — | FR-20 Medication log & reminders |
| 1 | Emergency screen, calm design | FR-21 "When to call" card (parent enters own doctor's instructions) |
| 6 | 1-tap start, no account, free, night theme | FR-22 Widgets / lock-screen start; shared access (PRD §9) |
| 2, 4 | — | FR-23 Oximeter reading log — record a prescribed monitor's display for later review (no alerts, no analysis) |

## Sources

- The burden of laryngomalacia and its effects on caregivers: support group survey — https://pubmed.ncbi.nlm.nih.gov/33152962/
- Caregiver Burnout in Pediatric Laryngomalacia — https://pmc.ncbi.nlm.nih.gov/articles/PMC10718475/
- Prospective quality of life assessment in congenital laryngomalacia — https://www.sciencedirect.com/science/article/abs/pii/S0165587614000287
- Parental knowledge, attitudes and practices regarding laryngomalacia (Frontiers in Pediatrics 2026) — https://www.frontiersin.org/journals/pediatrics/articles/10.3389/fped.2026.1745657/full
- Laryngomalacia in infants: when to treat (Medicine Today 2017) — https://respiratory.medicinetoday.com.au/rmt/2017/may/feature-article/laryngomalacia-infants-when-treat
- Noisy breathing in children: when to be concerned (Medicine Today 2021) — https://medicinetoday.com.au/mt/2021/august/feature-article/noisy-breathing-children-when-be-concerned
- An approach to chronic upper airway noisy breathing — https://www.sciencedirect.com/science/article/abs/pii/S1751722223001439
- Parents are poor at labelling wheeze in children — https://pmc.ncbi.nlm.nih.gov/articles/PMC4918117/
- Laryngomalacia and Swallow Dysfunction (Scott et al. 2019) — https://journals.sagepub.com/doi/full/10.1177/0145561319847459
- Laryngomalacia: Disease Presentation, Spectrum, and Management — https://www.ncbi.nlm.nih.gov/pmc/articles/PMC3299329/
- Supraglottoplasty for Laryngomalacia (Atlas of Otolaryngology) — https://med.libretexts.org/Bookshelves/Anatomy_and_Physiology/Atlas_of_Otolaryngology_Head_and_Neck_Operative_Surgery/03:_Pediatric_Otolaryngology/3.11:_Supraglottoplasty_for_Laryngomalacia
- Laryngomalacia — StatPearls — https://www.ncbi.nlm.nih.gov/books/NBK544266/
- What Is Laryngomalacia? (American Thoracic Society) — https://www.thoracic.org/patients/patient-resources/resources/laryngomalacia.pdf
- Laryngomalacia Parent Information (MacArthur ENT) — https://macarthurent.com.au/wp-content/uploads/2026/10/Laryngomalacia-Parent-Information.pdf
- Feeding after supraglottoplasty (Perth Children's Hospital) — https://pch.health.wa.gov.au/~/media/Files/Hospitals/PCH/General-documents/Patients-and-Families/Health-facts/Feeding-after-supraglottoplasty.pdf
- Parent blog: When things don't go as expected — https://moonbabymama.substack.com/p/when-things-dont-go-as-expected
- Baby Tracker app reviews — https://justuseapp.com/en/app/1444238371/baby-tracker/reviews
- Free baby tracker that syncs without an account (DEV) — https://dev.to/petrashka/i-built-a-free-baby-tracker-that-syncs-across-devices-without-requiring-an-account-35bp
- Newborn Tracking App: One Hand, One Tap, In the Dark — https://newly.app/build/newborn-tracking-app
