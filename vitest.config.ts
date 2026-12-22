import { defineConfig } from "vitest/config";
import react, { reactCompilerPreset } from "@vitejs/plugin-react";
import babel from "@rolldown/plugin-babel";
import path from "path";

const stand = (file: string) => path.resolve(import.meta.dirname, "./src/test/native", file);

export default defineConfig({
  plugins: [react(), babel({ presets: [reactCompilerPreset()] })],
  test: {
    // Keep jsdom workers from competing enough to time out UI assertions.
    maxWorkers: 2,
    testTimeout: 20000,
    environment: "jsdom",
    globals: true,
    setupFiles: ["./src/test/setup.ts"],
    include: ["src/**/*.{test,spec}.{ts,tsx}"],
  },
  resolve: {
    alias: [
      { find: "@", replacement: path.resolve(import.meta.dirname, "./src") },
      { find: /^react-native$/, replacement: stand("react-native.tsx") },
      { find: /^react-native-svg$/, replacement: stand("svg.tsx") },
      { find: /^lucide-react-native$/, replacement: "lucide-react" },
      { find: /^(expo(-[a-z-]+)?|react-native-(audio-api|view-shot|safe-area-context)|@react-native-community\/[a-z]+|@rn-primitives\/portal|uniwind)$/, replacement: stand("modules.tsx") },
    ],
  },
});
