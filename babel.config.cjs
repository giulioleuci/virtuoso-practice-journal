/** `declare` class fields (Dexie tables) need the TypeScript transform to run before Flow's. */
/** React Router's framework mode loads route files by URL; Hermes cannot parse that `import()`, and the app never reaches it. */
const noUrlImports = ({ types: t }) => ({
  visitor: {
    CallExpression(path) {
      if (path.node.callee.type === "Import" && !t.isStringLiteral(path.node.arguments[0])) path.replaceWithSourceString('Promise.reject(new Error("import() by URL"))');
    },
    ImportExpression(path) {
      if (!t.isStringLiteral(path.node.source)) path.replaceWithSourceString('Promise.reject(new Error("import() by URL"))');
    },
  },
});

const SRC = require("node:path").join(__dirname, "src", require("node:path").sep);

module.exports = (api) => {
  api.cache(true);
  const typescript = (isTSX) => ["@babel/plugin-transform-typescript", { allowDeclareFields: true, isTSX, allExtensions: true }];
  return {
    presets: ["babel-preset-expo"],
    overrides: [
      { test: (file) => !!file && /node_modules[\\/]react-router[\\/]/.test(file), plugins: [noUrlImports] },
      {
        test: (file) => !!file && file.startsWith(SRC) && file.endsWith(".ts"),
        // The second plugin keeps Dexie's transaction across `await` on Hermes; see `infrastructure/dexie/zone.ts`.
        plugins: [typescript(false), ["@babel/plugin-transform-async-to-generator", { module: "@/infrastructure/dexie/zone", method: "asyncInZone" }]],
      },
      { test: (file) => !!file && file.startsWith(SRC) && file.endsWith(".tsx"), plugins: [typescript(true)] },
    ],
  };
};
