'use strict';

const fs = require('fs');
const path = require('path');

function readInput() {
  const raw = fs.readFileSync(0, 'utf8');
  return JSON.parse(raw || '{}');
}

function normalizeSlashes(value) {
  return String(value || '').replace(/\\/g, '/');
}

function pathKey(value) {
  let normalized = path.resolve(String(value || ''));
  try { normalized = fs.realpathSync.native ? fs.realpathSync.native(normalized) : fs.realpathSync(normalized); } catch (_) { /* keep lexical path */ }
  normalized = normalizeSlashes(normalized);
  return process.platform === 'win32' ? normalized.toLowerCase() : normalized;
}

function uniquePaths(values) {
  const out = [];
  const seen = new Set();
  for (const value of values || []) {
    if (!value) continue;
    const key = pathKey(value);
    if (seen.has(key)) continue;
    seen.add(key);
    out.push(path.resolve(value));
  }
  return out;
}

function isInside(candidate, root) {
  if (!candidate || !root) return false;
  const child = pathKey(candidate);
  const parent = pathKey(root).replace(/\/$/, '');
  return child === parent || child.startsWith(parent + '/');
}

function safeText(node, sourceFile) {
  try { return node ? node.getText(sourceFile) : ''; } catch (_) { return ''; }
}

function simpleName(value) {
  const text = String(value || '').trim();
  const parts = text.split('.');
  return parts[parts.length - 1] || text;
}

function spanOf(node, sourceFile) {
  if (!node || !sourceFile) return null;
  const start = sourceFile.getLineAndCharacterOfPosition(node.getStart(sourceFile, false));
  const end = sourceFile.getLineAndCharacterOfPosition(node.getEnd());
  return {
    startLine: start.line + 1,
    startColumn: start.character + 1,
    endLine: end.line + 1,
    endColumn: end.character + 1
  };
}

function diagnosticText(ts, diagnostic) {
  return ts.flattenDiagnosticMessageText(diagnostic.messageText, ' ');
}

function diagnosticWithLocation(ts, diagnostic) {
  const message = diagnosticText(ts, diagnostic);
  if (!diagnostic.file || diagnostic.start == null) return message;
  const lc = diagnostic.file.getLineAndCharacterOfPosition(diagnostic.start);
  return normalizeSlashes(diagnostic.file.fileName) + ':' + (lc.line + 1) + ':' + (lc.character + 1) + ' ' + message;
}

function enumName(enumObject, numericValue) {
  if (numericValue == null || !enumObject) return '';
  const value = enumObject[numericValue];
  return typeof value === 'string' ? value : String(numericValue);
}

function modifierNames(ts, node) {
  const values = [];
  for (const modifier of node && node.modifiers ? node.modifiers : []) {
    if (modifier.kind === ts.SyntaxKind.Decorator) continue;
    const name = ts.tokenToString(modifier.kind) || '';
    if (name) values.push(name);
  }
  if (node && node.questionToken) values.push('optional');
  return [...new Set(values)];
}

function visibilityOf(ts, node) {
  const modifiers = new Set(modifierNames(ts, node));
  if (modifiers.has('private')) return 'PRIVATE';
  if (modifiers.has('protected')) return 'PROTECTED';
  if (modifiers.has('public')) return 'PUBLIC';
  return 'PUBLIC';
}

