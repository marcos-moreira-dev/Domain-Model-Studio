package com.marcosmoreira.domainmodelstudio.application.theory;

import java.util.List;
import java.util.Objects;
import java.nio.file.Path;

/** Contenido neutral de la guía académica listo para publicarse como PDF de lectura. */
public record TheoryGuidePdfContent(String title, List<Category> categories) {

    public TheoryGuidePdfContent {
        Objects.requireNonNull(title, "title");
        categories = List.copyOf(Objects.requireNonNull(categories, "categories"));
    }

    public record Category(String title, String summary, List<Section> sections) {
        public Category {
            Objects.requireNonNull(title, "title");
            Objects.requireNonNull(summary, "summary");
            sections = List.copyOf(Objects.requireNonNull(sections, "sections"));
        }
    }

    public record Section(String title, String summary, List<Block> blocks) {
        public Section {
            Objects.requireNonNull(title, "title");
            Objects.requireNonNull(summary, "summary");
            blocks = List.copyOf(Objects.requireNonNull(blocks, "blocks"));
        }
    }

    public record Block(String title, List<String> lines, List<Figure> figures) {
        public Block {
            Objects.requireNonNull(title, "title");
            lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
            figures = List.copyOf(Objects.requireNonNull(figures, "figures"));
        }

        public Block(String title, List<String> lines) {
            this(title, lines, List.of());
        }
    }

    /** Figura didáctica ya rasterizada a PNG para incrustarla en el PDF. */
    public record Figure(Path imagePath, String caption) {
        public Figure {
            Objects.requireNonNull(imagePath, "imagePath");
            caption = caption == null ? "" : caption.strip();
        }
    }
}
