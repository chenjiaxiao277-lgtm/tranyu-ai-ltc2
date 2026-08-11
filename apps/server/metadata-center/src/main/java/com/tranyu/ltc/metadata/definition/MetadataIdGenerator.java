package com.tranyu.ltc.metadata.definition;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class MetadataIdGenerator {
    private static final long EPOCH_MILLIS = 1767225600000L;
    private static final long NODE_MASK = 0x3FFL;
    private static final long SEQUENCE_MASK = 0xFFFL;

    private final long nodeId;
    private long lastTimestamp = -1L;
    private long sequence;

    public MetadataIdGenerator(@Value("${ltc.metadata.node-id:0}") long nodeId) {
        if (nodeId < 0 || nodeId > NODE_MASK) {
            throw new IllegalArgumentException("ltc.metadata.node-id must be between 0 and 1023");
        }
        this.nodeId = nodeId;
    }

    public synchronized long nextId() {
        long timestamp = System.currentTimeMillis();
        if (timestamp < lastTimestamp) {
            throw new IllegalStateException("System clock moved backwards; metadata ID generation stopped");
        }
        if (timestamp == lastTimestamp) {
            sequence = (sequence + 1) & SEQUENCE_MASK;
            if (sequence == 0) {
                timestamp = waitForNextMillis(lastTimestamp);
            }
        } else {
            sequence = 0;
        }
        lastTimestamp = timestamp;
        return ((timestamp - EPOCH_MILLIS) << 22) | (nodeId << 12) | sequence;
    }

    private long waitForNextMillis(long previousTimestamp) {
        long timestamp = System.currentTimeMillis();
        while (timestamp <= previousTimestamp) {
            Thread.onSpinWait();
            timestamp = System.currentTimeMillis();
        }
        return timestamp;
    }
}
