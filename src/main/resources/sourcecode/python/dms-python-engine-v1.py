"""DMS Python engine protocol v1.

Parses Python source with the stdlib ``ast`` module. Project code is never executed
or imported. The worker reads only files supplied by the Java host after root and
request-limit validation.
"""

import ast
import json
import os
import platform
import sys
import tokenize

SCHEMA_VERSION = 1
PROTOCOL_VERSION = "1.0"
ENGINE_ID = "dms-python-engine"
ENGINE_VERSION = "1.7.0-http-structural-evidence"
MIN_LANGUAGE = "3.10"

_NONE_NAMES = {"None", "NoneType"}
_COLLECTION_NAMES = {
    "list", "List", "set", "Set", "frozenset", "FrozenSet", "tuple", "Tuple",
    "Sequence", "MutableSequence", "Collection", "Iterable", "Deque", "deque",
}
_MAPPING_NAMES = {"dict", "Dict", "Mapping", "MutableMapping", "DefaultDict", "OrderedDict"}
_OPTIONAL_NAMES = {"Optional"}
_UNION_NAMES = {"Union"}
_CLASSVAR_NAMES = {"ClassVar"}
_FINAL_NAMES = {"Final"}
_GENERIC_NAMES = {"Generic", "Protocol"}
_ENUM_NAMES = {"Enum", "IntEnum", "StrEnum", "Flag", "IntFlag"}
_NAMEDTUPLE_NAMES = {"NamedTuple"}
_DATACLASS_NAMES = {"dataclass"}
_RELATION_WRAPPER_NAMES = (
    _COLLECTION_NAMES | _MAPPING_NAMES | _OPTIONAL_NAMES | _UNION_NAMES |
    _CLASSVAR_NAMES | _FINAL_NAMES | _GENERIC_NAMES | {
        "Annotated", "Required", "NotRequired", "Literal", "Type", "type",
        "Callable", "Awaitable", "Coroutine", "AsyncIterator", "AsyncIterable",
    }
)
_RELATION_IGNORED_NAMES = {
    "Any", "Self", "Never", "NoReturn", "None", "NoneType", "object",
    "str", "int", "float", "bool", "bytes", "bytearray", "memoryview",
    "complex", "range", "slice", "list", "dict", "set", "frozenset",
    "tuple", "type", "Exception", "BaseException", "Decimal", "UUID",
    "date", "datetime", "time", "timedelta", "Path",
}


def _engine():
    return {
        "id": ENGINE_ID,
        "version": ENGINE_VERSION,
        "runtimeVersion": platform.python_version(),
    }


def _base(request_id):
    return {
        "schemaVersion": SCHEMA_VERSION,
        "protocolVersion": PROTOCOL_VERSION,
        "requestId": request_id,
        "engine": _engine(),
    }


def _maximum_language():
    return f"{sys.version_info.major}.{sys.version_info.minor}"


def _capabilities(request_id):
    response = _base(request_id)
    response["capability"] = {
        "available": True,
        "structuralAnalysisAvailable": True,
        "minimumLanguageVersion": MIN_LANGUAGE,
        "maximumLanguageVersion": _maximum_language(),
        "features": [
            "versioned-protocol-v1",
            "bounded-io",
            "no-project-execution",
            "no-project-imports",
            "python-stdlib-ast",
            "classes",
            "multiple-inheritance",
            "nested-classes",
            "class-attributes",
            "instance-attributes",
            "constructor-assignments",
            "methods",
            "decorators",
            "imports",
            "source-spans",
            "protocols",
            "abc-types",
            "enums",
            "typing-annotations",
            "optional-union-types",
            "generic-type-arguments",
            "forward-references",
            "type-vars",
            "dataclasses",
            "named-tuples",
            "type-aliases",
            "absolute-relative-import-resolution",
            "module-binding-alias-resolution",
            "src-layout-import-roots",
            "pep420-namespace-packages",
            "pep695-local-type-parameter-filtering",
            "evidence-based-relations",
            "assignment-call-provenance",
            "assignment-literal-provenance",
            "decorated-module-functions",
            "module-assignment-provenance",
        ],
        "projectExecutionAllowed": False,
        "projectImportsAllowed": False,
        "findings": [
            "Structural extraction uses Python stdlib ast without importing or executing project modules."
        ],
    }
    return response


def _protocol_error(request_id, code, message):
    response = _base(request_id)
    response["status"] = "FAILED"
    response["diagnostics"] = [_diagnostic(code, "ERROR", message)]
    response["payload"] = {}
    return response


def _diagnostic(code, severity, message, relative_path="", line=0, column=0):
    return {
        "code": code,
        "severity": severity,
        "message": message,
        "relativePath": relative_path,
        "line": line,
        "column": column,
    }


def _safe_unparse(node):
    if node is None:
        return ""
    try:
        return ast.unparse(node).strip()
    except (ValueError, TypeError, AttributeError):
        return ""


def _span(node):
    return {
        "startLine": int(getattr(node, "lineno", 0) or 0),
        "startColumn": int(getattr(node, "col_offset", -1) + 1) if hasattr(node, "col_offset") else 0,
        "endLine": int(getattr(node, "end_lineno", 0) or 0),
        "endColumn": int(getattr(node, "end_col_offset", -1) + 1) if hasattr(node, "end_col_offset") else 0,
    }


def _decorators(node):
    out = []
    for item in getattr(node, "decorator_list", []):
        raw = _safe_unparse(item)
        if raw:
            out.append({
                "name": raw.split("(", 1)[0],
                "rawText": "@" + raw,
                "arguments": {},
                "sourceSpan": _span(item),
            })
    return out


def _decorator_names(node):
    return [item["name"] for item in _decorators(node)]


