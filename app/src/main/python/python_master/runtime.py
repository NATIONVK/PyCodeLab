import contextlib
import io
import json
import sys
import traceback


class LimitedTextWriter(io.TextIOBase):
    """Capture text without allowing unbounded console output."""
    def __init__(self, limit):
        self.limit = limit
        self.parts = []
        self.length = 0
        self.truncated = False

    def writable(self):
        return True

    def write(self, text):
        text = str(text)
        remaining = self.limit - self.length
        if remaining > 0:
            piece = text[:remaining]
            self.parts.append(piece)
            self.length += len(piece)
        if len(text) > max(remaining, 0):
            self.truncated = True
        return len(text)

    def getvalue(self):
        result = "".join(self.parts)
        if self.truncated:
            result += "\n... output truncated by Python Master ..."
        return result


def execute(source, input_text="", output_limit=100000):
    stdout = LimitedTextWriter(output_limit)
    stderr = LimitedTextWriter(output_limit)
    stdin = io.StringIO(input_text)
    old_stdin, old_stdout, old_stderr = sys.stdin, sys.stdout, sys.stderr
    success = True
    error = None

    try:
        sys.stdin, sys.stdout, sys.stderr = stdin, stdout, stderr
        namespace = {
            "__name__": "__main__",
            "__file__": "<python-master>",
        }
        compiled = compile(source, "<python-master>", "exec")
        exec(compiled, namespace, namespace)
    except BaseException:
        success = False
        error = traceback.format_exc()
    finally:
        sys.stdin, sys.stdout, sys.stderr = old_stdin, old_stdout, old_stderr

    return json.dumps({
        "output": stdout.getvalue(),
        "stderr": stderr.getvalue(),
        "error": error,
        "success": success,
    }, ensure_ascii=False)


def execute_project(source, input_text="", project_files_json="{}", output_limit=100000):
    """Execute main.py with sibling project files importable from a temporary project root."""
    import os
    import tempfile

    try:
        project_files = json.loads(project_files_json)
        if not isinstance(project_files, dict):
            raise ValueError("Project files must be a JSON object.")
        with tempfile.TemporaryDirectory(prefix="python_master_") as project_root:
            for relative_path, contents in project_files.items():
                if not isinstance(relative_path, str) or not isinstance(contents, str):
                    raise ValueError("Invalid project file entry.")
                normalized = relative_path.replace("\\\\", "/")
                parts = normalized.split("/")
                if not normalized.endswith(".py") or normalized.startswith("/") or any(part in ("", ".", "..") for part in parts):
                    raise ValueError("Invalid Python project path: " + relative_path)
                destination = os.path.realpath(os.path.join(project_root, *parts))
                if os.path.commonpath((project_root, destination)) != project_root:
                    raise ValueError("Project file path escapes project root.")
                os.makedirs(os.path.dirname(destination), exist_ok=True)
                with open(destination, "w", encoding="utf-8") as handle:
                    handle.write(contents)

            main_path = os.path.join(project_root, "main.py")
            with open(main_path, "w", encoding="utf-8") as handle:
                handle.write(source)

            old_path = list(sys.path)
            sys.path.insert(0, project_root)
            try:
                return execute(source, input_text, output_limit)
            finally:
                sys.path[:] = old_path
                for module_name in list(sys.modules):
                    module = sys.modules.get(module_name)
                    module_file = getattr(module, "__file__", None)
                    if module_file and os.path.realpath(module_file).startswith(os.path.realpath(project_root) + os.sep):
                        sys.modules.pop(module_name, None)
    except BaseException:
        return json.dumps({
            "output": "",
            "stderr": "",
            "error": traceback.format_exc(),
            "success": False,
        }, ensure_ascii=False)


def trace_execute(source, input_text="", output_limit=100000, max_steps=500):
    """Execute code and return a bounded, JSON-safe line-by-line teaching trace."""
    stdout = LimitedTextWriter(output_limit)
    stderr = LimitedTextWriter(output_limit)
    stdin = io.StringIO(input_text)
    old_stdin, old_stdout, old_stderr = sys.stdin, sys.stdout, sys.stderr
    old_trace = sys.gettrace()
    events = []
    success = True
    error = None
    source_name = "<python-master-trace>"

    def snapshot(value, depth=0):
        if value is None or isinstance(value, (bool, int, float, str)):
            text = repr(value)
            return text if len(text) <= 160 else text[:157] + "..."
        if depth >= 2:
            return type(value).__name__
        if isinstance(value, (list, tuple)):
            items = [snapshot(item, depth + 1) for item in value[:12]]
            suffix = ["…"] if len(value) > 12 else []
            return ("list" if isinstance(value, list) else "tuple") + "(" + ", ".join(items + suffix) + ")"
        if isinstance(value, dict):
            pairs = []
            for index, (key, item) in enumerate(value.items()):
                if index >= 12:
                    pairs.append("…")
                    break
                pairs.append(str(key)[:40] + ": " + snapshot(item, depth + 1))
            return "{" + ", ".join(pairs) + "}"
        return "<" + type(value).__name__ + ">"

    def tracer(frame, event, arg):
        if frame.f_code.co_filename != source_name:
            return tracer
        if event in ("line", "call", "return", "exception") and len(events) < max_steps:
            local_values = {}
            for key, value in list(frame.f_locals.items())[:24]:
                if not key.startswith("__"):
                    local_values[str(key)] = snapshot(value)
            item = {
                "type": event,
                "line": frame.f_lineno,
                "function": frame.f_code.co_name,
                "variables": local_values,
            }
            if event == "exception":
                item["exception"] = type(arg[1]).__name__ + ": " + str(arg[1])[:160]
            events.append(item)
        return tracer

    try:
        sys.stdin, sys.stdout, sys.stderr = stdin, stdout, stderr
        namespace = {"__name__": "__main__", "__file__": source_name}
        compiled = compile(source, source_name, "exec")
        sys.settrace(tracer)
        exec(compiled, namespace, namespace)
    except BaseException:
        success = False
        error = traceback.format_exc()
    finally:
        sys.settrace(old_trace)
        sys.stdin, sys.stdout, sys.stderr = old_stdin, old_stdout, old_stderr

    return json.dumps({
        "output": stdout.getvalue(),
        "stderr": stderr.getvalue(),
        "error": error,
        "success": success,
        "trace": events,
        "trace_truncated": len(events) >= max_steps,
    }, ensure_ascii=False)
