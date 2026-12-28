"""Builds PLAY_TEST.html, a clickable version of PLAY_TEST.md."""
import html
import re
from pathlib import Path

root = Path(__file__).resolve().parent.parent
lines = (root / "PLAY_TEST.md").read_text(encoding="utf-8").splitlines()


def inline(text):
    text = html.escape(text)
    text = re.sub(r"`([^`]+)`", r"<code>\1</code>", text)
    return re.sub(r"\*\*([^*]+)\*\*", r"<b>\1</b>", text)


title = "Manual gameplay checklist"
body = []
count = 0
open_section = False

for line in lines:
    if line.startswith("# "):
        title = line[2:]
    elif line.startswith("## "):
        if open_section:
            body.append("</section>")
        body.append(f"<section><h2>{inline(line[3:])}</h2>")
        open_section = True
    elif line.startswith("- [ ]"):
        if not open_section:
            body.append("<section><h2>General</h2>")
            open_section = True
        count += 1
        body.append(f'<label><input type="checkbox" data-i="{count}"><span>{inline(line[6:])}</span></label>')
    elif line.strip() and not line.startswith("#"):
        body.append(f"<p class='note'>{inline(line)}</p>")

if open_section:
    body.append("</section>")

page = """<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8"><title>%(title)s</title>
<meta name="viewport" content="width=device-width,initial-scale=1">
<style>
body{font:16px/1.5 system-ui,sans-serif;max-width:860px;margin:0 auto;padding:0 16px 60px;background:#14171c;color:#e6e8eb}
header{position:sticky;top:0;background:#14171c;padding:14px 0 10px;border-bottom:1px solid #2a2f38;z-index:2}
h1{margin:0 0 8px;font-size:22px}
h2{font-size:17px;margin:26px 0 8px;color:#8fd19e}
.bar{height:10px;background:#2a2f38;border-radius:5px;overflow:hidden}
.bar div{height:100%%;width:0;background:#4caf6a;transition:width .2s}
.row{display:flex;justify-content:space-between;align-items:center;margin-top:6px;font-size:14px}
button{background:#2a2f38;color:#e6e8eb;border:0;border-radius:6px;padding:5px 12px;cursor:pointer}
label{display:flex;gap:12px;align-items:flex-start;padding:9px 10px;border-radius:8px;cursor:pointer}
label:hover{background:#1c2027}
input{width:20px;height:20px;margin-top:3px;flex:none;accent-color:#4caf6a}
input:checked+span{opacity:.5;text-decoration:line-through}
code{background:#242a33;padding:1px 5px;border-radius:4px;font-size:14px}
.note{color:#9aa3ad}
</style></head><body>
<header><h1>%(title)s</h1>
<div class="bar"><div id="fill"></div></div>
<div class="row"><span id="count"></span><button id="reset">Clear all</button></div></header>
%(body)s
<script>
const key = "rcw-playtest";
const boxes = [...document.querySelectorAll("input[type=checkbox]")];
const saved = JSON.parse(localStorage.getItem(key) || "{}");

function refresh() {
  const done = boxes.filter(b => b.checked).length;
  document.getElementById("fill").style.width = (100 * done / boxes.length) + "%%";
  document.getElementById("count").textContent = done + " of " + boxes.length + " checked";
  const state = {};
  boxes.forEach(b => { if (b.checked) state[b.dataset.i] = 1; });
  localStorage.setItem(key, JSON.stringify(state));
}

boxes.forEach(b => { b.checked = !!saved[b.dataset.i]; b.addEventListener("change", refresh); });
document.getElementById("reset").onclick = () => {
  if (confirm("Clear every check mark?")) { boxes.forEach(b => b.checked = false); refresh(); }
};
refresh();
</script></body></html>
""" % {"title": html.escape(title), "body": "\n".join(body)}

(root / "PLAY_TEST.html").write_text(page, encoding="utf-8")
print(count, "items")
