package com.davidemark.jobsearch.matching.repository;

import com.davidemark.jobsearch.matching.model.Skill;
import com.davidemark.jobsearch.matching.model.SkillProfile;
import com.davidemark.jobsearch.matching.service.InvalidProfileException;
import com.davidemark.jobsearch.matching.service.ProfileNotFoundException;
import com.davidemark.jobsearch.matching.service.SkillProfileSource;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

/**
 * Reads the profile of a user from {@code <directory>/<userId>.yml} (see docs/adr/0010).
 * The folder is outside version control: profiles are personal data.
 */
@Component
public class FileSkillProfileSource implements SkillProfileSource {

    /** The user id becomes a file name, so only plain characters are allowed (no "../"). */
    private static final Pattern USER_ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    private final Path directory;

    public FileSkillProfileSource(@Value("${jobsearch.profiles-dir:profiles}") Path directory) {
        this.directory = directory;
    }

    @Override
    public SkillProfile profileFor(String userId) {
        if (userId == null || !USER_ID.matcher(userId).matches()) {
            throw new InvalidProfileException("Not a valid user id");
        }
        Path file = directory.resolve(userId + ".yml");
        if (!Files.isRegularFile(file)) {
            throw new ProfileNotFoundException(userId);
        }
        try (Reader reader = Files.newBufferedReader(file)) {
            Object root = new Yaml(new SafeConstructor(new LoaderOptions())).load(reader);
            return toProfile(userId, root);
        } catch (IOException | RuntimeException e) {
            if (e instanceof InvalidProfileException invalid) {
                throw invalid;
            }
            throw new InvalidProfileException("Profile of '" + userId + "' cannot be read: " + e.getMessage(), e);
        }
    }

    @Override
    public List<String> userIds() {
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (var files = Files.list(directory)) {
            return files.map(p -> p.getFileName().toString())
                    .filter(name -> name.endsWith(".yml"))
                    .map(name -> name.substring(0, name.length() - ".yml".length()))
                    .filter(id -> USER_ID.matcher(id).matches())
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new InvalidProfileException("Profiles folder cannot be read", e);
        }
    }

    private SkillProfile toProfile(String userId, Object root) {
        if (!(root instanceof Map<?, ?> map)) {
            throw new InvalidProfileException("Profile of '" + userId + "' must be a YAML mapping");
        }
        String email = null;
        String language = null;
        if (map.get("notification") instanceof Map<?, ?> notification) {
            email = notification.get("email") == null ? null : notification.get("email").toString();
            language = notification.get("language") == null ? null : notification.get("language").toString();
        }
        int threshold = map.get("threshold") instanceof Number n ? n.intValue() : 1;
        return new SkillProfile(userId, email, language, skills(userId, map.get("skills")),
                skills(userId, map.get("avoid")), threshold, countries(userId, map.get("countries")));
    }

    /** The optional list of countries; each one must be a plain text. */
    private List<String> countries(String userId, Object value) {
        if (value == null) {
            return List.of();
        }
        if (!(value instanceof List<?> list)) {
            throw new InvalidProfileException("Profile of '" + userId + "': countries must be a list of names");
        }
        List<String> countries = new ArrayList<>();
        for (Object item : list) {
            if (!(item instanceof String name) || name.isBlank()) {
                throw new InvalidProfileException("Profile of '" + userId + "': each country must be a name");
            }
            countries.add(name.trim());
        }
        return countries;
    }

    private List<Skill> skills(String userId, Object value) {
        if (value == null) {
            return List.of();
        }
        if (!(value instanceof List<?> list)) {
            throw new InvalidProfileException("Profile of '" + userId + "': skills and avoid must be lists");
        }
        List<Skill> skills = new ArrayList<>();
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> entry)) {
                throw new InvalidProfileException("Profile of '" + userId + "': each skill needs name and weight");
            }
            Object name = entry.get("name");
            Object weight = entry.get("weight");
            if (name == null || !(weight instanceof Number number)) {
                throw new InvalidProfileException("Profile of '" + userId + "': each skill needs name and weight");
            }
            List<String> aliases = new ArrayList<>();
            if (entry.get("aliases") instanceof List<?> raw) {
                raw.forEach(a -> aliases.add(String.valueOf(a)));
            }
            skills.add(new Skill(name.toString(), number.intValue(), aliases));
        }
        return skills;
    }
}
