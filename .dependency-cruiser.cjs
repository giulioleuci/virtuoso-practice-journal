/** Layer rules: domain <- application <- infrastructure/presentation. Report only: `npm run audit:deps`. */
module.exports = {
  forbidden: [
    { name: "no-circular", severity: "warn", from: {}, to: { circular: true } },
    { name: "domain-pure", severity: "error", comment: "domain imports nothing from other layers",
      from: { path: "^src/domain" }, to: { path: "^src/(application|infrastructure|presentation|components|pages|hooks)" } },
    { name: "application-no-ui-or-infra", severity: "error",
      from: { path: "^src/application" }, to: { path: "^src/(infrastructure|presentation|components|pages|hooks)" } },
    { name: "ui-no-infra", severity: "warn", comment: "UI goes through services/hooks, never infrastructure",
      from: { path: "^src/(pages|components|presentation|hooks)" }, to: { path: "^src/infrastructure" } },
    { name: "no-orphans", severity: "warn",
      from: { orphan: true, pathNot: ["\\.test\\.", "\\.d\\.ts$", "^src/main\\.tsx$"] }, to: {} },
  ],
  options: {
    tsPreCompilationDeps: true,
    tsConfig: { fileName: "tsconfig.app.json" },
    doNotFollow: { path: "node_modules" },
    exclude: { path: "\\.test\\.|^src/test/" },
  },
};
