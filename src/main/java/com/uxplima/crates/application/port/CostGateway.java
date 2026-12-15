package com.uxplima.crates.application.port;

import java.util.List;
import java.util.UUID;

public interface CostGateway {

    boolean canPay(UUID player, List<String> cost);

    boolean take(UUID player, List<String> cost);

    boolean meets(UUID player, List<String> requirements);

    String describe(UUID player, String line);
}
