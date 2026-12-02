#!/usr/bin/env bash
set -euo pipefail

platform="$1"
version="$2"
shift 2
assets=("$@")

case "$platform" in
  android)
    tag_prefix="android-release"
    name_prefix="Android"
    store_badge='<a href="https://play.google.com/store/apps/details?id=com.vsevolodganin.clicktrack&utm_source=github.com">
    <img alt="Get it On Google Play" src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" width="300">
</a>'
    ;;
  ios)
    tag_prefix="ios-release"
    name_prefix="iOS"
    if [ -n "${IOS_APP_STORE_ID:-}" ]; then
      store_badge="<a href=\"https://apps.apple.com/app/id${IOS_APP_STORE_ID}\">
    <img alt=\"Download on the App Store\" src=\"https://tools.applemarketingtools.com/api/badges/download-on-the-app-store/black/en-us\" width=\"230\">
</a>"
    else
      store_badge=""
    fi
    ;;
  *)
    echo "Unknown platform: $platform" >&2
    exit 1
    ;;
esac

tag="$tag_prefix/v$version"
name="$name_prefix v$version"
target=$(git rev-parse HEAD)
releases_path="repos/$GITHUB_REPOSITORY/releases"
changes_start="<!-- changes:start -->"
changes_end="<!-- changes:end -->"

published_tags=$(gh api --paginate "$releases_path?per_page=100" \
  --jq ".[] | select(.draft | not) | select(.tag_name | startswith(\"$tag_prefix/\")) | .tag_name")
previous_tag=$(head -n 1 <<<"$published_tags")

changes=""
if [ -n "$previous_tag" ]; then
  changes=$(git log --no-merges --format='- %s' "$previous_tag..HEAD" | grep -vE '^- Bump ' || true)
fi
[ -n "$changes" ] || changes="- "

export GENERATED_CHANGES="$changes_start
$changes
$changes_end"

draft_ids=$(gh api --paginate "$releases_path?per_page=100" \
  --jq ".[] | select(.draft) | select(.tag_name | startswith(\"$tag_prefix/\")) | .id")
draft_id=$(head -n 1 <<<"$draft_ids")

if [ -n "$draft_id" ]; then
  body=$(gh api "$releases_path/$draft_id" --jq '.body // ""' | tr -d '\r')
  if grep -qxF "$changes_start" <<<"$body" && grep -qxF "$changes_end" <<<"$body"; then
    body=$(awk -v start="$changes_start" -v end="$changes_end" '
      $0 == start { print ENVIRON["GENERATED_CHANGES"]; skip = 1; next }
      $0 == end { skip = 0; next }
      !skip { print }
    ' <<<"$body")
  fi
  gh api -X PATCH "$releases_path/$draft_id" \
    -f tag_name="$tag" -f name="$name" -f target_commitish="$target" -f body="$body" >/dev/null
  for asset_id in $(gh api "$releases_path/$draft_id/assets" --jq '.[].id'); do
    gh api -X DELETE "$releases_path/assets/$asset_id"
  done
  echo "Updated draft release $name"
else
  body="## What's Changed
$GENERATED_CHANGES"
  [ -z "$store_badge" ] || body="$body

$store_badge"
  gh api -X POST "$releases_path" \
    -f tag_name="$tag" -f name="$name" -f target_commitish="$target" -f body="$body" -F draft=true >/dev/null
  echo "Created draft release $name"
fi

if [ "${#assets[@]}" -gt 0 ]; then
  gh release upload "$tag" "${assets[@]}" --clobber
fi
