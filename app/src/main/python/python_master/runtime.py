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
