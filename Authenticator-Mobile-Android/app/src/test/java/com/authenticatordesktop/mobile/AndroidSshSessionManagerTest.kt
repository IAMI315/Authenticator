package com.authenticatordesktop.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidSshSessionManagerTest {
    @Test
    fun hostKeyRepositoryAcceptsJschDefaultNullLookup() {
        val repository = ProfileHostKeyRepository(null)

        assertTrue(repository.getHostKey(null, null).isEmpty())
    }

    @Test
    fun dismissRemovesTerminalTabImmediately() {
        val manager = AndroidSshSessionManager()
        val sessionId = manager.connect(
            AndroidServerConnection(
                id = "server-1",
                name = "Test server",
                host = "127.0.0.1",
                port = 1,
                username = "tester",
                authKind = "password",
                password = "password",
                privateKey = "",
                privateKeyPassphrase = "",
                trustedHostKey = null,
            ),
        )

        manager.dismiss(sessionId)

        assertTrue(sessionId !in manager.sessions.value)
    }

    @Test
    fun lineBufferBoundsLinesAndHandlesCarriageReturnOverwrites() {
        val buffer = TerminalLineBuffer(maxLines = 3)
        buffer.append("first\r\nloading 10%\rloading 100%\nline3\nline4")
        assertEquals(listOf("loading 100%", "line3", "line4"), buffer.snapshot())
    }

    @Test
    fun ansiParserStripsEscapeSequencesAndAppliesColorSpans() {
        val styled = parseAnsiLine("\u001B[01;32mroot@prod\u001B[00m:~# ls")
        assertEquals("root@prod:~# ls", styled.text)
        assertTrue(styled.spanStyles.isNotEmpty())
    }
}
