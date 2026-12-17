package com.davidemark.jobsearch.matching.service;

public class ProfileNotFoundException extends RuntimeException {

    public ProfileNotFoundException(String userId) {
        super("No profile for user '" + userId + "'");
    }
}
