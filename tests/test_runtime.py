import json
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "app" / "src" / "main" / "python"))

from python_master.runtime import execute, execute_project


class PythonRuntimeTests(unittest.TestCase):
    def decode(self, payload):
        return json.loads(payload)

    def test_stdout_and_standard_input(self):
        result = self.decode(execute("name = input()\\nprint('Hello', name)", "Joy"))
        self.assertTrue(result["success"])
        self.assertEqual(result["output"], "Hello Joy\\n")

    def test_syntax_error_returns_traceback_and_restores_streams(self):
        old_streams = (sys.stdin, sys.stdout, sys.stderr)
        result = self.decode(execute("if True print('broken')"))
        self.assertFalse(result["success"])
        self.assertIn("SyntaxError", result["error"])
        self.assertEqual((sys.stdin, sys.stdout, sys.stderr), old_streams)

    def test_output_is_bounded(self):
        result = self.decode(execute("print('123456789')", output_limit=5))
        self.assertTrue(result["success"])
        self.assertTrue(result["output"].startswith("12345"))
        self.assertIn("output truncated", result["output"])

    def test_project_can_import_sibling_module(self):
        result = self.decode(execute_project(
            "from helper import ANSWER\\nprint(ANSWER)",
            project_files_json=json.dumps({"helper.py": "ANSWER = 42"}),
        ))
        self.assertTrue(result["success"], result["error"])
        self.assertEqual(result["output"], "42\\n")

    def test_project_rejects_posix_and_windows_traversal(self):
        for path in ("../escape.py", r"..\\escape.py"):
            with self.subTest(path=path):
                result = self.decode(execute_project(
                    "print('must not run')",
                    project_files_json=json.dumps({path: "print('outside')"}),
                ))
                self.assertFalse(result["success"])
                self.assertIn("Invalid Python project path", result["error"])


if __name__ == "__main__":
    unittest.main()
