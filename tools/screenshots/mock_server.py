#!/usr/bin/env python3
"""Local fake AT Protocol server for taking real Urara screenshots.

The server only listens on localhost. Launch the Android emulator and sign in
with:
    Server (PDS):  http://10.0.2.2:8765
    Handle:        urara.example.test
    App Password:  demo-app-password

Every visible handle, link, banner, and post uses the reserved `.test` TLD.
Images are served from this local server; no external network access is used.

Usage:
    URARA_MOCK_LOCALE=ja python3 tools/screenshots/mock_server.py
    URARA_MOCK_LOCALE=en python3 tools/screenshots/mock_server.py

The data timestamps are generated relative to startup, so relative times in the
UI read like "2m", "8m", and so on. Restart the server before captures if the
emulator has been running for a while.
"""

from __future__ import annotations

import json
import mimetypes
import os
import sys
from datetime import datetime, timedelta, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import parse_qs, urlparse

HOST = os.environ.get("URARA_MOCK_HOST", "0.0.0.0")
PORT = int(os.environ.get("URARA_MOCK_PORT", "8765"))
PUBLIC_BASE = os.environ.get("URARA_MOCK_PUBLIC_BASE", f"http://10.0.2.2:{PORT}")
LOCALE = os.environ.get("URARA_MOCK_LOCALE", "ja")
if LOCALE not in ("ja", "en"):
    raise SystemExit("URARA_MOCK_LOCALE must be ja or en")

MEDIA_DIR = Path(__file__).resolve().parent / "media"

NOW = datetime.now(timezone.utc)


def iso(minutes_ago: int) -> str:
    return (NOW - timedelta(minutes=minutes_ago)).isoformat(timespec="seconds").replace("+00:00", "Z")


def text(ja: str, en: str) -> str:
    return ja if LOCALE == "ja" else en


def media(name: str) -> str:
    return f"{PUBLIC_BASE}/media/{name}"


AUTHORS = {
    "urara": {
        "did": "did:plc:uraraexampletestdemo",
        "handle": "urara.example.test",
        "displayName": "Urara",
        "avatar": "avatar-urara.png",
        "banner": "banner-urara.jpg",
        "description": text(
            "穏やかに読める Bluesky クライアント。色や文字サイズ、Zen モードで自分好みに。",
            "A calm Bluesky client for Android. Tune colors, text size, and Zen mode to your liking.",
        ),
        "followersCount": 128,
        "followsCount": 1400,
        "postsCount": 342,
    },
    "aoi": {
        "did": "did:plc:aoiexampletestdemo",
        "handle": "aoi.example.test",
        "displayName": text("あおい", "Aoi"),
        "avatar": "avatar-aoi.png",
        "description": text("空と写真が好き。", "Skies and photos."),
        "followersCount": 342,
        "followsCount": 210,
        "postsCount": 86,
    },
    "ren": {
        "did": "did:plc:renexampletestdemo",
        "handle": "ren.example.test",
        "displayName": text("れん", "Ren"),
        "avatar": "avatar-ren.png",
        "description": text("静かなデザインの話をしています。", "Thinking about quiet design."),
        "followersCount": 198,
        "followsCount": 164,
        "postsCount": 57,
    },
    "mina": {
        "did": "did:plc:minaexampletestdemo",
        "handle": "mina.example.test",
        "displayName": text("みな", "Mina"),
        "avatar": "avatar-mina.png",
        "description": text("読みやすさと余白について。", "On readability and whitespace."),
        "followersCount": 421,
        "followsCount": 301,
        "postsCount": 112,
    },
    "kai": {
        "did": "did:plc:kaiexampletestdemo",
        "handle": "kai.example.test",
        "displayName": text("かい", "Kai"),
        "avatar": "avatar-kai.png",
        "description": text("Android と写真。", "Android and photography."),
        "followersCount": 265,
        "followsCount": 188,
        "postsCount": 73,
    },
    "sora": {
        "did": "did:plc:soraexampletestdemo",
        "handle": "sora.example.test",
        "displayName": text("そら", "Sora"),
        "avatar": "avatar-sora.png",
        "description": text("散歩と珈琲。", "Walks and coffee."),
        "followersCount": 151,
        "followsCount": 142,
        "postsCount": 39,
    },
}

