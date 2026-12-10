// File: Movie.java
// Role: Student 1 (data model). Corrected in Phase 2 (see docs/Audit_Report.md).

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * A movie = a title + a list of tags.
 *
 * Besides the original tag list, each Movie also stores its tags in
 * NORMALIZED form (trimmed, lower-case, no duplicates) inside a HashSet.
 * This set is built ONCE when the movie is created (data-loading time),
 * so a query never has to re-normalize the tags of every movie.
 * Both algorithms use this same set, so neither one gets an unfair advantage.
 */
public class Movie {

    private final String title;
    private final ArrayList<String> tags;
    private final Set<String> normalizedTags;

    public Movie(String title, ArrayList<String> tags) {

        // A null title or null tag list must not crash the program.
        this.title = (title == null) ? "Untitled" : title;

        this.tags = new ArrayList<String>();
        if (tags != null) {
            for (String tag : tags) {
                if (tag != null) {
                    this.tags.add(tag);
                }
            }
        }

        // normalize + remove blank + remove duplicates (done once)
        HashSet<String> set = TagHelper.makeTagSet(this.tags);
        this.normalizedTags = Collections.unmodifiableSet(set);
    }

    public String getTitle() {
        return title;
    }

    /** Returns a copy of the original tags (as typed in the data). */
    public ArrayList<String> getTags() {
        return new ArrayList<String>(tags);
    }

    /** Normalized, duplicate-free tags (read-only view, no copying). */
    public Set<String> getNormalizedTags() {
        return normalizedTags;
    }
}
