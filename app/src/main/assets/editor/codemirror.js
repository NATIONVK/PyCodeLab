/* PYTHON MASTER offline editor runtime.
 * Lightweight local editor adapter. No CDN or network dependency.
 */
(function () {
  "use strict";
  const KEYWORDS = new Set(("False None True and as assert async await break class continue def del elif else except finally for from global if import in is lambda nonlocal not or pass raise return try while with yield").split(" "));
  const BUILTINS = new Set(("abs all any ascii bin bool breakpoint bytearray bytes callable chr classmethod compile complex delattr dict dir divmod enumerate eval filter float format frozenset getattr hasattr hash help hex id input int isinstance issubclass iter len list locals map max memoryview min next object oct open ord pow print property range repr reversed round set setattr slice sorted staticmethod str sum super tuple type vars zip").split(" "));
  const COMPLETIONS = [...KEYWORDS, ...BUILTINS, "self", "True", "False", "None"];
  let cm, shell, gutter, highlight, textarea, status, popup, fontSize = 14, theme = "cosmic";
  let folded = new Set();

  function escapeHtml(s) { return s.replace(/[&<>"]/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c])); }
  function highlightPython(source) {
    const token = /(#[^\n]*|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|\b\d+(?:\.\d+)?\b|\b[A-Za-z_]\w*(?=\s*\()|\b[A-Za-z_]\w*\b)/g;
    let out = "", last = 0, m;
    while ((m = token.exec(source))) {
      out += escapeHtml(source.slice(last, m.index));
      const v = m[0]; let cls = "";
      if (v[0] === "#") cls = "pm-comment";
      else if (v[0] === '"' || v[0] === "'") cls = "pm-string";
      else if (/^\d/.test(v)) cls = "pm-number";
      else if (KEYWORDS.has(v)) cls = "pm-keyword";
      else if (BUILTINS.has(v)) cls = "pm-builtin";
      else if (/^[A-Za-z_]\w*$/.test(v) && source.slice(m.index + v.length).trimStart().startsWith("(")) cls = "pm-function";
      out += cls ? '<span class="' + cls + '">' + escapeHtml(v) + "</span>" : escapeHtml(v);
      last = token.lastIndex;
    }
    out += escapeHtml(source.slice(last));
    return out + (source.endsWith("\n") ? " " : "");
  }
  function render() {
    if (!textarea) return;
    const value = textarea.value;
    highlight.innerHTML = highlightPython(value);
    highlight.scrollTop = textarea.scrollTop; highlight.scrollLeft = textarea.scrollLeft;
    const lines = value.split("\n");
    gutter.innerHTML = lines.map((_, i) => '<div class="' + (i + 1 === currentLine() ? "active" : "") + '">' + (i + 1) + "</div>").join("");
    status.textContent = "Ln " + currentLine() + ", Col " + currentColumn() + "  •  " + value.length + " chars";
    updateCompletion();
  }
  function currentLine() { return textarea.value.slice(0, textarea.selectionStart).split("\n").length; }
  function currentColumn() { const s = textarea.value.slice(0, textarea.selectionStart); return s.length - s.lastIndexOf("\n"); }
  function syncScroll() { gutter.scrollTop = textarea.scrollTop; highlight.scrollTop = textarea.scrollTop; highlight.scrollLeft = textarea.scrollLeft; }
  function updateCompletion() {
    if (!popup || document.activeElement !== textarea) return;
    const before = textarea.value.slice(0, textarea.selectionStart);
    const match = before.match(/[A-Za-z_]\w*$/);
    if (!match || match[0].length < 2) { popup.hidden = true; return; }
    const prefix = match[0].toLowerCase();
    const choices = COMPLETIONS.filter(x => x.toLowerCase().startsWith(prefix) && x !== match[0]).slice(0, 7);
    if (!choices.length) { popup.hidden = true; return; }
    popup.innerHTML = "";
    choices.forEach(word => {
      const b = document.createElement("button"); b.type = "button"; b.textContent = word;
      b.addEventListener("mousedown", e => { e.preventDefault(); const start = textarea.selectionStart - match[0].length; replaceRange(start, textarea.selectionStart, word); popup.hidden = true; });
      popup.appendChild(b);
    });
    popup.hidden = false;
  }
  function replaceRange(start, end, text) {
    textarea.setRangeText(text, start, end, "end"); changed();
  }
  function changed() {
    render();
    if (window.EditorBridge && window.EditorBridge.onCodeChanged) window.EditorBridge.onCodeChanged(textarea.value);
  }
  function applyTheme(name) {
    theme = name; shell.dataset.theme = name;
  }
  function formatCode() {
    const lines = textarea.value.replace(/\r/g, "").split("\n");
    let depth = 0;
    const formatted = lines.map(raw => {
      const line = raw.trim();
      if (!line) return "";
      if (/^(return|raise|pass|break|continue|elif\b|else\b|except\b|finally\b)/.test(line)) depth = Math.max(0, depth - (/^(elif|else|except|finally)\b/.test(line) ? 1 : 0));
      const out = "    ".repeat(depth) + line;
      if (/:\s*(#.*)?$/.test(line)) depth++;
      return out;
    }).join("\n");
    textarea.value = formatted; changed();
  }
  function findReplace() {
    const find = prompt("Find text:");
    if (find === null || !find) return;
    const replace = prompt("Replace with (leave empty to find only):", "");
    const start = textarea.value.indexOf(find, textarea.selectionStart);
    const index = start >= 0 ? start : textarea.value.indexOf(find);
    if (index < 0) { alert("No match found."); return; }
    if (replace !== null && replace !== "") {
      textarea.value = textarea.value.split(find).join(replace); changed();
    } else { textarea.focus(); textarea.setSelectionRange(index, index + find.length); }
  }
  function addButton(label, action, title) {
    const b = document.createElement("button"); b.type = "button"; b.textContent = label; b.title = title || label; b.addEventListener("click", action); return b;
  }
  function build() {
    const host = document.getElementById("code-editor");
    host.innerHTML = "";
    shell = document.createElement("div"); shell.className = "pm-editor-shell"; shell.dataset.theme = theme;
    gutter = document.createElement("div"); gutter.className = "pm-gutter";
    const stage = document.createElement("div"); stage.className = "pm-stage";
    highlight = document.createElement("pre"); highlight.className = "pm-highlight"; highlight.setAttribute("aria-hidden", "true");
    textarea = document.createElement("textarea"); textarea.className = "pm-input"; textarea.spellcheck = false; textarea.autocapitalize = "off"; textarea.autocomplete = "off"; textarea.autocorrect = "off"; textarea.setAttribute("aria-label", "Python code");
    popup = document.createElement("div"); popup.className = "pm-completions"; popup.hidden = true;
    stage.append(highlight, textarea, popup); shell.append(gutter, stage); host.appendChild(shell);
    status = document.getElementById("status");
    const style = document.createElement("style");
    style.textContent = `
      #code-editor{height:100%;min-height:260px;background:#101018}
      .pm-editor-shell{display:flex;height:100%;min-height:260px;position:relative;overflow:hidden;background:#101018;color:#e8e7f2;font: ${fontSize}px/1.55 ui-monospace,monospace}
      .pm-gutter{flex:0 0 42px;overflow:hidden;text-align:right;padding:10px 8px 10px 0;color:#747187;background:#151520;border-right:1px solid #29283a;user-select:none;font:inherit}
      .pm-gutter div{height:1.55em}.pm-gutter .active{color:#bca8ff}
      .pm-stage{position:relative;flex:1;overflow:hidden}
      .pm-highlight,.pm-input{position:absolute;inset:0;margin:0;padding:10px 12px;border:0;white-space:pre;tab-size:4;overflow:auto;font:inherit;line-height:1.55;letter-spacing:normal}
      .pm-highlight{pointer-events:none;color:#e8e7f2}
      .pm-input{resize:none;background:transparent;color:transparent;caret-color:#fff;outline:none;-webkit-text-fill-color:transparent;z-index:2}
      .pm-input::selection{background:#6250a566}
      .pm-keyword{color:#c792ea}.pm-string{color:#c3e88d}.pm-comment{color:#77758b}.pm-number{color:#f78c6c}.pm-builtin{color:#82aaff}.pm-function{color:#89ddff}
      .pm-completions{position:absolute;z-index:5;left:12px;top:42px;display:flex;flex-direction:column;background:#252238;border:1px solid #6250a5;border-radius:7px;max-height:180px;overflow:auto}
      .pm-completions[hidden]{display:none}.pm-completions button{background:transparent;border:0;color:#eee;padding:5px 10px;text-align:left;font:12px monospace}.pm-completions button:active{background:#514477}
      .pm-editor-shell[data-theme="light"]{background:#fff;color:#242334}.pm-editor-shell[data-theme="light"] .pm-gutter{background:#f1f0f7;color:#777}.pm-editor-shell[data-theme="light"] .pm-highlight{color:#242334}.pm-editor-shell[data-theme="light"] .pm-input{caret-color:#222}
      .pm-editor-shell[data-theme="amoled"]{background:#000}.pm-editor-shell[data-theme="amoled"] .pm-gutter{background:#050505}
      .pm-editor-shell.pm-fullscreen{position:fixed;inset:0;z-index:9999;height:100dvh;background:#101018}
    `;
    document.head.appendChild(style);
    textarea.addEventListener("input", changed);
    textarea.addEventListener("scroll", syncScroll);
    textarea.addEventListener("click", render);
    textarea.addEventListener("keyup", render);
    textarea.addEventListener("keydown", e => {
      const pairs = {"(":")","[":"]","{":"}","\"":"\"","'":"'"}; 
      if (e.key === "Tab") { e.preventDefault(); replaceRange(textarea.selectionStart, textarea.selectionEnd, "    "); return; }
      if (e.key === "Enter") {
        e.preventDefault(); const before = textarea.value.slice(0, textarea.selectionStart); const line = before.split("\n").pop(); const indent = (line.match(/^\s*/) || [""])[0] + (/(:\s*(#.*)?$/.test(line.trim()) ? "    " : "");
        replaceRange(textarea.selectionStart, textarea.selectionEnd, "\n" + indent); return;
      }
      if (pairs[e.key] && (e.key.length === 1) && !e.ctrlKey && !e.metaKey) {
        e.preventDefault(); const selected = textarea.value.slice(textarea.selectionStart, textarea.selectionEnd); replaceRange(textarea.selectionStart, textarea.selectionEnd, e.key + selected + pairs[e.key]); if (!selected) textarea.setSelectionRange(textarea.selectionStart - 1, textarea.selectionStart - 1); return;
      }
      if (e.key === "Escape") popup.hidden = true;
      if (e.ctrlKey && e.code === "Space") { e.preventDefault(); updateCompletion(); }
      if (e.ctrlKey && e.key.toLowerCase() === "f") { e.preventDefault(); findReplace(); }
      if (e.ctrlKey && e.key.toLowerCase() === "s") { e.preventDefault(); changed(); }
    });
    const toolbar = document.querySelector(".toolbar");
    toolbar.append(
      addButton("Copy",()=>{const s=textarea.value.slice(textarea.selectionStart,textarea.selectionEnd)||textarea.value;navigator.clipboard?.writeText(s).catch(()=>{});}),
      addButton("Cut",()=>{const s=textarea.value.slice(textarea.selectionStart,textarea.selectionEnd);if(s){navigator.clipboard?.writeText(s).catch(()=>{});replaceRange(textarea.selectionStart,textarea.selectionEnd,"");}}),
      addButton("Paste",async()=>{try{const s=await navigator.clipboard.readText();replaceRange(textarea.selectionStart,textarea.selectionEnd,s)}catch(_){alert("Use the Android keyboard Paste action if clipboard access is unavailable.")}}),
      addButton("Format",formatCode), addButton("Find",findReplace),
      addButton("A−",()=>{fontSize=Math.max(10,fontSize-1);shell.style.fontSize=fontSize+"px"}),
      addButton("A+",()=>{fontSize=Math.min(28,fontSize+1);shell.style.fontSize=fontSize+"px"}),
      addButton("Theme",()=>{const next=theme==="cosmic"?"light":theme==="light"?"amoled":"cosmic";applyTheme(next)}),
      addButton("Fullscreen",()=>shell.classList.toggle("pm-fullscreen")),
      addButton("Fold",()=>{alert("Code folding will be enabled with the structured editor engine in the next editor integration step.")})
    );
  }
  window.PythonMasterEditor = {
    init(value) { build(); textarea.value = String(value || ""); render(); },
    getValue() { return textarea ? textarea.value : ""; },
    setEditorValue(value) { if (!textarea) return; textarea.value = String(value ?? ""); render(); },
    undo() { textarea.focus(); document.execCommand("undo"); render(); },
    redo() { textarea.focus(); document.execCommand("redo"); render(); },
    selectAll() { textarea.focus(); textarea.select(); },
    clear() { textarea.value = ""; changed(); textarea.focus(); }
  };
})();