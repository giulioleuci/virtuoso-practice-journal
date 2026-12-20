// Quality audit (KISS/DRY/SRP proxies). Report only: `npm run audit:lint`. Not part of `npm run ci`.
import tseslint from "typescript-eslint";
import sonarjs from "eslint-plugin-sonarjs";
import reactHooks from "eslint-plugin-react-hooks";

export default tseslint.config(
  { ignores: ["dist", "android/**", ".remember", "src/components/ui/**", "**/*.test.*"] },
  {
    files: ["src/**/*.{ts,tsx}"],
    extends: [tseslint.configs.base],
    plugins: { sonarjs, "react-hooks": reactHooks },
    rules: {
      "react-hooks/exhaustive-deps": "warn",
      "sonarjs/cognitive-complexity": ["warn", 15],
      "sonarjs/no-identical-functions": "warn",
      "sonarjs/no-duplicated-branches": "warn",
      "sonarjs/no-duplicate-string": ["warn", { threshold: 5 }],
      complexity: ["warn", 12],
      "max-depth": ["warn", 4],
      "max-params": ["warn", 5],
      "max-lines": ["warn", { max: 400, skipBlankLines: true, skipComments: true }],
      "max-lines-per-function": ["warn", { max: 120, skipBlankLines: true, skipComments: true }],
    },
  },
);