FEEDS = [
    {
        "uri": "at://did:plc:feeds.example.test/app.bsky.feed.generator/discover",
        "cid": "bafyreidiscoverfeed0000000000000000000000000000000000000000",
        "did": "did:plc:feeds.example.test",
        "creator": {
            "did": "did:plc:feeds.example.test",
            "handle": "feeds.example.test",
            "displayName": "Urara Feeds",
            "avatar": media("avatar-urara.png"),
        },
        "displayName": text("おすすめ", "Discover"),
        "description": text("みんなのおすすめ投稿", "Suggested posts from the community"),
        "likeCount": 1240,
    },
    {
        "uri": "at://did:plc:feeds.example.test/app.bsky.feed.generator/art",
        "cid": "bafyreidartfeed000000000000000000000000000000000000000000",
        "did": "did:plc:feeds.example.test",
        "creator": {
            "did": "did:plc:feeds.example.test",
            "handle": "feeds.example.test",
            "displayName": "Urara Feeds",
            "avatar": media("avatar-urara.png"),
        },
        "displayName": text("アート", "Art"),
        "description": text("写真とアートのフィード", "Photography and art"),
        "likeCount": 860,
    },
]


def profile(key: str, full: bool = False) -> dict:
    author = AUTHORS[key]
    data = {
        "did": author["did"],
        "handle": author["handle"],
        "displayName": author["displayName"],
        "avatar": media(author["avatar"]),
    }
    if not full:
        return data
    return {
        **data,
        "banner": media(author["banner"]) if "banner" in author else None,
        "description": author.get("description"),
        "followersCount": author.get("followersCount", 0),
        "followsCount": author.get("followsCount", 0),
        "postsCount": author.get("postsCount", 0),
        "associated": {"chat": {"allowIncoming": "following"}},
        "viewer": {
            "following": None,
            "followedBy": None,
            "muted": False,
            "blocking": None,
        },
    }


PROFILE_BY_DID = {a["did"]: key for key, a in AUTHORS.items()}
PROFILE_BY_HANDLE = {a["handle"].lower(): key for key, a in AUTHORS.items()}


def find_author(actor: str) -> str | None:
    actor = actor.strip()
    if actor in PROFILE_BY_DID:
        return PROFILE_BY_DID[actor]
    return PROFILE_BY_HANDLE.get(actor.lower())


def facets_for(post_text: str, tokens: list[tuple[str, str, str]] | None = None) -> list[dict]:
    """Return facets for hashtags/links/mentions present in post_text.

    tokens is an optional list of (kind, display_token, value). When omitted,
    only #hashtag tokens are detected.
    """
    raw = post_text.encode("utf-8")
    facets: list[dict] = []

    def byte_offset(char_index: int) -> int:
        return len(post_text[:char_index].encode("utf-8"))

    if tokens is None:
        import re

        tokens = []
        for match in re.finditer(r"#[A-Za-z0-9_]+", post_text):
            tokens.append(("tag", match.group(0), match.group(0)[1:]))

    for kind, token, value in tokens:
        idx = post_text.find(token)
        if idx < 0:
            continue
        start = byte_offset(idx)
        end = byte_offset(idx + len(token))
        if kind == "tag":
            feature = {"$type": "app.bsky.richtext.facet#tag", "tag": value}
        elif kind == "link":
            feature = {"$type": "app.bsky.richtext.facet#link", "uri": value}
        elif kind == "mention":
            feature = {"$type": "app.bsky.richtext.facet#mention", "did": value}
        else:
            continue
        facets.append(
            {
                "index": {"byteStart": start, "byteEnd": end},
                "features": [feature],
            }
        )
    return facets


def images_embed(paths: list[tuple[str, str]]) -> dict:
    return {
        "$type": "app.bsky.embed.images#view",
        "images": [
            {
                "thumb": media(path),
                "fullsize": media(path),
                "alt": alt,
            }
            for path, alt in paths
        ],
    }


