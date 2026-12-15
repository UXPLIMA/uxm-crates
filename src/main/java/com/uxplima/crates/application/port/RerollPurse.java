package com.uxplima.crates.application.port;

import java.util.UUID;

import com.uxplima.crates.domain.reroll.RerollPrice;

public interface RerollPurse {

    boolean pay(UUID player, RerollPrice price, int rerollNumber);
}
