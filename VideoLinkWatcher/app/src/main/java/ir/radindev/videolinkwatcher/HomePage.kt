package ir.radindev.videolinkwatcher

import android.content.Context
import android.text.TextUtils
import android.view.View
import java.util.Locale

/** Local start page shown in the WebView before the user opens a site. */
object HomePage {

    fun build(context: Context): String {
        val rtl = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        fun s(id: Int) = TextUtils.htmlEncode(context.getString(id))

        return TEMPLATE
            .replace("{{DIR}}", if (rtl) "rtl" else "ltr")
            .replace("{{LANG}}", Locale.getDefault().language)
            .replace("{{TITLE}}", s(R.string.home_title))
            .replace("{{SUBTITLE}}", s(R.string.home_subtitle))
            .replace("{{S1}}", s(R.string.home_step_1))
            .replace("{{S2}}", s(R.string.home_step_2))
            .replace("{{S3}}", s(R.string.home_step_3))
            .replace("{{DESKTOP}}", s(R.string.home_desktop))
            .replace("{{REPO}}", context.getString(R.string.repo_url))
            .replace("{{NOTE}}", s(R.string.home_note))
    }

    private const val TEMPLATE = """
<!DOCTYPE html>
<html dir="{{DIR}}" lang="{{LANG}}">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<style>
:root{--bg:#F8FAFC;--card:#FFFFFF;--text:#0F172A;--muted:#475569;--p:#4F46E5;--b:#E2E8F0}
@media (prefers-color-scheme: dark){
:root{--bg:#0B1020;--card:#131B30;--text:#E5E7EB;--muted:#94A3B8;--p:#A5B4FC;--b:#1E293B}}
body{margin:0;padding:22px 18px 36px;background:var(--bg);color:var(--text);
font-family:sans-serif;line-height:1.7}
.logo{width:76px;height:76px;border-radius:22px;margin:6px auto 14px;
background:linear-gradient(135deg,#4F46E5,#0D9488);display:flex;align-items:center;justify-content:center}
.logo svg{width:46px;height:46px}
h1{text-align:center;font-size:22px;margin:0 0 4px}
.sub{text-align:center;color:var(--muted);margin:0 0 22px;font-size:14px}
.card{background:var(--card);border:1px solid var(--b);border-radius:16px;
padding:14px 16px;margin:10px 0;display:flex;gap:14px;align-items:flex-start}
.n{flex:0 0 28px;height:28px;border-radius:50%;background:var(--p);color:var(--bg);
font-weight:700;display:flex;align-items:center;justify-content:center;font-size:14px}
.link{display:block;text-align:center;margin-top:20px;color:var(--p);font-weight:600;text-decoration:none}
.note{margin-top:14px;text-align:center;color:var(--muted);font-size:12.5px}
</style>
</head>
<body>
<div class="logo">
<svg viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="1.6" stroke-linejoin="round">
<circle cx="12" cy="12" r="9.5"/><path d="M10 8.2v7.6L16 12z" fill="#fff"/></svg>
</div>
<h1>{{TITLE}}</h1>
<p class="sub">{{SUBTITLE}}</p>
<div class="card"><div class="n">1</div><div>{{S1}}</div></div>
<div class="card"><div class="n">2</div><div>{{S2}}</div></div>
<div class="card"><div class="n">3</div><div>{{S3}}</div></div>
<a class="link" href="{{REPO}}">{{DESKTOP}}</a>
<p class="note">{{NOTE}}</p>
</body>
</html>
"""
}
