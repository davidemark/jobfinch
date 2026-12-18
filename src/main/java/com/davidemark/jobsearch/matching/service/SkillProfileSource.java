package com.davidemark.jobsearch.matching.service;

import com.davidemark.jobsearch.matching.model.SkillProfile;
import java.util.List;

/**
 * Where profiles come from. Today a folder of files, later maybe a database table
 * (see docs/adr/0010): the scoring does not need to know.
 */
public interface SkillProfileSource {

    /** @throws ProfileNotFoundException if the user has no profile */
    SkillProfile profileFor(String userId);

    /** The ids of all the users that have a profile. */
    List<String> userIds();
}
