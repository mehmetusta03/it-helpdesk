# Release Steps for v1.0.1

**State on 29 December 2026:** the tag `v1.0.0` was pushed on commit `cf15c6e`. CI failed on that commit, its Docker image cannot be built, and pull requests 6 to 10 are not in it. It should not be submitted.

A pushed tag is not moved, so the release below is `v1.0.1`. Create it when the checks in step 1 are done (KAN-52).

## 1. Before the tag

- [ ] Every pull request for the release is reviewed by another member and merged.
- [ ] CI Pipeline and Security Scan are green on the last commit of `main`.
- [ ] The version in `pom.xml` is `1.0.1` instead of `0.1.0-SNAPSHOT`, changed through a pull request.
- [ ] Cards that are not finished stay open, and the final report lists them.
- [ ] The independent setup test was done with this version, or the gap is stated.
- [ ] A database backup and the way back to the previous version are ready. See the [deployment guide](../deployment.md).

## 2. Create the tag

The person who does the release runs:

```bash
git checkout main
git pull --ff-only
git log -1 --format='%H %s'      # must be the commit with the green CI run
mvn -B clean verify
git tag -a v1.0.1 -m "IT Help Desk v1.0.1"
git push origin v1.0.1
```

A pushed tag is not moved. If something is wrong, fix it on `main` and tag the next version.

## 3. Publish the release

On GitHub, create a release from the tag. Add the application JAR from that CI run; CI keeps the file for only 14 days. The release text needs the completed cards, a link to the CI run, the known limitations and the database migration version.

## 4. Record it

| Field | Value |
|---|---|
| Tag | |
| Full commit hash | |
| CI run | |
| Security scan run | |
| Released by and date | |
| Known limitations | |

Copy the tag and the hash into the [evidence index](evidence-index.md), then build the submission package from the tag:

```bash
git archive --format=zip --prefix=it-helpdesk-v1.0.1/ -o it-helpdesk-v1.0.1.zip v1.0.1
```
