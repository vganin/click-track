import java.io.File
import org.gradle.api.GradleException

data class ReleaseVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<ReleaseVersion> {
    override fun compareTo(other: ReleaseVersion) = compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch })

    override fun toString() = "$major.$minor.$patch"

    companion object {
        private val REGEX = "(\\d+)\\.(\\d+)\\.(\\d+)".toRegex()

        fun parseOrNull(value: String): ReleaseVersion? = REGEX.matchEntire(value)?.destructured?.let { (major, minor, patch) ->
            ReleaseVersion(major.toInt(), minor.toInt(), patch.toInt())
        }

        fun parse(value: String) = parseOrNull(value)
            ?: throw GradleException("The version must be three numbers, such as 2.0.1, but it is '$value'")
    }
}

class PreparedRelease(val branch: String, val version: ReleaseVersion, val buildNumber: Int, val commit: String)

class ReleaseBranch(
    private val platform: ReleasePlatform,
    private val mainBranch: String,
    private val repository: String,
    private val token: String,
    private val gitDir: File,
    private val releaseDir: File,
) {
    private class Hotfix(val number: Int, val title: String, val url: String, val commit: String)

    private val gitHub = GitHubApi(repository, token)
    private val mainGit = Git(gitDir)
    private val releaseGit = Git(releaseDir)

    fun prepare(enteredVersion: String, includeFeatures: Boolean): PreparedRelease {
        val branch = platform.releaseBranch
        val existingBranch = "refs/remotes/origin/$branch"
            .takeIf { mainGit.tryRun("rev-parse", "--verify", "--quiet", it).exitCode == 0 }
        if (existingBranch != null) {
            checkOnlyHasCommitsFromMain(branch, existingBranch)
        } else if (!includeFeatures) {
            throw GradleException("There is no $branch branch. Include new features from $mainBranch to create it from there.")
        }

        val versionFile = gitDir.resolve(platform.versionFile).readText()
        val currentVersion = ReleaseVersion.parse(find(versionNameRegex, versionFile))
        val version = if (enteredVersion.isEmpty()) currentVersion else ReleaseVersion.parse(enteredVersion)
        if (version < currentVersion) {
            throw GradleException("$mainBranch is already at $currentVersion, so $version can't be deployed. Enter $currentVersion or higher.")
        }
        if (version in ReleaseDraft.publishedVersions(platform, gitHub.releases())) {
            throw GradleException("${platform.displayName} $version is already published on GitHub. Enter a higher version.")
        }
        val buildNumber = find(buildNumberRegex, versionFile).toInt() + 1

        val bumpMessage = "Bump ${platform.displayName} app version to $version ($buildNumber)"
        commitVersion(mainGit, gitDir, version, buildNumber, bumpMessage)
        val main = mainGit.run("rev-parse", "HEAD")

        if (includeFeatures) {
            checkOut(branch, commitWithEverythingFromMain(branch, existingBranch, main))
        } else {
            checkOut(branch, checkNotNull(existingBranch))
            copyHotfixes(branch, main)
            commitVersion(releaseGit, releaseDir, version, buildNumber, "$bumpMessage\n\n(cherry picked from commit $main)")
        }

        return PreparedRelease(branch, version, buildNumber, releaseGit.run("rev-parse", "HEAD"))
    }

    private fun checkOnlyHasCommitsFromMain(branch: String, ref: String) {
        val otherCommits = mainGit.commits("--no-merges", "HEAD..$ref")
            .filterNot { commit -> commit.copiedFrom.isNotEmpty() && commit.copiedFrom.all { mainGit.isAncestor(it, "HEAD") } }
        if (otherCommits.isNotEmpty()) {
            throw GradleException(
                "$branch has commits that aren't in $mainBranch: ${otherCommits.joinToString { "${it.sha.take(7)} \"${it.subject}\"" }}. " +
                    "Bring them to $mainBranch first and copy them from there with `git cherry-pick -x`.",
            )
        }
    }

    private fun commitWithEverythingFromMain(branch: String, existingBranch: String?, main: String): String {
        if (existingBranch == null || mainGit.isAncestor(existingBranch, main)) {
            println("$branch is now the same as $mainBranch")
            return main
        }
        println("Merged $mainBranch into $branch")
        return mainGit.run("commit-tree", "$main^{tree}", "-p", existingBranch, "-p", main, "-m", "Merge $mainBranch into $branch")
    }

    private fun checkOut(branch: String, commit: String) {
        mainGit.run("worktree", "add", "--no-track", "-B", branch, releaseDir.path, commit)
    }

    private fun copyHotfixes(branch: String, main: String) {
        val copiedCommits = releaseGit.copiedCommits("HEAD")
        val hotfixes = hotfixes().associateBy { it.commit }
        val missingHotfixes = releaseGit.run("rev-list", "--reverse", "--topo-order", "HEAD..$main").lines()
            .filterNot { it in copiedCommits }
            .mapNotNull { hotfixes[it] }

        missingHotfixes.forEach { copyHotfix(it, branch) }
        if (missingHotfixes.isEmpty()) println("$branch already has every hotfix from $mainBranch")
    }

    private fun hotfixes(): List<Hotfix> = gitHub.closedPullRequests()
        .filter { it["merged_at"] != null }
        .filter { pullRequest ->
            (pullRequest["labels"] as List<*>).any { (it as Map<*, *>)["name"] == platform.hotfixLabel }
        }
        .map {
            Hotfix(
                number = (it["number"] as Number).toInt(),
                title = it["title"] as String,
                url = it["html_url"] as String,
                commit = it["merge_commit_sha"] as String,
            )
        }

    private fun copyHotfix(hotfix: Hotfix, branch: String) {
        val description = "#${hotfix.number} \"${hotfix.title}\""
        val cherryPick = releaseGit.tryRun("cherry-pick", "-x", hotfix.commit)
        if (cherryPick.exitCode == 0) {
            println("Copied hotfix $description to $branch")
            return
        }

        val files = releaseGit.conflictingFiles()
        if (files.isNotEmpty()) {
            throw GradleException(
                "Hotfix $description doesn't apply to $branch because of conflicts in ${files.joinToString()}. " +
                    "Run `git cherry-pick -x ${hotfix.commit}` on top of $branch, resolve the conflicts, " +
                    "merge the result into $branch with a pull request and deploy again. " +
                    "Keep the \"cherry picked from commit\" line in the commit message. ${hotfix.url}",
            )
        }
        if (releaseGit.run("status", "--porcelain", "--untracked-files=no").isNotEmpty() ||
            releaseGit.tryRun("cherry-pick", "--skip").exitCode != 0
        ) {
            throw GradleException("Copying hotfix $description failed:\n${cherryPick.output}\n${cherryPick.errors}")
        }
        println("Skipped hotfix $description, because $branch already has the same changes")
    }

    private fun commitVersion(git: Git, directory: File, version: ReleaseVersion, buildNumber: Int, message: String) {
        val versionFile = directory.resolve(platform.versionFile)
        versionFile.writeText(
            versionFile.readText()
                .replace(buildNumberRegex) { "${it.groupValues[1]}$buildNumber" }
                .replace(versionNameRegex) { "${it.groupValues[1]}$version" },
        )
        git.run("commit", "-m", message, "--", platform.versionFile)
    }

    private fun find(regex: Regex, versionFile: String): String = regex.find(versionFile)?.groupValues?.get(2)
        ?: throw GradleException("Found no ${platform.displayName} version in ${platform.versionFile}")

    private val buildNumberRegex = "(${Regex.escape(platform.buildNumberPrefix)})(\\d+)".toRegex()
    private val versionNameRegex = "(${Regex.escape(platform.versionNamePrefix)})([^;\\s]+)".toRegex()
}
