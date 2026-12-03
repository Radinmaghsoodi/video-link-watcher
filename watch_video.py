import re
import time
from datetime import datetime

import arabic_reshaper
from bidi.algorithm import get_display
from rich.console import Console
from rich.panel import Panel
from rich.rule import Rule
from playwright.sync_api import sync_playwright

console = Console()
seen = set()

AUTHOR_FA = get_display(arabic_reshaper.reshape("RADIN"))
AUTHOR = f"Radin ({AUTHOR_FA})"

EXT = re.compile(r"\.(mp4|webm|mkv|mov|m3u8|mpd)(\?|$)", re.I)

JS = """
() => {
  const urls = [];
  document.querySelectorAll('video').forEach(v => {
    if (!v.paused && !v.ended && (v.currentSrc || v.src)) urls.push(v.currentSrc || v.src);
  });
  return urls;
}
"""


def kind_of(url, ctype=""):
    u = url.lower()
    if ".m3u8" in u or "mpegurl" in ctype:
        return "HLS stream (use yt-dlp)", "yellow"
    if ".mpd" in u or "dash+xml" in ctype:
        return "DASH stream (use yt-dlp)", "yellow"
    if url.startswith("blob:"):
        return "BLOB (not directly downloadable)", "red"
    return "Direct link", "green"


def human_size(n):
    try:
        n = float(n)
    except (TypeError, ValueError):
        return "Unknown"
    for unit in ("B", "KB", "MB", "GB"):
        if n < 1024:
            return f"{n:.1f} {unit}"
        n /= 1024
    return f"{n:.1f} TB"


def save_to_file(index, url, label, size, page_url):
    now = datetime.now().strftime("%H:%M:%S")
    with open("links.txt", "a", encoding="utf-8") as f:
        f.write("=" * 70 + "\n")
        f.write(f" VIDEO #{index}   |   {label}   |   {human_size(size)}   |   {now}\n")
        f.write("=" * 70 + "\n")
        f.write(f"Page: {page_url}\n\n")
        f.write(url + "\n\n\n")


def report(url, source, page_url, ctype="", size=None):
    if url in seen:
        return
    seen.add(url)
    index = len(seen)
    label, color = kind_of(url, ctype)

    info = (
        f"[bold]Type  :[/bold] [{color}]{label}[/{color}]\n"
        f"[bold]Source:[/bold] {source}\n"
        f"[bold]Size  :[/bold] {human_size(size)}\n"
        f"[bold]Page  :[/bold] {page_url[:70]}"
    )
    console.print(Panel(info, title=f"VIDEO FOUND #{index}",
                        border_style=color, expand=False))
    console.print("[bold cyan]Link:[/bold cyan]")
    console.print(url, soft_wrap=True, markup=False, highlight=False)
    console.print(Rule(style="dim"))

    save_to_file(index, url, label, size, page_url)


def attach(page):
    def on_response(resp):
        try:
            ctype = resp.headers.get("content-type", "").lower()
            url = resp.url
            if ("video/" in ctype or "mpegurl" in ctype
                    or "dash+xml" in ctype or EXT.search(url)):
                cr = resp.headers.get("content-range", "")
                size = cr.split("/")[-1] if "/" in cr else resp.headers.get("content-length")
                report(url, "Network request", page.url, ctype, size)
        except Exception:
            pass

    page.on("response", on_response)


def poll_video_tags(browser):
    for ctx in browser.contexts:
        for page in ctx.pages:
            for frame in page.frames:
                try:
                    for src in frame.evaluate(JS):
                        report(src, "<video> tag", page.url)
                except Exception:
                    pass


def main():
    console.print(Panel.fit(
        "[bold]VIDEO LINK WATCHER[/bold]\n"
        f"Author: [bold magenta]{AUTHOR}[/bold magenta]\n\n"
        "Play a video in Chrome...\n"
        "[dim]Exit: Ctrl+C[/dim]",
        border_style="cyan"))

    with open("links.txt", "a", encoding="utf-8") as f:
        f.write("\n" + "#" * 70 + "\n")
        f.write(f"# Session: {datetime.now():%Y-%m-%d %H:%M:%S}\n")
        f.write(f"# Author : {AUTHOR}\n")
        f.write("#" * 70 + "\n\n")

    with sync_playwright() as p:
        try:
            browser = p.chromium.connect_over_cdp("http://localhost:9222")
        except Exception:
            console.print("[red]Could not connect to Chrome. Start it with --remote-debugging-port=9222[/red]")
            return

        for ctx in browser.contexts:
            for page in ctx.pages:
                attach(page)
            ctx.on("page", attach)

        try:
            while True:
                poll_video_tags(browser)
                pages = [pg for c in browser.contexts for pg in c.pages]
                try:
                    if pages:
                        pages[0].wait_for_timeout(1500)
                    else:
                        time.sleep(1.5)
                except Exception:
                    time.sleep(1.5)
        except KeyboardInterrupt:
            console.print(f"\n[bold green]Done. {len(seen)} link(s) found.[/bold green]")
            console.print(f"[bold magenta]Made by {AUTHOR}[/bold magenta]")


if __name__ == "__main__":
    main()