package com.davidemark.jobsearch.matching;

import java.util.Optional;

/**
 * Public API of the matching module: where a user's address lives (docs/adr/0014). Other
 * modules ask for it when they need it, so it is not copied into events or tables.
 */
public interface UserContacts {

    /** Empty if the user has no usable profile or no email address. */
    Optional<UserContact> contactFor(String userId);
}
