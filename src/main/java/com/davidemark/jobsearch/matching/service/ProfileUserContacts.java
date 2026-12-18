package com.davidemark.jobsearch.matching.service;

import com.davidemark.jobsearch.matching.UserContact;
import com.davidemark.jobsearch.matching.UserContacts;
import com.davidemark.jobsearch.matching.model.SkillProfile;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Answers contact questions from the user's profile. */
@Component
public class ProfileUserContacts implements UserContacts {

    private final SkillProfileSource profiles;

    public ProfileUserContacts(SkillProfileSource profiles) {
        this.profiles = profiles;
    }

    @Override
    public Optional<UserContact> contactFor(String userId) {
        try {
            SkillProfile profile = profiles.profileFor(userId);
            if (profile.email() == null || profile.email().isBlank()) {
                return Optional.empty();
            }
            return Optional.of(new UserContact(profile.email(), profile.language()));
        } catch (InvalidProfileException | ProfileNotFoundException e) {
            return Optional.empty();
        }
    }
}