# Static post definitions keyed by short name. Timestamps/counts are filled in at startup.
POST_TEXT = {
    "p1": text(
        "自分好みの色と文字サイズで、落ち着いて読めるタイムラインを。今日もゆっくり眺めます。 #Urara",
        "A calm timeline with colors and text size that feel like yours. Taking it slow today. #Urara",
    ),
    "p2": text(
        "今朝の空と、散歩で見つけた色たち。画像はグリッドでも横スクロールでも見られます。",
        "Morning sky and colors from a walk. Images can be shown as a grid or a horizontal scroll.",
    ),
    "p3": text(
        "この考え方、とても好きです。",
        "I really like this way of thinking.",
    ),
    "quote_target": text(
        "静かな UI は、余白から生まれる。",
        "A quiet UI starts with space.",
    ),
    "p4": text(
        "新しい記事を書きました。静かに読めるデザインについて。",
        "Wrote a new piece about designing for calm reading.",
    ),
    "p5": text(
        "余白と文字サイズを少し変えるだけで、読む心地よさが随分変わる。",
        "A small change to spacing and type size makes reading feel so much better.",
    ),
    "p6": text(
        "Zen モードで数字を隠すと、タイムラインがぐっと静かになります。",
        "Hiding counts with Zen mode makes the timeline feel much quieter.",
    ),
    "own1": text(
        "Urara 0.1.3 を公開しました。投稿の編集や Standard.site、外部メディアの再生を改善しています。",
        "Urara 0.1.3 is out with post editing, Standard.site, and smoother external media playback.",
    ),
    "own2": text(
        "色や文字サイズは設定からいつでも変更できます。自分に合う読み心地を見つけてください。",
        "Colors and text size can be changed anytime in Settings. Find the reading experience that fits you.",
    ),
}


def build_posts() -> tuple[dict[str, dict], list[dict], list[dict]]:
    """Return (posts_by_uri, timeline_feed)."""
    by_key: dict[str, dict] = {}

    def make_post(
        key: str,
        author_key: str,
        minutes_ago: int,
        *,
        images: list[tuple[str, str]] | None = None,
        external: dict | None = None,
        quote: str | None = None,
        counts: tuple[int, int, int] = (0, 0, 0),
        rkey: str | None = None,
        facets: list[dict] | None = None,
    ) -> dict:
        author = AUTHORS[author_key]
        uri = f"at://{author['did']}/app.bsky.feed.post/{rkey or key}"
        cid = f"bafyreifake{key}{minutes_ago:04d}"
        post_text = POST_TEXT[key]
        embed = None
        if images:
            embed = images_embed(images)
        elif external:
            embed = {"$type": "app.bsky.embed.external#view", "external": external}
        elif quote:
            target = by_key[quote]
            target_record = target["record"]
            embed = {
                "$type": "app.bsky.embed.record#view",
                "record": {
                    "$type": "app.bsky.embed.record#viewRecord",
                    "uri": target["uri"],
                    "cid": target["cid"],
                    "author": target["author"],
                    "value": target_record,
                    "embeds": [target["embed"]] if target.get("embed") else [],
                    "indexedAt": target["indexedAt"],
                },
            }
        record = {
            "$type": "app.bsky.feed.post",
            "text": post_text,
            "createdAt": iso(minutes_ago),
            "langs": [LOCALE],
        }
        post_facets = facets_for(post_text) if facets is None else facets
        if post_facets:
            record["facets"] = post_facets
        post = {
            "uri": uri,
            "cid": cid,
            "author": profile(author_key),
            "record": record,
            "indexedAt": iso(minutes_ago),
            "replyCount": counts[0],
            "repostCount": counts[1],
            "likeCount": counts[2],
        }
        if embed:
            post["embed"] = embed
        posts[uri] = post
        by_key[key] = post
        return post

    posts: dict[str, dict] = {}

    # A standalone post used as the quote target.
    make_post(
        "quote_target",
        "mina",
        26,
        images=[("photo-dawn.jpg", text("朝焼けの空", "Dawn sky"))],
        counts=(1, 3, 19),
        rkey="quote-target",
    )

    external = {
        "uri": "https://journal.example.test/quiet-interface",
        "title": text("静かなインターフェースの作り方", "Designing a quiet interface"),
        "description": text(
            "余白と文字サイズから考える、落ち着いて読める画面のヒント。",
            "Notes on spacing and type size for screens that are easy to read.",
        ),
        "thumb": media("link-thumb.jpg"),
    }

    p1 = make_post(
        "p1",
        "urara",
        2,
        images=[
            ("photo-sky.jpg", text("青い空と白い雲", "Blue sky and white clouds")),
            ("photo-hills.jpg", text("夕暮れの丘", "Hills at dusk")),
        ],
        counts=(4, 12, 38),
    )
    p2 = make_post(
        "p2",
        "aoi",
        8,
        images=[
            ("photo-sea.jpg", text("夕日の海", "Sea at sunset")),
            ("photo-garden.jpg", text("緑の庭", "Green garden")),
            ("photo-dawn.jpg", text("夜明けの空", "Sky at dawn")),
            ("photo-night.jpg", text("星の見える夜", "Starry night")),
        ],
        counts=(6, 18, 64),
    )
    p3 = make_post(
        "p3",
        "ren",
        15,
        quote="quote_target",
        counts=(2, 9, 27),
    )
    p4 = make_post(
        "p4",
        "mina",
        24,
        external=external,
        counts=(3, 14, 41),
    )
    p5 = make_post(
        "p5",
        "kai",
        33,
        counts=(5, 8, 22),
    )
    p6 = make_post(
        "p6",
        "sora",
        41,
        counts=(0, 4, 16),
    )

    email_post = make_post(
        "own1",
        "urara",
        58,
        images=[("photo-sky.jpg", text("青い空と白い雲", "Blue sky and white clouds"))],
        counts=(7, 16, 52),
        rkey="own1",
    )
    own2 = make_post(
        "own2",
        "urara",
        127,
        counts=(2, 6, 21),
        rkey="own2",
    )

    timeline = [
        {"post": p1},
        {"post": p2},
        {"post": p3},
        {"post": p4},
        {"post": p5},
        {
            "post": p6,
            "reason": {
                "$type": "app.bsky.feed.defs#reasonRepost",
                "by": profile("aoi"),
                "indexedAt": iso(44),
            },
        },
    ]
    return posts, timeline, [p1, email_post, own2]


