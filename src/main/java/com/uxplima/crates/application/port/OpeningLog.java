package com.uxplima.crates.application.port;

import java.util.List;

import com.uxplima.crates.domain.log.OpeningRecord;

public interface OpeningLog {

    record Filter(String player, String crate, String reward, int limit, int offset) {

        public static Filter page(int limit, int offset) {
            return new Filter("", "", "", limit, offset);
        }
    }

    void record(OpeningRecord entry);

    List<OpeningRecord> query(Filter filter);

    int count(Filter filter);

    int pruneBefore(long millis);
}