def _simple_name(value):
    text = str(value or "").strip().strip("'\"")
    if not text:
        return ""
    # Normalize parametrized bases such as Protocol[T] or Generic[T] before
    # classifying them. This helper is intentionally conservative: it only
    # strips top-level generic/call decorations and keeps the final qualifier.
    for marker in ("[", "("):
        index = text.find(marker)
        if index >= 0:
            text = text[:index].strip()
    return text.rsplit(".", 1)[-1]


def _visibility(name):
    if name.startswith("__") and not name.endswith("__"):
        return "PRIVATE"
    if name.startswith("_") and not name.startswith("__"):
        return "PROTECTED"
    return "PUBLIC"


def _module_name(relative_path):
    normalized = relative_path.replace("\\", "/")
    if normalized.endswith(".py"):
        normalized = normalized[:-3]
    parts = [part for part in normalized.split("/") if part and part != "."]
    if parts and parts[-1] == "__init__":
        parts = parts[:-1]
    return ".".join(parts)


def _package_name(module_name):
    return module_name.rsplit(".", 1)[0] if "." in module_name else ""


def _absolute_import_module(module_name, relative_path, level, imported_module):
    level = int(level or 0)
    if level <= 0:
        return str(imported_module or "")
    normalized_path = str(relative_path or "").replace("\\", "/")
    is_package_init = normalized_path.endswith("/__init__.py") or normalized_path == "__init__.py"
    current_package = module_name if is_package_init else _package_name(module_name)
    package_parts = [part for part in current_package.split(".") if part]
    ascend = max(0, level - 1)
    if ascend > len(package_parts):
        return ""
    if ascend:
        package_parts = package_parts[:-ascend]
    imported_parts = [part for part in str(imported_module or "").split(".") if part]
    return ".".join(package_parts + imported_parts)


def _imports(tree, module_name="", relative_path=""):
    items = []
    for node in tree.body:
        if isinstance(node, ast.Import):
            for alias in node.names:
                items.append({
                    "rawName": alias.name,
                    "qualifiedName": alias.name,
                    # alias representa también el nombre enlazado localmente. Para
                    # ``import pkg.models`` Python enlaza ``pkg``; con ``as`` enlaza
                    # el alias explícito. Esto permite resolver refs como m.User.
                    "alias": alias.asname or alias.name.split(".", 1)[0],
                    "wildcard": False,
                    "staticImport": False,
                    "sourceSpan": _span(node),
                })
        elif isinstance(node, ast.ImportFrom):
            prefix = "." * int(node.level or 0)
            raw_module = prefix + (node.module or "")
            resolved_module = _absolute_import_module(
                module_name, relative_path, node.level, node.module or "")
            for alias in node.names:
                raw_qualified = raw_module + ("." if raw_module and not raw_module.endswith(".") else "") + alias.name
                qualified = resolved_module + ("." if resolved_module else "") + alias.name
                # Preserve the exact source spelling for auditability while
                # exposing an absolute qualified name to the neutral resolver.
                items.append({
                    "rawName": raw_qualified,
                    "qualifiedName": qualified or raw_qualified,
                    # ``from pkg import models`` enlaza ``models`` incluso sin as.
                    "alias": alias.asname or alias.name,
                    "wildcard": alias.name == "*",
                    "staticImport": False,
                    "sourceSpan": _span(node),
                })
    return items


def _annotation_text(node):
    if node is None:
        return ""
    if isinstance(node, ast.Constant) and isinstance(node.value, str):
        return node.value.strip()
    return _safe_unparse(node)


def _slice_nodes(node):
    if isinstance(node, ast.Tuple):
        return list(node.elts)
    return [node]


def _type_ref(node=None, raw_text=""):
    raw = _annotation_text(node).strip() if node is not None else str(raw_text or "").strip()
    if not raw:
        return {
            "rawText": "", "simpleName": "", "qualifiedName": "", "typeArguments": [],
            "arrayLike": False, "collectionLike": False, "optionalLike": False,
        }

    if isinstance(node, ast.Constant) and isinstance(node.value, str):
        return _type_ref(raw_text=node.value)

    if isinstance(node, ast.BinOp) and isinstance(node.op, ast.BitOr):
        left = _type_ref(node.left)
        right = _type_ref(node.right)
        args = [left, right]
        optional = any(_simple_name(arg.get("rawText")) in _NONE_NAMES or arg.get("optionalLike") for arg in args)
        return {
            "rawText": raw,
            "simpleName": "Union",
            "qualifiedName": "Union",
            "typeArguments": args,
            "arrayLike": False,
            "collectionLike": any(arg.get("collectionLike") for arg in args),
            "optionalLike": optional,
        }

    if isinstance(node, ast.Subscript):
        base = _safe_unparse(node.value).strip()
        simple = _simple_name(base)
        args = [_type_ref(item) for item in _slice_nodes(node.slice)]
        optional = simple in _OPTIONAL_NAMES or (
            simple in _UNION_NAMES and any(
                _simple_name(arg.get("rawText")) in _NONE_NAMES or arg.get("optionalLike")
                for arg in args
            )
        )
        collection = simple in _COLLECTION_NAMES or simple in _MAPPING_NAMES
        return {
            "rawText": raw,
            "simpleName": simple,
            "qualifiedName": base,
            "typeArguments": args,
            "arrayLike": False,
            "collectionLike": collection,
            "optionalLike": optional,
        }

    qualified = raw.strip("'\"")
    simple = _simple_name(qualified)
    return {
        "rawText": qualified,
        "simpleName": simple,
        "qualifiedName": qualified,
        "typeArguments": [],
        "arrayLike": False,
        "collectionLike": simple in _COLLECTION_NAMES or simple in _MAPPING_NAMES,
        "optionalLike": simple in _NONE_NAMES,
    }


def _type_ref_from_text(raw_text):
    text = str(raw_text or "").strip()
    if not text:
        return _type_ref(raw_text="")
    try:
        parsed = ast.parse(text, mode="eval").body
    except (SyntaxError, ValueError):
        return _type_ref(raw_text=text)
    return _type_ref(parsed)


