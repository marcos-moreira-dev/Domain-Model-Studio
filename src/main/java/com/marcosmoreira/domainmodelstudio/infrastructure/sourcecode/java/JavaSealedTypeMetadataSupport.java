package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.Tree;
import java.util.Map;
import javax.lang.model.element.Modifier;

/** Conserva en el modelo neutral la semántica declarativa propia de tipos sealed. */
final class JavaSealedTypeMetadataSupport {
    private JavaSealedTypeMetadataSupport() {
    }

    static void append(ClassTree classTree, Map<String, String> metadata) {
        if (classTree == null || metadata == null) {
            return;
        }
        var flags = classTree.getModifiers().getFlags();
        if (flags.contains(Modifier.SEALED)) {
            metadata.put("sealedType", "true");
        }
        if (flags.contains(Modifier.NON_SEALED)) {
            metadata.put("nonSealedType", "true");
        }
        if (classTree.getPermitsClause() != null && !classTree.getPermitsClause().isEmpty()) {
            metadata.put("permitsTypes", classTree.getPermitsClause().stream()
                    .map(Tree::toString)
                    .reduce((left, right) -> left + "," + right)
                    .orElse(""));
        }
    }
}