POSTS, TIMELINE, PROFILE_FEED = build_posts()
PROFILE_POSTS_BY_AUTHOR = {"urara": PROFILE_FEED}


def build_notifications() -> list[dict]:
    p1_uri = f"at://{AUTHORS['urara']['did']}/app.bsky.feed.post/p1"
    p3_uri = f"at://{AUTHORS['ren']['did']}/app.bsky.feed.post/p3"

    def notification(
        key: str,
        author_key: str,
        reason: str,
        minutes_ago: int,
        *,
        record_text: str | None = None,
        reason_subject: str | None = None,
        is_read: bool = True,
    ) -> dict:
        if reason in ("reply", "mention", "quote"):
            record_type = "app.bsky.feed.post"
        elif reason == "follow":
            record_type = "app.bsky.graph.follow"
        else:
            record_type = f"app.bsky.feed.{reason}"
        record: dict = {"$type": record_type, "createdAt": iso(minutes_ago)}
        if record_text is not None:
            record["text"] = record_text
        return {
            "uri": f"at://{AUTHORS[author_key]['did']}/app.bsky.feed.{reason}/{key}",
            "cid": f"bafyreinotif{key}",
            "author": profile(author_key),
            "reason": reason,
            "reasonSubject": reason_subject,
            "record": record,
            "isRead": is_read,
            "indexedAt": iso(minutes_ago),
        }

    return [
        notification(
            "reply-1",
            "mina",
            "reply",
            3,
            record_text=text(
                "本当にそう思います。余白は大切です。",
                "I completely agree. Whitespace matters.",
            ),
            is_read=False,
        ),
        notification(
            "like-1",
            "aoi",
            "like",
            8,
            reason_subject=p1_uri,
            is_read=False,
        ),
        notification(
            "like-2",
            "kai",
            "like",
            9,
            reason_subject=p1_uri,
            is_read=True,
        ),
        notification(
            "like-3",
            "sora",
            "like",
            10,
            reason_subject=p1_uri,
            is_read=True,
        ),
        notification("follow-1", "sora", "follow", 16),
        notification(
            "mention-1",
            "kai",
            "mention",
            24,
            record_text=text(
                "余白と文字サイズを少し変えるだけで、読む心地よさが随分変わる。",
                "A small change to spacing and type size makes reading feel so much better.",
            ),
            reason_subject=p3_uri,
        ),
        notification(
            "quote-1",
            "ren",
            "quote",
            40,
            record_text=text(
                "国際化と余白の話、とても読みやすかったです。",
                "Loved the piece on i18n and whitespace.",
            ),
            reason_subject=p1_uri,
        ),
    ]


