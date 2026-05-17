package com.example.planning_system.controllers;

import com.example.planning_system.models.Activities;
import com.example.planning_system.models.User;
import com.example.planning_system.repositories.ActivitiesRepository;
import com.example.planning_system.repositories.UserRepository;
import com.example.planning_system.service.ActivityService;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.view.RedirectView;


import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


@Controller
@RequiredArgsConstructor
public class ActivitiesController {

    private final ActivitiesRepository activitiesRepository;

    private final ActivityService activityService;


    String errorMessage = "";

    private static final String REDIRECT_ACTIVITIES = "redirect:/calendar/activities";

    @GetMapping("/calendar/activities")
    public String showActivityForm(Model model) {
        User user = getCurrentUser();

        List<Activities> activities = activityService.getActivitiesForUser(user);
        model.addAttribute("activities", activities);
        model.addAttribute("errorMessage", errorMessage);
        model.addAttribute("timeZoneOffsets", activityService.getSortedTimeZones());
        model.addAttribute("allHours", activityService.getTimeZoneHours());

        return "day-details";
    }

    @PostMapping("/calendar/activities")
    public String createActivity(
            @RequestParam String activityName,
            @RequestParam String startTime,
            @RequestParam String endTime,
            @RequestParam(defaultValue = "false") boolean isPublic) {

        User user = getCurrentUser();

        activityService.createActivity(
                user,
                activityName,
                startTime,
                endTime,
                isPublic
        );

        return REDIRECT_ACTIVITIES;
    }

    @PostMapping("/calendar/activities/delete/{act_id}")
    public String deleteActivity(@PathVariable("act_id") Long actId) {
        User user = getCurrentUser();

        activityService.deleteActivity(actId, user);

        return REDIRECT_ACTIVITIES;
    }


    @GetMapping("/calendar/activities/edit/{act_id}")
    public String showActivityEditForm(
            @PathVariable("act_id") Long actId,
            Model model) {

        User user = getCurrentUser();

        Activities activity = activityService.getActivityForEdit(actId, user);

        if (activity == null) {
            return "redirect:/calendar/activities";
        }

        model.addAttribute("activities", activity);
        model.addAttribute("name", activity.getName());
        model.addAttribute("startDateTimeString", formatDateTime(activity.getStartDate(), activity.getStartTime()));
        model.addAttribute("endDateTimeString", formatDateTime(activity.getEndDate(), activity.getEndTime()));
        model.addAttribute("isPublic", activity.isPublic());
        model.addAttribute("errorMessage", activityService.getErrorMessage());

        return "edit-activities";
    }

    private String formatDateTime(LocalDate date, LocalTime time) {
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");

        return date.format(dateFormatter) + "T" + time.format(timeFormatter);
    }

   @PostMapping("/calendar/activities/edit/{act_id}")
   public String editActivity(
           @PathVariable("act_id") Long actId,
           @RequestParam String activityName,
           @RequestParam String startTime,
           @RequestParam String endTime,
           @RequestParam(name = "isPublic", defaultValue = "false") boolean isPublic,
           @RequestParam(required = false) String coordinates) {

       User user = getCurrentUser();

       boolean updated = activityService.editActivity(
               actId,
               user,
               activityName,
               startTime,
               endTime,
               isPublic
       );

       if (!updated) {
           return "redirect:/calendar/activities/edit/" + actId;
       }

       return "redirect:/calendar/activities";
   }

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        return (User) authentication.getPrincipal();
    }
}
