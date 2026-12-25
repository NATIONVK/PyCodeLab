import { Compartment, EditorState, StateField, RangeSet } from "@codemirror/state";
import { EditorView, keymap, lineNumbers, highlightActiveLine, highlightActiveLineGutter, gutter, GutterMarker, Decoration } from "@codemirror/view";
import { defaultKeymap, history, historyKeymap, indentWithTab, undo, redo, indentMore, indentLess, indentSelection } from "@codemirror/commands";
import { autocompletion, closeBrackets, closeBracketsKeymap, completionKeymap } from "@codemirror/autocomplete";
import { python } from "@codemirror/lang-python";
import { oneDark } from "@codemirror/theme-one-dark";
import { bracketMatching, foldCode, foldGutter, foldKeymap, indentOnInput, indentUnit, unfoldCode } from "@codemirror/language";
import { openSearchPanel, searchKeymap } from "@codemirror/search";

let view;
let debuggerBreakpoints = [];
let debuggerLine = null;
let lastRevealedDebuggerLine = null;
class BreakpointMarker extends GutterMarker {
  toDOM() {
    const marker = document.createElement("span");
    marker.textContent = "●";
    marker.style.color = "#f87171";
    marker.style.fontSize = "12px";
    marker.title = "Breakpoint";
    return marker;
  }
}
const breakpointMarker = new BreakpointMarker();
const debuggerField = StateField.define({
  create() { return Decoration.none; },
  update(value, transaction) {
    const ranges = [];
    if (debuggerLine && debuggerLine <= transaction.state.doc.lines) {
      const line = transaction.state.doc.line(debuggerLine);
      ranges.push(Decoration.line({ class: "cm-debugger-current-line" }).range(line.from));
    }
    return Decoration.set(ranges, true);
  },
  provide: field => EditorView.decorations.from(field)
});
const themeSlot = new Compartment();
const fontSlot = new Compartment();
const pythonKeywords = [
  "False","None","True","and","as","assert","async","await","break","class","continue",
  "def","del","elif","else","except","finally","for","from","global","if","import","in",
  "is","lambda","nonlocal","not","or","pass","raise","return","try","while","with","yield"
];
const pythonBuiltins = [
  "abs","all","any","bin","bool","breakpoint","bytearray","bytes","callable","chr","classmethod",
  "compile","complex","dict","dir","divmod","enumerate","eval","filter","float","format","frozenset",
  "getattr","hasattr","hash","help","hex","id","input","int","isinstance","issubclass","iter","len",
  "list","map","max","min","next","object","oct","open","ord","pow","print","property"," range ",
  "repr","reversed","round","set","setattr","slice","sorted","staticmethod","str","sum","super",
  "tuple","type","vars","zip"
].map(word => word.trim()).filter(Boolean);
const pythonCommon = ["self","__name__","__main__","__init__","Exception","ValueError","TypeError","IndexError","KeyError","FileNotFoundError"];
const preferenceStore = {
  get(key, fallback) { try { const value = localStorage.getItem("pm.editor." + key); return value == null ? fallback : value; } catch (_) { return fallback; } },
  set(key, value) { try { localStorage.setItem("pm.editor." + key, String(value)); } catch (_) {} }
};
let currentTheme = preferenceStore.get("theme", "cosmic");
let currentFontSize = Math.max(10, Math.min(28, Number(preferenceStore.get("fontSize", "14")) || 14));

const themeExtension = name => {
  if (name === "light") return EditorView.theme({
    "&": { color: "#242334", backgroundColor: "#fbfaff" },
    ".cm-content": { caretColor: "#5b45a8" },
    ".cm-gutters": { color: "#77738a", backgroundColor: "#f0eef7", border: "none" },
    ".cm-activeLine": { backgroundColor: "#eeeaf9" },
    ".cm-activeLineGutter": { backgroundColor: "#e7e1f5" }
  }, { dark: false });
  if (name === "amoled") return EditorView.theme({
    "&": { backgroundColor: "#000", color: "#eee" },
    ".cm-gutters": { backgroundColor: "#050505", color: "#777", border: "none" },
    ".cm-activeLine": { backgroundColor: "#17121f" }
  }, { dark: true });
  return [oneDark, EditorView.theme({
    "&": { backgroundColor: "#101018" },
    ".cm-gutters": { backgroundColor: "#151520", border: "none" },
    ".cm-activeLine": { backgroundColor: "#1b1928" }
  }, { dark: true })];
};

