package com.uxplima.crates.application.port;

import java.util.List;
import java.util.UUID;

import com.uxplima.crates.domain.key.KeyLedgerEntry;

public interface KeyLedger {

    void record(KeyLedgerEntry entry);

    List<KeyLedgerEntry> of(UUID player, int limit);

    int pruneLedgerBefore(long millis);
}