NOTIFICATIONS = build_notifications()


def get_post(uri: str) -> dict | None:
    return POSTS.get(uri)


def post_view(uri: str) -> dict | None:
    return get_post(uri)


def preferences() -> dict:
    return {
        "preferences": [
            {
                "$type": "app.bsky.actor.defs#savedFeedsPrefV2",
                "items": [
                    {
                        "id": "demo-feed-discover",
                        "type": "feed",
                        "value": FEEDS[0]["uri"],
                        "pinned": True,
                    },
                    {
                        "id": "demo-feed-art",
                        "type": "feed",
                        "value": FEEDS[1]["uri"],
                        "pinned": True,
                    },
                ],
            },
            {"$type": "app.bsky.actor.defs#hiddenPostsPref", "items": []},
            {"$type": "app.bsky.actor.defs#mutedWordsPref", "items": []},
            {"$type": "app.bsky.actor.defs#labelersPref", "labelers": []},
        ]
    }


def filter_author_feed(actor: str, filter_name: str | None) -> list[dict]:
    key = find_author(actor) or "urara"
    posts = PROFILE_POSTS_BY_AUTHOR.get(key, [])
    if filter_name == "posts_with_media":
        posts = [p for p in posts if p.get("embed")]
    elif filter_name == "posts_no_replies":
        posts = list(posts)
    return [{"post": p} for p in posts]