def _typing_metadata(type_ref):
    return {
        "python.typingRaw": type_ref.get("rawText", ""),
        "python.typingOptional": str(bool(type_ref.get("optionalLike"))).lower(),
        "python.typingCollection": str(bool(type_ref.get("collectionLike"))).lower(),
        "python.typingArgumentCount": str(len(type_ref.get("typeArguments") or [])),
    }


def _relation_targets(type_ref, excluded_names=None):
    excluded = set(excluded_names or []) | _RELATION_IGNORED_NAMES | _NONE_NAMES
    out = []
    seen = set()

    def add_target(ref, collection_context, optional_context):
        simple = _simple_name(ref.get("simpleName") or ref.get("qualifiedName") or ref.get("rawText"))
        if not simple or simple in excluded or simple in _RELATION_WRAPPER_NAMES or not simple.isidentifier():
            return
        key = (simple, bool(collection_context), bool(optional_context))
        if key in seen:
            return
        seen.add(key)
        out.append({
            "targetTypeName": simple,
            "targetTypeRef": ref,
            "collectionLike": bool(collection_context),
            "optionalLike": bool(optional_context),
        })

    def visit(ref, collection_context=False, optional_context=False):
        if not isinstance(ref, dict):
            return
        simple = _simple_name(ref.get("simpleName") or ref.get("qualifiedName") or ref.get("rawText"))
        collection = bool(collection_context or ref.get("collectionLike"))
        optional = bool(optional_context or ref.get("optionalLike"))
        args = list(ref.get("typeArguments") or [])

        if simple == "Literal":
            return
        if simple == "Annotated":
            if args:
                visit(args[0], collection, optional)
            return

        add_target(ref, collection, optional)
        for arg in args:
            visit(arg, collection, optional)

    visit(type_ref)
    return out


def _multiplicity_unknown():
    return {"lowerBound": "", "upperBound": "", "label": ""}


def _multiplicity_one():
    return {"lowerBound": "1", "upperBound": "1", "label": "1"}


def _multiplicity_for_target(target):
    if target.get("collectionLike"):
        return {"lowerBound": "0", "upperBound": "*", "label": "0..*"}
    if target.get("optionalLike"):
        return {"lowerBound": "0", "upperBound": "1", "label": "0..1"}
    return _multiplicity_unknown()


def _append_relation(relations, source_type_id, target, kind, description, relative_path,
                     source_span, pattern, member_name="", source_type="", confidence="HIGH",
                     source_multiplicity=None, target_multiplicity=None, ownership_hint=""):
    target_name = str(target.get("targetTypeName") or "").strip()
    if not target_name:
        return
    line = int((source_span or {}).get("startLine") or 0)
    relation_id = f"{source_type_id}#relation:{pattern}:{member_name}:{line}:{target_name}"
    metadata = {
        "language": "python",
        "relationSourcePattern": pattern,
        "relationSourceMember": member_name,
        "relationSourceType": source_type,
    }
    if ownership_hint:
        metadata["relationOwnershipHint"] = ownership_hint
    relations.append({
        "id": relation_id,
        "sourceTypeId": source_type_id,
        "targetTypeName": target_name,
        "targetTypeRef": target.get("targetTypeRef") or _type_ref_from_text(target_name),
        "kind": kind,
        "description": description,
        "relativePath": relative_path,
        "metadata": metadata,
        "sourceMultiplicity": source_multiplicity or _multiplicity_unknown(),
        "targetMultiplicity": target_multiplicity or _multiplicity_unknown(),
        "sourceSpan": source_span or {},
        "confidence": confidence,
    })


def _field_relation_pattern(member):
    metadata = member.get("metadata") or {}
    if str(metadata.get("python.dataclassField") or "").lower() == "true":
        return "dataclass-field"
    if str(metadata.get("python.namedTupleField") or "").lower() == "true":
        return "namedtuple-field"
    if str(metadata.get("python.instanceAttribute") or "").lower() == "true":
        return "instance-attribute-type"
    return "class-attribute-type"


def _field_relations(type_item, relations, excluded_names):
    source_id = type_item["id"]
    relative_path = type_item["relativePath"]
    source_simple = type_item["simpleName"]
    excluded = set(excluded_names or []) | {source_simple}
    for member in type_item.get("members") or []:
        if member.get("kind") != "FIELD":
            continue
        metadata = member.get("metadata") or {}
        evidence = str(metadata.get("python.typeEvidence") or "annotation")
        if evidence not in {"annotation", "parameter-annotation"}:
            continue
        type_ref = member.get("typeRef") or _type_ref_from_text(member.get("type") or "")
        for target in _relation_targets(type_ref, excluded):
            _append_relation(
                relations, source_id, target, "ASSOCIATION",
                f"Tipo de atributo Python declarado en {member.get('name') or '<field>'}.",
                relative_path, member.get("sourceSpan") or {}, _field_relation_pattern(member),
                str(member.get("name") or ""), str(member.get("type") or ""), "HIGH",
                _multiplicity_one(), _multiplicity_for_target(target), "structural-reference")


def _signature_relations(method, source_type_id, relative_path, relations, excluded_names):
    excluded = set(excluded_names or [])
    constructor = method.name == "__init__"
    for parameter_name, annotation in _function_parameter_types(method).items():
        if parameter_name in {"self", "cls"}:
            continue
        type_ref = _type_ref(annotation)
        pattern = "constructor-parameter" if constructor else "method-parameter"
        confidence = "HIGH" if constructor else "MEDIUM"
        for target in _relation_targets(type_ref, excluded):
            _append_relation(
                relations, source_type_id, target, "DEPENDENCY",
                f"Parámetro Python tipado en {method.name}.", relative_path, _span(method),
                pattern, parameter_name, _annotation_text(annotation), confidence,
                _multiplicity_unknown(), _multiplicity_unknown(), "runtime-use")
    if not constructor and method.returns is not None:
        type_ref = _type_ref(method.returns)
        for target in _relation_targets(type_ref, excluded):
            _append_relation(
                relations, source_type_id, target, "DEPENDENCY",
                f"Retorno Python tipado en {method.name}.", relative_path, _span(method),
                "method-return", method.name, _annotation_text(method.returns), "MEDIUM",
                _multiplicity_unknown(), _multiplicity_unknown(), "runtime-use")


