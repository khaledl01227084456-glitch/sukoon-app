package com.sukoon.appfreezer.engine

import androidx.annotation.Keep
import com.sukoon.appfreezer.IShellService
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/**
 * Executed inside the Shizuku privileged shell process (uid 2000 - no root, no VPN).
 */
class ShellUserService : IShellService.Stub {

    @Keep
    constructor() : super()

    override fun exec(command: String): String {
        return try {
            val process = ProcessBuilder("sh", "-c", command)
                .redirectErrorStream(true)
                .start()

            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val output = StringBuilder()
            val finished = process.waitFor(12, TimeUnit.SECONDS)

            if (!finished) {
                process.destroyForcibly()
                return "ERR:-1:timeout"
            }

            reader.useLines { lines ->
                lines.forEach { line ->
                    if (output.length < 4096) {
                        if (output.isNotEmpty()) output.append('\n')
                        output.append(line)
                    }
                }
            }

            val exitCode = process.exitValue()
            if (exitCode == 0) {
                "OK:0:$output"
            } else {
                "ERR:$exitCode:$output"
            }
        } catch (t: Throwable) {
            "ERR:-2:${t.message ?: "exec_error"}"
        }
    }

    override fun destroy() {
        exitProcess(0)
    }
}
