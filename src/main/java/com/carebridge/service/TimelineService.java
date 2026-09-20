package com.carebridge.service;

import com.carebridge.model.TimelineEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class TimelineService {

    private List<TimelineEvent> events =
            new ArrayList<>();

    public void addEvent(TimelineEvent event) {

        events.add(event);
    }

    public List<TimelineEvent> getPatientTimeline(
            int patientId) {

        List<TimelineEvent> result =
                new ArrayList<>();

        for (TimelineEvent event : events) {

            if (event.getPatientId() == patientId) {
                result.add(event);
            }
        }

        result.sort(
                Comparator.comparing(
                        TimelineEvent::getCreatedAt
                ).reversed()
        );

        return result;
    }
}