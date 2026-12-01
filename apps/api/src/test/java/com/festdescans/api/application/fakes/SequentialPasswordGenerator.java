package com.festdescans.api.application.fakes;

import com.festdescans.api.application.port.out.PasswordGenerator;
import java.util.concurrent.atomic.AtomicInteger;

/** temp-password-1, temp-password-2, ... */
public final class SequentialPasswordGenerator implements PasswordGenerator {

    private final AtomicInteger next = new AtomicInteger();

    @Override
    public String generate() {
        return "temp-password-" + next.incrementAndGet();
    }

    public void reset() {
        next.set(0);
    }
}