function decoratorsOf(ts, node, sourceFile) {
  let decorators = [];
  if (ts.canHaveDecorators && ts.getDecorators && ts.canHaveDecorators(node)) {
    decorators = ts.getDecorators(node) || [];
  } else if (node && node.decorators) {
    decorators = Array.from(node.decorators);
  } else if (node && node.modifiers) {
    decorators = Array.from(node.modifiers).filter(m => m.kind === ts.SyntaxKind.Decorator);
  }
  return decorators.map(decorator => {
    const expression = decorator.expression;
    const call = ts.isCallExpression(expression) ? expression : null;
    const target = call ? call.expression : expression;
    const rawName = safeText(target, sourceFile);
    const args = {};
    if (call) {
      call.arguments.forEach((arg, index) => {
        if (ts.isObjectLiteralExpression(arg)) {
          for (const property of arg.properties) {
            if (ts.isPropertyAssignment(property) || ts.isShorthandPropertyAssignment(property)) {
              const key = safeText(property.name, sourceFile).replace(/^['"]|['"]$/g, '');
              const value = ts.isShorthandPropertyAssignment(property)
                ? safeText(property.name, sourceFile)
                : safeText(property.initializer, sourceFile);
              if (key) args[key] = value;
            }
          }
        } else {
          args[String(index)] = safeText(arg, sourceFile);
        }
      });
    }
    return {
      name: rawName,
      simpleName: simpleName(rawName),
      rawText: '@' + safeText(expression, sourceFile),
      arguments: args,
      span: spanOf(decorator, sourceFile)
    };
  });
}

const BUILTIN_TYPES = new Set([
  'string','number','boolean','bigint','symbol','void','undefined','null','never','unknown','any','object',
  'String','Number','Boolean','Object','Date','RegExp','Promise','Array','ReadonlyArray','Map','ReadonlyMap',
  'Set','ReadonlySet','WeakMap','WeakSet','Record','Partial','Required','Readonly','Pick','Omit','Exclude',
  'Extract','NonNullable','Parameters','ConstructorParameters','ReturnType','InstanceType','Awaited','Function'
]);

function collectTypeNames(ts, node, sourceFile, out = new Set()) {
  if (!node) return out;
  if (ts.isTypeReferenceNode(node)) {
    const text = safeText(node.typeName, sourceFile);
    const candidate = simpleName(text);
    if (candidate && !BUILTIN_TYPES.has(candidate) && !/^[A-Z]$/.test(candidate)) out.add(candidate);
    for (const arg of node.typeArguments || []) collectTypeNames(ts, arg, sourceFile, out);
    return out;
  }
  if (ts.isExpressionWithTypeArguments && ts.isExpressionWithTypeArguments(node)) {
    const text = safeText(node.expression, sourceFile);
    const candidate = simpleName(text);
    if (candidate && !BUILTIN_TYPES.has(candidate) && !/^[A-Z]$/.test(candidate)) out.add(candidate);
    for (const arg of node.typeArguments || []) collectTypeNames(ts, arg, sourceFile, out);
    return out;
  }
  if (ts.isArrayTypeNode(node)) return collectTypeNames(ts, node.elementType, sourceFile, out);
  if (ts.isUnionTypeNode(node) || ts.isIntersectionTypeNode(node)) {
    for (const type of node.types) collectTypeNames(ts, type, sourceFile, out);
    return out;
  }
  if (ts.isParenthesizedTypeNode(node) || ts.isTypeOperatorNode(node) || ts.isOptionalTypeNode?.(node) || ts.isRestTypeNode?.(node)) {
    return collectTypeNames(ts, node.type, sourceFile, out);
  }
  if (ts.isIndexedAccessTypeNode(node)) {
    collectTypeNames(ts, node.objectType, sourceFile, out);
    collectTypeNames(ts, node.indexType, sourceFile, out);
    return out;
  }
  if (ts.isTupleTypeNode(node)) {
    for (const element of node.elements) collectTypeNames(ts, element, sourceFile, out);
    return out;
  }
  if (ts.isTypeQueryNode(node)) {
    const candidate = simpleName(safeText(node.exprName, sourceFile));
    if (candidate && !BUILTIN_TYPES.has(candidate) && !/^[A-Z]$/.test(candidate)) out.add(candidate);
    return out;
  }
  if (ts.isTypePredicateNode?.(node)) return collectTypeNames(ts, node.type, sourceFile, out);
  if (ts.isConditionalTypeNode?.(node)) {
    collectTypeNames(ts, node.checkType, sourceFile, out);
    collectTypeNames(ts, node.extendsType, sourceFile, out);
    collectTypeNames(ts, node.trueType, sourceFile, out);
    collectTypeNames(ts, node.falseType, sourceFile, out);
    return out;
  }
  if (ts.isFunctionTypeNode?.(node) || ts.isConstructorTypeNode?.(node)) {
    for (const parameter of node.parameters || []) collectTypeNames(ts, parameter.type, sourceFile, out);
    collectTypeNames(ts, node.type, sourceFile, out);
    return out;
  }
  return out;
}

function parameterText(parameter, sourceFile) {
  const name = safeText(parameter.name, sourceFile);
  const optional = parameter.questionToken ? '?' : '';
  const type = parameter.type ? ': ' + safeText(parameter.type, sourceFile) : '';
  return name + optional + type;
}

function memberName(node, sourceFile, fallback) {
  return node && node.name ? safeText(node.name, sourceFile).replace(/^['"]|['"]$/g, '') : fallback;
}

function isParameterProperty(ts, parameter) {
  if (ts.isParameterPropertyDeclaration) {
    try { return ts.isParameterPropertyDeclaration(parameter, parameter.parent); } catch (_) { /* continue */ }
  }
  const modifiers = new Set(modifierNames(ts, parameter));
  return modifiers.has('public') || modifiers.has('protected') || modifiers.has('private') || modifiers.has('readonly');
}

function typeKind(ts, node) {
  if (ts.isClassDeclaration(node)) return 'CLASS';
  if (ts.isInterfaceDeclaration(node)) return 'INTERFACE';
  if (ts.isEnumDeclaration(node)) return 'ENUM';
  if (ts.isTypeAliasDeclaration(node)) return 'TYPE_ALIAS';
  return 'UNKNOWN';
}

function declarationName(ts, node, sourceFile) {
  if (node.name) return safeText(node.name, sourceFile);
  if (ts.isClassDeclaration(node)) return 'default';
  return '';
}

function readAndParseConfig(ts, configPath) {
  const readResult = ts.readConfigFile(configPath, ts.sys.readFile);
  if (readResult.error) {
    return { configPath, parsed: null, diagnostics: [readResult.error] };
  }
  const parsed = ts.parseJsonConfigFileContent(
    readResult.config,
    ts.sys,
    path.dirname(configPath),
    { noEmit: true },
    configPath
  );
  return { configPath, parsed, diagnostics: parsed.errors || [] };
}

function localConfigCandidates(sourceRoot) {
  try {
    return fs.readdirSync(sourceRoot, { withFileTypes: true })
      .filter(entry => entry.isFile() && /^tsconfig(?:\.[^.]+)*\.json$/i.test(entry.name))
      .map(entry => path.join(sourceRoot, entry.name))
      .sort((a, b) => {
        const an = path.basename(a).toLowerCase();
        const bn = path.basename(b).toLowerCase();
        if (an === 'tsconfig.json') return -1;
        if (bn === 'tsconfig.json') return 1;
        return an.localeCompare(bn);
      });
  } catch (_) {
    return [];
  }
}

function requestedCoverage(parsed, requestedFiles) {
  if (!parsed) return -1;
  const roots = new Set((parsed.fileNames || []).map(pathKey));
  let score = 0;
  for (const file of requestedFiles) if (roots.has(pathKey(file))) score++;
  return score;
}

function discoverConfig(ts, sourceRoot, requestedFiles) {
  const explicit = String(process.env.DMS_TYPESCRIPT_TSCONFIG || '').trim();
  if (explicit) {
    const candidate = path.isAbsolute(explicit) ? explicit : path.resolve(sourceRoot, explicit);
    if (fs.existsSync(candidate)) return path.resolve(candidate);
  }

  const local = localConfigCandidates(sourceRoot);
  const canonical = local.find(value => path.basename(value).toLowerCase() === 'tsconfig.json');
  if (canonical) return canonical;
  if (local.length > 0) {
    const scored = local.map(configPath => {
      const loaded = readAndParseConfig(ts, configPath);
      return { configPath, score: requestedCoverage(loaded.parsed, requestedFiles) };
    }).sort((a, b) => b.score - a.score || a.configPath.localeCompare(b.configPath));
    return scored[0].configPath;
  }

  if (ts.findConfigFile) {
    const found = ts.findConfigFile(sourceRoot, ts.sys.fileExists, 'tsconfig.json');
    if (found) return path.resolve(found);
  }
  return '';
}

function resolveReferenceConfigPath(ts, reference, parentConfigPath) {
  try {
    if (ts.resolveProjectReferencePath) {
      const resolved = ts.resolveProjectReferencePath(reference);
      if (resolved) return path.resolve(resolved);
    }
  } catch (_) { /* fallback below */ }
  const raw = reference && reference.path ? String(reference.path) : '';
  if (!raw) return '';
  let candidate = path.resolve(path.dirname(parentConfigPath), raw);
  if (fs.existsSync(candidate) && fs.statSync(candidate).isDirectory()) candidate = path.join(candidate, 'tsconfig.json');
  if (!path.extname(candidate)) candidate += '.json';
  return candidate;
}


function isTypeScriptSourceFile(fileName) {
  const value = normalizeSlashes(fileName).toLowerCase();
  return /\.(?:ts|tsx|mts|cts)$/.test(value) && !/\.d\.(?:ts|mts|cts)$/.test(value);
}

function declarationExtensionForSource(fileName) {
  const lower = String(fileName || '').toLowerCase();
  if (lower.endsWith('.mts')) return '.d.mts';
  if (lower.endsWith('.cts')) return '.d.cts';
  return '.d.ts';
}

function withoutTypeScriptExtension(fileName) {
  return String(fileName || '').replace(/\.(?:tsx?|mts|cts)$/i, '');
}

function commonDirectoryForFiles(files, fallback) {
  const values = uniquePaths(files || []).map(value => path.dirname(path.resolve(value)));
  if (values.length === 0) return path.resolve(fallback || '.');
  let parts = normalizeSlashes(values[0]).split('/');
  for (const value of values.slice(1)) {
    const candidate = normalizeSlashes(value).split('/');
    let index = 0;
    while (index < parts.length && index < candidate.length) {
      const left = process.platform === 'win32' ? parts[index].toLowerCase() : parts[index];
      const right = process.platform === 'win32' ? candidate[index].toLowerCase() : candidate[index];
      if (left !== right) break;
      index++;
    }
    parts = parts.slice(0, index);
    if (parts.length === 0) break;
  }
  const joined = parts.join('/') || path.parse(values[0]).root;
  return path.resolve(joined);
}


function resolveProjectBuildInfoPath(ts, configPath, options) {
  if (!options || !(options.incremental || options.composite || options.tsBuildInfoFile)) return '';
  try {
    if (typeof ts.getTsBuildInfoEmitOutputFilePath === 'function') {
      const resolved = ts.getTsBuildInfoEmitOutputFilePath(options);
      if (resolved) return path.resolve(resolved);
    }
  } catch (_) { /* no guessing below unless explicitly configured */ }
  if (options.tsBuildInfoFile) return path.resolve(options.tsBuildInfoFile);
  return '';
}

function referenceProjectDescriptor(ts, configPath, parsed) {
  const options = parsed && parsed.options ? parsed.options : {};
  const sourceFiles = uniquePaths((parsed && parsed.fileNames || []).filter(isTypeScriptSourceFile));
  const configRoot = path.dirname(path.resolve(configPath));
  const rootDir = options.rootDir
    ? path.resolve(options.rootDir)
    : commonDirectoryForFiles(sourceFiles, configRoot);
  const declarationRoot = options.declarationDir
    ? path.resolve(options.declarationDir)
    : (options.outDir ? path.resolve(options.outDir) : '');
  const buildInfoPath = resolveProjectBuildInfoPath(ts, configPath, options);
  const mappings = [];
  for (const sourceFile of sourceFiles) {
    let relative = normalizeSlashes(path.relative(rootDir, sourceFile));
    if (!relative || relative === '.' || relative.startsWith('../')) {
      relative = path.basename(sourceFile);
    }
    const declarationRelative = withoutTypeScriptExtension(relative) + declarationExtensionForSource(sourceFile);
    const declarationFile = declarationRoot
      ? path.resolve(declarationRoot, declarationRelative)
      : path.resolve(path.dirname(sourceFile), path.basename(withoutTypeScriptExtension(sourceFile) + declarationExtensionForSource(sourceFile)));
    mappings.push({
      sourceFile: path.resolve(sourceFile),
      declarationFile,
      projectConfigPath: path.resolve(configPath),
      buildInfoPath
    });
  }
  return {
    configPath: path.resolve(configPath),
    root: configRoot,
    sourceFiles,
    mappings,
    composite: Boolean(options.composite),
    declaration: Boolean(options.declaration || options.composite),
    rootDir,
    declarationRoot,
    buildInfoPath,
    options: { ...options },
    projectReferences: parsed && parsed.projectReferences ? parsed.projectReferences : []
  };
}

function mergeReferenceMappings(projects) {
  const byDeclaration = new Map();
  const ambiguous = new Set();
  for (const project of projects || []) {
    for (const mapping of project.mappings || []) {
      const key = pathKey(mapping.declarationFile);
      const existing = byDeclaration.get(key);
      if (existing && pathKey(existing.sourceFile) !== pathKey(mapping.sourceFile)) {
        ambiguous.add(key);
        continue;
      }
      byDeclaration.set(key, mapping);
    }
  }
  for (const key of ambiguous) byDeclaration.delete(key);
  return {
    mappings: Array.from(byDeclaration.values()),
    ambiguousDeclarationKeys: ambiguous
  };
}

function collectReferenceGraph(ts, parentConfigPath, initialReferences) {
  const configPaths = [];
  const sourceFiles = [];
  const diagnostics = [];
  const roots = [];
  const projects = [];
  const queue = (initialReferences || []).map(reference => ({ reference, parentConfigPath }));
  const seen = new Set();
  const MAX_REFERENCE_CONFIGS = 128;

  while (queue.length > 0 && seen.size < MAX_REFERENCE_CONFIGS) {
    const item = queue.shift();
    const configPath = resolveReferenceConfigPath(ts, item.reference, item.parentConfigPath);
    if (!configPath) continue;
    const key = pathKey(configPath);
    if (seen.has(key)) continue;
    seen.add(key);
    configPaths.push(path.resolve(configPath));
    roots.push(path.dirname(path.resolve(configPath)));
    const loaded = readAndParseConfig(ts, configPath);
    diagnostics.push(...(loaded.diagnostics || []));
    if (!loaded.parsed) continue;
    sourceFiles.push(...(loaded.parsed.fileNames || []));
    projects.push(referenceProjectDescriptor(ts, configPath, loaded.parsed));
    for (const nested of loaded.parsed.projectReferences || []) {
      queue.push({ reference: nested, parentConfigPath: configPath });
    }
  }
  if (queue.length > 0) {
    diagnostics.push({
      category: ts.DiagnosticCategory ? ts.DiagnosticCategory.Warning : 0,
      code: 0,
      messageText: 'Se alcanzó el límite conservador de ' + MAX_REFERENCE_CONFIGS + ' tsconfig referenciados.'
    });
  }
  const mergedMappings = mergeReferenceMappings(projects);
  return {
    configPaths: uniquePaths(configPaths),
    sourceFiles: uniquePaths(sourceFiles),
    roots: uniquePaths(roots),
    projects,
    declarationMappings: mergedMappings.mappings,
    ambiguousDeclarationKeys: mergedMappings.ambiguousDeclarationKeys,
    diagnostics
  };
}

function standaloneOptions(ts, requestedFiles) {
  const hasTsx = requestedFiles.some(file => /\.tsx$/i.test(file));
  return {
    noEmit: true,
    skipLibCheck: true,
    target: ts.ScriptTarget.Latest,
    module: ts.ModuleKind.ESNext,
    moduleResolution: (ts.ModuleResolutionKind && (ts.ModuleResolutionKind.Bundler || ts.ModuleResolutionKind.Node10 || ts.ModuleResolutionKind.NodeJs)),
    experimentalDecorators: true,
    allowJs: false,
    ...(hasTsx && ts.JsxEmit ? { jsx: ts.JsxEmit.Preserve } : {})
  };
}

function pathAliasesForMetadata(options) {
  const out = {};
  const paths = options && options.paths && typeof options.paths === 'object' ? options.paths : {};
  for (const [key, values] of Object.entries(paths)) {
    out[key] = Array.isArray(values) ? values.map(String) : [String(values)];
  }
  return out;
}

function configMetadata(ts, mode, configPath, options, referenceGraph, rootNames, allProjectFiles, extras = {}) {
  const baseUrl = options && options.baseUrl ? path.resolve(options.baseUrl) : '';
  return {
    mode,
    configPath: configPath ? normalizeSlashes(path.resolve(configPath)) : '',
    solutionConfigPath: extras.solutionConfigPath ? normalizeSlashes(path.resolve(extras.solutionConfigPath)) : '',
    programContextId: extras.programContextId || '',
    programContextCount: Number(extras.programContextCount || 1),
    projectReferences: (referenceGraph && referenceGraph.configPaths || []).map(value => normalizeSlashes(value)),
    pathAliases: pathAliasesForMetadata(options || {}),
    baseUrl: baseUrl ? normalizeSlashes(baseUrl) : '',
    jsxMode: enumName(ts.JsxEmit, options && options.jsx),
    moduleResolution: enumName(ts.ModuleResolutionKind, options && options.moduleResolution),
    rootFileCount: (rootNames || []).length,
    contextFileCount: (allProjectFiles || []).length,
    referenceResolutionMode: extras.referenceResolutionMode || 'NONE',
    sourceRedirectCount: Number(extras.sourceRedirectCount || 0),
    declarationOutputCount: Number(extras.declarationOutputCount || 0),
    unbuiltReferenceCount: Number(extras.unbuiltReferenceCount || 0),
    compositeReferenceCount: Number(extras.compositeReferenceCount || 0),
    declarationCoherencePolicy: extras.declarationCoherencePolicy || 'AUTO',
    declarationFreshnessMode: extras.declarationFreshnessMode || 'NONE',
    freshDeclarationCount: Number(extras.freshDeclarationCount || 0),
    staleDeclarationCount: Number(extras.staleDeclarationCount || 0),
    unknownDeclarationFreshnessCount: Number(extras.unknownDeclarationFreshnessCount || 0),
    staleSourceRedirectCount: Number(extras.staleSourceRedirectCount || 0),
    buildGraphMode: extras.buildGraphMode || 'NONE',
    tsBuildInfoCount: Number(extras.tsBuildInfoCount || 0),
    usableTsBuildInfoCount: Number(extras.usableTsBuildInfoCount || 0),
    currentBuildInfoSourceCount: Number(extras.currentBuildInfoSourceCount || 0),
    changedBuildInfoSourceCount: Number(extras.changedBuildInfoSourceCount || 0),
    unknownBuildInfoSourceCount: Number(extras.unknownBuildInfoSourceCount || 0),
    freshnessEvidenceMode: extras.freshnessEvidenceMode || 'NONE',
    tsBuildInfoPaths: Array.isArray(extras.tsBuildInfoPaths) ? extras.tsBuildInfoPaths.map(normalizeSlashes) : [],
    transitiveInvalidationMode: extras.transitiveInvalidationMode || 'NONE',
    referencedMapEdgeCount: Number(extras.referencedMapEdgeCount || 0),
    publicSignatureChangedCount: Number(extras.publicSignatureChangedCount || 0),
    publicSignatureStableCount: Number(extras.publicSignatureStableCount || 0),
    publicSignatureUnknownCount: Number(extras.publicSignatureUnknownCount || 0),
    affectedFileCount: Number(extras.affectedFileCount || 0),
    transitivelyAffectedFileCount: Number(extras.transitivelyAffectedFileCount || 0),
    transitiveStaleDeclarationCount: Number(extras.transitiveStaleDeclarationCount || 0),
    affectedFilePaths: Array.isArray(extras.affectedFilePaths) ? extras.affectedFilePaths.map(normalizeSlashes) : [],
    crossProjectInvalidationMode: extras.crossProjectInvalidationMode || 'NONE',
    sourceDeclarationBridgeCount: Number(extras.sourceDeclarationBridgeCount || 0),
    crossProjectAffectedFileCount: Number(extras.crossProjectAffectedFileCount || 0),
    crossProjectAffectedFilePaths: Array.isArray(extras.crossProjectAffectedFilePaths)
      ? extras.crossProjectAffectedFilePaths.map(normalizeSlashes) : []
  };
}

function standaloneContext(ts, sourceRoot, requestedFiles, mode, configPath, warnings, extras = {}) {
  const options = standaloneOptions(ts, requestedFiles);
  const rootNames = uniquePaths(requestedFiles);
  const metadata = configMetadata(ts, mode, configPath || '', options,
    { configPaths: [] }, rootNames, rootNames, extras);
  return {
    mode,
    sourceRoot: path.resolve(sourceRoot),
    requestSourceRoot: path.resolve(sourceRoot),
    configPath: configPath ? path.resolve(configPath) : '',
    options,
    rootNames,
    projectReferences: [],
    referenceConfigPaths: [],
    referenceRoots: [],
    referenceProjects: [],
    declarationMappings: [],
    ambiguousDeclarationKeys: new Set(),
    declarationSourceByKey: new Map(),
    projectFiles: new Set(rootNames.map(pathKey)),
    configDiagnostics: [],
    warnings: warnings || [],
    metadata,
    declaredFileKeys: new Set(rootNames.map(pathKey)),
    assignedFiles: rootNames,
    programContextId: extras.programContextId || 'standalone'
  };
}

function createConfigContext(ts, configPath, solutionConfigPath, index) {
  const loaded = readAndParseConfig(ts, configPath);
  if (!loaded.parsed) {
    return {
      valid: false,
      configPath: path.resolve(configPath),
      diagnostics: loaded.diagnostics || []
    };
  }
  const parsed = loaded.parsed;
  const referenceGraph = collectReferenceGraph(ts, configPath, parsed.projectReferences || []);
  const options = { ...parsed.options, noEmit: true };
  const declaredFiles = uniquePaths(parsed.fileNames || []);
  const allProjectFiles = uniquePaths([...declaredFiles, ...referenceGraph.sourceFiles]);
  const contextId = 'tsconfig-' + String(index + 1);
  const existingDeclarations = (referenceGraph.declarationMappings || [])
    .filter(mapping => fs.existsSync(mapping.declarationFile)).length;
  const unbuiltMappings = (referenceGraph.declarationMappings || [])
    .filter(mapping => !fs.existsSync(mapping.declarationFile) && fs.existsSync(mapping.sourceFile)).length;
  const compositeReferences = (referenceGraph.projects || []).filter(project => project.composite).length;
  const metadata = configMetadata(ts, 'TSCONFIG', configPath, options, referenceGraph,
    declaredFiles, allProjectFiles, {
      solutionConfigPath,
      programContextId: contextId,
      programContextCount: 1,
      referenceResolutionMode: 'NONE',
      sourceRedirectCount: 0,
      declarationOutputCount: existingDeclarations,
      unbuiltReferenceCount: unbuiltMappings,
      compositeReferenceCount: compositeReferences
    });
  return {
    valid: true,
    mode: 'TSCONFIG',
    sourceRoot: path.dirname(path.resolve(configPath)),
    requestSourceRoot: '',
    configPath: path.resolve(configPath),
    options,
    rootNames: declaredFiles,
    projectReferences: parsed.projectReferences || [],
    referenceConfigPaths: referenceGraph.configPaths,
    referenceRoots: referenceGraph.roots,
    referenceProjects: referenceGraph.projects || [],
    declarationMappings: referenceGraph.declarationMappings || [],
    ambiguousDeclarationKeys: referenceGraph.ambiguousDeclarationKeys || new Set(),
    declarationSourceByKey: new Map((referenceGraph.declarationMappings || [])
      .map(mapping => [pathKey(mapping.declarationFile), mapping.sourceFile])),
    projectFiles: new Set(allProjectFiles.map(pathKey)),
    configDiagnostics: loaded.diagnostics || [],
    referenceDiagnostics: referenceGraph.diagnostics || [],
    warnings: [],
    metadata,
    declaredFileKeys: new Set(declaredFiles.map(pathKey)),
    assignedFiles: [],
    programContextId: contextId
  };
}

function contextDepth(context) {
  return pathKey(context.sourceRoot || path.dirname(context.configPath || '.')).split('/').length;
}

function selectContextForFile(contexts, fileName, rootContext) {
  const key = pathKey(fileName);
  const exact = contexts.filter(context => context.declaredFileKeys && context.declaredFileKeys.has(key));
  if (exact.length > 0) {
    return exact.sort((a, b) => contextDepth(b) - contextDepth(a)
      || String(a.configPath).localeCompare(String(b.configPath)))[0];
  }
  const containing = contexts.filter(context => isInside(fileName, context.sourceRoot));
  if (containing.length > 0) {
    return containing.sort((a, b) => contextDepth(b) - contextDepth(a)
      || String(a.configPath).localeCompare(String(b.configPath)))[0];
  }
  return rootContext || contexts[0] || null;
}

function buildProjectAnalysis(ts, input, requestedFiles) {
  const requestSourceRoot = path.resolve(input.sourceRoot || process.cwd());
  const warnings = [];
  const configPath = discoverConfig(ts, requestSourceRoot, requestedFiles);
  if (!configPath) {
    const standalone = standaloneContext(ts, requestSourceRoot, requestedFiles, 'STANDALONE', '', warnings, {
      programContextId: 'standalone', programContextCount: 1
    });
    return {
      mode: 'STANDALONE',
      sourceRoot: requestSourceRoot,
      contexts: [standalone],
      contextByFile: new Map(requestedFiles.map(file => [pathKey(file), standalone])),
      warnings,
      metadata: standalone.metadata
    };
  }

  const rootLoaded = readAndParseConfig(ts, configPath);
  if (!rootLoaded.parsed) {
    for (const diagnostic of rootLoaded.diagnostics || []) warnings.push('tsconfig: ' + diagnosticWithLocation(ts, diagnostic));
    warnings.push('No se pudo aplicar ' + normalizeSlashes(configPath) + '; se usó configuración TypeScript standalone.');
    const fallback = standaloneContext(ts, requestSourceRoot, requestedFiles, 'STANDALONE_FALLBACK', configPath, warnings, {
      solutionConfigPath: configPath, programContextId: 'standalone-fallback', programContextCount: 1
    });
    fallback.configDiagnostics = rootLoaded.diagnostics || [];
    return {
      mode: 'STANDALONE_FALLBACK', sourceRoot: requestSourceRoot, contexts: [fallback],
      contextByFile: new Map(requestedFiles.map(file => [pathKey(file), fallback])), warnings,
      metadata: fallback.metadata
    };
  }

  const rootReferenceGraph = collectReferenceGraph(ts, configPath, rootLoaded.parsed.projectReferences || []);
  for (const diagnostic of rootReferenceGraph.diagnostics || []) {
    warnings.push('project reference: ' + diagnosticWithLocation(ts, diagnostic));
  }
  const configPaths = uniquePaths([configPath, ...rootReferenceGraph.configPaths]);
  const contexts = [];
  for (let index = 0; index < configPaths.length; index++) {
    const context = createConfigContext(ts, configPaths[index], configPath, index);
    if (!context.valid) {
      for (const diagnostic of context.diagnostics || []) {
        warnings.push('tsconfig referenciado ' + normalizeSlashes(context.configPath) + ': ' + diagnosticWithLocation(ts, diagnostic));
      }
      continue;
    }
    context.requestSourceRoot = requestSourceRoot;
    for (const diagnostic of context.configDiagnostics || []) {
      warnings.push('tsconfig ' + normalizeSlashes(context.configPath) + ': ' + diagnosticWithLocation(ts, diagnostic));
    }
    for (const diagnostic of context.referenceDiagnostics || []) {
      warnings.push('project reference desde ' + normalizeSlashes(context.configPath) + ': ' + diagnosticWithLocation(ts, diagnostic));
    }
    if (context.ambiguousDeclarationKeys && context.ambiguousDeclarationKeys.size > 0) {
      warnings.push('El contexto ' + normalizeSlashes(context.configPath) + ' tiene '
        + context.ambiguousDeclarationKeys.size
        + ' outputs de declaración ambiguos; DMS no aplicará source redirect sobre ellos.');
    }
    contexts.push(context);
  }

  if (contexts.length === 0) {
    warnings.push('No quedó ningún tsconfig utilizable; se usó configuración TypeScript standalone.');
    const fallback = standaloneContext(ts, requestSourceRoot, requestedFiles, 'STANDALONE_FALLBACK', configPath, warnings, {
      solutionConfigPath: configPath, programContextId: 'standalone-fallback', programContextCount: 1
    });
    return {
      mode: 'STANDALONE_FALLBACK', sourceRoot: requestSourceRoot, contexts: [fallback],
      contextByFile: new Map(requestedFiles.map(file => [pathKey(file), fallback])), warnings,
      metadata: fallback.metadata
    };
  }

  const rootContext = contexts.find(context => pathKey(context.configPath) === pathKey(configPath)) || contexts[0];
  const contextByFile = new Map();
  for (const file of requestedFiles) {
    const selected = selectContextForFile(contexts, file, rootContext);
    if (!selected) continue;
    contextByFile.set(pathKey(file), selected);
    selected.assignedFiles.push(path.resolve(file));
  }

  const activeContexts = contexts.filter(context => context.assignedFiles.length > 0);
  if (activeContexts.length === 0) {
    rootContext.assignedFiles = uniquePaths(requestedFiles);
    for (const file of requestedFiles) contextByFile.set(pathKey(file), rootContext);
    activeContexts.push(rootContext);
  }

  const solutionStyle = (rootLoaded.parsed.projectReferences || []).length > 0
    && (activeContexts.length > 1 || activeContexts.some(context => pathKey(context.configPath) !== pathKey(configPath)));
  const mode = solutionStyle ? 'MULTI_TSCONFIG' : 'TSCONFIG';
  const programCount = activeContexts.length;

  for (const context of activeContexts) {
    context.mode = mode;
    context.rootNames = uniquePaths([...(context.rootNames || []), ...(context.assignedFiles || [])]);
    // projectFiles conserva el grafo referenciado y suma cualquier archivo solicitado fuera de include/exclude.
    const declaredAndAssigned = uniquePaths([...(context.rootNames || []), ...(context.assignedFiles || [])]);
    for (const value of declaredAndAssigned) context.projectFiles.add(pathKey(value));
    context.metadata = {
      ...context.metadata,
      mode,
      solutionConfigPath: solutionStyle ? normalizeSlashes(path.resolve(configPath)) : '',
      programContextId: context.programContextId,
      programContextCount: programCount,
      rootFileCount: context.rootNames.length,
      contextFileCount: context.projectFiles.size
    };
  }

  const overallMetadata = {
    ...rootContext.metadata,
    mode,
    configPath: normalizeSlashes(path.resolve(configPath)),
    solutionConfigPath: solutionStyle ? normalizeSlashes(path.resolve(configPath)) : '',
    programContextId: solutionStyle ? 'solution' : rootContext.programContextId,
    programContextCount: programCount,
    projectReferences: rootReferenceGraph.configPaths.map(value => normalizeSlashes(value)),
    contextFileCount: new Set(activeContexts.flatMap(context => Array.from(context.projectFiles))).size
  };

  return {
    mode,
    sourceRoot: requestSourceRoot,
    contexts: activeContexts,
    contextByFile,
    warnings,
    metadata: overallMetadata
  };
}


function referenceSourceForDeclaration(context, fileName) {
  if (!context || !fileName) return '';
  const key = pathKey(fileName);
  if (context.ambiguousDeclarationKeys && context.ambiguousDeclarationKeys.has(key)) return '';
  if (context.declarationSourceByKey && context.declarationSourceByKey.has(key)) {
    return context.declarationSourceByKey.get(key) || '';
  }
  return '';
}

function canonicalProjectFileName(context, fileName) {
  const source = referenceSourceForDeclaration(context, fileName);
  return source && fs.existsSync(source) ? path.resolve(source) : path.resolve(fileName);
}

function isInternalProjectFile(context, fileName) {
  if (!fileName) return false;
  const canonical = canonicalProjectFileName(context, fileName);
  const normalized = normalizeSlashes(canonical);
  if (normalized.includes('/node_modules/') && !referenceSourceForDeclaration(context, fileName)) return false;
  if (context.projectFiles.has(pathKey(canonical))) return true;
  if (isInside(canonical, context.sourceRoot)) return true;
  return (context.referenceRoots || []).some(root => isInside(canonical, root));
}

function moduleRelativePathForFile(context, fileName) {
  const absolute = canonicalProjectFileName(context, fileName);
  if (isInside(absolute, context.sourceRoot)) return normalizeSlashes(path.relative(context.sourceRoot, absolute));
  const roots = [...(context.referenceRoots || [])]
    .filter(root => isInside(absolute, root))
    .sort((a, b) => pathKey(b).length - pathKey(a).length);
  if (roots.length > 0) return normalizeSlashes(path.relative(roots[0], absolute));
  if (context.configPath && isInside(absolute, path.dirname(context.configPath))) {
    return normalizeSlashes(path.relative(path.dirname(context.configPath), absolute));
  }
  return normalizeSlashes(path.basename(absolute));
}

function moduleNameFromRelative(relativePath, namespaceStack) {
  const parent = normalizeSlashes(path.posix.dirname(normalizeSlashes(relativePath)));
  const base = parent === '.' ? '' : parent.split('/').filter(Boolean).join('.');
  const ns = (namespaceStack || []).filter(Boolean).join('.');
  return [base, ns].filter(Boolean).join('.');
}

function solutionPrefixForRoot(context, root) {
  const solutionConfigPath = context && context.metadata ? String(context.metadata.solutionConfigPath || '') : '';
  if (!solutionConfigPath || !root) return '';
  const solutionRoot = path.dirname(path.resolve(solutionConfigPath));
  const relative = normalizeSlashes(path.relative(solutionRoot, path.resolve(root)));
  if (!relative || relative === '.' || relative.startsWith('../')) return '';
  return relative.split('/').filter(Boolean).join('.');
}

function owningRootForFile(context, fileName) {
  const absolute = canonicalProjectFileName(context, fileName);
  const roots = [];
  if (context.sourceRoot && isInside(absolute, context.sourceRoot)) roots.push(context.sourceRoot);
  for (const root of context.referenceRoots || []) if (isInside(absolute, root)) roots.push(root);
  return roots.sort((a, b) => pathKey(b).length - pathKey(a).length)[0] || context.sourceRoot || '';
}

function internalModuleNameForFile(context, fileName) {
  const canonical = canonicalProjectFileName(context, fileName);
  const root = owningRootForFile(context, canonical);
  const relative = root ? normalizeSlashes(path.relative(root, canonical)) : moduleRelativePathForFile(context, canonical);
  const moduleName = moduleNameFromRelative(relative, []);
  const prefix = solutionPrefixForRoot(context, root);
  return [prefix, moduleName].filter(Boolean).join('.');
}

function symbolQualifiedName(ts, checker, bindingNode, context) {
  try {
    let symbol = checker.getSymbolAtLocation(bindingNode);
    if (!symbol) return '';
    if ((symbol.flags & ts.SymbolFlags.Alias) !== 0 && checker.getAliasedSymbol) {
      const aliased = checker.getAliasedSymbol(symbol);
      if (aliased) symbol = aliased;
    }
    const declarations = symbol.getDeclarations ? symbol.getDeclarations() || [] : [];
    for (const declaration of declarations) {
      const sourceFile = declaration.getSourceFile ? declaration.getSourceFile() : null;
      if (!sourceFile || !isInternalProjectFile(context, sourceFile.fileName)) continue;
      let name = '';
      if (declaration.name) name = safeText(declaration.name, sourceFile).replace(/^['"]|['"]$/g, '');
      if (!name || name === 'default') name = String(symbol.getName ? symbol.getName() : '').replace(/^['"]|['"]$/g, '');
      if (!name || name === 'default' || name === '__export') continue;
      const moduleName = internalModuleNameForFile(context, sourceFile.fileName);
      return moduleName ? moduleName + '.' + name : name;
    }
  } catch (_) { /* preserve import syntax fallback */ }
  return '';
}

function resolvedModulePrefix(ts, sourceFile, moduleName, context) {
  try {
    const result = ts.resolveModuleName(moduleName, sourceFile.fileName, context.options, ts.sys);
    const resolved = result && result.resolvedModule ? result.resolvedModule.resolvedFileName : '';
    if (resolved && isInternalProjectFile(context, resolved)) return internalModuleNameForFile(context, resolved);
  } catch (_) { /* fallback to literal module name */ }
  return '';
}

function importsFor(ts, sourceFile, checker, context) {
  const imports = [];
  for (const statement of sourceFile.statements) {
    if (ts.isImportDeclaration(statement) && statement.moduleSpecifier) {
      const moduleName = String(statement.moduleSpecifier.text || safeText(statement.moduleSpecifier, sourceFile)).replace(/^['"]|['"]$/g, '');
      const resolvedPrefix = resolvedModulePrefix(ts, sourceFile, moduleName, context);
      const clause = statement.importClause;
      if (!clause) {
        imports.push({ rawName: safeText(statement, sourceFile), qualifiedName: resolvedPrefix || moduleName, alias: '', wildcard: true, staticImport: false, span: spanOf(statement, sourceFile) });
        continue;
      }
      if (clause.name) {
        const actual = symbolQualifiedName(ts, checker, clause.name, context);
        imports.push({ rawName: safeText(statement, sourceFile), qualifiedName: actual || (resolvedPrefix ? resolvedPrefix + '.default' : moduleName + '.default'), alias: safeText(clause.name, sourceFile), wildcard: false, staticImport: false, span: spanOf(statement, sourceFile) });
      }
      const bindings = clause.namedBindings;
      if (bindings && ts.isNamespaceImport(bindings)) {
        imports.push({ rawName: safeText(statement, sourceFile), qualifiedName: resolvedPrefix || moduleName, alias: safeText(bindings.name, sourceFile), wildcard: true, staticImport: false, span: spanOf(statement, sourceFile) });
      } else if (bindings && ts.isNamedImports(bindings)) {
        for (const element of bindings.elements) {
          const imported = element.propertyName ? safeText(element.propertyName, sourceFile) : safeText(element.name, sourceFile);
          const actual = symbolQualifiedName(ts, checker, element.name, context);
          imports.push({ rawName: safeText(statement, sourceFile), qualifiedName: actual || (resolvedPrefix ? resolvedPrefix + '.' + imported : moduleName + '.' + imported), alias: safeText(element.name, sourceFile), wildcard: false, staticImport: false, span: spanOf(element, sourceFile) });
        }
      }
    } else if (ts.isImportEqualsDeclaration(statement)) {
      imports.push({ rawName: safeText(statement, sourceFile), qualifiedName: safeText(statement.moduleReference, sourceFile), alias: safeText(statement.name, sourceFile), wildcard: false, staticImport: false, span: spanOf(statement, sourceFile) });
    }
  }
  return imports;
}

function memberFromNode(ts, node, sourceFile, typeName) {
  const decorators = decoratorsOf(ts, node, sourceFile);
  const modifiers = modifierNames(ts, node);
  const visibility = visibilityOf(ts, node);
  if (ts.isPropertyDeclaration(node) || ts.isPropertySignature(node)) {
    const name = memberName(node, sourceFile, 'property');
    const type = node.type ? safeText(node.type, sourceFile) : '';
    return { kind: 'PROPERTY', name, type, signature: name + (node.questionToken ? '?' : '') + (type ? ': ' + type : ''), visibility, decorators, modifiers, span: spanOf(node, sourceFile) };
  }
  if (ts.isMethodDeclaration(node) || ts.isMethodSignature(node) || ts.isGetAccessorDeclaration(node) || ts.isSetAccessorDeclaration(node)) {
    const name = memberName(node, sourceFile, 'method');
    const params = (node.parameters || []).map(p => parameterText(p, sourceFile)).join(', ');
    const returnType = node.type ? safeText(node.type, sourceFile) : '';
    const signature = name + '(' + params + ')' + (returnType ? ': ' + returnType : '');
    return { kind: 'METHOD', name, type: returnType, signature, visibility, decorators, modifiers, span: spanOf(node, sourceFile) };
  }
  if (ts.isConstructorDeclaration(node)) {
    const params = (node.parameters || []).map(p => parameterText(p, sourceFile)).join(', ');
    return { kind: 'CONSTRUCTOR', name: typeName, type: '', signature: 'constructor(' + params + ')', visibility, decorators, modifiers, span: spanOf(node, sourceFile) };
  }
  if (ts.isEnumMember(node)) {
    const name = memberName(node, sourceFile, 'enumMember');
    return { kind: 'FIELD', name, type: '', signature: name, visibility: 'PUBLIC', decorators: [], modifiers: ['static', 'readonly'], span: spanOf(node, sourceFile) };
  }
  return null;
}

function relationRecord(sourceQualifiedName, target, kind, description, pattern, span, member) {
  return { sourceQualifiedName, target, kind, description, pattern, span, member: member || '' };
}

function relationsForType(ts, node, sourceFile, qualifiedName) {
  const relations = [];
  for (const clause of node.heritageClauses || []) {
    const kind = clause.token === ts.SyntaxKind.ExtendsKeyword ? 'EXTENDS' : 'IMPLEMENTS';
    for (const heritage of clause.types || []) {
      const target = simpleName(safeText(heritage.expression, sourceFile));
      if (target) relations.push(relationRecord(qualifiedName, target, kind, kind === 'EXTENDS' ? 'Herencia TypeScript detectada por Compiler API.' : 'Realización TypeScript detectada por Compiler API.', kind.toLowerCase(), spanOf(heritage, sourceFile), ''));
    }
  }
  const members = node.members || (node.type && ts.isTypeLiteralNode(node.type) ? node.type.members : []);
  for (const member of members) {
    if (ts.isPropertyDeclaration(member) || ts.isPropertySignature(member)) {
      for (const target of collectTypeNames(ts, member.type, sourceFile)) {
        relations.push(relationRecord(qualifiedName, target, 'ASSOCIATION', 'Asociación TypeScript detectada desde propiedad por Compiler API.', 'property-type', spanOf(member, sourceFile), memberName(member, sourceFile, '')));
      }
    }
    if (ts.isConstructorDeclaration(member)) {
      for (const parameter of member.parameters || []) {
        for (const target of collectTypeNames(ts, parameter.type, sourceFile)) {
          relations.push(relationRecord(qualifiedName, target, 'DEPENDENCY', 'Dependencia TypeScript detectada desde parámetro de constructor por Compiler API.', isParameterProperty(ts, parameter) ? 'constructor-parameter-property' : 'constructor-parameter', spanOf(parameter, sourceFile), safeText(parameter.name, sourceFile)));
        }
      }
    }
    if (ts.isMethodDeclaration(member) || ts.isMethodSignature(member) || ts.isGetAccessorDeclaration(member) || ts.isSetAccessorDeclaration(member)) {
      const targets = new Set();
      for (const parameter of member.parameters || []) for (const target of collectTypeNames(ts, parameter.type, sourceFile)) targets.add(target);
      for (const target of collectTypeNames(ts, member.type, sourceFile)) targets.add(target);
      for (const target of targets) {
        relations.push(relationRecord(qualifiedName, target, 'DEPENDENCY', 'Dependencia TypeScript detectada desde firma de método por Compiler API.', 'method-signature', spanOf(member, sourceFile), memberName(member, sourceFile, '')));
      }
    }
  }
  if (ts.isTypeAliasDeclaration(node)) {
    for (const target of collectTypeNames(ts, node.type, sourceFile)) {
      relations.push(relationRecord(qualifiedName, target, 'ASSOCIATION', 'Asociación TypeScript detectada desde type alias por Compiler API.', 'type-alias', spanOf(node.type, sourceFile), ''));
    }
  }
  return relations;
}

function declarationMembers(ts, node, sourceFile, typeName) {
  const members = [];
  const sourceMembers = node.members || (node.type && ts.isTypeLiteralNode(node.type) ? node.type.members : []);
  for (const child of sourceMembers) {
    const member = memberFromNode(ts, child, sourceFile, typeName);
    if (member) members.push(member);
    if (ts.isConstructorDeclaration(child)) {
      for (const parameter of child.parameters || []) {
        if (!isParameterProperty(ts, parameter)) continue;
        const name = safeText(parameter.name, sourceFile);
        const type = parameter.type ? safeText(parameter.type, sourceFile) : '';
        members.push({
          kind: 'PROPERTY', name, type,
          signature: name + (parameter.questionToken ? '?' : '') + (type ? ': ' + type : ''),
          visibility: visibilityOf(ts, parameter), decorators: decoratorsOf(ts, parameter, sourceFile),
          modifiers: modifierNames(ts, parameter), span: spanOf(parameter, sourceFile), parameterProperty: true
        });
      }
    }
  }
  return members;
}

function analyzeSourceFile(ts, sourceFile, relativePath, checker, context) {
  const imports = importsFor(ts, sourceFile, checker, context);
  const types = [];
  const relations = [];

  function visit(node, namespaceStack) {
    if (ts.isModuleDeclaration(node)) {
      const ns = safeText(node.name, sourceFile).replace(/^['"]|['"]$/g, '');
      let body = node.body;
      const stack = namespaceStack.concat(ns);
      while (body && ts.isModuleDeclaration(body)) {
        stack.push(safeText(body.name, sourceFile).replace(/^['"]|['"]$/g, ''));
        body = body.body;
      }
      if (body) visit(body, stack);
      return;
    }
    if (ts.isClassDeclaration(node) || ts.isInterfaceDeclaration(node) || ts.isEnumDeclaration(node) || ts.isTypeAliasDeclaration(node)) {
      const name = declarationName(ts, node, sourceFile);
      if (name) {
        const fileModuleName = internalModuleNameForFile(context, sourceFile.fileName);
        const namespaceName = (namespaceStack || []).filter(Boolean).join('.');
        const moduleName = [fileModuleName, namespaceName].filter(Boolean).join('.');
        const qualifiedName = moduleName ? moduleName + '.' + name : name;
        const decorators = decoratorsOf(ts, node, sourceFile);
        const metadata = {};
        if (ts.isTypeAliasDeclaration(node)) metadata.typeAliasForm = ts.isTypeLiteralNode(node.type) ? 'object' : 'expression';
        if (modifierNames(ts, node).includes('abstract')) metadata.abstractType = 'true';
        types.push({
          qualifiedName, simpleName: name, moduleName, kind: typeKind(ts, node),
          relativePath: normalizeSlashes(relativePath), packageName: moduleName,
          members: declarationMembers(ts, node, sourceFile, name), imports,
          decorators, modifiers: modifierNames(ts, node), metadata,
          span: spanOf(node, sourceFile)
        });
        relations.push(...relationsForType(ts, node, sourceFile, qualifiedName));
      }
    }
    ts.forEachChild(node, child => visit(child, namespaceStack));
  }

  visit(sourceFile, []);
  return { types, relations };
}


function extensionForSourceFile(ts, fileName) {
  const lower = String(fileName || '').toLowerCase();
  if (lower.endsWith('.tsx')) return ts.Extension && ts.Extension.Tsx ? ts.Extension.Tsx : '.tsx';
  if (lower.endsWith('.mts')) return ts.Extension && ts.Extension.Mts ? ts.Extension.Mts : '.mts';
  if (lower.endsWith('.cts')) return ts.Extension && ts.Extension.Cts ? ts.Extension.Cts : '.cts';
  return ts.Extension && ts.Extension.Ts ? ts.Extension.Ts : '.ts';
}

function normalizeDeclarationCoherencePolicy(value) {
  const normalized = String(value || 'AUTO').trim().replace(/[-\s]+/g, '_').toUpperCase();
  return new Set(['AUTO', 'SOURCE_FIRST', 'DECLARATION_FIRST']).has(normalized) ? normalized : 'AUTO';
}

function normalizeIncrementalBuildGraphSettings(value) {
  return {
    enabled: value && value.enabled !== false,
    maxBuildInfoBytes: Math.max(1024, Math.min(64 * 1024 * 1024, Number(value && value.maxBuildInfoBytes || 16 * 1024 * 1024))),
    requireCompilerVersionMatch: value && value.requireCompilerVersionMatch !== false
  };
}

function normalizeTransitiveInvalidationSettings(value) {
  return {
    enabled: value && value.enabled !== false,
    maxAffectedFiles: Math.max(1, Math.min(1000000, Number(value && value.maxAffectedFiles || 50000))),
    maxAffectedPathMetadata: Math.max(0, Math.min(2000, Number(value && value.maxAffectedPathMetadata || 100)))
  };
}

function absoluteBuildInfoFileName(buildInfoPath, rawName) {
  const value = String(rawName || '');
  if (!value) return '';
  return path.isAbsolute(value) ? path.resolve(value) : path.resolve(path.dirname(buildInfoPath), value);
}

function decodeReferencedFileIds(fileIdsList, encoded) {
  if (Array.isArray(encoded)) return encoded.map(Number).filter(Number.isInteger);
  const token = Number(encoded);
  if (!Number.isInteger(token)) return [];
  const oneBased = Array.isArray(fileIdsList) ? fileIdsList[token - 1] : undefined;
  if (Array.isArray(oneBased)) return oneBased.map(Number).filter(Number.isInteger);
  const zeroBased = Array.isArray(fileIdsList) ? fileIdsList[token] : undefined;
  if (Array.isArray(zeroBased)) return zeroBased.map(Number).filter(Number.isInteger);
  return [];
}

function parseReferencedMap(payload, fileNameById) {
  const dependencies = new Map();
  let edgeCount = 0;
  const fileIdsList = payload && Array.isArray(payload.fileIdsList) ? payload.fileIdsList : [];
  const referencedMap = payload && payload.referencedMap;

  function addEntry(rawSourceId, rawReferenced) {
    const sourceId = Number(rawSourceId);
    const sourceFile = fileNameById.get(sourceId);
    if (!sourceFile) return;
    const referencedIds = decodeReferencedFileIds(fileIdsList, rawReferenced);
    if (referencedIds.length === 0) return;
    const sourceKey = pathKey(sourceFile);
    const targets = dependencies.get(sourceKey) || new Set();
    for (const referencedId of referencedIds) {
      const referencedFile = fileNameById.get(Number(referencedId));
      if (!referencedFile) continue;
      const targetKey = pathKey(referencedFile);
      if (targetKey === sourceKey || targets.has(targetKey)) continue;
      targets.add(targetKey);
      edgeCount++;
    }
    if (targets.size > 0) dependencies.set(sourceKey, targets);
  }

  if (Array.isArray(referencedMap)) {
    for (const entry of referencedMap) {
      if (Array.isArray(entry) && entry.length >= 2) addEntry(entry[0], entry[1]);
    }
  } else if (referencedMap && typeof referencedMap === 'object') {
    for (const [sourceId, referenced] of Object.entries(referencedMap)) addEntry(sourceId, referenced);
  }
  return { dependencies, edgeCount };
}

function readTsBuildInfo(ts, project, settings) {
  const buildInfoPath = project && project.buildInfoPath ? path.resolve(project.buildInfoPath) : '';
  const base = {
    buildInfoPath,
    compilerVersion: '',
    sourceVersions: new Map(),
    sourceSignatures: new Map(),
    dependencies: new Map(),
    referencedEdgeCount: 0,
    state: settings.enabled ? 'NOT_CONFIGURED' : 'DISABLED'
  };
  if (!settings.enabled) return base;
  if (!buildInfoPath) return base;
  if (!fs.existsSync(buildInfoPath)) return { ...base, state: 'MISSING' };
  try {
    const stat = fs.statSync(buildInfoPath);
    if (!stat.isFile()) return { ...base, state: 'INVALID' };
    if (Number(stat.size) > settings.maxBuildInfoBytes) return { ...base, state: 'TOO_LARGE' };
    const raw = JSON.parse(fs.readFileSync(buildInfoPath, 'utf8'));
    const payload = raw && raw.program && typeof raw.program === 'object' ? raw.program : raw;
    const compilerVersion = String((raw && raw.version) || (payload && payload.version) || '');
    if (settings.requireCompilerVersionMatch && compilerVersion && String(ts.version || '') !== compilerVersion) {
      return { ...base, compilerVersion, state: 'VERSION_MISMATCH' };
    }
    const fileNames = payload && Array.isArray(payload.fileNames) ? payload.fileNames : [];
    const fileInfos = payload && Array.isArray(payload.fileInfos) ? payload.fileInfos : [];
    if (fileNames.length === 0 || fileNames.length !== fileInfos.length) {
      return { ...base, compilerVersion, state: 'UNSUPPORTED_FORMAT' };
    }
    const sourceVersions = new Map();
    const sourceSignatures = new Map();
    const fileNameById = new Map();
    for (let index = 0; index < fileNames.length; index++) {
      const absolute = absoluteBuildInfoFileName(buildInfoPath, fileNames[index]);
      if (!absolute) continue;
      fileNameById.set(index + 1, absolute);
      const info = fileInfos[index];
      const version = typeof info === 'string' ? info : (info && typeof info.version === 'string' ? info.version : '');
      const signature = info && typeof info === 'object' && typeof info.signature === 'string' ? info.signature : '';
      if (version) sourceVersions.set(pathKey(absolute), version);
      if (signature) sourceSignatures.set(pathKey(absolute), signature);
    }
    if (sourceVersions.size === 0) {
      return { ...base, compilerVersion, state: 'UNSUPPORTED_FORMAT' };
    }
    const referenced = parseReferencedMap(payload, fileNameById);
    return {
      ...base,
      compilerVersion,
      sourceVersions,
      sourceSignatures,
      dependencies: referenced.dependencies,
      referencedEdgeCount: referenced.edgeCount,
      state: 'USABLE'
    };
  } catch (_) {
    return { ...base, state: 'INVALID' };
  }
}

function currentSourceHash(ts, sourceFile) {
  if (!sourceFile || !fs.existsSync(sourceFile) || !(ts.sys && typeof ts.sys.createHash === 'function')) return '';
  try {
    return String(ts.sys.createHash(fs.readFileSync(sourceFile, 'utf8')) || '');
  } catch (_) {
    return '';
  }
}

function buildInfoSourceEvidence(ts, buildInfo, sourceFile) {
  if (!buildInfo || buildInfo.state !== 'USABLE') return { state: 'UNKNOWN', buildInfoState: buildInfo ? buildInfo.state : 'NONE' };
  const storedVersion = buildInfo.sourceVersions.get(pathKey(sourceFile));
  if (!storedVersion) return { state: 'UNTRACKED', buildInfoState: buildInfo.state };
  const currentVersion = currentSourceHash(ts, sourceFile);
  if (!currentVersion) return { state: 'UNKNOWN', buildInfoState: 'HASH_UNAVAILABLE' };
  return {
    state: currentVersion === storedVersion ? 'CURRENT' : 'CHANGED',
    buildInfoState: buildInfo.state
  };
}

function collectIncrementalBuildGraph(ts, context, settings, warnings) {
  const projectCandidates = [];
  if (context.configPath) {
    const currentProject = referenceProjectDescriptor(ts, context.configPath, {
      options: context.options || {},
      fileNames: context.rootNames || [],
      projectReferences: context.projectReferences || []
    });
    // El proyecto activo solo se incorpora al grafo incremental si su build info existe.
    // Esto preserva la semántica histórica de conteo y evita anunciar evidencia inexistente.
    if (currentProject.buildInfoPath && fs.existsSync(currentProject.buildInfoPath)) {
      projectCandidates.push(currentProject);
    }
  }
  projectCandidates.push(...(context.referenceProjects || []));
  const projectsByConfig = new Map();
  for (const project of projectCandidates) {
    if (!project || !project.configPath) continue;
    projectsByConfig.set(pathKey(project.configPath), project);
  }
  const projects = Array.from(projectsByConfig.values());
  const byConfig = new Map();
  const byBuildInfoPath = new Map();
  const paths = new Set();
  const dependencies = new Map();
  const reverseDependencies = new Map();
  const uniqueEdges = new Set();
  let usableCount = 0;
  let unusableCount = 0;

  function mergeDependencies(evidence) {
    if (!evidence || evidence.state !== 'USABLE' || !(evidence.dependencies instanceof Map)) return;
    for (const [sourceKey, targets] of evidence.dependencies.entries()) {
      const direct = dependencies.get(sourceKey) || new Set();
      for (const targetKey of targets || []) {
        const edgeKey = sourceKey + '\u0000' + targetKey;
        if (uniqueEdges.has(edgeKey)) continue;
        uniqueEdges.add(edgeKey);
        direct.add(targetKey);
        const reverse = reverseDependencies.get(targetKey) || new Set();
        reverse.add(sourceKey);
        reverseDependencies.set(targetKey, reverse);
      }
      if (direct.size > 0) dependencies.set(sourceKey, direct);
    }
  }

  for (const project of projects) {
    const buildInfoPath = project.buildInfoPath ? path.resolve(project.buildInfoPath) : '';
    if (buildInfoPath) paths.add(normalizeSlashes(buildInfoPath));
    let evidence = buildInfoPath ? byBuildInfoPath.get(pathKey(buildInfoPath)) : null;
    if (!evidence) {
      evidence = readTsBuildInfo(ts, project, settings);
      if (buildInfoPath) byBuildInfoPath.set(pathKey(buildInfoPath), evidence);
      if (evidence.state === 'USABLE') usableCount++;
      else if (buildInfoPath && !['MISSING', 'NOT_CONFIGURED', 'DISABLED'].includes(evidence.state)) unusableCount++;
      if (buildInfoPath && evidence.state === 'VERSION_MISMATCH') {
        warnings.push('Se ignoró ' + normalizeSlashes(buildInfoPath)
          + ' porque fue generado con TypeScript ' + (evidence.compilerVersion || 'desconocido')
          + ' y el runtime activo es ' + String(ts.version || 'desconocido') + '; se usará evidencia fallback.');
      } else if (buildInfoPath && ['INVALID', 'TOO_LARGE', 'UNSUPPORTED_FORMAT'].includes(evidence.state)) {
        warnings.push('Se ignoró ' + normalizeSlashes(buildInfoPath)
          + ' como evidencia incremental (' + evidence.state + '); se usará evidencia fallback.');
      }
    }
    byConfig.set(pathKey(project.configPath), evidence || { state: 'NOT_CONFIGURED', sourceVersions: new Map() });
    mergeDependencies(evidence);
  }

  // Tanda 019: un build info consumidor puede conocer solo el .d.ts de otro proyecto.
  // Construimos puentes sintéticos source -> consumidores(del declaration output) sin
  // mezclar ni reescribir el grafo raw de TypeScript. Así la invalidación puede cruzar
  // project references y sigue siendo auditable por separado.
  const fileProjectByKey = new Map();
  for (const project of projects) {
    const configKey = pathKey(project.configPath || '');
    for (const sourceFile of project.sourceFiles || []) {
      fileProjectByKey.set(pathKey(sourceFile), configKey);
    }
  }
  for (const mapping of context.declarationMappings || []) {
    const configKey = pathKey(mapping.projectConfigPath || '');
    fileProjectByKey.set(pathKey(mapping.sourceFile), configKey);
    fileProjectByKey.set(pathKey(mapping.declarationFile), configKey);
  }

  const sourceDeclarationDependents = new Map();
  const sourceDeclarationBridgeEdges = new Set();
  const crossProjectBridgeEdges = new Set();
  for (const mapping of context.declarationMappings || []) {
    const declarationKey = pathKey(mapping.declarationFile);
    if (context.ambiguousDeclarationKeys && context.ambiguousDeclarationKeys.has(declarationKey)) continue;
    const sourceKey = pathKey(mapping.sourceFile);
    const dependents = reverseDependencies.get(declarationKey) || new Set();
    for (const dependentKey of dependents) {
      if (!dependentKey || dependentKey === sourceKey) continue;
      const bridgeEdgeKey = sourceKey + '\u0000' + dependentKey;
      if (sourceDeclarationBridgeEdges.has(bridgeEdgeKey)) continue;
      sourceDeclarationBridgeEdges.add(bridgeEdgeKey);
      const bridged = sourceDeclarationDependents.get(sourceKey) || new Set();
      bridged.add(dependentKey);
      sourceDeclarationDependents.set(sourceKey, bridged);
      const producerProject = fileProjectByKey.get(sourceKey) || '';
      const consumerProject = fileProjectByKey.get(dependentKey) || '';
      if (producerProject && consumerProject && producerProject !== consumerProject) {
        crossProjectBridgeEdges.add(bridgeEdgeKey);
      }
    }
  }

  let ambiguousBridgeTargetCount = 0;
  for (const ambiguousKey of context.ambiguousDeclarationKeys || []) {
    if ((reverseDependencies.get(ambiguousKey) || new Set()).size > 0) ambiguousBridgeTargetCount++;
  }
  if (ambiguousBridgeTargetCount > 0) {
    warnings.push('No se propagó invalidación incremental a través de '
      + ambiguousBridgeTargetCount
      + ' declaration output(s) ambiguos; el análisis cross-project quedó conservador y parcial.');
  }

  let mode = 'NONE';
  if (!settings.enabled) mode = 'DISABLED';
  else if (usableCount > 0 && unusableCount > 0) mode = 'PARTIAL';
  else if (usableCount > 0) mode = 'INCREMENTAL';
  else if (unusableCount > 0) mode = 'UNUSABLE';

  return {
    byConfig,
    mode,
    tsBuildInfoPaths: Array.from(paths).sort(),
    tsBuildInfoCount: paths.size,
    usableTsBuildInfoCount: usableCount,
    dependencies,
    reverseDependencies,
    referencedMapEdgeCount: uniqueEdges.size,
    sourceDeclarationDependents,
    sourceDeclarationBridgeEdges,
    crossProjectBridgeEdges,
    sourceDeclarationBridgeCount: sourceDeclarationBridgeEdges.size,
    crossProjectBridgeCount: crossProjectBridgeEdges.size,
    ambiguousBridgeTargetCount,
    fileProjectByKey
  };
}

function incrementalEvidenceForMapping(ts, buildGraph, mapping) {
  const configKey = pathKey(mapping && mapping.projectConfigPath || '');
  const buildInfo = buildGraph && buildGraph.byConfig ? buildGraph.byConfig.get(configKey) : null;
  return buildInfoSourceEvidence(ts, buildInfo, mapping && mapping.sourceFile);
}

function hashText(ts, text) {
  if (!(ts.sys && typeof ts.sys.createHash === 'function')) return '';
  try {
    return String(ts.sys.createHash(String(text == null ? '' : text)) || '');
  } catch (_) {
    return '';
  }
}

function existingDeclarationSignature(ts, declarationFile) {
  if (!declarationFile || !fs.existsSync(declarationFile)) return '';
  try {
    return hashText(ts, fs.readFileSync(declarationFile, 'utf8'));
  } catch (_) {
    return '';
  }
}

function signatureProgramForProject(ts, project, cache) {
  const configKey = pathKey(project && project.configPath || '');
  if (!configKey || !project || !Array.isArray(project.sourceFiles) || project.sourceFiles.length === 0) return null;
  if (cache.has(configKey)) return cache.get(configKey);
  try {
    const options = {
      ...(project.options || {}),
      noEmit: false,
      noEmitOnError: false,
      declaration: true,
      emitDeclarationOnly: true,
      declarationMap: false,
      sourceMap: false,
      incremental: false,
      composite: false,
      tsBuildInfoFile: undefined
    };
    const host = ts.createCompilerHost(options, true);
    const program = ts.createProgram({
      rootNames: uniquePaths(project.sourceFiles || []),
      options,
      projectReferences: project.projectReferences || [],
      host
    });
    cache.set(configKey, program);
    return program;
  } catch (_) {
    cache.set(configKey, null);
    return null;
  }
}

function currentDeclarationSignature(ts, project, sourceFileName, programCache) {
  const program = signatureProgramForProject(ts, project, programCache);
  if (!program) return '';
  const sourceFile = program.getSourceFile(path.resolve(sourceFileName));
  if (!sourceFile) return '';
  const outputs = [];
  try {
    program.emit(sourceFile, (fileName, text) => {
      if (/\.d\.(?:ts|mts|cts)$/i.test(String(fileName || ''))) outputs.push(String(text || ''));
    }, undefined, true);
  } catch (_) {
    return '';
  }
  if (outputs.length !== 1) return '';
  return hashText(ts, outputs[0]);
}

function analyzeTransitiveInvalidation(ts, context, buildGraph, settings, warnings) {
  const disabled = !settings.enabled;
  const result = {
    mode: disabled ? 'DISABLED' : 'NONE',
    signatureStateBySource: new Map(),
    freshnessOverrideBySource: new Map(),
    directChangedSources: new Set(),
    affectedSources: new Set(),
    transitivelyAffectedSources: new Set(),
    crossProjectAffectedSources: new Set(),
    crossProjectInvalidationMode: 'NONE',
    crossProjectTransitive: false,
    publicSignatureChangedCount: 0,
    publicSignatureStableCount: 0,
    publicSignatureUnknownCount: 0,
    transitiveStaleDeclarationCount: 0,
    affectedFilePaths: [],
    crossProjectAffectedFilePaths: [],
    truncated: false
  };
  if (disabled || !buildGraph || buildGraph.usableTsBuildInfoCount === 0) return result;

  const projectsByConfig = new Map((context.referenceProjects || [])
    .map(project => [pathKey(project.configPath), project]));
  const programCache = new Map();

  for (const mapping of context.declarationMappings || []) {
    const sourceKey = pathKey(mapping.sourceFile);
    const configKey = pathKey(mapping.projectConfigPath || '');
    const buildInfo = buildGraph.byConfig.get(configKey);
    if (!buildInfo || buildInfo.state !== 'USABLE') continue;
    const sourceEvidence = buildInfoSourceEvidence(ts, buildInfo, mapping.sourceFile);
    if (sourceEvidence.state !== 'CHANGED') continue;
    const storedSignature = buildInfo.sourceSignatures && buildInfo.sourceSignatures.get(sourceKey);
    if (!storedSignature) {
      result.signatureStateBySource.set(sourceKey, 'UNKNOWN');
      result.publicSignatureUnknownCount++;
      continue;
    }
    const project = projectsByConfig.get(configKey);
    const currentSignature = project ? currentDeclarationSignature(ts, project, mapping.sourceFile, programCache) : '';
    if (!currentSignature) {
      result.signatureStateBySource.set(sourceKey, 'UNKNOWN');
      result.publicSignatureUnknownCount++;
      continue;
    }
    if (currentSignature === storedSignature) {
      result.signatureStateBySource.set(sourceKey, 'STABLE');
      result.publicSignatureStableCount++;
      const outputSignature = existingDeclarationSignature(ts, mapping.declarationFile);
      if (outputSignature && outputSignature === storedSignature) {
        result.freshnessOverrideBySource.set(sourceKey, { status: 'FRESH', basis: 'TSBUILDINFO_SIGNATURE' });
      } else if (fs.existsSync(mapping.declarationFile)) {
        result.freshnessOverrideBySource.set(sourceKey, { status: 'STALE', basis: 'TSBUILDINFO_SIGNATURE' });
      }
    } else {
      result.signatureStateBySource.set(sourceKey, 'CHANGED');
      result.publicSignatureChangedCount++;
      result.directChangedSources.add(sourceKey);
      result.freshnessOverrideBySource.set(sourceKey, { status: 'STALE', basis: 'TSBUILDINFO_SIGNATURE' });
    }
  }

  if (result.directChangedSources.size > 0) {
    const queue = Array.from(result.directChangedSources)
      .map(sourceKey => ({ sourceKey, depth: 0, crossedProjectBoundary: false }));
    const crossedState = new Map();
    for (const sourceKey of result.directChangedSources) {
      result.affectedSources.add(sourceKey);
      crossedState.set(sourceKey, false);
    }

    while (queue.length > 0) {
      const item = queue.shift();
      const changed = item.sourceKey;
      const neighbors = new Map();
      for (const dependent of buildGraph.reverseDependencies.get(changed) || []) {
        neighbors.set(dependent, { bridge: false });
      }
      for (const dependent of buildGraph.sourceDeclarationDependents.get(changed) || []) {
        neighbors.set(dependent, { bridge: true });
      }

      for (const [dependent, edge] of neighbors.entries()) {
        const edgeKey = changed + '\u0000' + dependent;
        const currentProject = buildGraph.fileProjectByKey.get(changed) || '';
        const dependentProject = buildGraph.fileProjectByKey.get(dependent) || '';
        const normalCrossProject = !edge.bridge && currentProject && dependentProject
          && currentProject !== dependentProject;
        const bridgeCrossProject = edge.bridge && buildGraph.crossProjectBridgeEdges.has(edgeKey);
        const crossesNow = normalCrossProject || bridgeCrossProject;
        const nextCrossed = item.crossedProjectBoundary || crossesNow;
        const nextDepth = item.depth + 1;
        const alreadyAffected = result.affectedSources.has(dependent);

        if (!alreadyAffected) {
          if (result.affectedSources.size >= settings.maxAffectedFiles) {
            result.truncated = true;
            queue.length = 0;
            break;
          }
          result.affectedSources.add(dependent);
          result.transitivelyAffectedSources.add(dependent);
          crossedState.set(dependent, nextCrossed);
          if (nextCrossed) result.crossProjectAffectedSources.add(dependent);
          if (nextCrossed && (item.crossedProjectBoundary || item.depth > 0)) {
            result.crossProjectTransitive = true;
          }
          queue.push({ sourceKey: dependent, depth: nextDepth, crossedProjectBoundary: nextCrossed });
          continue;
        }

        // El archivo ya era affected por otra ruta, pero una ruta nueva puede demostrar que
        // la afectación sí cruzó un límite de proyecto. Reencolamos solo al mejorar ese estado.
        const wasCrossed = crossedState.get(dependent) === true;
        if (nextCrossed && !wasCrossed) {
          crossedState.set(dependent, true);
          result.crossProjectAffectedSources.add(dependent);
          if (item.crossedProjectBoundary || item.depth > 0) result.crossProjectTransitive = true;
          queue.push({ sourceKey: dependent, depth: nextDepth, crossedProjectBoundary: true });
        }
      }
    }
  }

  let transitiveStaleDeclarationCount = 0;
  for (const mapping of context.declarationMappings || []) {
    const sourceKey = pathKey(mapping.sourceFile);
    if (!result.transitivelyAffectedSources.has(sourceKey)) continue;
    if (result.signatureStateBySource.get(sourceKey) === 'STABLE') continue;
    result.freshnessOverrideBySource.set(sourceKey, { status: 'STALE', basis: 'TSBUILDINFO_TRANSITIVE' });
    if (fs.existsSync(mapping.declarationFile)) transitiveStaleDeclarationCount++;
  }
  result.transitiveStaleDeclarationCount = transitiveStaleDeclarationCount;

  const normalizedAffected = Array.from(result.affectedSources)
    .map(value => normalizeSlashes(value))
    .sort();
  result.affectedFilePaths = normalizedAffected.slice(0, settings.maxAffectedPathMetadata);
  const normalizedCrossProjectAffected = Array.from(result.crossProjectAffectedSources)
    .map(value => normalizeSlashes(value))
    .sort();
  result.crossProjectAffectedFilePaths = normalizedCrossProjectAffected.slice(0, settings.maxAffectedPathMetadata);

  if (result.truncated) result.mode = 'TRUNCATED';
  else if (result.publicSignatureChangedCount > 0 && result.transitivelyAffectedSources.size > 0) result.mode = 'TRANSITIVE';
  else if (result.publicSignatureChangedCount > 0) result.mode = 'DIRECT';
  else if (result.publicSignatureStableCount > 0 && result.publicSignatureUnknownCount > 0) result.mode = 'PARTIAL';
  else if (result.publicSignatureStableCount > 0) result.mode = 'SIGNATURE_STABLE';
  else if (result.publicSignatureUnknownCount > 0) result.mode = 'UNKNOWN';

  if (buildGraph.ambiguousBridgeTargetCount > 0) {
    result.crossProjectInvalidationMode = 'PARTIAL';
  } else if (result.crossProjectAffectedSources.size > 0) {
    if (result.truncated) result.crossProjectInvalidationMode = 'TRUNCATED';
    else if (result.crossProjectTransitive) result.crossProjectInvalidationMode = 'TRANSITIVE';
    else result.crossProjectInvalidationMode = 'DIRECT';
  }

  if (result.truncated) {
    warnings.push('La clausura transitiva TypeScript alcanzó el límite conservador de '
      + settings.maxAffectedFiles + ' archivos; el análisis quedó truncado y no se asumió completitud.');
  }
  return result;
}

function declarationFreshness(ts, mapping, toleranceMillis, incrementalEvidence) {
  if (!mapping || !mapping.declarationFile || !fs.existsSync(mapping.declarationFile)) {
    return { status: 'MISSING', basis: 'NONE' };
  }
  if (!mapping.sourceFile || !fs.existsSync(mapping.sourceFile)) {
    return { status: 'UNKNOWN', basis: 'NONE' };
  }
  if (incrementalEvidence && incrementalEvidence.state === 'CURRENT') {
    return { status: 'FRESH', basis: 'TSBUILDINFO' };
  }
  if (incrementalEvidence && incrementalEvidence.state === 'CHANGED') {
    return { status: 'STALE', basis: 'TSBUILDINFO' };
  }
  try {
    const sourceMtime = Number(fs.statSync(mapping.sourceFile).mtimeMs);
    const declarationMtime = Number(fs.statSync(mapping.declarationFile).mtimeMs);
    if (!Number.isFinite(sourceMtime) || !Number.isFinite(declarationMtime)) return { status: 'UNKNOWN', basis: 'NONE' };
    return {
      status: sourceMtime > declarationMtime + Math.max(0, Number(toleranceMillis || 0)) ? 'STALE' : 'FRESH',
      basis: 'TIMESTAMP'
    };
  } catch (_) {
    return { status: 'UNKNOWN', basis: 'NONE' };
  }
}

function createReferenceResolutionState(ts, context, coherence, buildGraphSettings, transitiveSettings, warnings) {
  const byDeclaration = new Map();
  const freshnessByDeclaration = new Map();
  const freshnessBasisByDeclaration = new Map();
  let existingDeclarationCount = 0;
  let unbuiltReferenceCount = 0;
  let freshDeclarationCount = 0;
  let staleDeclarationCount = 0;
  let unknownDeclarationFreshnessCount = 0;
  let currentBuildInfoSourceCount = 0;
  let changedBuildInfoSourceCount = 0;
  let unknownBuildInfoSourceCount = 0;
  let tsBuildInfoFreshnessEvidenceCount = 0;
  let timestampFreshnessEvidenceCount = 0;
  const policy = normalizeDeclarationCoherencePolicy(coherence && coherence.policy);
  const freshnessToleranceMillis = Math.max(0, Math.min(60000, Number(coherence && coherence.freshnessToleranceMillis || 0)));
  const buildGraph = collectIncrementalBuildGraph(ts, context, buildGraphSettings, warnings);
  const transitiveInvalidation = analyzeTransitiveInvalidation(ts, context, buildGraph, transitiveSettings, warnings);

  for (const mapping of context.declarationMappings || []) {
    const key = pathKey(mapping.declarationFile);
    if (context.ambiguousDeclarationKeys && context.ambiguousDeclarationKeys.has(key)) continue;
    byDeclaration.set(key, mapping);
    const incrementalEvidence = incrementalEvidenceForMapping(ts, buildGraph, mapping);
    if (incrementalEvidence.state === 'CURRENT') currentBuildInfoSourceCount++;
    else if (incrementalEvidence.state === 'CHANGED') changedBuildInfoSourceCount++;
    else unknownBuildInfoSourceCount++;
    const inferredFreshness = declarationFreshness(ts, mapping, freshnessToleranceMillis, incrementalEvidence);
    const freshnessResult = transitiveInvalidation.freshnessOverrideBySource.get(pathKey(mapping.sourceFile)) || inferredFreshness;
    const freshness = freshnessResult.status;
    freshnessByDeclaration.set(key, freshness);
    freshnessBasisByDeclaration.set(key, freshnessResult.basis);
    if (String(freshnessResult.basis || '').startsWith('TSBUILDINFO')) tsBuildInfoFreshnessEvidenceCount++;
    else if (freshnessResult.basis === 'TIMESTAMP') timestampFreshnessEvidenceCount++;
    if (freshness === 'MISSING') {
      if (fs.existsSync(mapping.sourceFile)) unbuiltReferenceCount++;
    } else {
      existingDeclarationCount++;
      if (freshness === 'FRESH') freshDeclarationCount++;
      else if (freshness === 'STALE') staleDeclarationCount++;
      else unknownDeclarationFreshnessCount++;
    }
  }
  return {
    byDeclaration,
    freshnessByDeclaration,
    freshnessBasisByDeclaration,
    existingDeclarationCount,
    unbuiltReferenceCount,
    freshDeclarationCount,
    staleDeclarationCount,
    unknownDeclarationFreshnessCount,
    currentBuildInfoSourceCount,
    changedBuildInfoSourceCount,
    unknownBuildInfoSourceCount,
    tsBuildInfoFreshnessEvidenceCount,
    timestampFreshnessEvidenceCount,
    buildGraph,
    transitiveInvalidation,
    compositeReferenceCount: (context.referenceProjects || []).filter(project => project.composite).length,
    redirectedDeclarations: new Set(),
    staleRedirectedDeclarations: new Set(),
    policy,
    freshnessToleranceMillis,
    disableSourceRedirect: Boolean(context.options && context.options.disableSourceOfProjectReferenceRedirect)
  };
}

function shouldRedirectDeclaration(state, mapping) {
  if (!mapping || state.disableSourceRedirect || !fs.existsSync(mapping.sourceFile)) return false;
  const key = pathKey(mapping.declarationFile);
  const freshness = state.freshnessByDeclaration.get(key) || declarationFreshness(null, mapping, state.freshnessToleranceMillis, null).status;
  if (freshness === 'MISSING') return true;
  if (state.policy === 'SOURCE_FIRST') return true;
  if (state.policy === 'DECLARATION_FIRST') return false;
  return freshness === 'STALE';
}

function declarationFreshnessMode(state) {
  const staleRedirected = state.staleRedirectedDeclarations.size;
  if (state.existingDeclarationCount === 0) return state.unbuiltReferenceCount > 0 ? 'NO_OUTPUT' : 'NONE';
  const signals = [];
  if (state.freshDeclarationCount > 0) signals.push('FRESH');
  if (state.unknownDeclarationFreshnessCount > 0) signals.push('UNKNOWN');
  if (state.staleDeclarationCount > 0) {
    if (staleRedirected >= state.staleDeclarationCount) signals.push('STALE_REDIRECTED');
    else if (staleRedirected === 0) signals.push('STALE_ACCEPTED');
    else signals.push('STALE_PARTIAL_REDIRECT');
  }
  return signals.length === 1 ? signals[0] : 'MIXED';
}

function referenceResolutionMetadata(state) {
  const redirected = state.redirectedDeclarations.size;
  const redirectedExisting = Array.from(state.redirectedDeclarations)
    .filter(key => (state.freshnessByDeclaration.get(key) || '') !== 'MISSING').length;
  const usedDeclarationOutputs = Math.max(0, state.existingDeclarationCount - redirectedExisting);
  let mode = 'NONE';
  if (state.disableSourceRedirect && state.unbuiltReferenceCount > 0) mode = 'SOURCE_REDIRECT_DISABLED';
  else if (redirected > 0 && usedDeclarationOutputs > 0) mode = 'MIXED';
  else if (redirected > 0) mode = 'SOURCE_REDIRECT';
  else if (usedDeclarationOutputs > 0) mode = 'DECLARATION_OUTPUT';
  let freshnessEvidenceMode = 'NONE';
  if (state.tsBuildInfoFreshnessEvidenceCount > 0 && state.timestampFreshnessEvidenceCount > 0) freshnessEvidenceMode = 'MIXED';
  else if (state.tsBuildInfoFreshnessEvidenceCount > 0) freshnessEvidenceMode = 'TSBUILDINFO';
  else if (state.timestampFreshnessEvidenceCount > 0) freshnessEvidenceMode = 'TIMESTAMP';
  return {
    referenceResolutionMode: mode,
    sourceRedirectCount: redirected,
    declarationOutputCount: state.existingDeclarationCount,
    unbuiltReferenceCount: state.unbuiltReferenceCount,
    compositeReferenceCount: state.compositeReferenceCount,
    declarationCoherencePolicy: state.policy,
    declarationFreshnessMode: declarationFreshnessMode(state),
    freshDeclarationCount: state.freshDeclarationCount,
    staleDeclarationCount: state.staleDeclarationCount,
    unknownDeclarationFreshnessCount: state.unknownDeclarationFreshnessCount,
    staleSourceRedirectCount: state.staleRedirectedDeclarations.size,
    buildGraphMode: state.buildGraph.mode,
    tsBuildInfoCount: state.buildGraph.tsBuildInfoCount,
    usableTsBuildInfoCount: state.buildGraph.usableTsBuildInfoCount,
    currentBuildInfoSourceCount: state.currentBuildInfoSourceCount,
    changedBuildInfoSourceCount: state.changedBuildInfoSourceCount,
    unknownBuildInfoSourceCount: state.unknownBuildInfoSourceCount,
    freshnessEvidenceMode,
    tsBuildInfoPaths: state.buildGraph.tsBuildInfoPaths,
    transitiveInvalidationMode: state.transitiveInvalidation.mode,
    referencedMapEdgeCount: state.buildGraph.referencedMapEdgeCount,
    publicSignatureChangedCount: state.transitiveInvalidation.publicSignatureChangedCount,
    publicSignatureStableCount: state.transitiveInvalidation.publicSignatureStableCount,
    publicSignatureUnknownCount: state.transitiveInvalidation.publicSignatureUnknownCount,
    affectedFileCount: state.transitiveInvalidation.affectedSources.size,
    transitivelyAffectedFileCount: state.transitiveInvalidation.transitivelyAffectedSources.size,
    transitiveStaleDeclarationCount: state.transitiveInvalidation.transitiveStaleDeclarationCount,
    affectedFilePaths: state.transitiveInvalidation.affectedFilePaths,
    crossProjectInvalidationMode: state.transitiveInvalidation.crossProjectInvalidationMode,
    sourceDeclarationBridgeCount: state.buildGraph.sourceDeclarationBridgeCount,
    crossProjectAffectedFileCount: state.transitiveInvalidation.crossProjectAffectedSources.size,
    crossProjectAffectedFilePaths: state.transitiveInvalidation.crossProjectAffectedFilePaths
  };
}

function createProgramRuntime(ts, context, warnings, coherence, buildGraphSettings, transitiveSettings) {
  const state = createReferenceResolutionState(ts, context, coherence, buildGraphSettings, transitiveSettings, warnings);
  const host = ts.createCompilerHost(context.options, true);
  const originalFileExists = host.fileExists ? host.fileExists.bind(host) : ts.sys.fileExists;
  const originalReadFile = host.readFile ? host.readFile.bind(host) : ts.sys.readFile;
  const resolutionHost = {
    fileExists(fileName) {
      if (originalFileExists(fileName)) return true;
      return !state.disableSourceRedirect && state.byDeclaration.has(pathKey(fileName));
    },
    readFile(fileName) {
      const direct = originalReadFile(fileName);
      if (direct != null) return direct;
      if (state.disableSourceRedirect) return undefined;
      const mapping = state.byDeclaration.get(pathKey(fileName));
      return mapping && fs.existsSync(mapping.sourceFile) ? fs.readFileSync(mapping.sourceFile, 'utf8') : undefined;
    },
    directoryExists(directoryName) {
      const direct = host.directoryExists ? host.directoryExists(directoryName) : ts.sys.directoryExists(directoryName);
      if (direct) return true;
      if (state.disableSourceRedirect) return false;
      const directoryKey = pathKey(directoryName).replace(/\/$/, '');
      for (const mapping of state.byDeclaration.values()) {
        const declarationKey = pathKey(mapping.declarationFile);
        if (declarationKey.startsWith(directoryKey + '/')) return true;
      }
      return false;
    },
    getCurrentDirectory: host.getCurrentDirectory ? host.getCurrentDirectory.bind(host) : () => process.cwd(),
    getDirectories: host.getDirectories ? host.getDirectories.bind(host) : ts.sys.getDirectories,
    realpath: host.realpath ? host.realpath.bind(host) : ts.sys.realpath
  };

  function resolveOne(moduleName, containingFile, redirectedReference, mode) {
    let resolvedResult;
    try {
      resolvedResult = ts.resolveModuleName(moduleName, containingFile, context.options, resolutionHost, undefined, redirectedReference, mode);
    } catch (_) {
      resolvedResult = ts.resolveModuleName(moduleName, containingFile, context.options, resolutionHost);
    }
    const resolved = resolvedResult && resolvedResult.resolvedModule;
    if (!resolved || state.disableSourceRedirect) return resolved;
    const mapping = state.byDeclaration.get(pathKey(resolved.resolvedFileName));
    if (!mapping || !shouldRedirectDeclaration(state, mapping)) return resolved;
    const declarationKey = pathKey(mapping.declarationFile);
    state.redirectedDeclarations.add(declarationKey);
    if ((state.freshnessByDeclaration.get(declarationKey) || '') === 'STALE') {
      state.staleRedirectedDeclarations.add(declarationKey);
    }
    return {
      ...resolved,
      resolvedFileName: path.resolve(mapping.sourceFile),
      extension: extensionForSourceFile(ts, mapping.sourceFile),
      isExternalLibraryImport: false
    };
  }

  host.fileExists = resolutionHost.fileExists;
  host.readFile = resolutionHost.readFile;
  host.resolveModuleNames = (moduleNames, containingFile, reusedNames, redirectedReference, options) =>
    moduleNames.map(moduleName => resolveOne(moduleName, containingFile, redirectedReference, options && options.moduleResolution));
  if (ts.resolveModuleNameLiterals) {
    host.resolveModuleNameLiterals = (moduleLiterals, containingFile, redirectedReference, options) =>
      moduleLiterals.map(literal => ({
        resolvedModule: resolveOne(String(literal.text || ''), containingFile, redirectedReference, options && options.moduleResolution)
      }));
  }

  const program = ts.createProgram({
    rootNames: context.rootNames,
    options: context.options,
    projectReferences: context.projectReferences,
    configFileParsingDiagnostics: context.configDiagnostics,
    host
  });
  const resolution = referenceResolutionMetadata(state);
  const metadata = { ...context.metadata, ...resolution };
  if (state.disableSourceRedirect && state.unbuiltReferenceCount > 0) {
    warnings.push('El tsconfig ' + normalizeSlashes(context.configPath)
      + ' deshabilita source redirects y tiene ' + state.unbuiltReferenceCount
      + ' declaraciones esperadas aún no construidas.');
  }
  if (state.staleDeclarationCount > 0) {
    if (state.staleRedirectedDeclarations.size > 0) {
      warnings.push('DMS detectó ' + state.staleDeclarationCount + ' output(s) .d.ts potencialmente stale en '
        + normalizeSlashes(context.configPath) + ' y priorizó source para '
        + state.staleRedirectedDeclarations.size + '.');
    } else if (state.policy === 'DECLARATION_FIRST' || state.disableSourceRedirect) {
      warnings.push('DMS detectó ' + state.staleDeclarationCount + ' output(s) .d.ts potencialmente stale en '
        + normalizeSlashes(context.configPath) + '; la política efectiva mantuvo declaration output.');
    }
  }
  return { ...context, program, checker: program.getTypeChecker(), referenceResolutionState: state, metadata };
}

function main() {
  const input = readInput();
  const ts = require(input.compilerModulePath);
  const files = Array.isArray(input.files) ? input.files : [];
  const requestedFiles = files.map(file => path.resolve(file.absolutePath));
  const analysis = buildProjectAnalysis(ts, input, requestedFiles);
  const warnings = [...analysis.warnings];
  const declarationCoherence = {
    policy: normalizeDeclarationCoherencePolicy(input.declarationCoherencePolicy),
    freshnessToleranceMillis: Math.max(0, Math.min(60000, Number(input.declarationFreshnessToleranceMillis || 0)))
  };
  const incrementalBuildGraph = normalizeIncrementalBuildGraphSettings({
    enabled: input.incrementalBuildGraphEnabled !== false,
    maxBuildInfoBytes: input.maxBuildInfoBytes,
    requireCompilerVersionMatch: input.requireBuildInfoCompilerVersionMatch !== false
  });
  const transitiveInvalidation = normalizeTransitiveInvalidationSettings({
    enabled: input.transitiveInvalidationEnabled !== false,
    maxAffectedFiles: input.maxTransitiveAffectedFiles,
    maxAffectedPathMetadata: input.maxAffectedPathMetadata
  });
  const runtimeContexts = analysis.contexts.map(context => createProgramRuntime(
    ts, context, warnings, declarationCoherence, incrementalBuildGraph, transitiveInvalidation));
  const runtimeById = new Map(runtimeContexts.map(context => [context.programContextId, context]));
  const runtimeByFile = new Map();
  for (const [fileKey, context] of analysis.contextByFile.entries()) {
    const runtime = runtimeById.get(context.programContextId);
    if (runtime) runtimeByFile.set(fileKey, runtime);
  }
  const fallbackRuntime = runtimeContexts[0];
  const types = [];
  const relations = [];

  for (const file of files) {
    const absolute = path.resolve(file.absolutePath);
    const runtime = runtimeByFile.get(pathKey(absolute)) || fallbackRuntime;
    if (!runtime) {
      warnings.push((file.relativePath || path.basename(absolute)) + ' no pudo asociarse a un contexto TypeScript ejecutable.');
      continue;
    }
    const { program, checker } = runtime;
    let sourceFile = program.getSourceFile(absolute);
    if (!sourceFile) {
      const source = fs.readFileSync(absolute, 'utf8');
      const kind = absolute.endsWith('.tsx') ? ts.ScriptKind.TSX : ts.ScriptKind.TS;
      sourceFile = ts.createSourceFile(absolute, source, ts.ScriptTarget.Latest, true, kind);
    }
    const analyzed = analyzeSourceFile(ts, sourceFile, file.relativePath || path.basename(absolute), checker, runtime);
    types.push(...analyzed.types.map(type => ({ ...type, projectContext: runtime.metadata })));
    relations.push(...analyzed.relations.map(relation => ({ ...relation, projectContext: runtime.metadata })));
    for (const diagnostic of program.getSyntacticDiagnostics(sourceFile)) {
      const where = diagnostic.start == null ? '' : (() => {
        const lc = sourceFile.getLineAndCharacterOfPosition(diagnostic.start);
        return ':' + (lc.line + 1) + ':' + (lc.character + 1);
      })();
      warnings.push((file.relativePath || path.basename(absolute)) + where + ' ' + diagnosticText(ts, diagnostic));
    }
  }

  process.stdout.write(JSON.stringify({
    compilerVersion: String(ts.version || ''),
    projectContext: analysis.metadata,
    types,
    relations,
    warnings: [...new Set(warnings.filter(Boolean))]
  }));
}

try {
  main();
} catch (error) {
  process.stdout.write(JSON.stringify({ fatalError: error && error.stack ? String(error.stack) : String(error) }));
  process.exitCode = 2;
}
