package com.example.myapplication.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.GeoPoint;

/** One sample of each model with every field set to something other than its default. */
final class ModelSamples {

    private static final Timestamp TIME = new Timestamp(1_797_811_200L, 0);

    private ModelSamples() {
    }

    static Spot spot() {
        Spot spot = new Spot();
        spot.setOwnerId("owner1");
        spot.setName("Warung Test");
        spot.setDescription("Nasi lemak");
        spot.setLocation(new GeoPoint(3.07, 101.5));
        spot.setGeohash("w281");
        spot.setPriceMinSen(300);
        spot.setPriceMaxSen(700);
        spot.setHalalStatus(HalalStatus.HALAL);
        spot.setHalalSource("USER_REPORTED");
        spot.setHasPhoto(true);
        spot.setCreatedAt(TIME);
        spot.setUpdatedAt(TIME);
        spot.setLinkedGeoapifyPlaceId("ChIJtest");
        spot.setStatus(SpotStatus.DELETED);
        spot.setDemoOnly(true);
        return spot;
    }

    static SpotMeta spotMeta() {
        SpotMeta meta = new SpotMeta();
        meta.setSource(SpotSource.GEOAPIFY);
        meta.setCommunityId("spot1");
        meta.setGeoapifyPlaceId("ChIJtest");
        meta.setAppPriceMinSen(400);
        meta.setAppPriceMaxSen(800);
        meta.setHalalStatus(HalalStatus.NON_HALAL);
        meta.setHalalSource("USER_REPORTED");
        meta.setMetadataContributorId("user1");
        meta.setRatingSum(9);
        meta.setRatingCount(2);
        meta.setUpdatedAt(TIME);
        return meta;
    }

    static Review review() {
        Review review = new Review();
        review.setAuthorId("user1");
        review.setRating(5);
        review.setComment("Sedap");
        review.setHasPhoto(true);
        review.setCheckinBadge(true);
        review.setCreatedAt(TIME);
        review.setUpdatedAt(TIME);
        review.setStatus("PUBLISHED");
        return review;
    }

    static HunterProfile hunterProfile() {
        PetState pet = new PetState();
        pet.setFullnessAtUpdate(70);
        pet.setEnergyAtUpdate(80);
        pet.setHappinessAtUpdate(90);
        pet.setStatsUpdatedAt(TIME);
        pet.setLastFedAt(TIME);
        pet.setLastSnackDate("2026-12-21");
        pet.setLastPetAt(TIME);

        HunterProfile.Preferences preferences = new HunterProfile.Preferences();
        preferences.setPetReminder(true);
        preferences.setNearbyFavouriteAlert(true);
        preferences.setReviewAlert(true);

        HunterProfile profile = new HunterProfile();
        profile.setDisplayName("Hunter A");
        profile.setAvatarKey("avatar1");
        profile.setCreatedAt(TIME);
        profile.setUpdatedAt(TIME);
        profile.setTotalPoints(120);
        profile.setWeekKey("week_2026-W52");
        profile.setWeeklyPoints(30);
        profile.setMonthKey("month_2026-12");
        profile.setMonthlyPoints(60);
        profile.setLastActiveLocalDate("2026-12-21");
        profile.setCurrentStreak(3);
        profile.setLastEventId("event1");
        profile.setPet(pet);
        profile.setPreferences(preferences);
        return profile;
    }

    static CheckIn checkIn() {
        CheckIn checkIn = new CheckIn();
        checkIn.setSpotKey("community_spot1");
        checkIn.setSpotName("Warung Mak Teh");
        checkIn.setEventAt(TIME);
        checkIn.setMethod("GPS");
        checkIn.setDistanceMetres(42.5);
        checkIn.setPointsAwarded(10);
        return checkIn;
    }

    static PointEvent pointEvent() {
        PointEvent event = new PointEvent();
        event.setUid("user1");
        event.setAction("CHECK_IN");
        event.setSpotKey("community_spot1");
        event.setPoints(10);
        event.setEventAt(TIME);
        event.setWeekKey("week_2026-W52");
        event.setMonthKey("month_2026-12");
        return event;
    }
}
