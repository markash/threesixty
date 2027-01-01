package com.github.markash.threesixty.assessment.model;

import org.springframework.stereotype.Service;

@Service
public class TimelineService {

    private final TimelineRepository timelineRepository;

    public TimelineService(final TimelineRepository timelineRepository) {
        this.timelineRepository = timelineRepository;
    }

    // TODO Work plan task 1.6: persistence logic was never written in the JPA version either.
    public Timeline persist(final Timeline timeline) {
        assert timeline != null : "The timeline provided is null";
        if (timeline.getId() != null && timelineRepository.existsById(timeline.getId())) {
        }
        return null;
    }
}
