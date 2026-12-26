import java.io.File
import org.gradle.api.GradleException

internal class Git(private val directory: File) {
    class Result(val exitCode: Int, val output: String, val errors: String)

    class Commit(val sha: String, message: String) {
        val subject = message.lineSequence().first()
        val copiedFrom = COPIED_FROM_REGEX.findAll(message).map { it.groupValues[1] }.toSet()
        val origins = copiedFrom.ifEmpty { setOf(sha) }
    }

    fun tryRun(vararg args: String): Result {
        val errorsFile = File.createTempFile("git", null)
        try {
            val process = ProcessBuilder("git", *args).directory(directory).redirectError(errorsFile).start()
            val output = process.inputStream.bufferedReader().readText()
            return Result(process.waitFor(), output.trim(), errorsFile.readText().trim())
        } finally {
            errorsFile.delete()
        }
    }

    fun run(vararg args: String): String {
        val result = tryRun(*args)
        if (result.exitCode != 0) {
            throw GradleException("git ${args.joinToString(" ")} failed:\n${result.output}\n${result.errors}")
        }
        return result.output
    }

    fun commits(vararg args: String): List<Commit> = run("log", "--format=%H%n%B%x00", *args)
        .split('\u0000')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { Commit(sha = it.substringBefore('\n'), message = it.substringAfter('\n', "")) }

    fun copiedCommits(revision: String): Set<String> = commits("--grep=cherry picked from commit", revision)
        .flatMap { it.copiedFrom }
        .toSet()

    fun isAncestor(ancestor: String, descendant: String): Boolean =
        tryRun("merge-base", "--is-ancestor", ancestor, descendant).exitCode == 0

    fun conflictingFiles(): List<String> = run("diff", "--name-only", "--diff-filter=U").lines().filter { it.isNotBlank() }

    private companion object {
        val COPIED_FROM_REGEX = "cherry picked from commit ([0-9a-f]{40})".toRegex()
    }
}
