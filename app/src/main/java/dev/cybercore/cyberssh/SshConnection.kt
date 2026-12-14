package dev.cybercore.cyberssh

import android.content.Context
import androidx.core.content.edit
import org.apache.sshd.client.SshClient
import org.apache.sshd.common.config.keys.KeyUtils
import org.apache.sshd.common.util.io.PathUtils
import org.apache.sshd.client.channel.ClientChannel
import org.apache.sshd.client.session.ClientSession
import org.apache.sshd.client.keyverifier.ServerKeyVerifier
import java.io.Closeable
import java.io.File
import java.io.OutputStream
import java.security.PublicKey
import java.util.concurrent.TimeUnit

/**
 * Android has no user home folder, and Apache MINA SSHD needs one when it builds
 * its default client (it looks for ~/.ssh). Point it at app-private storage;
 * this must run before the first SshClient.setUpDefaultClient().
 */
internal fun configureSshHome(appFiles: File) {
    PathUtils.setUserHomeFolderResolver { appFiles.toPath() }
}

/** Connects only far enough to see the server's host key; nothing is authenticated. */
internal fun probeHostKey(host: String, port: Int, username: String, timeoutSeconds: Long): String {
    var observed: String? = null
    val client = SshClient.setUpDefaultClient()
    client.serverKeyVerifier = ServerKeyVerifier { _, _, key ->
        observed = sshFingerprint(key)
        true // Probe only: no identity is provided and no authentication is attempted.
    }
    client.start()
    try {
        client.connect(username, host, port).verify(timeoutSeconds, TimeUnit.SECONDS).session.use { session ->
            // The host key arrives during key exchange, which finishes after connect();
            // WAIT_AUTH means it is done and the server is waiting for credentials.
            session.waitFor(listOf(ClientSession.ClientSessionEvent.WAIT_AUTH), TimeUnit.SECONDS.toMillis(timeoutSeconds))
        }
    } finally {
        client.stop()
    }
    return observed ?: error("The server did not present a host key.")
}

/** OpenSSH-style fingerprint ("SHA256:…"), the same text `ssh-keygen -lf` prints. */
internal fun sshFingerprint(key: PublicKey): String = KeyUtils.getFingerPrint(key)

/** SSH transport. Host keys are pinned only after an explicit first-contact approval. */
internal class SshConnectionManager(context: Context) {
    init {
        configureSshHome(context.filesDir)
    }

    private val knownHosts = context.getSharedPreferences("ssh_known_hosts", Context.MODE_PRIVATE)

    fun knownFingerprint(host: String, port: Int): String? = knownHosts.getString(hostKey(host, port), null)

    fun probeFingerprint(host: String, port: Int, username: String): String =
        probeHostKey(host, port, username, CONNECT_TIMEOUT_SECONDS)

    fun trustFingerprint(host: String, port: Int, fingerprint: String) {
        knownHosts.edit { putString(hostKey(host, port), fingerprint) }
    }

    fun connect(
        host: String,
        port: Int,
        username: String,
        password: String,
        expectedFingerprint: String,
        onOutput: (String) -> Unit,
    ): RemoteShell {
        val client = SshClient.setUpDefaultClient()
        client.serverKeyVerifier = ServerKeyVerifier { _, _, key -> sshFingerprint(key) == expectedFingerprint }
        client.start()
        var session: ClientSession? = null
        var channel: ClientChannel? = null
        try {
            session = client.connect(username, host, port).verify(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS).session
            session.addPasswordIdentity(password)
            session.auth().verify(AUTH_TIMEOUT_SECONDS, TimeUnit.SECONDS)

            val shell = RemoteShell(client, session, onOutput)
            val shellChannel = session.createShellChannel()
            channel = shellChannel
            shellChannel.setPtyType("xterm-256color")
            shellChannel.setPtyColumns(100)
            shellChannel.setPtyLines(32)
            shellChannel.setAgentForwarding(false)
            channel.setIn(shell.stdin)
            channel.setOut(shell.output)
            channel.setErr(shell.output)
            channel.open().verify(AUTH_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            shell.attach(channel)
            return shell
        } catch (failure: Throwable) {
            runCatching { channel?.close(false) }
            runCatching { session?.close(false) }
            client.stop()
            throw failure
        }
    }

    private fun hostKey(host: String, port: Int) = "$host:$port"


    companion object {
        private const val CONNECT_TIMEOUT_SECONDS = 20L
        private const val AUTH_TIMEOUT_SECONDS = 25L
    }
}

internal class RemoteShell(
    private val client: SshClient,
    private val session: ClientSession,
    onOutput: (String) -> Unit,
) : Closeable {
    private val inputPipe = java.io.PipedInputStream(64 * 1024)
    private val stdinPipe = java.io.PipedOutputStream(inputPipe)
    val stdin: java.io.InputStream = inputPipe
    val output: OutputStream = object : OutputStream() {
        override fun write(value: Int) = publish(byteArrayOf(value.toByte()))
        override fun write(bytes: ByteArray, offset: Int, length: Int) = publish(bytes.copyOfRange(offset, offset + length))
        private fun publish(bytes: ByteArray) {
            if (bytes.isNotEmpty()) onOutput(bytes.toString(Charsets.UTF_8))
        }
    }
    @Volatile private var channel: ClientChannel? = null

    fun attach(channel: ClientChannel) { this.channel = channel }

    fun send(text: String) {
        synchronized(stdinPipe) {
            stdinPipe.write(text.toByteArray(Charsets.UTF_8))
            stdinPipe.flush()
        }
    }

    override fun close() {
        runCatching { stdinPipe.close() }
        runCatching { channel?.close(false) }
        runCatching { session.close(false) }
        client.stop()
    }
}
