import { defineConfig } from "vite";
import react, { reactCompilerPreset } from "@vitejs/plugin-react";
import babel from "@rolldown/plugin-babel";
import tailwindcss from "@tailwindcss/vite";
import path from "path";
import { VitePWA } from "vite-plugin-pwa";
import { execSync } from "node:child_process";
import pkg from "./package.json";

// Build number = commit count (monotonic); also the Android versionCode
const build = process.env.BUILD_NUMBER ?? (() => { try { return execSync("git rev-list --count HEAD").toString().trim(); } catch { return "0"; } })();

// https://vitejs.dev/config/
export default defineConfig({
  define: { __APP_VERSION__: JSON.stringify(pkg.version), __APP_BUILD__: JSON.stringify(build) },
  // GitHub Pages serves under /<repo>/; set BASE_PATH in CI only
  base: process.env.BASE_PATH ?? "/",
  server: {
    host: "::",
    port: 8080,
    hmr: {
      overlay: false,
    },
  },
  plugins: [
    tailwindcss(),
    react(),
    babel({ presets: [reactCompilerPreset()] }),
    VitePWA({
      registerType: "autoUpdate",
      // Keep our hand-crafted manifest.json in public/; only generate the SW
      manifest: false,
      injectRegister: "auto",
      workbox: {
        globPatterns: ["**/*.{js,css,html,ico,png,svg,woff,woff2,ttf,eot}"],
        // App is local-first (IndexedDB) — cache everything for offline use
        navigateFallback: "index.html",
        navigateFallbackDenylist: [/^\/_/, /\/[^/?]+\.[^/]+$/],
      },
    }),
  ],
  resolve: {
    alias: {
      "@": path.resolve(import.meta.dirname, "./src"),
    },
    dedupe: ["react", "react-dom", "react/jsx-runtime", "react/jsx-dev-runtime"],
  },
  build: {
    chunkSizeWarningLimit: 700,
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (!id.includes("node_modules")) return undefined;
          if (id.includes("react-router") || id.includes("scheduler") || id.match(/node_modules\/react(-dom)?\//)) return "vendor-react";
          if (id.includes("@radix-ui") || id.includes("vaul") || id.includes("sonner")) return "vendor-ui";
          if (id.includes("dexie")) return "vendor-dexie";
          if (id.includes("zod")) return "vendor-forms";
          return undefined;
        },
      },
    },
  },
});
