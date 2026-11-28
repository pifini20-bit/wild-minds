package com.wildminds.liveengine.fauna.api;

import java.util.UUID;

public record Buck(UUID riderId, boolean survived, long tick) {
}
