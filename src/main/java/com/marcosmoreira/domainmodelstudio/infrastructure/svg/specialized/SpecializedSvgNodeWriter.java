package com.marcosmoreira.domainmodelstudio.infrastructure.svg.specialized;

import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;

/** Escribe nodos SVG genéricos y primitivas UML profesionales para diagramas especializados no temporales. */
final class SpecializedSvgNodeWriter {

    private final SpecializedSvgText text;

    SpecializedSvgNodeWriter(SpecializedSvgText text) {
        this.text = text;
    }

    void renderNode(StringBuilder svg, NodeLayout node, SpecializedSvgNode semantic, double offsetX, double offsetY) {
        double x = node.x() + offsetX;
        double y = node.y() + offsetY;
        double width = node.width();
        double height = node.height();
        String cssClass = semantic.cssClass();
        if (cssClass.contains("node-behavior-system-boundary")) {
            renderSystemBoundary(svg, semantic, x, y, width, height);
            return;
        }
        if (cssClass.contains("node-behavior-actor")) {
            renderActor(svg, semantic, x, y, width, height);
            return;
        }
        if (cssClass.contains("node-behavior-use-case")) {
            renderUseCase(svg, semantic, x, y, width, height);
            return;
        }
        if (cssClass.contains("node-behavior-initial-state")) {
            renderInitialState(svg, semantic, x, y, width, height);
            return;
        }
        if (cssClass.contains("node-behavior-final-state")) {
            renderFinalState(svg, semantic, x, y, width, height);
            return;
        }
        if (cssClass.contains("node-behavior-state")) {
            renderStateBox(svg, semantic, x, y, width, height);
            return;
        }
        renderCard(svg, semantic, x, y, width, height);
    }

    private void renderCard(StringBuilder svg, SpecializedSvgNode semantic, double x, double y, double width, double height) {
        svg.append("    <g class=\"node ").append(text.escapeAttr(semantic.cssClass())).append("\">\n");
        svg.append("      <rect class=\"body\" x=\"").append(text.format(x)).append("\" y=\"").append(text.format(y))
                .append("\" width=\"").append(text.format(width)).append("\" height=\"").append(text.format(height)).append("\"/>\n");
        svg.append("      <rect class=\"header\" x=\"").append(text.format(x)).append("\" y=\"").append(text.format(y))
                .append("\" width=\"").append(text.format(width)).append("\" height=\"30\"/>\n");
        appendTitleAndDetails(svg, semantic, x, y, width, height, 10.0, 20.0, 45.0);
        svg.append("    </g>\n");
    }

    private void renderUseCase(StringBuilder svg, SpecializedSvgNode semantic, double x, double y, double width, double height) {
        svg.append("    <g class=\"node ").append(text.escapeAttr(semantic.cssClass())).append("\">\n");
        svg.append("      <ellipse class=\"body use-case-ellipse\" cx=\"").append(text.format(x + width / 2.0))
                .append("\" cy=\"").append(text.format(y + height / 2.0))
                .append("\" rx=\"").append(text.format(Math.max(18.0, width / 2.0 - 5.0)))
                .append("\" ry=\"").append(text.format(Math.max(14.0, height / 2.0 - 5.0))).append("\"/>\n");
        svg.append("      <text class=\"node-title node-title-centered\" text-anchor=\"middle\" x=\"")
                .append(text.format(x + width / 2.0)).append("\" y=\"").append(text.format(y + height / 2.0 - 2.0))
                .append("\">").append(text.escape(text.shorten(semantic.title(), 34))).append("</text>\n");
        svg.append("    </g>\n");
    }

    private void renderSystemBoundary(StringBuilder svg, SpecializedSvgNode semantic, double x, double y, double width, double height) {
        svg.append("    <g class=\"node ").append(text.escapeAttr(semantic.cssClass())).append("\">\n");
        svg.append("      <rect class=\"body system-boundary-box\" x=\"").append(text.format(x)).append("\" y=\"").append(text.format(y))
                .append("\" width=\"").append(text.format(width)).append("\" height=\"").append(text.format(height)).append("\"/>\n");
        svg.append("      <text class=\"node-title system-boundary-title\" x=\"").append(text.format(x + 16.0))
                .append("\" y=\"").append(text.format(y + 24.0)).append("\">")
                .append(text.escape(text.shorten(semantic.title(), 64))).append("</text>\n");
        svg.append("    </g>\n");
    }

    private void renderActor(StringBuilder svg, SpecializedSvgNode semantic, double x, double y, double width, double height) {
        double cx = x + width / 2.0;
        double top = y + 12.0;
        double headRadius = Math.min(11.0, Math.max(6.0, height * 0.08));
        double headCy = top + headRadius;
        double bodyTop = headCy + headRadius + 4.0;
        double bodyBottom = Math.min(y + height - 38.0, bodyTop + Math.max(25.0, height * 0.30));
        double armY = bodyTop + Math.max(8.0, (bodyBottom - bodyTop) * 0.35);
        double armHalf = Math.min(26.0, width * 0.24);
        double legHalf = Math.min(18.0, width * 0.18);
        svg.append("    <g class=\"node ").append(text.escapeAttr(semantic.cssClass())).append("\">\n");
        svg.append("      <circle class=\"actor-head\" cx=\"").append(text.format(cx)).append("\" cy=\"").append(text.format(headCy))
                .append("\" r=\"").append(text.format(headRadius)).append("\"/>\n");
        appendLine(svg, "actor-line", cx, bodyTop, cx, bodyBottom);
        appendLine(svg, "actor-line", cx - armHalf, armY, cx + armHalf, armY);
        appendLine(svg, "actor-line", cx, bodyBottom, cx - legHalf, Math.min(y + height - 20.0, bodyBottom + 25.0));
        appendLine(svg, "actor-line", cx, bodyBottom, cx + legHalf, Math.min(y + height - 20.0, bodyBottom + 25.0));
        svg.append("      <text class=\"node-title node-title-centered\" text-anchor=\"middle\" x=\"")
                .append(text.format(cx)).append("\" y=\"").append(text.format(y + height - 6.0)).append("\">")
                .append(text.escape(text.shorten(semantic.title(), 24))).append("</text>\n");
        svg.append("    </g>\n");
    }

