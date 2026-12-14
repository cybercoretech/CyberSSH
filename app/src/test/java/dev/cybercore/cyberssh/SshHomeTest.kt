package dev.cybercore.cyberssh

import org.apache.sshd.common.util.io.PathUtils
import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.file.Files

class SshHomeTest {
    @Test
    fun sshdUsesTheAppFolderAsItsHome() {
        // Android has no user home; without this SshClient.setUpDefaultClient()
        // fails with ExceptionInInitializerError before any connection.
        val appFiles = Files.createTempDirectory("cyberssh-files")
        configureSshHome(appFiles.toFile())
        assertEquals(appFiles, PathUtils.getUserHomeFolder())
    }
}
