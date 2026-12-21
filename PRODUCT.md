# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

**Primary:** Malaysian university and college students looking for an affordable meal, RM7 or less, near campus or in an area they do not know. They use a phone, often outdoors and on the move, and need to decide where to eat nearby.

**Secondary:** budget-conscious diners, food explorers, and people who contribute spots.

**Two access levels:**
- Guests browse the map, search, filter, open spots, read reviews, get directions, and share or scan QR codes.
- Signed-in users can also add spots, review, save favourites, check in, earn points, care for the pet and receive notifications.

There is no admin role or restaurant-owner role.

**Priority (confirmed 21 December 2026):** everyday student use comes first, and the app is meant to continue after submission. It is also an ICT602 group project with a live demo on real phones, but the demo does not override student needs.

## Product Purpose

Food Hunter helps students find cheap food nearby, including warung, pasar malam and roadside stalls that map listings may miss. Users add the missing spots themselves.

It succeeds when a student finds an affordable spot nearby, goes there, and comes back to check in, review or add another. No targets or usage figures exist yet.

The need itself is the project's motivation, not a proven finding. Do not present it as research.

## Positioning

Food Hunter combines three things in one app: a student-budget filter starting at RM7, stalls contributed by the community, and rewards for physically going to eat there (GPS check-ins, points and a pet that is fed by exploring).

## Operating Context

- **Find:** Map or Search → filter by price, Halal and distance → Spot detail → Directions in an external maps app.
- **Decide for me:** shake the phone on Map, or tap Surprise me → one random spot from the filtered nearby results.
- **Contribute:** Add → name, price, optional photo, Halal answer, GPS or map pin → Publish.
- **Visit:** Spot detail → Check in within 100 m → optional review.
- **Share in person:** one phone shows a spot's QR code, and a friend scans it from their Food Hunter map.
- **Return:** streak, leaderboard (week, month, all-time), pet reminder, new reviews on own spots.

Weak GPS indoors, a denied permission, and a poor or missing connection are normal conditions, not rare errors.

## Capabilities and Constraints

**Terms:** spot, check-in, Hunter Points, favourites, streak. Ranks: Hunter (0–99), Pro Hunter (100–499), Legend (500+). Pet stages at the same thresholds: Baby Nasi, Hunter Nasi, Legend Nasi.

**Rewards:**
- Check-in +10, once per spot per 24 hours. New spot +20, for up to 5 spots in 24 hours. First review of a spot +5.
- QR sharing, scanning, the daily snack and petting give no points.
- The pet gets hungry and weak but never dies. Its stats say nothing about what the student really eats.

**Honesty rules:**
- An unknown price or Halal status is shown as unknown and never guessed. It is left out of explicit price and Halal filters.
- Halal status always shows its source: user-reported or from OpenStreetMap. Food Hunter does not certify it.
- "Checked in nearby" is not proof of a visit or purchase.
- Each spot shows whether a user shared it or it came from Geoapify.
- QR codes share spots. They are not for payment or check-in.

**Technical:**
- Native Android: Java, XML Views, Material 3, Android 7.0 (API 24) and newer. Light theme only at present.
- MapLibre with OpenFreeMap tiles, and Geoapify for existing places. Their attribution and OpenStreetMap's must stay visible.
- Nearby means within 3 km. Without a location, the map can show a labelled test area, UiTM Shah Alam (proposed), or a manual pin.
- Free Firebase Spark plan with no trusted server. Photos are limited to 200,000 bytes. Geoapify searches have a daily limit.
- New reviews are noticed only while the app is open. There are no alerts near saved spots, and pet reminder times are not exact.
- Fake GPS, invented places and multiple accounts cannot be fully prevented (see `README.md`).

**Out of scope:** ordering, delivery, payment, restaurant accounts, an admin app, a friend network, live multiplayer.

**Undecided:**
- Whether the app moves to a paid plan or trusted server for use after submission. This decides automatic review push and stronger reward checks.
- Submission date, report format, and the lecturer's approval of the reduced prototype (`docs/decisions.md`).

## Brand Commitments

**Fixed (confirmed 21 December 2026):** redesigns must keep these.
- The name Food Hunter. The tagline used with it is "Hunt good food. Spend less. Grow a pet.", which the blueprint calls a working tagline.
- Si Nasi as the character, its three stages (Baby Nasi, Hunter Nasi, Legend Nasi) and their artwork.
- The logo: the pin with the rice character in leaves, with the green and orange wordmark (chosen 21 December 2026, replaces the first logo).
- The purple palette: purple `#7B4FC4` for headers and main actions, lavender `#F5F0FF` behind white cards, and gold `#FBD111` for points and shared spots, never for text. The full list is in `app/src/main/res/values/colors.xml`.
- Nunito for all text.

**May change:** spacing and layout.

**Language:** English only. Malay food words such as warung and nasi stay as they are.

**Original artwork only:** do not copy other apps' pets, mascots or logos.

## Evidence on Hand

- Working app code with interface copy in `app/src/main/res/values/strings.xml`.
- Logo `ic_logo.webp` and `logo_wordmark.webp` in `app/src/main/res/drawable-nodpi/`, and nine pet pictures `pet_*.xml` in `app/src/main/res/drawable/` (fixed identity).
- Decisions, contracts, blueprint and test results in `docs/`. `docs/decisions.md` wins where they disagree.
- Automated tests and lint pass as recorded in `docs/test_log.md`. Many checks on real phones are still pending there.

**Absent, never invent:** user research, usability scores, testimonials, usage numbers, real community spots, food photography.

## Product Principles

1. **The next meal comes first.** Finding somewhere affordable nearby matters more than points, pet or ranking.
2. **Say what is known and where it came from.** Unknown stays unknown, above all for price and Halal status.
3. **Reward going, not tapping.** Points come from visits and contributions.
4. **Never require an account to find food.** Ask for sign-in only when an action needs it, then continue that action.
5. **Always leave a way forward.** Without GPS, camera, sensor or connection, explain what happened and offer the next step.

## Accessibility & Inclusion

Requirements set by the project plan:
- Touch targets of at least 48 dp, text in sp, and screens that scroll at the largest font size.
- Text contrast of at least 4.5:1.
- TalkBack labels on every icon button, and a full Map → detail → review journey with TalkBack only.
- Colour is never the only way information is shown.
- Shake always has a button alternative.

The checks with TalkBack, Accessibility Scanner and the largest font on real phones are still pending.
