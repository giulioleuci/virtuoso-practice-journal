import js from "@eslint/js";
import globals from "globals";
import reactHooks from "eslint-plugin-react-hooks";
import reactRefresh from "eslint-plugin-react-refresh";
import tseslint from "typescript-eslint";

export default tseslint.config(
  { ignores: ["dist", "android", ".expo", ".remember"] },
  {
    extends: [js.configs.recommended, ...tseslint.configs.recommended],
    files: ["**/*.{ts,tsx}"],
    languageOptions: {
      ecmaVersion: 2020,
      globals: globals.browser,
    },
    plugins: {
      "react-hooks": reactHooks,
      "react-refresh": reactRefresh,
    },
    rules: {
      ...reactHooks.configs.recommended.rules,
      "react-refresh/only-export-components": ["warn", { allowConstantExport: true }],
      "@typescript-eslint/no-unused-vars": "off",
    },
  },
  {
    // Vendored shadcn/ui primitives intentionally export variant helpers and
    // hooks alongside their components; fast-refresh granularity is irrelevant
    // for this leaf library, so the rule is scoped out here.
    files: ["src/components/ui/**/*.{ts,tsx}", "src/ui/**/*.{ts,tsx}", "src/test/**/*.{ts,tsx}"],
    rules: {
      "react-refresh/only-export-components": "off",
    },
  },
  {
    // Loose stand-ins for the native modules, which take whatever the components pass.
    files: ["src/test/native/**/*.{ts,tsx}"],
    rules: { "@typescript-eslint/no-explicit-any": "off", "react-hooks/refs": "off", "react-hooks/exhaustive-deps": "off" },
  },
  {
    // UI layer must not write to the DB directly — route writes through services.
    // Reads should flow through hooks (useEntities). Type-only `db` imports are fine.
    files: ["src/pages/**/*.{ts,tsx}", "src/components/**/*.{ts,tsx}"],
    rules: {
      "no-restricted-syntax": [
        "error",
        {
          selector:
            "CallExpression[callee.object.object.name='db'][callee.property.name=/^(add|put|update|delete|bulkAdd|bulkPut|bulkDelete|bulkUpdate|clear|modify)$/]",
          message:
            "Do not write to `db.<table>` from the UI layer. Use a service in @/lib/services instead.",
        },
      ],
    },
  },
  {
    files: ["src/domain/**/*.{ts,tsx}", "src/application/**/*.{ts,tsx}"],
    rules: {
      "no-restricted-imports": [
        "error",
        {
          paths: [
            "react",
            "react-dom",
            "dexie",
            "dexie-react-hooks",
            "@/lib/db",
            "react-native",
          ],
          patterns: ["expo-*", "react-native-*", "@react-native*/*"],
        },
      ],
      "no-restricted-globals": ["error", "FileReader", "Blob"],
      "no-restricted-syntax": [
        "error",
        {
          selector: "CallExpression[callee.object.name='URL'][callee.property.name='createObjectURL']",
          message: "Browser file APIs belong in infrastructure gateways.",
        },
      ],
    },
  },
  {
    files: ["src/domain/**/*.{ts,tsx}"],
    rules: { "no-restricted-imports": ["error", { paths: ["react", "react-dom", "react-native", "dexie", "dexie-react-hooks", "@/lib/db"], patterns: ["@/infrastructure/*", "@/application/*", "expo-*", "react-native-*", "@react-native*/*"] }] },
  },
  {
    // Existing violations are tracked by import-boundaries.test.ts until their slice moves.
    files: ["src/pages/**/*.{ts,tsx}", "src/components/**/*.{ts,tsx}", "src/hooks/**/*.{ts,tsx}"],
    rules: {
      "no-restricted-imports": [
        "warn",
        {
          paths: ["@/lib/db", "dexie", "dexie-react-hooks"],
          patterns: ["@/infrastructure/*"],
        },
      ],
      "no-restricted-globals": ["error", "FileReader", "Blob"],
      "no-restricted-syntax": [
        "error",
        {
          selector: "CallExpression[callee.object.name='URL'][callee.property.name='createObjectURL']",
          message: "Browser file APIs belong in infrastructure gateways.",
        },
      ],
    },
  },
);