class Handler(BaseHTTPRequestHandler):
    server_version = "UraraMockAtProto/1.0"

    def log_message(self, fmt: str, *args) -> None:
        sys.stderr.write("%s %s\n" % (self.log_date_time_string(), fmt % args))

    def _send_json(self, payload: dict, status: int = 200) -> None:
        data = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def _send_empty_ok(self) -> None:
        self.send_response(200)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", "2")
        self.end_headers()
        self.wfile.write(b"{}")

    def _serve_media(self, name: str) -> None:
        safe = Path(name).name
        path = MEDIA_DIR / safe
        if not path.is_file():
            self.send_error(404)
            return
        data = path.read_bytes()
        mime = mimetypes.guess_type(path.name)[0] or "application/octet-stream"
        self.send_response(200)
        self.send_header("Content-Type", mime)
        self.send_header("Content-Length", str(len(data)))
        self.send_header("Cache-Control", "public, max-age=3600")
        self.end_headers()
        self.wfile.write(data)

    def do_OPTIONS(self) -> None:  # noqa: N802
        self.send_response(204)
        self.end_headers()

    def do_GET(self) -> None:  # noqa: N802
        parsed = urlparse(self.path)
        query = parse_qs(parsed.query)
        if parsed.path.startswith("/media/"):
            self._serve_media(parsed.path[len("/media/") :])
            return
        if not parsed.path.startswith("/xrpc/"):
            self.send_error(404)
            return
        self._handle_xrpc(parsed.path[len("/xrpc/") :], query)

    def do_POST(self) -> None:  # noqa: N802
        parsed = urlparse(self.path)
        length = int(self.headers.get("Content-Length", "0") or "0")
        if length:
            self.rfile.read(length)
        if not parsed.path.startswith("/xrpc/"):
            self.send_error(404)
            return
        self._handle_xrpc(parsed.path[len("/xrpc/") :], parse_qs(parsed.query))

    def _handle_xrpc(self, method: str, query: dict[str, list[str]]) -> None:
        def q(name: str, default: str = "") -> str:
            values = query.get(name)
            return values[0] if values else default

        if method == "com.atproto.server.createSession":
            self._send_json(
                {
                    "did": AUTHORS["urara"]["did"],
                    "handle": AUTHORS["urara"]["handle"],
                    "accessJwt": "demo-access-jwt",
                    "refreshJwt": "demo-refresh-jwt",
                }
            )
            return

        if method == "com.atproto.server.refreshSession":
            self._send_json(
                {
                    "did": AUTHORS["urara"]["did"],
                    "handle": AUTHORS["urara"]["handle"],
                    "accessJwt": "demo-access-jwt",
                    "refreshJwt": "demo-refresh-jwt",
                }
            )
            return

        if method == "com.atproto.server.getSession":
            self._send_json(
                {
                    "did": AUTHORS["urara"]["did"],
                    "handle": AUTHORS["urara"]["handle"],
                    "email": "urara@example.test",
                    "emailConfirmed": True,
                    "emailAuthFactor": False,
                }
            )
            return

        if method == "app.bsky.actor.getProfile":
            key = find_author(q("actor")) or "urara"
            self._send_json(profile(key, full=True))
            return

        if method == "app.bsky.actor.getPreferences":
            self._send_json(preferences())
            return

        if method == "app.bsky.actor.putPreferences":
            self._send_empty_ok()
            return

        if method == "app.bsky.feed.getTimeline":
            self._send_json({"feed": TIMELINE})
            return

        if method == "app.bsky.feed.getFeed":
            feed_uri = q("feed")
            if feed_uri == FEEDS[1]["uri"]:
                posts = [p for p in [POSTS.get("p2"), POSTS.get("p3")] if p]
                self._send_json({"feed": [{"post": p} for p in posts]})
            else:
                self._send_json({"feed": TIMELINE})
            return

        if method == "app.bsky.feed.getAuthorFeed":
            self._send_json({"feed": filter_author_feed(q("actor"), q("filter"))})
            return

        if method == "app.bsky.feed.getFeedGenerators":
            requested = query.get("feeds", [])
            feeds = [f for f in FEEDS if f["uri"] in requested] or FEEDS
            self._send_json({"feeds": feeds})
            return

        if method == "app.bsky.unspecced.getPopularFeedGenerators":
            self._send_json({"feeds": FEEDS})
            return

        if method == "app.bsky.feed.getPostThread":
            uri = q("uri")
            post = post_view(uri)
            if not post:
                self._send_json({"error": "NotFound", "message": "Post not found"}, status=404)
                return
            replies = []
            if uri == POSTS["at://did:plc:uraraexampletestdemo/app.bsky.feed.post/p1"]["uri"]:
                reply_post = {
                    **POSTS["at://did:plc:minaexampletestdemo/app.bsky.feed.post/quote-target"],
                    "record": {
                        **POSTS["at://did:plc:minaexampletestdemo/app.bsky.feed.post/quote-target"]["record"],
                        "text": text("本当にそう思います。余白は大切です。", "I completely agree. Whitespace matters."),
                    },
                    "uri": "at://did:plc:minaexampletestdemo/app.bsky.feed.post/reply-1",
                    "replyCount": 0,
                    "repostCount": 0,
                    "likeCount": 3,
                }
                replies = [
                    {
                        "$type": "app.bsky.feed.defs#threadViewPost",
                        "post": reply_post,
                    }
                ]
            self._send_json(
                {
                    "thread": {
                        "$type": "app.bsky.feed.defs#threadViewPost",
                        "post": post,
                        "replies": replies,
                    }
                }
            )
            return

        if method == "app.bsky.feed.searchPosts":
            self._send_json({"posts": []})
            return

        if method == "app.bsky.actor.searchActors":
            self._send_json({"actors": []})
            return

        if method == "app.bsky.actor.searchActorsTypeahead":
            query_text = q("q").lstrip("@").lower()
            actors = [
                profile(key)
                for key, author in AUTHORS.items()
                if not query_text or query_text in author["handle"].lower() or query_text in (author["displayName"] or "").lower()
            ]
            self._send_json({"actors": actors[:6]})
            return

        if method == "com.atproto.identity.resolveHandle":
            key = find_author(q("handle"))
            if not key:
                self._send_json({"error": "InvalidRequest", "message": "Unable to resolve handle"}, status=400)
                return
            self._send_json({"did": AUTHORS[key]["did"]})
            return

        if method == "app.bsky.notification.listNotifications":
            reasons = query.get("reasons")
            items = NOTIFICATIONS
            if reasons:
                wanted = set(reasons)
                items = [n for n in items if n["reason"] in wanted]
            self._send_json({"notifications": items})
            return

        if method == "app.bsky.notification.getUnreadCount":
            self._send_json({"count": sum(1 for n in NOTIFICATIONS if not n["isRead"])})
            return

        if method in (
            "app.bsky.notification.updateSeen",
            "app.bsky.notification.putPreferencesV2",
        ):
            self._send_empty_ok()
            return

        if method == "app.bsky.notification.getPreferences":
            self._send_json({"preferences": {}})
            return

        if method in (
            "app.bsky.graph.getMutes",
            "app.bsky.graph.getBlocks",
        ):
            key = "mutes" if method.endswith("getMutes") else "blocks"
            self._send_json({key: []})
            return

        if method == "app.bsky.graph.getLists":
            self._send_json({"lists": []})
            return

        if method == "app.bsky.graph.getListsWithMembership":
            self._send_json({"listsWithMembership": []})
            return

        if method == "app.bsky.graph.getList":
            self._send_json({"items": []})
            return

        if method == "app.bsky.graph.getFollowers":
            self._send_json({"followers": []})
            return

        if method == "app.bsky.graph.getFollows":
            self._send_json({"follows": []})
            return

        if method == "app.bsky.graph.getActorStarterPacks":
            self._send_json({"starterPacks": []})
            return

        if method == "app.bsky.feed.getActorFeeds":
            self._send_json({"feeds": []})
            return

        if method == "app.bsky.feed.getLikes":
            self._send_json({"likes": []})
            return

        if method == "app.bsky.feed.getRepostedBy":
            self._send_json({"repostedBy": []})
            return

        if method == "app.bsky.feed.getQuotes":
            self._send_json({"posts": []})
            return

        if method == "app.bsky.feed.getPosts":
            self._send_json({"posts": []})
            return

        if method == "app.bsky.feed.getPostVersions":
            self._send_json({"versions": []})
            return

        if method == "app.bsky.bookmark.getBookmarks":
            self._send_json({"bookmarks": []})
            return

        if method in (
            "app.bsky.bookmark.createBookmark",
            "app.bsky.bookmark.deleteBookmark",
            "app.bsky.graph.muteActor",
            "app.bsky.graph.unmuteActor",
            "app.bsky.graph.muteThread",
            "app.bsky.graph.unmuteThread",
            "app.bsky.feed.sendInteractions",
        ):
            self._send_empty_ok()
            return

        if method == "chat.bsky.convo.listConvos":
            self._send_json({"convos": []})
            return

        if method == "chat.bsky.convo.getMessages":
            self._send_json({"messages": []})
            return

        if method in (
            "chat.bsky.convo.getConvo",
            "chat.bsky.convo.getConvoForMembers",
        ):
            self._send_json({"error": "NotFound", "message": "Convo not found"}, status=404)
            return

        if method in (
            "chat.bsky.convo.updateRead",
            "chat.bsky.convo.acceptConvo",
            "chat.bsky.convo.muteConvo",
            "chat.bsky.convo.unmuteConvo",
            "chat.bsky.convo.leaveConvo",
            "chat.bsky.convo.sendMessage",
        ):
            self._send_empty_ok()
            return

        if method == "app.bsky.labeler.getServices":
            self._send_json({"views": []})
            return

        if method == "com.atproto.repo.getRecord":
            self._send_json({"error": "RecordNotFound", "message": "Could not locate record"}, status=404)
            return

        if method == "com.atproto.repo.listRecords":
            self._send_json({"records": []})
            return

        if method in (
            "com.atproto.repo.createRecord",
            "com.atproto.repo.putRecord",
            "com.atproto.repo.deleteRecord",
            "com.atproto.moderation.createReport",
        ):
            self._send_json({"uri": "at://did:plc:uraraexampletestdemo/app.bsky.feed.post/demo", "cid": "bafyreidemo"})
            return

        if method in (
            "com.atproto.server.listAppPasswords",
        ):
            self._send_json({"passwords": []})
            return

        if method == "com.atproto.server.createAppPassword":
            self._send_json({"name": "demo", "password": "demo-password", "createdAt": iso(0)})
            return

        if method in (
            "com.atproto.server.revokeAppPassword",
            "com.atproto.server.updateEmail",
        ):
            self._send_empty_ok()
            return

        sys.stderr.write(f"UNHANDLED {method} {query}\n")
        self._send_json({})


def main() -> None:
    server = ThreadingHTTPServer((HOST, PORT), Handler)
    print(f"Urara mock AT Protocol server listening on http://{HOST}:{PORT} (locale={LOCALE})")
    print(f"Emulator PDS URL: {PUBLIC_BASE}")
    print("Handle: urara.example.test / App password: demo-app-password")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()


if __name__ == "__main__":
    main()
