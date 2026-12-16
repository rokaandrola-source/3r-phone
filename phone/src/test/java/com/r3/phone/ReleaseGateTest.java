package com.r3.phone;

import com.r3.common.Config;
import org.junit.Test;
import static org.junit.Assert.*;

/** A release is offered only when its integer build number is strictly greater than the installed one. */
public class ReleaseGateTest {
    private static Config release(int code, String url) {
        Config c = new Config();
        c.releaseCode = code;
        c.releaseUrl = url;
        c.releaseVersion = "x";
        return c;
    }

    @Test public void olderBuildIsNeverOffered() {
        assertFalse(release(102, "https://example.com/1.0.0.apk").hasRealRelease(103)); // published 1.0.0 on a 1.0.3 phone
    }

    @Test public void sameBuildIsNotOffered() {
        assertFalse(release(103, "https://example.com/a.apk").hasRealRelease(103));
    }

    @Test public void newerBuildIsOffered() {
        assertTrue(release(104, "https://example.com/a.apk").hasRealRelease(103));
    }

    @Test public void newerBuildWithoutLinkIsNotOffered() {
        assertFalse(release(104, "").hasRealRelease(103));
        assertFalse(release(104, null).hasRealRelease(103));
    }

    @Test public void nullReleaseIsNothing() {
        assertFalse(new Config().hasRealRelease(3));
    }
}
