package com.fixflow.common;

import lombok.Data;

@Data
public class PageQuery {
    private long current = 1;
    private long size = 10;

    public long getCurrent() {
        return current < 1 ? 1 : current;
    }

    public long getSize() {
        if (size < 1) {
            return 10;
        }
        return Math.min(size, 200);
    }
}