function reportCode() {
  if (window.EditorBridge && view) window.EditorBridge.onCodeChanged(view.state.doc.toString());
}
function updateCursor() {
  if (!view) return;
  const head = view.state.selection.main.head;
  const line = view.state.doc.lineAt(head);
  const status = document.getElementById("status");
  if (status) {
    const selection = view.state.selection.main;
    const selected = selection.to - selection.from;
    status.textContent = `Ln ${line.number}, Col ${head - line.from + 1}${selected ? ` · ${selected} selected` : ""} · Python`;
  }
}
function setEditorValue(value) {
  if (!view) return;
  const next = String(value ?? "");
  if (view.state.doc.toString() === next) return;
  view.dispatch({ changes: { from: 0, to: view.state.doc.length, insert: next } });
}
function createEditor(initialValue) {
  const parent = document.getElementById("code-editor");
  if (!parent) throw new Error("Editor mount point was not found.");
  const state = EditorState.create({
    doc: initialValue,
    extensions: [
      lineNumbers(),
      gutter({
        class: "cm-breakpoint-gutter",
        markers: editor => {
          const ranges = debuggerBreakpoints
            .filter(number => number > 0 && number <= editor.state.doc.lines)
            .map(number => breakpointMarker.range(editor.state.doc.line(number).from));
          return RangeSet.of(ranges, true);
        },
        domEventHandlers: {
          click: (editor, line) => {
            const number = editor.state.doc.lineAt(line.from).number;
            if (window.EditorBridge) window.EditorBridge.onBreakpointToggle(number);
            return true;
          }
        }
      }),
      debuggerField,
      foldGutter(),
      highlightActiveLineGutter(),
      highlightActiveLine(),
      history(),
      python(),
      indentUnit.of("    "),
      indentOnInput(),
      closeBrackets(),
      bracketMatching(),
      autocompletion({
        activateOnTyping: true,
        maxRenderedOptions: 10,
        override: [context => {
          const word = context.matchBefore(/[\w$]+/);
          if (!word || (word.from === word.to && !context.explicit)) return null;
          const query = word.text.toLowerCase();
          const options = [
            ...pythonKeywords.map(label => ({ label, type: "keyword", boost: 2 })),
            ...pythonBuiltins.map(label => ({ label, type: "function" })),
            ...pythonCommon.map(label => ({ label, type: "variable" }))
          ];
          return { from: word.from, options: options.filter(item => item.label.toLowerCase().startsWith(query)) };
        }]
      }),
      themeSlot.of(themeExtension(currentTheme)),
      fontSlot.of(EditorView.theme({ ".cm-content": { fontSize: currentFontSize + "px" }, ".cm-gutters": { fontSize: currentFontSize + "px" } })),
      EditorView.lineWrapping,
      EditorView.updateListener.of(update => {
        if (update.docChanged) {
          reportCode();
          window.dispatchEvent(new CustomEvent("pythonmaster:code-change", { detail: view.state.doc.toString() }));
        }
        if (update.selectionSet || update.docChanged) updateCursor();
      }),
      keymap.of([
        indentWithTab,
        ...closeBracketsKeymap,
        ...completionKeymap,
        ...foldKeymap,
        ...searchKeymap,
        ...defaultKeymap,
        ...historyKeymap
      ])
    ]
  });
  view = new EditorView({ state, parent });
  updateCursor();
}
function changeTheme(name) {
  currentTheme = name;
  preferenceStore.set("theme", name);
  if (view) view.dispatch({ effects: themeSlot.reconfigure(themeExtension(name)) });
}
function changeFont(delta) {
  currentFontSize = Math.max(10, Math.min(28, currentFontSize + delta));
  preferenceStore.set("fontSize", currentFontSize);
  if (view) view.dispatch({ effects: fontSlot.reconfigure(EditorView.theme({
    ".cm-content": { fontSize: currentFontSize + "px" },
    ".cm-gutters": { fontSize: currentFontSize + "px" }
  })) });
}
function toolbarButton(label, action, title = label) {
  const button = document.createElement("button");
  button.type = "button"; button.textContent = label; button.title = title;
  button.addEventListener("click", action);
  return button;
}
function installToolbar() {
  const toolbar = document.querySelector(".toolbar");
  if (!toolbar || toolbar.dataset.enhanced === "true") return;
  toolbar.dataset.enhanced = "true";
  toolbar.append(
    toolbarButton("Find / Replace", () => { if (view) { openSearchPanel(view); view.focus(); } }, "Find text and replace matches (Ctrl+F)"),
    toolbarButton("Fold / Unfold", () => { if (view && !foldCode(view)) unfoldCode(view); }),
    toolbarButton("Indent +", () => view && indentMore(view)),
    toolbarButton("Indent −", () => view && indentLess(view)),
    toolbarButton("Reindent", () => view && indentSelection(view), "Reindent selected lines using Python indentation rules"),
    toolbarButton("Copy", async () => { if (!view) return; const range = view.state.selection.main; const text = range.empty ? view.state.doc.toString() : view.state.sliceDoc(range.from, range.to); try { if (window.EditorBridge) window.EditorBridge.copyToClipboard(text); else await navigator.clipboard.writeText(text); } catch (_) { view.focus(); } }),
    toolbarButton("Cut", async () => { if (!view) return; const range = view.state.selection.main; if (range.empty) return; try { if (window.EditorBridge) window.EditorBridge.copyToClipboard(view.state.sliceDoc(range.from, range.to)); else await navigator.clipboard.writeText(view.state.sliceDoc(range.from, range.to)); } catch (_) {} view.dispatch({ changes: { from: range.from, to: range.to, insert: "" } }); view.focus(); }),
    toolbarButton("Paste", async () => { if (!view) return; try { const text = window.EditorBridge ? window.EditorBridge.readClipboard() : await navigator.clipboard.readText(); const range = view.state.selection.main; view.dispatch({ changes: { from: range.from, to: range.to, insert: text }, selection: { anchor: range.from + text.length } }); view.focus(); } catch (_) { view.focus(); } }),
    toolbarButton("A−", () => changeFont(-1), "Decrease editor font size"),
    toolbarButton("A+", () => changeFont(1), "Increase editor font size"),
    toolbarButton("Theme", () => changeTheme(currentTheme === "cosmic" ? "light" : currentTheme === "light" ? "amoled" : "cosmic"), "Cycle Cosmic, Light and AMOLED themes"),
    toolbarButton("Fullscreen", () => {
      const workspace = document.querySelector(".workspace");
      if (workspace) workspace.classList.toggle("editor-fullscreen");
      if (view) view.requestMeasure();
    })
  );
}
window.PythonMasterEditor = {
  init(value) { createEditor(value); installToolbar(); },
  setEditorValue,
  undo: () => view && undo(view),
  redo: () => view && redo(view),
  selectAll: () => view && view.dispatch({ selection: { anchor: 0, head: view.state.doc.length } }),
  clear: () => view && view.dispatch({ changes: { from: 0, to: view.state.doc.length, insert: "" } }),
  getValue: () => view ? view.state.doc.toString() : "",
  focus: () => view && view.focus(),
  setTheme: changeTheme,
  setFontSize(size) { currentFontSize = Math.max(10, Math.min(28, Number(size) || 14)); changeFont(0); },
  setDebuggerState(line, breakpoints) {
    debuggerLine = Number.isInteger(line) && line > 0 ? line : null;
    debuggerBreakpoints = Array.isArray(breakpoints)
      ? breakpoints.filter(number => Number.isInteger(number) && number > 0)
      : [];
    if (view) {
      view.dispatch({ effects: [] });
      if (debuggerLine !== lastRevealedDebuggerLine) {
        lastRevealedDebuggerLine = debuggerLine;
        if (debuggerLine && debuggerLine <= view.state.doc.lines) {
          const target = view.state.doc.line(debuggerLine);
          view.dispatch({ selection: { anchor: target.from }, scrollIntoView: true });
        }
      }
      view.requestMeasure();
    }
  },
  revealLine(line) {
    if (!view || !Number.isInteger(line) || line < 1 || line > view.state.doc.lines) return;
    const target = view.state.doc.line(line);
    view.dispatch({ selection: { anchor: target.from }, scrollIntoView: true });
    view.focus();
  }
};
