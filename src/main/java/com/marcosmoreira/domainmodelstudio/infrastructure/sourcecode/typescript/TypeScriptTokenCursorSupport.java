package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeFrameworkFacet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeImport;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMember;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMemberKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModule;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModifier;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeVisibility;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

abstract class TypeScriptTokenCursorSupport {
    protected final SourceRoot sourceRoot;
    protected final SourceFileCandidate file;
    protected final List<TypeScriptToken> tokens;
    protected final String source;
    protected final Map<String, ParsedCodeModule> modulesById = new LinkedHashMap<>();
    protected final List<ParsedCodeType> types = new ArrayList<>();
    protected final List<ParsedCodeRelation> relations = new ArrayList<>();
    TypeScriptTokenCursorSupport(SourceRoot sourceRoot, SourceFileCandidate file, List<TypeScriptToken> tokens) {
        this(sourceRoot, file, tokens, "");
    }

    TypeScriptTokenCursorSupport(SourceRoot sourceRoot, SourceFileCandidate file, List<TypeScriptToken> tokens, String source) {
        this.sourceRoot = sourceRoot;
        this.file = file;
        this.tokens = List.copyOf(tokens == null ? List.of() : tokens);
        this.source = source == null ? "" : source;
    }
    protected int findAliasEndBalanced(int start) {
        int round = 0;
        int square = 0;
        int curly = 0;
        int angle = 0;
        for (int index = start; index < tokens.size(); index++) {
            String text = tokens.get(index).text();
            if (index > start && round == 0 && square == 0 && curly == 0 && angle == 0
                    && probableDeclarationStart(index) && lineBreakBefore(index)) {
                return index - 1;
            }
            switch (text) {
                case "(" -> round++;
                case ")" -> round = Math.max(0, round - 1);
                case "[" -> square++;
                case "]" -> square = Math.max(0, square - 1);
                case "{" -> curly++;
                case "}" -> curly = Math.max(0, curly - 1);
                case "<" -> angle++;
                case ">" -> angle = Math.max(0, angle - 1);
                case ";" -> {
                    if (round == 0 && square == 0 && curly == 0 && angle == 0) {
                        return index;
                    }
                }
                default -> {
                }
            }
        }
        return tokens.size();
    }

    protected boolean probableDeclarationStart(int index) {
        if (index < 0 || index >= tokens.size()) {
            return false;
        }
        String text = tokens.get(index).text();
        if (isTypeDeclaration(text)) {
            return true;
        }
        if (!List.of("export", "default", "declare", "abstract").contains(text)) {
            return false;
        }
        int limit = Math.min(tokens.size(), index + 6);
        for (int cursor = index + 1; cursor < limit; cursor++) {
            String candidate = tokens.get(cursor).text();
            if (isTypeDeclaration(candidate)) {
                return true;
            }
            if (!List.of("export", "default", "declare", "abstract").contains(candidate)) {
                return false;
            }
        }
        return false;
    }

    protected boolean lineBreakBefore(int index) {
        if (source.isBlank() || index <= 0 || index >= tokens.size()) {
            return false;
        }
        TypeScriptToken previous = tokens.get(index - 1);
        TypeScriptToken current = tokens.get(index);
        int from = Math.min(source.length(), previous.index() + previous.text().length());
        int to = Math.min(source.length(), current.index());
        return to > from && source.substring(from, to).contains("\n");
    }

