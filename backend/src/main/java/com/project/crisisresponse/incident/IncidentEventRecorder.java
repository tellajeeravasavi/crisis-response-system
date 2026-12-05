package com.project.crisisresponse.incident;

import com.project.crisisresponse.auth.security.SecurityUtils;
import com.project.crisisresponse.user.User;
import com.project.crisisresponse.user.UserRepository;
import org.springframework.stereotype.Component;

/** Adds entries to an incident's timeline. Runs inside the caller's transaction. */
@Component
public class IncidentEventRecorder {

    private static final int MAX_MESSAGE_LENGTH = 500;

    private final IncidentEventRepository eventRepository;
    private final UserRepository userRepository;

    public IncidentEventRecorder(IncidentEventRepository eventRepository, UserRepository userRepository) {
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
    }

    public void record(Incident incident, IncidentEventType type, String message) {
        User actor = SecurityUtils.currentUser()
                .map(principal -> userRepository.getReferenceById(principal.getId()))
                .orElse(null);
        String safeMessage = message.length() > MAX_MESSAGE_LENGTH
                ? message.substring(0, MAX_MESSAGE_LENGTH) : message;
        eventRepository.save(new IncidentEvent(incident, type, safeMessage, actor));
    }
}
