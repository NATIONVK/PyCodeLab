import { EditorState } from "@codemirror/state";
import { EditorView, keymap, lineNumbers, highlightActiveLine, highlightActiveLineGutter } from "@codemirror/view";
import { defaultKeymap, history, historyKeymap, indentWithTab, undo, redo } from "@codemirror/commands";
import { autocompletion, completionKeymap, closeBrackets, closeBracketsKeymap } from "@codemirror/autocomplete";
import { python } from "@codemirror/lang-python";
import { oneDark } from "@codemirror/theme-one-dark";

let view;

function reportCode() {
  if (window.EditorBridge && view) window.EditorBridge.onCodeChanged(view.state.doc.toString());
}

function setEditorValue(value) {
  if (!view || view.state.doc.toString() === value) return;
  view.dispatch({
    changes: { from: 0, to: view.state.doc.length, insert: value }
  });
}

function createEditor(initialValue) {
  const parent = document.getElementById("code-editor");
  if (!parent) throw new Error("Editor mount point was not found.");

  const state = EditorState.create({
    doc: initialValue,
    extensions: [
      lineNumbers(),
      highlightActiveLineGutter(),
      highlightActiveLine(),
      history(),
      python(),
      closeBrackets(),
      autocompletion(),
      oneDark,
      EditorView.lineWrapping,
      EditorView.updateListener.of(update => {
        if (update.docChanged) reportCode();
        if (update.selectionSet || update.docChanged) updateCursor();
      }),
      keymap.of([
        indentWithTab,
        ...closeBracketsKeymap,
        ...completionKeymap,
        ...defaultKeymap,
        ...historyKeymap
      ])
    ]
  });

  view = new EditorView({ state, parent });
  updateCursor();
}

function updateCursor() {
  if (!view) return;
  const head = view.state.selection.main.head;
  const line = view.state.doc.lineAt(head);
  const status = document.getElementById("status");
  if (status) status.textContent = `Ln ${line.number}, Col ${head - line.from + 1}`;
}

window.PythonMasterEditor = {
  init: createEditor,
  setEditorValue,
  undo: () => view && undo(view),
  redo: () => view && redo(view),
  selectAll: () => {
    if (!view) return;
    view.dispatch({ selection: { anchor: 0, head: view.state.doc.length } });
    view.focus();
  },
  clear: () => {
    if (!view) return;
    view.dispatch({ changes: { from: 0, to: view.state.doc.length, insert: "" } });
    view.focus();
  },
  getValue: () => view ? view.state.doc.toString() : "",
  focus: () => view && view.focus()
};