    protected int findBodyStart(int start, String keyword) {
        String target = "type".equals(keyword) ? "=" : "{";
        for (int index = start; index < tokens.size(); index++) {
            if (tokens.get(index).is(target)) {
                return index;
            }
            if (tokens.get(index).is(";") && !"type".equals(keyword)) {
                return -1;
            }
        }
        return -1;
    }
    protected int findMatching(int start, String open, String close) {
        int depth = 0;
        for (int index = start; index < tokens.size(); index++) {
            if (tokens.get(index).is(open)) {
                depth++;
            } else if (tokens.get(index).is(close) && --depth == 0) {
                return index;
            }
        }
        return -1;
    }
    protected String typeAfterColon(int start, int end) {
        int colon = -1;
        for (int index = start; index < end; index++) {
            if (tokens.get(index).is(":")) {
                colon = index + 1;
                break;
            }
            if (isMemberBoundaryOrBody(tokens.get(index).text())) {
                return "";
            }
        }
        if (colon < 0) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (int index = colon; index < end && !isMemberBoundaryOrBody(tokens.get(index).text()); index++) {
            if (tokens.get(index).is("=")) {
                break;
            }
            out.append(tokens.get(index).text()).append(' ');
        }
        return out.toString().strip();
    }
    protected String returnTypeAfterCallable(int parenStart, int end) {
        int parenEnd = findMatching(parenStart, "(", ")");
        return parenEnd >= 0 ? typeAfterColon(parenEnd + 1, end) : "";
    }
    protected String signatureFrom(int start, int end) {
        StringBuilder signature = new StringBuilder();
        int round = 0;
        int square = 0;
        int angle = 0;
        for (int index = start; index < end; index++) {
            String text = tokens.get(index).text();
            if ("{".equals(text) && round == 0 && square == 0 && angle == 0) {
                break;
            }
            if (";".equals(text) && round == 0 && square == 0 && angle == 0) {
                break;
            }
            if ("(".equals(text)) {
                round++;
            } else if (")".equals(text)) {
                round = Math.max(0, round - 1);
            } else if ("[".equals(text)) {
                square++;
            } else if ("]".equals(text)) {
                square = Math.max(0, square - 1);
            } else if ("<".equals(text)) {
                angle++;
            } else if (">".equals(text)) {
                angle = Math.max(0, angle - 1);
            }
            signature.append(text);
            if (!List.of("(", ")", ":", "?", ".", ",", "<", ">", "[", "]").contains(text)) {
                signature.append(' ');
            }
        }
        return signature.toString().strip();
    }
    protected String propertySignature(String name, String type) {
        return type.isBlank() ? name : name + ": " + type;
    }
    protected int advanceAfterCallable(int start, int end) {
        int round = 0;
        int square = 0;
        int angle = 0;
        for (int index = start; index < end; index++) {
            String text = tokens.get(index).text();
            if ("(".equals(text)) {
                round++;
            } else if (")".equals(text)) {
                round = Math.max(0, round - 1);
            } else if ("[".equals(text)) {
                square++;
            } else if ("]".equals(text)) {
                square = Math.max(0, square - 1);
            } else if ("<".equals(text)) {
                angle++;
            } else if (">".equals(text)) {
                angle = Math.max(0, angle - 1);
            } else if ("{".equals(text) && round == 0 && square == 0 && angle == 0) {
                int close = findMatching(index, "{", "}");
                return close > index ? close + 1 : end;
            } else if (";".equals(text) && round == 0 && square == 0 && angle == 0) {
                return index + 1;
            }
        }
        return end;
    }
    protected int advanceToMemberBoundary(int start, int end) {
        int nested = 0;
        for (int index = start; index < end; index++) {
            String token = tokens.get(index).text();
            if ("(".equals(token) || "<".equals(token) || "[".equals(token)) {
                nested++;
            } else if ((")".equals(token) || ">".equals(token) || "]".equals(token)) && nested > 0) {
                nested--;
            } else if (nested == 0 && isMemberBoundary(token)) {
                return index + 1;
            }
        }
        return end;
    }
    protected int skipMemberSeparators(int index, int end) {
        while (index < end && isMemberBoundary(tokens.get(index).text())) {
            index++;
        }
        return index;
    }
    protected boolean isMemberBoundary(String token) {
        return ";".equals(token) || ",".equals(token) || "}".equals(token);
    }
    protected boolean isMemberBoundaryOrBody(String token) {
        return isMemberBoundary(token) || "{".equals(token);
    }
    protected int nextIdentifier(int start) {
        for (int index = start; index < tokens.size(); index++) {
            if (tokens.get(index).isIdentifier()) {
                return index;
            }
        }
        return -1;
    }
    protected int nextDeclarationCursor(int start) {
        int index = start;
        while (index < tokens.size() && (tokens.get(index).is(".") || tokens.get(index).isIdentifier())) {
            index++;
        }
        if (index < tokens.size() && tokens.get(index).is("(")) {
            int close = findMatching(index, "(", ")");
            return close > index ? close + 1 : index + 1;
        }
        return index;
    }
    protected int firstTokenAfter(int index) {
        int candidate = index + 1;
        return candidate < tokens.size() ? candidate : -1;
    }

    protected String renderTokens(int start, int end) {
        StringBuilder out = new StringBuilder();
        String previous = "";
        for (int index = Math.max(0, start); index < Math.min(end, tokens.size()); index++) {
            String current = tokens.get(index).text();
            if (needsSpace(previous, current)) {
                out.append(' ');
            }
            out.append(current);
            previous = current;
        }
        return out.toString().strip();
    }

    protected boolean needsSpace(String previous, String current) {
        if (previous == null || previous.isBlank() || current == null || current.isBlank()) {
            return false;
        }
        return isWordLike(previous) && isWordLike(current);
    }

    protected boolean isWordLike(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        char first = value.charAt(0);
        return Character.isJavaIdentifierStart(first) || Character.isDigit(first) || first == '_' || first == '$';
    }

    protected Map<String, String> withMetadata(Map<String, String> metadata, String key, String value) {
        Map<String, String> out = new LinkedHashMap<>(metadata == null ? Map.of() : metadata);
        if (key != null && !key.isBlank() && value != null && !value.isBlank()) {
            out.put(key, value);
        }
        return Map.copyOf(out);
    }

    protected ParsedCodeTypeKind kindFor(String keyword) {
        return switch (keyword) {
            case "interface" -> ParsedCodeTypeKind.INTERFACE;
            case "enum" -> ParsedCodeTypeKind.ENUM;
            case "type" -> ParsedCodeTypeKind.TYPE_ALIAS;
            default -> ParsedCodeTypeKind.CLASS;
        };
    }
    protected boolean isTypeDeclaration(String token) {
        return List.of("class", "interface", "enum", "type").contains(token);
    }
    protected boolean isSkippableModifier(String token) {
        return List.of("export", "default", "abstract", "declare", "async", "namespace", "module").contains(token);
    }
    protected boolean isMemberModifier(String token) {
        return List.of("public", "private", "protected", "readonly", "static", "abstract", "override", "async",
                "declare", "accessor").contains(token);
    }
    protected ParsedCodeVisibility visibilityFromModifier(String modifier, ParsedCodeVisibility fallback) {
        return switch (modifier) {
            case "private" -> ParsedCodeVisibility.PRIVATE;
            case "protected" -> ParsedCodeVisibility.PROTECTED;
            case "public" -> ParsedCodeVisibility.PUBLIC;
            default -> fallback;
        };
    }
}
