package com.example.planning_system.service;

import com.example.planning_system.models.Activities;
import com.example.planning_system.models.User;
import com.example.planning_system.repositories.ActivitiesRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ActivityService {


    private final ActivitiesRepository activitiesRepository;

    private static final Logger logger = LoggerFactory.getLogger(ActivityService.class);

    private static final String INVALID_DATE_ERROR = "Please choose correct dates or time.";
    private static final String INVALID_DATE_FORMAT_ERROR = "Invalid date and time format.";
    private static final String EMPTY_ERROR = " ";
    String errorMessage = "";
    private static final Random RANDOM = new Random();


    public List<Activities> getActivitiesForUser(User user) {
        List<Activities> activities = activitiesRepository.findByUserId(user.getId());

        activities.sort(Comparator.comparing(Activities::getStartDate));

        logger.info(
                "Displaying activities for user with ID: {} and username {}",
                user.getId(),
                user.getName()
        );

        return activities;
    }

    public List<LocalDate> getActivitiesDatesForUser(User user) {
        List<Activities> userActivities = activitiesRepository.findByUser(user);

        return userActivities.stream()
                .flatMap(activity -> {
                    List<LocalDate> dates = new ArrayList<>();
                    LocalDate currentDate = activity.getStartDate();

                    while (!currentDate.isAfter(activity.getEndDate())) {
                        dates.add(currentDate);
                        currentDate = currentDate.plusDays(1);
                    }

                    return dates.stream();
                })
                .toList();
    }

    public Set<String> getSortedTimeZones() {
        Set<String> allTimeZones = ZoneId.getAvailableZoneIds();
        TreeSet<String> sortedTimeZones = new TreeSet<>();

        for (String timeZone : allTimeZones) {
                ZoneOffset offset = ZoneId
                        .of(timeZone)
                        .getRules()
                        .getOffset(Instant.now());

                int hours = offset.getTotalSeconds() / 3600;
                String offsetString = String.format("%s%d", hours >= 0 ? "+" : "", hours);
                sortedTimeZones.add(timeZone + " " + offsetString);
        }

        return sortedTimeZones;
    }

    public List<Integer> getTimeZoneHours() {
        List<Integer> allHours = new ArrayList<>();
        Pattern pattern = Pattern.compile("[-+]?\\b\\d+\\b");

        for (String input : getSortedTimeZones()) {
            Matcher matcher = pattern.matcher(input);

            while (matcher.find()) {
                allHours.add(Integer.parseInt(matcher.group()));
            }
        }

        return allHours;
    }

    public void createActivity(
            User user,
            String activityName,
            String startTime,
            String endTime,
            boolean isPublic) {

        LocalDateTime startDateTime = parseDateTime(startTime);
        LocalDateTime endDateTime = parseDateTime(endTime);

        if (startDateTime.isAfter(endDateTime)) {
            errorMessage = INVALID_DATE_ERROR;
            throw new IllegalArgumentException(INVALID_DATE_ERROR);
        }

        Activities activity = new Activities(
                activityName,
                startDateTime.toString(),
                endDateTime.toString(),
                isPublic
        );
        activity.setUser(user);

        activitiesRepository.save(activity);

        clearErrorMessage();
    }

    private LocalDateTime parseDateTime(String dateTime) {
        try {
            return LocalDateTime.parse(dateTime);
        } catch (DateTimeParseException e) {
            errorMessage = INVALID_DATE_FORMAT_ERROR;
            throw e;
        }
    }

    public void deleteActivity(Long activityId, User user) {
        activitiesRepository.findById(activityId)
                .filter(activity -> activity.getUser().getId().equals(user.getId()))
                .ifPresent(activity -> {
                    logger.info(
                            "Activity with id {} deleted by user with id: {}",
                            activityId,
                            user.getId()
                    );

                    activitiesRepository.delete(activity);
                });
    }

    public Activities getActivityForEdit(Long activityId, User user) {
        Optional<Activities> optionalActivity = activitiesRepository.findById(activityId);

        if (optionalActivity.isEmpty()) {return null;}

        Activities activity = optionalActivity.get();

        if (!activity.getUser().getId().equals(user.getId())) {return null;}

        return activity;
    }

    public static String getCssColor(int index) {
        String[] colors = {
                "#FF5733", "#C70039", "#900C3F", "#581845", "#F39C12",
                "#F4D03F", "#D4AC0D", "#6E2C00", "#229954", "#27AE60",
                "#145A32", "#1F618D", "#2874A6", "#154360", "#8E44AD",
                "#9B59B6", "#5B2C6F", "#34495E", "#2E4053", "#212F3C"
        };

        if (index >= 0 && index < colors.length) {
            return colors[index];
        } else{
            int randomIndex = RANDOM.nextInt(colors.length);
            return colors[randomIndex];
    }
    }

    public boolean editActivity(
            Long activityId,
            User user,
            String activityName,
            String startTime,
            String endTime,
            boolean isPublic) {

        Activities activity = getActivityOwnedByUser(activityId, user);

        LocalDateTime startDateTime = parseDateTime(startTime);
        LocalDateTime endDateTime = parseDateTime(endTime);

        if (startDateTime.isAfter(endDateTime)) {
            errorMessage = INVALID_DATE_ERROR;
            throw new IllegalArgumentException(INVALID_DATE_ERROR);
        }

        activity.setName(activityName.trim());
        activity.setStartDate(startDateTime.toLocalDate());
        activity.setStartTime(startDateTime.toLocalTime());
        activity.setEndDate(startDateTime.toLocalDate());
        activity.setEndTime(endDateTime.toLocalTime());
        activity.setPublic(isPublic);

        activitiesRepository.save(activity);

        clearErrorMessage();

        return true;
    }

    private Activities getActivityOwnedByUser(Long activityId, User user) {
        return activitiesRepository.findById(activityId)
                .filter(activity -> activity.getUser().getId().equals(user.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Activity not found."));
    }
    public String getErrorMessage() {
        return errorMessage;
    }
    private void clearErrorMessage() {
        errorMessage = EMPTY_ERROR;
    }
}