def _type_alias_relations(node, alias_item, relations, excluded_names):
    value_node = None
    if hasattr(ast, "TypeAlias") and isinstance(node, ast.TypeAlias):
        value_node = node.value
    elif isinstance(node, ast.AnnAssign) and isinstance(node.target, ast.Name):
        if _simple_name(_annotation_text(node.annotation)) == "TypeAlias":
            value_node = node.value
    if value_node is None:
        return
    type_ref = _type_ref(value_node)
    local_type_parameters = {
        value.strip()
        for value in str((alias_item.get("metadata") or {}).get("python.typeParameters") or "").split(",")
        if value.strip()
    }
    excluded = set(excluded_names or []) | local_type_parameters | {alias_item.get("simpleName") or ""}
    for target in _relation_targets(type_ref, excluded):
        _append_relation(
            relations, alias_item["id"], target, "DEPENDENCY",
            "Referencia estructural explícita dentro de un type alias Python.",
            alias_item["relativePath"], alias_item.get("sourceSpan") or {}, "type-alias",
            alias_item.get("simpleName") or "", _annotation_text(value_node), "HIGH",
            _multiplicity_unknown(), _multiplicity_for_target(target), "type-definition")


def _modifiers_for_type_ref(type_ref, annotation_node=None):
    out = []
    if type_ref.get("optionalLike"):
        out.append("OPTIONAL")
    if isinstance(annotation_node, ast.Subscript):
        simple = _simple_name(_safe_unparse(annotation_node.value))
        if simple in _FINAL_NAMES:
            out.append("READONLY")
        if simple in _CLASSVAR_NAMES:
            out.append("STATIC")
    return out


def _method_signature(node):
    args = _safe_unparse(node.args)
    returns = _annotation_text(node.returns)
    prefix = "async " if isinstance(node, ast.AsyncFunctionDef) else ""
    signature = f"{prefix}{node.name}({args})"
    return signature + (f" -> {returns}" if returns else "")


def _function_parameter_types(node):
    result = {}
    positional = list(getattr(node.args, "posonlyargs", [])) + list(node.args.args)
    for arg in positional + list(node.args.kwonlyargs):
        if arg.annotation is not None:
            result[arg.arg] = arg.annotation
    if node.args.vararg and node.args.vararg.annotation is not None:
        result[node.args.vararg.arg] = node.args.vararg.annotation
    if node.args.kwarg and node.args.kwarg.annotation is not None:
        result[node.args.kwarg.arg] = node.args.kwarg.annotation
    return result


def _method_member(node, type_id):
    decorators = _decorators(node)
    names = {item["name"].rsplit(".", 1)[-1] for item in decorators}
    kind = "CONSTRUCTOR" if node.name == "__init__" else ("PROPERTY" if "property" in names else "METHOD")
    modifiers = []
    metadata = {"python.methodBinding": "instance"}
    if isinstance(node, ast.AsyncFunctionDef):
        modifiers.append("ASYNC")
    if "staticmethod" in names:
        modifiers.append("STATIC")
        metadata["python.methodBinding"] = "static"
    elif "classmethod" in names:
        metadata["python.methodBinding"] = "class"
    if "abstractmethod" in names:
        modifiers.append("ABSTRACT")
    return_ref = _type_ref(node.returns)
    metadata.update(_typing_metadata(return_ref))
    metadata["python.parameterAnnotations"] = ";".join(
        f"{name}:{_annotation_text(annotation)}" for name, annotation in _function_parameter_types(node).items()
    )
    return {
        "id": f"{type_id}#member:{node.name}:{getattr(node, 'lineno', 0)}",
        "kind": kind,
        "name": node.name,
        "type": return_ref["rawText"],
        "typeRef": return_ref,
        "signature": _method_signature(node),
        "visibility": _visibility(node.name),
        "annotations": decorators,
        "modifiers": modifiers,
        "metadata": metadata,
        "sourceSpan": _span(node),
        "confidence": "HIGH",
    }


def _module_function_member(node, type_id):
    decorators = _decorators(node)
    modifiers = []
    if isinstance(node, ast.AsyncFunctionDef):
        modifiers.append("ASYNC")
    return_ref = _type_ref(node.returns)
    metadata = {
        "python.moduleFunction": "true",
        "python.methodBinding": "module",
        "python.parameterAnnotations": ";".join(
            f"{name}:{_annotation_text(annotation)}"
            for name, annotation in _function_parameter_types(node).items()
        ),
    }
    metadata.update(_typing_metadata(return_ref))
    return {
        "id": f"{type_id}#function:{node.name}:{getattr(node, 'lineno', 0)}",
        "kind": "METHOD",
        "name": node.name,
        "type": return_ref["rawText"],
        "typeRef": return_ref,
        "signature": _method_signature(node),
        "visibility": _visibility(node.name),
        "annotations": decorators,
        "modifiers": modifiers,
        "metadata": metadata,
        "sourceSpan": _span(node),
        "confidence": "HIGH",
    }


def _module_assignment_members(body, type_id):
    members = []
    ordinal = 0
    for node in body:
        name = ""
        annotation = None
        value = None
        if isinstance(node, ast.AnnAssign) and isinstance(node.target, ast.Name):
            name = node.target.id
            annotation = node.annotation
            value = node.value
        elif isinstance(node, ast.Assign) and len(node.targets) == 1 and isinstance(node.targets[0], ast.Name):
            name = node.targets[0].id
            value = node.value
        if not name:
            continue
        metadata = {
            "python.moduleAttribute": "true",
            "python.attributeOrigin": "module-assignment",
        }
        metadata.update(_assignment_metadata(value))
        members.append(_field_member(name, annotation, "", node, type_id, ordinal, metadata))
        ordinal += 1
    return members


