package com.example.it;

import io.quarkus.test.junit.QuarkusIntegrationTest;

/** The same tests against the packaged application: the native image with -Pnative. */
@QuarkusIntegrationTest
public class NativeExtensionIT extends ExtensionTest {
}
