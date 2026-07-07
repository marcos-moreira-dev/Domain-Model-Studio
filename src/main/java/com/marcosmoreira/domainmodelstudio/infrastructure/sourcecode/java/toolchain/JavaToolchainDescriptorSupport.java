package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/** Lectura segura y utilidades textuales compartidas por descriptores Maven/Gradle. */
final class JavaToolchainDescriptorSupport {
    private JavaToolchainDescriptorSupport() {}

    static Document parseXml(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        factory.setNamespaceAware(false);
        return factory.newDocumentBuilder().parse(
                new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
    }

    static Element directChild(Element parent, String name) {
        if (parent == null) return null;
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (node instanceof Element child && name.equals(child.getTagName())) return child;
        }
        return null;
    }

    static List<Element> directChildren(Element parent, String name) {
        if (parent == null) return List.of();
        List<Element> result = new ArrayList<>();
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            if (children.item(i) instanceof Element child && name.equals(child.getTagName())) {
                result.add(child);
            }
        }
        return List.copyOf(result);
    }

    static List<String> directChildTexts(Element parent, String name) {
        if (parent == null) return List.of();
        List<String> result = new ArrayList<>();
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            if (children.item(i) instanceof Element child && name.equals(child.getTagName())) {
                String value = text(child);
                if (!value.isBlank()) result.add(value);
            }
        }
        return List.copyOf(result);
    }

    static String text(Element element) {
        return element == null || element.getTextContent() == null ? "" : element.getTextContent().strip();
    }

    static String stripGradleComments(String source) {
        if (source == null || source.isEmpty()) return "";
        StringBuilder out = new StringBuilder(source.length());
        int state = 0; // normal, single, double, triple-single, triple-double, line, block
        for (int i = 0; i < source.length(); i++) {
            char c = source.charAt(i);
            char next = i + 1 < source.length() ? source.charAt(i + 1) : '\0';
            if (state == 5) {
                if (c == '\n' || c == '\r') { state = 0; out.append(c); } else out.append(' ');
                continue;
            }
            if (state == 6) {
                if (c == '*' && next == '/') { out.append("  "); i++; state = 0; }
                else out.append(c == '\n' || c == '\r' ? c : ' ');
                continue;
            }
            if (state == 3 || state == 4) {
                char quote = state == 3 ? '\'' : '"';
                if (c == quote && i + 2 < source.length()
                        && source.charAt(i + 1) == quote && source.charAt(i + 2) == quote) {
                    out.append(quote).append(quote).append(quote); i += 2; state = 0;
                } else out.append(c);
                continue;
            }
            if (state == 1 || state == 2) {
                out.append(c);
                if (c == '\\' && i + 1 < source.length()) { out.append(source.charAt(++i)); continue; }
                if ((state == 1 && c == '\'') || (state == 2 && c == '"')) state = 0;
                continue;
            }
            if (c == '/' && next == '/') { out.append("  "); i++; state = 5; continue; }
            if (c == '/' && next == '*') { out.append("  "); i++; state = 6; continue; }
            if ((c == '\'' || c == '"') && i + 2 < source.length()
                    && source.charAt(i + 1) == c && source.charAt(i + 2) == c) {
                out.append(c).append(c).append(c); i += 2; state = c == '\'' ? 3 : 4; continue;
            }
            if (c == '\'') state = 1;
            else if (c == '"') state = 2;
            out.append(c);
        }
        return out.toString();
    }
}