def _assignment_metadata(value):
    out = {}
    if value is None:
        return out
    raw = _safe_unparse(value)
    if raw:
        out["python.assignmentRaw"] = raw
    if isinstance(value, ast.Call):
        callee = _safe_unparse(value.func).strip()
        if callee:
            out["python.assignmentCall"] = callee
        out["python.assignmentCallArgCount"] = str(len(value.args))
        for index, argument in enumerate(value.args[:8]):
            text = _safe_unparse(argument)
            if text:
                out[f"python.assignmentCallArg.{index}"] = text
        for keyword in value.keywords:
            if keyword.arg:
                text = _safe_unparse(keyword.value)
                if text:
                    out[f"python.assignmentCallKeyword.{keyword.arg}"] = text
        return out
    if isinstance(value, ast.Constant):
        out["python.assignmentValueKind"] = type(value.value).__name__
        if isinstance(value.value, bool):
            out["python.assignmentValue"] = str(value.value).lower()
        elif value.value is None:
            out["python.assignmentValue"] = "null"
        else:
            out["python.assignmentValue"] = str(value.value)
    elif isinstance(value, (ast.Name, ast.Attribute)):
        out["python.assignmentValueKind"] = "symbol"
        out["python.assignmentValue"] = raw
    return out


def _field_member(name, annotation_node, raw_type, node, type_id, ordinal, metadata=None, confidence="HIGH"):
    ref = _type_ref(annotation_node) if annotation_node is not None else _type_ref_from_text(raw_type)
    type_text = ref["rawText"]
    merged = dict(metadata or {})
    merged.update(_typing_metadata(ref))
    return {
        "id": f"{type_id}#field:{name}:{getattr(node, 'lineno', 0)}:{ordinal}",
        "kind": "FIELD",
        "name": name,
        "type": type_text,
        "typeRef": ref,
        "signature": f"{name}: {type_text}" if type_text else name,
        "visibility": _visibility(name),
        "annotations": [],
        "modifiers": _modifiers_for_type_ref(ref, annotation_node),
        "metadata": merged,
        "sourceSpan": _span(node),
        "confidence": confidence,
    }


def _self_attribute_target(node):
    return node.attr if isinstance(node, ast.Attribute) and isinstance(node.value, ast.Name) and node.value.id == "self" else ""


def _iter_method_statements(node):
    stack = list(reversed(node.body))
    while stack:
        current = stack.pop()
        yield current
        if isinstance(current, (ast.FunctionDef, ast.AsyncFunctionDef, ast.ClassDef, ast.Lambda)):
            continue
        children = list(ast.iter_child_nodes(current))
        stack.extend(reversed(children))


def _infer_assignment_type(value, parameter_types):
    if isinstance(value, ast.Name) and value.id in parameter_types:
        return parameter_types[value.id], "parameter-annotation", "HIGH"
    if isinstance(value, ast.Call):
        callee = _safe_unparse(value.func).strip()
        simple = _simple_name(callee)
        if simple and simple not in {"list", "dict", "set", "tuple", "str", "int", "float", "bool", "bytes"}:
            return None, callee, "MEDIUM"
    return None, "", "HIGH"


def _instance_members(method, type_id, start_ordinal):
    if method.name != "__init__":
        return []
    parameters = _function_parameter_types(method)
    found = {}
    ordinal = start_ordinal
    for stmt in _iter_method_statements(method):
        name = ""
        annotation = None
        value = None
        if isinstance(stmt, ast.AnnAssign):
            name = _self_attribute_target(stmt.target)
            annotation = stmt.annotation
            value = stmt.value
        elif isinstance(stmt, ast.Assign):
            targets = [_self_attribute_target(target) for target in stmt.targets]
            name = next((item for item in targets if item), "")
            value = stmt.value
        if not name or name in found:
            continue
        metadata = {
            "python.instanceAttribute": "true",
            "python.classAttribute": "false",
            "python.attributeOrigin": "init-assignment",
        }
        confidence = "HIGH"
        raw_type = ""
        if annotation is not None:
            metadata["python.typeEvidence"] = "annotation"
        else:
            inferred_node, inferred_text, confidence = _infer_assignment_type(value, parameters)
            if inferred_node is not None:
                annotation = inferred_node
                metadata["python.typeEvidence"] = "parameter-annotation"
            elif inferred_text:
                raw_type = inferred_text
                metadata["python.typeEvidence"] = "initializer-call"
            else:
                metadata["python.typeEvidence"] = "unknown"
        found[name] = _field_member(name, annotation, raw_type, stmt, type_id, ordinal, metadata, confidence)
        ordinal += 1
    return list(found.values())


def _class_members(node, type_id, dataclass_like=False, namedtuple_like=False):
    members = []
    names = set()
    methods = []
    for child in node.body:
        if isinstance(child, (ast.FunctionDef, ast.AsyncFunctionDef)):
            methods.append(child)
            members.append(_method_member(child, type_id))
        elif isinstance(child, ast.AnnAssign) and isinstance(child.target, ast.Name):
            metadata = {
                "python.classAttribute": "true",
                "python.instanceAttribute": "false",
                "python.attributeOrigin": "class-annotation",
            }
            metadata.update(_assignment_metadata(child.value))
            if dataclass_like:
                metadata["python.dataclassField"] = "true"
                metadata["python.classAttribute"] = "false"
                metadata["python.instanceAttribute"] = "true"
            if namedtuple_like:
                metadata["python.namedTupleField"] = "true"
                metadata["python.classAttribute"] = "false"
                metadata["python.instanceAttribute"] = "true"
            members.append(_field_member(child.target.id, child.annotation, "", child, type_id, len(members), metadata))
            names.add(child.target.id)
        elif isinstance(child, ast.Assign):
            for target in child.targets:
                if isinstance(target, ast.Name):
                    assignment_metadata = {
                        "python.classAttribute": "true",
                        "python.instanceAttribute": "false",
                        "python.attributeOrigin": "class-assignment",
                    }
                    assignment_metadata.update(_assignment_metadata(child.value))
                    members.append(_field_member(
                        target.id, None, "", child, type_id, len(members), assignment_metadata))
                    names.add(target.id)
    for method in methods:
        for member in _instance_members(method, type_id, len(members)):
            if member["name"] not in names:
                members.append(member)
                names.add(member["name"])
    return members


