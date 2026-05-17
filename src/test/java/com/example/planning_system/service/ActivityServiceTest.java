package com.example.planning_system.service;

import com.example.planning_system.models.Activities;
import com.example.planning_system.models.User;
import com.example.planning_system.repositories.ActivitiesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ActivityServiceTest {

    @Mock
    private ActivitiesRepository activitiesRepository;

    private ActivityService activityService;

    @BeforeEach
    void setUp() {
        activityService = new ActivityService(activitiesRepository);
    }


    @Test
    void testGetActivitiesDatesForUser() {
        User user = createUser(1L);

        Activities activity = createActivity(
                user,
                "trip",
                "2026-05-01T10:00",
                "2026-05-02T11:00",
                false
        );

        when(activitiesRepository.findByUser(user)).thenReturn(List.of(activity));

        List<LocalDate> result = activityService.getActivitiesDatesForUser(user);

        assertEquals(2, result.size());
        assertTrue(result.contains(LocalDate.of(2026, 5, 1)));
        assertTrue(result.contains(LocalDate.of(2026, 5, 2)));
    }

    @Test
    void testGetSortedTimeZones() {
        Set<String> result = activityService.getSortedTimeZones();

        assertNotNull(result);
        assertFalse(result.isEmpty());
    }

    @Test
    void testGetTimeZoneHours() {
        List<Integer> result = activityService.getTimeZoneHours();

        assertNotNull(result);
        assertFalse(result.isEmpty());
    }

    @Test
    void testCreateActivitySuccess() {
        User user = createUser(1L);

        activityService.createActivity(
                user,
                "gym",
                "2026-05-01T10:00",
                "2026-05-01T11:00",
                true
        );

        ArgumentCaptor<Activities> captor = ArgumentCaptor.forClass(Activities.class);
        verify(activitiesRepository).save(captor.capture());
        Activities savedActivity = captor.getValue();

        assertEquals("gym", savedActivity.getName());
        assertEquals(user, savedActivity.getUser());
        assertTrue(savedActivity.isPublic());
        assertEquals(LocalDate.of(2026, 5, 1), savedActivity.getStartDate());
        assertEquals(LocalDate.of(2026, 5, 1), savedActivity.getEndDate());
        assertEquals(" ", activityService.getErrorMessage());
    }

    @Test
    void testCreateActivityFail() {
        User user = createUser(1L);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> activityService.createActivity(
                        user,
                        "gym",
                        "2026-05-01T12:00",
                        "2026-05-01T10:00",
                        false
                )
        );

        assertEquals("Please choose correct dates or time.", exception.getMessage());
        verify(activitiesRepository, never()).save(any());
    }

    @Test
    void testCreateActivityError() {
        User user = createUser(1L);

        assertThrows(
                DateTimeParseException.class,
                () -> activityService.createActivity(
                        user,
                        "trip",
                        "2026-05",
                        "2026-05-18T10:00",
                        false
                )
        );

        assertEquals("Invalid date and time format.", activityService.getErrorMessage());
        verify(activitiesRepository, never()).save(any());
    }

    @Test
    void testDeleteActivitySuccess() {
        User user = createUser(1L);
        Activities activity = createActivity(user, "gym", "2026-05-01T10:00", "2026-05-01T11:00", false);

        when(activitiesRepository.findById(10L)).thenReturn(Optional.of(activity));
        activityService.deleteActivity(10L, user);
        verify(activitiesRepository).delete(activity);
    }

    @Test
    void testDeleteActivityFail() {
        User owner = createUser(1L);
        User anotherUser = createUser(2L);

        Activities activity = createActivity(owner, "gym", "2026-05-01T10:00", "2026-05-01T11:00", false);

        when(activitiesRepository.findById(10L)).thenReturn(Optional.of(activity));
        activityService.deleteActivity(10L, anotherUser);
        verify(activitiesRepository, never()).delete(any());
    }

    @Test
    void testGetActivityForEdit() {
        User user = createUser(1L);
        Activities activity = createActivity(user, "gym", "2026-05-01T10:00", "2026-05-01T11:00", false);

        when(activitiesRepository.findById(10L)).thenReturn(Optional.of(activity));

        Activities result = activityService.getActivityForEdit(10L, user);

        assertNotNull(result);
        assertEquals(activity, result);
    }

    @Test
    void testGetActivityForEditFail() {
        User user = createUser(1L);

        when(activitiesRepository.findById(10L)).thenReturn(Optional.empty());

        Activities result = activityService.getActivityForEdit(10L, user);

        assertNull(result);
    }

    @Test
    void testGetActivityForEditNull() {
        User owner = createUser(1L);
        User anotherUser = createUser(2L);

        Activities activity = createActivity(owner, "gym", "2026-05-01T10:00", "2026-05-01T11:00", false);

        when(activitiesRepository.findById(10L)).thenReturn(Optional.of(activity));

        Activities result = activityService.getActivityForEdit(10L, anotherUser);

        assertNull(result);
    }

    @Test
    void testEditActivitySuccess() {
        User user = createUser(1L);
        Activities activity = createActivity(user, null, "2026-05-01T10:00", "2026-05-01T11:00", false);

        when(activitiesRepository.findById(10L)).thenReturn(Optional.of(activity));

        boolean result = activityService.editActivity(
                10L,
                user,
                null,
                "2026-05-01T12:00",
                "2026-05-02T13:00",
                true
        );

        assertTrue(result);
        assertEquals(null, activity.getName());
        assertEquals(LocalDate.of(2026, 5, 1), activity.getStartDate());
        assertEquals(LocalDate.of(2026, 5, 2), activity.getEndDate());
        assertTrue(activity.isPublic());
        assertEquals(" ", activityService.getErrorMessage());
        verify(activitiesRepository).save(activity);
    }

    @Test
    void testEditActivityError() {
        User user = createUser(1L);
        when(activitiesRepository.findById(10L)).thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> activityService.editActivity(
                        10L,
                        user,
                        "smth",
                        "2026-05-01T12:00",
                        "2026-05-01T13:00",
                        true
                )
        );

        assertEquals("Activity not found.", exception.getMessage());
        verify(activitiesRepository, never()).save(any());
    }

    @Test
    void testEditActivityError2() {
        User user = createUser(1L);
        Activities activity = createActivity(user, "gym", "2026-05-01T10:00", "2026-05-01T11:00", false);

        when(activitiesRepository.findById(10L)).thenReturn(Optional.of(activity));
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> activityService.editActivity(
                        10L,
                        user,
                        "new gym",
                        "2026-05-02T14:00",
                        "2026-05-02T13:00",
                        true
                )
        );

        assertEquals("Please choose correct dates or time.", exception.getMessage());
        verify(activitiesRepository, never()).save(any());
    }

    private User createUser(Long id) {
        User user = new User();
        user.setId(id);
        user.setName("user");
        return user;
    }

    private Activities createActivity(
            User user,
            String name,
            String startDateTime,
            String endDateTime,
            boolean isPublic) {

        Activities activity = new Activities(name, startDateTime, endDateTime, isPublic);
        activity.setUser(user);
        return activity;
    }
}