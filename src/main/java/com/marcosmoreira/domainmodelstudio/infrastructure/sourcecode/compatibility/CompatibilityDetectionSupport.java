package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityEvidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityEvidenceKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityProfileMode;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityTechnology;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityDetectionRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityDetectionResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfile;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfileDetectorPort;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityTechnologies;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.VersionedTechnologySelection;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

abstract class CompatibilityDetectionSupport {
    protected static final Pattern TOML_ASSIGNMENT = Pattern.compile("^\\s*([A-Za-z0-9_.-]+)\\s*=\\s*(['\"])(.*?)\\2\\s*(?:#.*)?$");
    protected static void readIfExists(Path path, CompatibilityDetectionAccumulator accumulator, Consumer<DescriptorText> consumer) {
        if (!Files.isRegularFile(path)) {
            return;
        }
        try {
            consumer.accept(DescriptorText.read(path));
        } catch (IOException exception) {
            accumulator.warn("No se pudo leer " + path + ": " + exception.getMessage());
        }
    }

    protected static void readJsonIfExists(
            Path path,
            CompatibilityDetectionAccumulator accumulator,
            JsonDescriptorConsumer consumer
    ) {
        readIfExists(path, accumulator, descriptor -> {
            try {
                Map<String, Object> root = MinimalJsonParser.object(MinimalJsonParser.parse(descriptor.content()));
                consumer.accept(descriptor, root);
            } catch (RuntimeException exception) {
                accumulator.warn("No se pudo interpretar " + path + " como JSON: " + exception.getMessage());
            }
        });
    }

    protected static Document parseXml(String content) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        setAttribute(factory, XMLConstants.ACCESS_EXTERNAL_DTD, "");
        setAttribute(factory, XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        setFeature(factory, "http://apache.org/xml/features/disallow-doctype-decl", true);
        setFeature(factory, "http://xml.org/sax/features/external-general-entities", false);
        setFeature(factory, "http://xml.org/sax/features/external-parameter-entities", false);
        Document document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(content)));
        document.getDocumentElement().normalize();
        return document;
    }

    protected static void setFeature(DocumentBuilderFactory factory, String feature, boolean value) {
        try {
            factory.setFeature(feature, value);
        } catch (Exception ignored) {
            // El JDK usado puede no exponer una feature concreta; las otras defensas siguen activas.
        }
    }

    protected static void setAttribute(DocumentBuilderFactory factory, String attribute, String value) {
        try {
            factory.setAttribute(attribute, value);
        } catch (IllegalArgumentException ignored) {
            // Mantener compatibilidad con implementaciones XML que no exponen el atributo.
        }
    }

    protected static Map<String, String> mavenProperties(Element project) {
        Map<String, String> properties = new LinkedHashMap<>();
        Element element = directChild(project, "properties");
        if (element == null) {
            return properties;
        }
        NodeList children = element.getChildNodes();
        for (int index = 0; index < children.getLength(); index++) {
            Node child = children.item(index);
            if (child.getNodeType() == Node.ELEMENT_NODE) {
                properties.put(localName(child), child.getTextContent().strip());
            }
        }
        return properties;
    }

    protected static String resolveProperty(String value, Map<String, String> properties) {
        String resolved = value == null ? "" : value.strip();
        for (int iteration = 0; iteration < 8; iteration++) {
            Matcher matcher = Pattern.compile("\\$\\{([^}]+)}").matcher(resolved);
            if (!matcher.find()) {
                return resolved;
            }
            String replacement = properties.get(matcher.group(1));
            if (replacement == null) {
                return resolved;
            }
            resolved = matcher.replaceFirst(Matcher.quoteReplacement(replacement.strip()));
        }
        return resolved;
    }

    protected static Element directChild(Element parent, String name) {
        if (parent == null) {
            return null;
        }
        NodeList children = parent.getChildNodes();
        for (int index = 0; index < children.getLength(); index++) {
            Node child = children.item(index);
            if (child.getNodeType() == Node.ELEMENT_NODE && name.equals(localName(child))) {
                return (Element) child;
            }
        }
        return null;
    }

    protected static String childText(Element parent, String name) {
        Element child = directChild(parent, name);
        return child == null ? "" : child.getTextContent().strip();
    }

    protected static List<Element> descendants(Element root, String name) {
        List<Element> result = new ArrayList<>();
        NodeList nodes = root.getElementsByTagName("*");
        for (int index = 0; index < nodes.getLength(); index++) {
            Node node = nodes.item(index);
            if (node.getNodeType() == Node.ELEMENT_NODE && name.equals(localName(node))) {
                result.add((Element) node);
            }
        }
        return result;
    }

    protected static String localName(Node node) {
        String local = node.getLocalName();
        if (local != null && !local.isBlank()) {
            return local;
        }
        String name = node.getNodeName();
        int separator = name.indexOf(':');
        return separator >= 0 ? name.substring(separator + 1) : name;
    }

    protected static Optional<String> firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return Optional.of(value.strip());
            }
        }
        return Optional.empty();
    }

    protected static ParsedCodeConfidence numericConfidence(
            String version,
            ParsedCodeConfidence exact,
            ParsedCodeConfidence nonExact
    ) {
        return CompatibilityVersion.parse(version).isPresent() ? exact : nonExact;
    }

    protected static void matchAll(Pattern pattern, String content, Consumer<Matcher> consumer) {
        Matcher matcher = pattern.matcher(content == null ? "" : content);
        while (matcher.find()) {
            consumer.accept(matcher);
        }
    }

    protected static String normalizeNpmSpecifier(String raw) {
        String value = raw == null ? "" : raw.strip();
        String lowered = value.toLowerCase(Locale.ROOT);
        if (lowered.startsWith("workspace:")
                || lowered.startsWith("file:")
                || lowered.startsWith("link:")
                || lowered.startsWith("git:")
                || lowered.startsWith("git+")
                || lowered.startsWith("http:")
                || lowered.startsWith("https:")) {
            return "";
        }
        return value;
    }

    protected static String cleanLockVersion(String raw) {
        String version = raw == null ? "" : raw.strip();
        version = version.replaceAll("^[~^=<>]+", "");
        int parenthesis = version.indexOf('(');
        if (parenthesis >= 0) {
            version = version.substring(0, parenthesis);
        }
        return version.strip();
    }

    protected static Optional<String> assignmentValue(String line) {
        Matcher matcher = TOML_ASSIGNMENT.matcher(line == null ? "" : line);
        return matcher.matches() ? Optional.of(matcher.group(3).strip()) : Optional.empty();
    }

    protected static String normalizeJavaVersion(String raw) {
        String normalized = raw == null ? "" : raw.strip();
        if (normalized.matches("1\\.\\d+")) {
            return normalized.substring(2);
        }
        return normalized;
    }

    protected static String cleanPythonSpecifier(String raw) {
        String cleaned = raw == null ? "" : raw.replaceAll("\\s+", "").strip();
        return cleaned.replaceAll("[,\\]\\)]+$", "");
    }


    @FunctionalInterface
    protected interface JsonDescriptorConsumer {
        void accept(DescriptorText descriptor, Map<String, Object> root);
    }
}
