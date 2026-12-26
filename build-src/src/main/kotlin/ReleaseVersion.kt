import java.io.File
import org.gradle.api.GradleException

data class ReleaseVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<ReleaseVersion> {
    override fun compareTo(other: ReleaseVersion) = compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch })

    override fun toString() = "$major.$minor.$patch"

    companion object {
        private const val MAIN_BRANCH = "main"
        private val REGEX = "(\\d+)\\.(\\d+)\\.(\\d+)".toRegex()

        fun parseOrNull(value: String): ReleaseVersion? = REGEX.matchEntire(value)?.destructured?.let { (major, minor, patch) ->
            ReleaseVersion(major.toInt(), minor.toInt(), patch.toInt())
        }

        fun parse(value: String) = parseOrNull(value)
            ?: throw GradleException("The version must be three numbers, such as 2.0.1, but it is '$value'")

        fun bump(platform: ReleasePlatform, enteredVersion: String, branch: String, repository: String, token: String, gitDir: File) {
            if (branch != MAIN_BRANCH && branch != platform.releaseBranch) {
                throw GradleException("Run the ${platform.displayName} deploy from $MAIN_BRANCH or ${platform.releaseBranch}, not from $branch")
            }

            val versionFile = gitDir.resolve(platform.versionFile)
            val content = versionFile.readText()
            val storedVersion = platform.versionNameRegex.find(content)?.groupValues?.get(2)
                ?: throw GradleException("Found no ${platform.displayName} version in ${platform.versionFile}")
            val version = parse(enteredVersion.ifEmpty { storedVersion })
            if (version in ReleaseDraft.publishedVersions(platform, GitHubApi(repository, token).releases())) {
                throw GradleException("${platform.displayName} $version is already published on GitHub. Enter a higher version.")
            }

            val buildNumber = latestBuildNumber(platform, gitDir) + 1
            versionFile.writeText(
                content
                    .replace(platform.buildNumberRegex) { "${it.groupValues[1]}$buildNumber" }
                    .replace(platform.versionNameRegex) { "${it.groupValues[1]}$version" },
            )
            git(gitDir, "commit", "-m", "Bump ${platform.displayName} app version to $version ($buildNumber)", "--", platform.versionFile)
            println("Bumped ${platform.displayName} app version to $version ($buildNumber) on $branch")
        }

        private fun latestBuildNumber(platform: ReleasePlatform, gitDir: File): Int {
            val refs = git(
                gitDir,
                "for-each-ref",
                "--format=%(refname)",
                "refs/remotes/origin/$MAIN_BRANCH",
                "refs/remotes/origin/${platform.releaseBranch}",
                "refs/tags/${platform.tagPrefix}/",
            ).lines().filter { it.isNotBlank() }
            return (refs + "HEAD").mapNotNull { ref ->
                val content = git(gitDir, "show", "$ref:${platform.versionFile}")
                platform.buildNumberRegex.find(content)?.groupValues?.get(2)?.toInt()
            }.max()
        }
    }
}
