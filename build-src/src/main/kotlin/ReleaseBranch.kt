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
    private class Build(val number: Int, val versionName: String)

    private class Hotfix(val number: Int, val title: String, val url: String, val commit: String)

    private val gitHub = GitHubApi(repository, token)
    private val mainGit = Git(gitDir)
    private val releaseGit = Git(releaseDir)

    fun prepare(enteredVersion: String, baseBranch: String, includeFeatures: Boolean): PreparedRelease {
        val main = mainGit.run("rev-parse", "HEAD")
        val base = if (baseBranch == mainBranch) main else remoteBranch(baseBranch) ?: tag(baseBranch)
            ?: throw GradleException("There is no $baseBranch branch or tag to base the release on")
        val latestBuild = latestBuild(main)
        val storedVersion = if (baseBranch == mainBranch) latestBuild.versionName else build(base)?.versionName.orEmpty()
        val version = ReleaseVersion.parse(enteredVersion.ifEmpty { storedVersion })
        if (version in ReleaseDraft.publishedVersions(platform, gitHub.releases())) {
            throw GradleException("${platform.displayName} $version is already published on GitHub. Enter a higher version.")
        }

        val branch = "${platform.tagPrefix}/v$version"
        val existingBranch = remoteBranch(branch)
        val buildNumber = latestBuild.number + 1

        mainGit.run("worktree", "add", "--no-track", "-B", branch, releaseDir.path, existingBranch ?: base)
        println(if (existingBranch == null) "Created $branch from $baseBranch" else "Found $branch, so the base branch isn't used")
        val fixHint = if (existingBranch == null) "Create $branch from $baseBranch and push it. " else ""
        if (includeFeatures) mergeMain(branch, main, fixHint) else copyHotfixes(branch, main, fixHint)
        setVersion(version, buildNumber)

        return PreparedRelease(branch, version, buildNumber, releaseGit.run("rev-parse", "HEAD"))
    }

    private fun remoteBranch(name: String): String? = existingRef("refs/remotes/origin/$name")

    private fun tag(name: String): String? = existingRef("refs/tags/$name")

    private fun existingRef(ref: String): String? =
        ref.takeIf { mainGit.tryRun("rev-parse", "--verify", "--quiet", it).exitCode == 0 }

    private fun build(ref: String): Build? {
        val versionFile = mainGit.tryRun("show", "$ref:${platform.versionFile}").output
        val number = buildNumberRegex.find(versionFile)?.groupValues?.get(2) ?: return null
        val versionName = versionNameRegex.find(versionFile)?.groupValues?.get(2) ?: return null
        return Build(number.toInt(), versionName)
    }

    private fun latestBuild(main: String): Build {
        val releaseRefs = mainGit
            .run("for-each-ref", "--format=%(refname)", "refs/remotes/origin/${platform.tagPrefix}/", "refs/tags/${platform.tagPrefix}/")
            .lines()
            .filter { it.isNotBlank() }
        return (listOf(main) + releaseRefs)
            .mapNotNull(::build)
            .maxByOrNull { it.number }
            ?: throw GradleException("Found no ${platform.displayName} version in ${platform.versionFile}")
    }

    private fun mergeMain(branch: String, main: String, fixHint: String) {
        if (releaseGit.isAncestor(main, "HEAD")) {
            println("$branch already has everything from $mainBranch")
            return
        }

        val message = "Merge $mainBranch into $branch"
        if (hasOnlyChangesFromMain(main)) {
            releaseGit.run("merge", "--no-ff", "--no-commit", "-s", "ours", main)
            releaseGit.run("read-tree", "--reset", "-u", main)
            releaseGit.run("commit", "-m", message)
        } else {
            keepVersionOnMerge()
            val merge = releaseGit.tryRun("merge", "--no-ff", "-m", message, main)
            if (merge.exitCode != 0) {
                val files = releaseGit.conflictingFiles()
                if (files.isEmpty()) throw GradleException("Merging $mainBranch failed:\n${merge.output}\n${merge.errors}")
                throw GradleException(
                    "$mainBranch doesn't merge into $branch because of conflicts in ${files.joinToString()}. " +
                        "${fixHint}Merge $mainBranch into $branch by hand, push the merge commit and deploy again.",
                )
            }
        }
        println("Merged $mainBranch into $branch")
    }

    private fun hasOnlyChangesFromMain(main: String): Boolean = releaseGit.commits("--no-merges", "$main..HEAD")
        .filterNot { it.subject.startsWith(bumpSubject) }
        .all { commit -> commit.copiedFrom.isNotEmpty() && commit.copiedFrom.all { releaseGit.isAncestor(it, main) } }

    private fun copyHotfixes(branch: String, main: String, fixHint: String) {
        val copiedCommits = releaseGit.copiedCommits("HEAD")
        val hotfixes = hotfixes().associateBy { it.commit }
        val missingHotfixes = releaseGit.run("rev-list", "--reverse", "--topo-order", "HEAD..$main").lines()
            .filterNot { it in copiedCommits }
            .mapNotNull { hotfixes[it] }

        keepVersionOnMerge()
        missingHotfixes.forEach { copyHotfix(it, branch, fixHint) }
        if (missingHotfixes.isEmpty()) println("$branch already has every hotfix from $mainBranch")
    }

    private fun hotfixes(): List<Hotfix> = gitHub.closedPullRequests()
        .filter { it["merged_at"] != null }
        .filter { pullRequest ->
            val labels = (pullRequest["labels"] as List<*>).map { (it as Map<*, *>)["name"] as String }
            val onlyLabels = labels.intersect(ReleasePlatform.values().map { it.onlyLabel }.toSet())
            HOTFIX_LABEL in labels && (onlyLabels.isEmpty() || platform.onlyLabel in onlyLabels)
        }
        .map {
            Hotfix(
                number = (it["number"] as Number).toInt(),
                title = it["title"] as String,
                url = it["html_url"] as String,
                commit = it["merge_commit_sha"] as String,
            )
        }

    private fun copyHotfix(hotfix: Hotfix, branch: String, fixHint: String) {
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
                    "${fixHint}Run `git cherry-pick -x ${hotfix.commit}` on top of $branch, resolve the conflicts, " +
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

    private fun keepVersionOnMerge() {
        val versionFile = releaseDir.resolve(platform.versionFile).readText()
        val replacements = listOf(buildNumberRegex, versionNameRegex).joinToString(" ") { regex ->
            val (prefix, value) = regex.find(versionFile)?.destructured
                ?: throw GradleException("Found no ${platform.displayName} version in ${platform.versionFile}")
            "s/(\\Q$prefix\\E)[^;\\s]+/\${1}$value/;"
        }
        releaseGit.run("config", "merge.$MERGE_DRIVER.driver", "perl -pi -e '$replacements' %O %A %B && git merge-file %A %O %B")
        val attributes = File(mainGit.run("rev-parse", "--path-format=absolute", "--git-common-dir"), "info/attributes")
        attributes.parentFile.mkdirs()
        attributes.writeText("${platform.versionFile} merge=$MERGE_DRIVER\n")
    }

    private fun setVersion(version: ReleaseVersion, buildNumber: Int) {
        val versionFile = releaseDir.resolve(platform.versionFile)
        versionFile.writeText(
            versionFile.readText()
                .replace(buildNumberRegex) { "${it.groupValues[1]}$buildNumber" }
                .replace(versionNameRegex) { "${it.groupValues[1]}$version" },
        )
        releaseGit.run("commit", "-m", "$bumpSubject $version ($buildNumber)", "--", platform.versionFile)
    }

    private val bumpSubject = "Bump ${platform.displayName} app version to"
    private val buildNumberRegex = "(${Regex.escape(platform.buildNumberPrefix)})(\\d+)".toRegex()
    private val versionNameRegex = "(${Regex.escape(platform.versionNamePrefix)})([^;\\s]+)".toRegex()

    private companion object {
        const val HOTFIX_LABEL = "hotfix"
        const val MERGE_DRIVER = "app-version"
    }
}
