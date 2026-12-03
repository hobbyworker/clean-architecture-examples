// The dependency rule, checked by `depcruise` (mise run layers). The composition root may import everything;
// the web and data layers may import the domain but not each other; the domain imports no package at all.

/** @type {import('dependency-cruiser').IConfiguration} */
module.exports = {
  forbidden: [
    {
      name: "domain-imports-no-outer-layer",
      comment: "The domain is the inner layer: it never imports the data or web layers or the composition root.",
      severity: "error",
      from: { path: "^src/domain/" },
      to: { path: "^src/(data|web|container)" },
    },
    {
      name: "domain-imports-no-package",
      comment: "The domain is plain TypeScript: no web, database or server framework, no Node module.",
      severity: "error",
      from: { path: "^src/domain/" },
      to: { dependencyTypes: ["core", "npm", "npm-dev", "npm-optional", "npm-peer", "npm-no-pkg", "npm-unknown"] },
    },
    {
      name: "data-imports-no-web",
      comment: "The data layer knows the domain only, not the web layer or the composition root.",
      severity: "error",
      from: { path: "^src/data/" },
      to: { path: "^src/(web|container)" },
    },
    {
      name: "web-imports-no-data",
      comment: "The web layer knows the domain only, not the data layer or the composition root.",
      severity: "error",
      from: { path: "^src/web/" },
      to: { path: "^src/(data|container)" },
    },
    {
      name: "no-unresolvable-import",
      comment: "An import the checker cannot follow would slip past the rules above.",
      severity: "error",
      from: {},
      to: { couldNotResolve: true },
    },
  ],
  options: {
    doNotFollow: { path: "node_modules" },
    // Count `import type` too: a type from another layer is still a dependency on it.
    tsPreCompilationDeps: true,
    tsConfig: { fileName: "tsconfig.json" },
  },
};