def _class_kind(base_names):
    simple = {_simple_name(value) for value in base_names}
    if simple.intersection(_ENUM_NAMES):
        return "ENUM"
    if simple.intersection(_NAMEDTUPLE_NAMES):
        return "RECORD"
    if "Protocol" in simple:
        return "INTERFACE"
    return "CLASS"


def _class_modifiers(node, base_names, members):
    simple = {_simple_name(value) for value in base_names}
    modifiers = []
    if simple.intersection({"ABC", "Protocol"}) or any("ABSTRACT" in item["modifiers"] for item in members):
        modifiers.append("ABSTRACT")
    return modifiers


def _class_stereotypes(node, base_names):
    simple = {_simple_name(value) for value in base_names}
    decorators = {_simple_name(value) for value in _decorator_names(node)}
    out = []
    if "Protocol" in simple:
        out.append("protocol")
    if "ABC" in simple:
        out.append("abc")
    if simple.intersection(_ENUM_NAMES):
        out.append("enum")
    if simple.intersection(_NAMEDTUPLE_NAMES):
        out.append("namedtuple")
    if decorators.intersection(_DATACLASS_NAMES):
        out.append("dataclass")
    return out


def _class_type_parameters(node, base_nodes, module_typevars):
    names = []
    for param in getattr(node, "type_params", []) or []:
        name = getattr(param, "name", "") or _safe_unparse(param)
        if name and name not in names:
            names.append(name)
    for base in base_nodes:
        if isinstance(base, ast.Subscript) and _simple_name(_safe_unparse(base.value)) in _GENERIC_NAMES:
            for item in _slice_nodes(base.slice):
                value = _annotation_text(item)
                if value and value not in names:
                    names.append(value)
    referenced_names = {
        child.id
        for base in base_nodes
        for child in ast.walk(base)
        if isinstance(child, ast.Name)
    }
    for value in module_typevars:
        if value in referenced_names and value not in names:
            names.append(value)
    return names


def _module_typevars(tree):
    out = {}
    for node in tree.body:
        if not isinstance(node, (ast.Assign, ast.AnnAssign)):
            continue
        target = node.target if isinstance(node, ast.AnnAssign) else (node.targets[0] if len(node.targets) == 1 else None)
        value = node.value
        if not isinstance(target, ast.Name) or not isinstance(value, ast.Call):
            continue
        if _simple_name(_safe_unparse(value.func)) not in {"TypeVar", "TypeVarTuple", "ParamSpec"}:
            continue
        metadata = {"kind": _simple_name(_safe_unparse(value.func))}
        for kw in value.keywords:
            if kw.arg in {"bound", "default"}:
                metadata[kw.arg] = _annotation_text(kw.value)
        out[target.id] = metadata
    return out


def _module_function_container(body, module_name, relative_path, imports):
    decorated_functions = [
        node for node in body
        if isinstance(node, (ast.FunctionDef, ast.AsyncFunctionDef)) and _decorators(node)
    ]
    if not decorated_functions:
        return None
    module_label = module_name.rsplit(".", 1)[-1] if module_name else "root"
    qualified = f"{module_name}.__module_functions__" if module_name else "__module_functions__"
    type_id = f"python-module-functions:{module_name or '<root>'}"
    members = _module_assignment_members(body, type_id)
    members.extend(_module_function_member(node, type_id) for node in decorated_functions)
    return {
        "id": type_id,
        "moduleId": f"python-module:{module_name or '<root>'}",
        "qualifiedName": qualified,
        "simpleName": f"{module_label}Module",
        "kind": "CLASS",
        "relativePath": relative_path,
        "packageName": _package_name(module_name),
        "members": members,
        "annotations": [],
        "imports": imports,
        "modifiers": ["SYNTHETIC"],
        "stereotypes": ["module"],
        "metadata": {
            "language": "python",
            "parserEngine": "python-stdlib-ast",
            "parserConfidence": "HIGH",
            "declarationKind": "module-functions",
            "sourcePath": relative_path,
            "synthetic": "true",
            "python.moduleContainer": "true",
            "python.moduleName": module_name,
        },
        "sourceSpan": _span(decorated_functions[0]),
        "confidence": "HIGH",
    }


