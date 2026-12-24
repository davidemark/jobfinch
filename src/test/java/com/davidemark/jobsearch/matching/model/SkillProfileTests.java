package com.davidemark.jobsearch.matching.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Plain unit tests of the country rule (docs/adr/0025): nothing to mock. */
class SkillProfileTests {

    private SkillProfile withCountries(String... countries) {
        return new SkillProfile("user-a", null, null, List.of(), List.of(), 1, List.of(countries));
    }

    @Test
    void aProfileWithoutCountriesAcceptsEveryPlace() {
        assertThat(withCountries().acceptsPlace(List.of("Singapore"), false)).isTrue();
    }

    @Test
    void aPostingInOneOfTheCountriesIsAcceptedAndOtherCountriesAreNot() {
        SkillProfile profile = withCountries("Denmark", "Sweden");

        assertThat(profile.acceptsPlace(List.of("Denmark"), false)).isTrue();
        assertThat(profile.acceptsPlace(List.of("Germany", "Sweden"), false)).isTrue();
        assertThat(profile.acceptsPlace(List.of("Germany"), false)).isFalse();
    }

    @Test
    void namesAreComparedIgnoringCaseAndSpacesAtTheEnds() {
        assertThat(withCountries(" denmark ").acceptsPlace(List.of("DENMARK "), false)).isTrue();
    }

    @Test
    void aFullyRemotePostingIsAcceptedFromAnyCountry() {
        // WHAT IT PROVES: DavideMark's choice of 2026-12-24: remote jobs of other countries are wanted.
        assertThat(withCountries("Denmark").acceptsPlace(List.of("Germany"), true)).isTrue();
    }

    @Test
    void aPostingWithNoCountryIsKept() {
        // WHY: when the feed does not say where the job is, one posting too many is better than one lost.
        assertThat(withCountries("Denmark").acceptsPlace(List.of(), false)).isTrue();
        assertThat(withCountries("Denmark").acceptsPlace(null, false)).isTrue();
    }
}
