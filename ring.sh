#!/bin/sh
# Usage: ./ring.sh "message" [url]   — rings Ibrahim's phone via the Claude Caller app
MSG="${1:-Claude needs you}"; URL="${2:-https://claude.ai}"; REPO="${REPO:?set REPO=owner/claude-caller}"
SHA=$(gh api "repos/$REPO/contents/call.json" --jq .sha)
BODY=$(printf '{"id":"%s","message":"%s","url":"%s"}' "$(date +%s)" "$MSG" "$URL" | base64 -w0)
gh api -X PUT "repos/$REPO/contents/call.json" -f message="ring" -f content="$BODY" -f sha="$SHA" --jq .commit.sha