def _visit_classes(body, module_name, relative_path, imports, parent_names, module_typevars, types, relations):
    for node in body:
        if not isinstance(node, ast.ClassDef):
            continue
        names = parent_names + [node.name]
        local_name = ".".join(names)
        qualified = f"{module_name}.{local_name}" if module_name else local_name
        type_id = f"python:{qualified}"
        module_id = f"python-module:{module_name or '<root>'}"
        base_nodes = list(node.bases)
        bases = [_annotation_text(base) for base in base_nodes if _annotation_text(base)]
        base_simple = {_simple_name(value) for value in bases}
        decorators = _decorators(node)
        decorator_simple = {_simple_name(value["name"]) for value in decorators}
        dataclass_like = bool(decorator_simple.intersection(_DATACLASS_NAMES))
        namedtuple_like = bool(base_simple.intersection(_NAMEDTUPLE_NAMES))
        members = _class_members(node, type_id, dataclass_like, namedtuple_like)
        type_parameters = _class_type_parameters(node, base_nodes, module_typevars)
        metadata = {
            "language": "python",
            "parserEngine": "python-stdlib-ast",
            "parserConfidence": "HIGH",
            "declarationKind": "class",
            "sourcePath": relative_path,
            "python.nestedDepth": str(len(parent_names)),
            "python.typeParameters": ",".join(type_parameters),
            "python.dataclass": str(dataclass_like).lower(),
            "python.namedTuple": str(namedtuple_like).lower(),
            "python.typeVarsAvailable": ",".join(module_typevars.keys()),
        }
        type_item = {
            "id": type_id,
            "moduleId": module_id,
            "qualifiedName": qualified,
            "simpleName": node.name,
            "kind": _class_kind(bases),
            "relativePath": relative_path,
            "packageName": _package_name(module_name),
            "members": members,
            "annotations": decorators,
            "imports": imports,
            "modifiers": _class_modifiers(node, bases, members),
            "stereotypes": _class_stereotypes(node, bases),
            "metadata": metadata,
            "sourceSpan": _span(node),
            "confidence": "HIGH",
        }
        types.append(type_item)
        excluded_names = set(module_typevars.keys()) | set(type_parameters) | {node.name}
        _field_relations(type_item, relations, excluded_names)
        for child in node.body:
            if isinstance(child, (ast.FunctionDef, ast.AsyncFunctionDef)):
                _signature_relations(child, type_id, relative_path, relations, excluded_names)
        for index, base in enumerate(bases):
            base_ref = _type_ref(base_nodes[index]) if index < len(base_nodes) else _type_ref_from_text(base)
            target_name = _simple_name(base_ref.get("simpleName") or base)
            relations.append({
                "id": f"{type_id}#extends:{index}:{target_name}",
                "sourceTypeId": type_id,
                "targetTypeName": target_name,
                "targetTypeRef": base_ref,
                "kind": "EXTENDS",
                "description": "Herencia Python declarada en AST",
                "relativePath": relative_path,
                "metadata": {
                    "language": "python",
                    "relationSourcePattern": "base-class",
                    "relationSourceMember": "",
                    "relationSourceType": base,
                    "relationOwnershipHint": "inheritance",
                },
                "sourceMultiplicity": _multiplicity_unknown(),
                "targetMultiplicity": _multiplicity_one(),
                "sourceSpan": _span(node),
                "confidence": "HIGH",
            })
        _visit_classes(node.body, module_name, relative_path, imports, names, module_typevars, types, relations)


def _functional_namedtuple(node, module_name, relative_path, imports):
    if not isinstance(node, ast.Assign) or len(node.targets) != 1 or not isinstance(node.targets[0], ast.Name):
        return None
    if not isinstance(node.value, ast.Call) or _simple_name(_safe_unparse(node.value.func)) != "NamedTuple":
        return None
    name = node.targets[0].id
    type_id = f"python:{module_name + '.' if module_name else ''}{name}"
    members = []
    if len(node.value.args) >= 2 and isinstance(node.value.args[1], (ast.List, ast.Tuple)):
        for item in node.value.args[1].elts:
            if isinstance(item, (ast.List, ast.Tuple)) and len(item.elts) >= 2:
                field_name_node, field_type_node = item.elts[0], item.elts[1]
                field_name = field_name_node.value if isinstance(field_name_node, ast.Constant) and isinstance(field_name_node.value, str) else ""
                if field_name:
                    members.append(_field_member(
                        field_name, field_type_node, "", item, type_id, len(members),
                        {"python.instanceAttribute": "true", "python.classAttribute": "false", "python.namedTupleField": "true", "python.attributeOrigin": "namedtuple-factory"}))
    qualified = f"{module_name}.{name}" if module_name else name
    return {
        "id": type_id,
        "moduleId": f"python-module:{module_name or '<root>'}",
        "qualifiedName": qualified,
        "simpleName": name,
        "kind": "RECORD",
        "relativePath": relative_path,
        "packageName": _package_name(module_name),
        "members": members,
        "annotations": [],
        "imports": imports,
        "modifiers": [],
        "stereotypes": ["namedtuple"],
        "metadata": {
            "language": "python", "parserEngine": "python-stdlib-ast", "parserConfidence": "HIGH",
            "declarationKind": "namedtuple", "sourcePath": relative_path, "python.namedTuple": "true",
        },
        "sourceSpan": _span(node),
        "confidence": "HIGH",
    }


def _type_alias_item(node, module_name, relative_path, imports):
    alias_name = ""
    value_node = None
    type_parameters = []
    if hasattr(ast, "TypeAlias") and isinstance(node, ast.TypeAlias):
        alias_name = getattr(node.name, "id", "") or _safe_unparse(node.name)
        value_node = node.value
        type_parameters = [getattr(item, "name", "") or _safe_unparse(item) for item in getattr(node, "type_params", []) or []]
    elif isinstance(node, ast.AnnAssign) and isinstance(node.target, ast.Name):
        if _simple_name(_annotation_text(node.annotation)) == "TypeAlias":
            alias_name = node.target.id
            value_node = node.value
    if not alias_name or value_node is None:
        return None
    qualified = f"{module_name}.{alias_name}" if module_name else alias_name
    raw = _annotation_text(value_node)
    return {
        "id": f"python:{qualified}",
        "moduleId": f"python-module:{module_name or '<root>'}",
        "qualifiedName": qualified,
        "simpleName": alias_name,
        "kind": "TYPE_ALIAS",
        "relativePath": relative_path,
        "packageName": _package_name(module_name),
        "members": [],
        "annotations": [],
        "imports": imports,
        "modifiers": [],
        "stereotypes": ["type-alias"],
        "metadata": {
            "language": "python", "parserEngine": "python-stdlib-ast", "parserConfidence": "HIGH",
            "declarationKind": "type-alias", "sourcePath": relative_path,
            "python.aliasTarget": raw, "python.typeParameters": ",".join(item for item in type_parameters if item),
        },
        "sourceSpan": _span(node),
        "confidence": "HIGH",
    }


