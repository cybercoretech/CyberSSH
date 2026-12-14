package dev.cybercore.cyberssh

import org.apache.sshd.common.config.keys.KeyUtils
import org.apache.sshd.server.SshServer
import org.apache.sshd.server.keyprovider.SimpleGeneratorHostKeyProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.nio.file.Files

class HostKeyProbeTest {
    private lateinit var server: SshServer

    @Before
    fun startServer() {
        server = SshServer.setUpDefaultServer()
        server.host = "127.0.0.1"
        server.port = 0
        server.keyPairProvider = SimpleGeneratorHostKeyProvider(Files.createTempDirectory("hostkey").resolve("key.ser"))
        server.start()
    }

    @After
    fun stopServer() = server.stop(true)

    @Test
    fun probeReturnsTheServersOpenSshFingerprint() {
        val serverKey = server.keyPairProvider.loadKeys(null).first().public
        // Same text `ssh-keygen -lf` prints, so people can compare it with their server.
        val expected = KeyUtils.getFingerPrint(serverKey)
        assertEquals(expected, probeHostKey("127.0.0.1", server.port, "probe", timeoutSeconds = 10))
    }
}