    private void renderInitialState(StringBuilder svg, SpecializedSvgNode semantic, double x, double y, double width, double height) {
        double cx = x + width / 2.0;
        double cy = y + height / 2.0 - 6.0;
        double radius = Math.max(8.0, Math.min(width, height) / 2.0 - 14.0);
        svg.append("    <g class=\"node ").append(text.escapeAttr(semantic.cssClass())).append("\">\n");
        svg.append("      <circle class=\"state-initial-dot\" cx=\"").append(text.format(cx)).append("\" cy=\"").append(text.format(cy))
                .append("\" r=\"").append(text.format(radius)).append("\"/>\n");
        appendSmallCenteredTitle(svg, semantic, cx, y + height - 4.0, 18);
        svg.append("    </g>\n");
    }

    private void renderFinalState(StringBuilder svg, SpecializedSvgNode semantic, double x, double y, double width, double height) {
        double cx = x + width / 2.0;
        double cy = y + height / 2.0 - 6.0;
        double radius = Math.max(10.0, Math.min(width, height) / 2.0 - 14.0);
        svg.append("    <g class=\"node ").append(text.escapeAttr(semantic.cssClass())).append("\">\n");
        svg.append("      <circle class=\"state-final-outer\" cx=\"").append(text.format(cx)).append("\" cy=\"").append(text.format(cy))
                .append("\" r=\"").append(text.format(radius)).append("\"/>\n");
        svg.append("      <circle class=\"state-final-inner\" cx=\"").append(text.format(cx)).append("\" cy=\"").append(text.format(cy))
                .append("\" r=\"").append(text.format(Math.max(5.5, radius * 0.56))).append("\"/>\n");
        appendSmallCenteredTitle(svg, semantic, cx, y + height - 4.0, 18);
        svg.append("    </g>\n");
    }

    private void renderStateBox(StringBuilder svg, SpecializedSvgNode semantic, double x, double y, double width, double height) {
        svg.append("    <g class=\"node ").append(text.escapeAttr(semantic.cssClass())).append("\">\n");
        svg.append("      <rect class=\"body state-box\" x=\"").append(text.format(x)).append("\" y=\"").append(text.format(y))
                .append("\" width=\"").append(text.format(width)).append("\" height=\"").append(text.format(height))
                .append("\" rx=\"10\" ry=\"10\"/>\n");
        appendTitleAndDetails(svg, semantic, x, y, width, height, 12.0, 24.0, 48.0);
        svg.append("    </g>\n");
    }

    private void appendTitleAndDetails(StringBuilder svg, SpecializedSvgNode semantic, double x, double y, double width, double height, double insetX, double titleY, double detailStartY) {
        svg.append("      <text class=\"node-title\" x=\"").append(text.format(x + insetX)).append("\" y=\"")
                .append(text.format(y + titleY)).append("\">").append(text.escape(text.shorten(semantic.title(), 34))).append("</text>\n");
        svg.append("      <text class=\"node-kind\" x=\"").append(text.format(x + insetX)).append("\" y=\"")
                .append(text.format(y + detailStartY)).append("\">").append(text.escape(text.shorten(semantic.kindLabel(), 40))).append("</text>\n");
        double rowY = y + detailStartY + 19.0;
        for (String detail : semantic.details()) {
            if (rowY > y + height - 8.0) {
                break;
            }
            svg.append("      <text class=\"node-detail\" x=\"").append(text.format(x + insetX)).append("\" y=\"")
                    .append(text.format(rowY)).append("\">").append(text.escape(text.shorten(detail, 46))).append("</text>\n");
            rowY += 16.0;
        }
    }

    private void appendSmallCenteredTitle(StringBuilder svg, SpecializedSvgNode semantic, double cx, double y, int maxLength) {
        svg.append("      <text class=\"node-kind node-title-centered\" text-anchor=\"middle\" x=\"")
                .append(text.format(cx)).append("\" y=\"").append(text.format(y)).append("\">")
                .append(text.escape(text.shorten(semantic.title(), maxLength))).append("</text>\n");
    }

    private void appendLine(StringBuilder svg, String cssClass, double x1, double y1, double x2, double y2) {
        svg.append("      <line class=\"").append(cssClass).append("\" x1=\"").append(text.format(x1)).append("\" y1=\"")
                .append(text.format(y1)).append("\" x2=\"").append(text.format(x2)).append("\" y2=\"")
                .append(text.format(y2)).append("\"/>\n");
    }
}