def _parse_requested_minor(value):
    text = str(value or "").strip()
    if not text:
        return None
    parts = text.split(".")
    try:
        major = int(parts[0])
        minor = int(parts[1]) if len(parts) > 1 else 0
    except (ValueError, TypeError):
        return None
    if major != 3:
        return None
    return minor


def _parse_tree(source, filename, requested_minor):
    if requested_minor is None:
        return ast.parse(source, filename=filename, type_comments=True)
    return ast.parse(source, filename=filename, type_comments=True, feature_version=(3, requested_minor))


def _inside_root(root_real, file_real):
    try:
        return os.path.commonpath([root_real, file_real]) == root_real
    except ValueError:
        return False


def _analyze(request_id, request):
    response = _base(request_id)
    diagnostics = []
    modules = []
    types = []
    relations = []
    source_root = os.path.realpath(str(request.get("sourceRoot") or ""))
    limits = request.get("limits") or {}
    max_files = int(limits.get("maxFiles") or 0)
    max_total_bytes = int(limits.get("maxTotalSourceBytes") or 0)
    files = list(request.get("files") or [])
    requested_minor = _parse_requested_minor(request.get("requestedPythonVersion"))

    if not source_root or not os.path.isdir(source_root):
        return _protocol_error(request_id, "INVALID_SOURCE_ROOT", "sourceRoot is not a readable directory.")
    if max_files > 0 and len(files) > max_files:
        return _protocol_error(request_id, "FILE_LIMIT", "Requested file count exceeds maxFiles.")

    total_bytes = 0
    seen_modules = set()
    for item in files:
        relative_path = str(item.get("relativePath") or "").replace("\\", "/")
        absolute_path = os.path.realpath(str(item.get("absolutePath") or ""))
        size_bytes = int(item.get("sizeBytes") or 0)
        total_bytes += max(0, size_bytes)
        if max_total_bytes > 0 and total_bytes > max_total_bytes:
            return _protocol_error(request_id, "SOURCE_BYTES_LIMIT", "Requested source size exceeds maxTotalSourceBytes.")
        if not absolute_path or not _inside_root(source_root, absolute_path):
            diagnostics.append(_diagnostic("FILE_OUTSIDE_ROOT", "ERROR", "File resolves outside sourceRoot.", relative_path))
            continue
        if not os.path.isfile(absolute_path):
            diagnostics.append(_diagnostic("FILE_NOT_FOUND", "ERROR", "Source file is not readable.", relative_path))
            continue
        try:
            with tokenize.open(absolute_path) as handle:
                source = handle.read()
            tree = _parse_tree(source, absolute_path, requested_minor)
        except SyntaxError as exc:
            diagnostics.append(_diagnostic(
                "PYTHON_SYNTAX_ERROR", "ERROR", str(exc.msg or "Python syntax error."),
                relative_path, int(exc.lineno or 0), int(exc.offset or 0)))
            continue
        except (OSError, UnicodeError, LookupError) as exc:
            diagnostics.append(_diagnostic("PYTHON_SOURCE_READ_ERROR", "ERROR", str(exc), relative_path))
            continue

        module_name = _module_name(relative_path)
        module_id = f"python-module:{module_name or '<root>'}"
        if module_id not in seen_modules:
            modules.append({
                "id": module_id,
                "qualifiedName": module_name,
                "displayName": module_name or "<root>",
                "relativePath": os.path.dirname(relative_path).replace("\\", "/"),
            })
            seen_modules.add(module_id)
        module_imports = _imports(tree, module_name, relative_path)
        module_typevars = _module_typevars(tree)
        module_container = _module_function_container(tree.body, module_name, relative_path, module_imports)
        if module_container is not None:
            types.append(module_container)
        _visit_classes(tree.body, module_name, relative_path, module_imports, [], module_typevars, types, relations)
        for node in tree.body:
            namedtuple = _functional_namedtuple(node, module_name, relative_path, module_imports)
            if namedtuple is not None:
                types.append(namedtuple)
                _field_relations(namedtuple, relations, set(module_typevars.keys()) | {namedtuple["simpleName"]})
            alias = _type_alias_item(node, module_name, relative_path, module_imports)
            if alias is not None:
                types.append(alias)
                _type_alias_relations(node, alias, relations, set(module_typevars.keys()))

    response["status"] = "PARTIAL" if diagnostics else "SUCCESS"
    response["diagnostics"] = diagnostics
    response["payload"] = {"modules": modules, "types": types, "relations": relations}
    return response


def main():
    try:
        request = json.load(sys.stdin)
    except (ValueError, TypeError):
        json.dump(_protocol_error("invalid-request", "INVALID_JSON", "Request JSON is invalid."), sys.stdout)
        return

    request_id = str(request.get("requestId") or "invalid-request")
    if request.get("schemaVersion") != SCHEMA_VERSION:
        json.dump(_protocol_error(request_id, "UNSUPPORTED_SCHEMA", "schemaVersion is not supported."), sys.stdout)
        return
    if request.get("protocolVersion") != PROTOCOL_VERSION:
        json.dump(_protocol_error(request_id, "UNSUPPORTED_PROTOCOL", "protocolVersion is not supported."), sys.stdout)
        return

    operation = request.get("operation")
    if operation == "capabilities":
        response = _capabilities(request_id)
    elif operation == "analyze":
        response = _analyze(request_id, request)
    else:
        response = _protocol_error(request_id, "UNKNOWN_OPERATION", "Operation is not supported.")
    json.dump(response, sys.stdout, ensure_ascii=False, separators=(",", ":"))


if __name__ == "__main__":
    main()
