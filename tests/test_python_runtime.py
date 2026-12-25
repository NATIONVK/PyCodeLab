import json
import sys
import unittest
from pathlib import Path

PYTHON_ROOT = Path(__file__).resolve().parents[1] / "app" / "src" / "main" / "python"
sys.path.insert(0, str(PYTHON_ROOT))

from python_master import runtime


class PythonRuntimeTests(unittest.TestCase):
    def payload(self, raw):
        return json.loads(raw)

    def test_execute_captures_stdout_and_input(self):
        result = self.payload(runtime.execute('name = input("Name: ")\\nprint("Hello", name)', "Joy"))
        self.assertTrue(result["success"])
        self.assertIn("Hello Joy", result["output"])

    def test_execute_returns_traceback_for_syntax_error(self):
        result = self.payload(runtime.execute("if True print('bad')"))
        self.assertFalse(result["success"])
        self.assertIn("SyntaxError", result["error"])

    def test_output_is_bounded(self):
        result = self.payload(runtime.execute("print('x' * 100)", output_limit=12))
        self.assertTrue(result["success"])
        self.assertIn("output truncated", result["output"])
        self.assertLessEqual(len(result["output"]), 80)

    def test_project_imports_nested_module(self):
        files = {
            "main.py": "from helpers.math_tools import double\\nprint(double(21))",
            "helpers/math_tools.py": "def double(value):\\n    return value * 2",
        }
        result = self.payload(runtime.execute_project(files["main.py"], project_files_json=json.dumps(files)))
        self.assertTrue(result["success"], result["error"])
        self.assertEqual(result["output"].strip(), "42")

    def test_project_rejects_parent_directory_escape(self):
        files = {"../outside.py": "print('unsafe')", "main.py": "print('ok')"}
        result = self.payload(runtime.execute_project(files["main.py"], project_files_json=json.dumps(files)))
        self.assertFalse(result["success"])
        self.assertIn("Invalid Python project path", result["error"])

    def test_trace_is_bounded(self):
        result = self.payload(runtime.trace_execute("for item in range(10):\\n    print(item)", max_steps=5))
        self.assertGreater(len(result["trace"]), 0)
        self.assertLessEqual(len(result["trace"]), 5)
        self.assertTrue(result["trace_truncated"])


if __name__ == "__main__":
    unittest.main()
