import { defineConfig } from "vite";

export default defineConfig({
  build: {
    outDir: "app/src/main/assets/editor",
    emptyOutDir: false,
    lib: {
      entry: "editor-web/src/editor.js",
      name: "PythonMasterEditor",
      formats: ["iife"],
      fileName: () => "codemirror.js"
    },
    rollupOptions: {
      output: {
        inlineDynamicImports: true,
        assetFileNames: "codemirror.[ext]"
      }
    }
  }
});
