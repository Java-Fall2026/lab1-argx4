package ua.clinic.io;

import java.util.List;

/**
 * Summary of loading a data file into a domain repository.
 */
public record LoadResult(int readCount, int addedCount, List<RejectedItem> rejected) {

    public LoadResult {
        if (readCount < 0 || addedCount < 0) {
            throw new IllegalArgumentException("Counts in LoadResult must be non-negative");
        }
        if (rejected == null) {
            throw new IllegalArgumentException("Rejected list must not be null");
        }
        rejected = List.copyOf(rejected);
    }

    public int rejectedCount() {
        return rejected.size();
    }
}
