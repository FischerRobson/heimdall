package com.fischer.heimdall.metrics;

import org.junit.jupiter.api.Test;

import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class HeapDumpServiceTest {

    @Test
    void writesHprofFile() throws Exception {
        Path file = new HeapDumpService().dump(true);
        try {
            assertTrue(Files.exists(file));
            assertTrue(file.getFileName().toString().endsWith(".hprof"));
            assertTrue(Files.size(file) > 0);
        } finally {
            HeapDumpService.delete(file);
        }
    }

    @Test
    void dumpIsWrittenInADirectoryOnlyTheOwnerCanOpen() throws Exception {
        assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));

        Path file = new HeapDumpService().dump(true);
        try {
            Set<PosixFilePermission> perms = Files.getPosixFilePermissions(file.getParent());
            assertEquals(Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE,
                    PosixFilePermission.OWNER_EXECUTE), perms);
        } finally {
            HeapDumpService.delete(file);
        }
    }

    @Test
    void deleteRemovesTheFileAndItsDirectory() throws Exception {
        Path file = new HeapDumpService().dump(true);
        HeapDumpService.delete(file);

        assertFalse(Files.exists(file));
        assertFalse(Files.exists(file.getParent()));
    }
}
