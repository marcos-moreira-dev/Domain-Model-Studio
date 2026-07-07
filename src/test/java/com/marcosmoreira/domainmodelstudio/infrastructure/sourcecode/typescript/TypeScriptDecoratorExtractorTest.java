package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class TypeScriptDecoratorExtractorTest {

    @Test
    void shouldPreserveUsefulObjectLiteralArgumentsWithNestedValues() {
        String source = """
                @Component({
                    selector: 'app-demo',
                    standalone: true,
                    imports: [CommonModule, RouterLink],
                    providers: [{ provide: TOKEN, useValue: 'x,y' }]
                })
                export class DemoComponent {}
                """;
        List<TypeScriptToken> tokens = TypeScriptLexicalSanitizer.tokenize(source);

        TypeScriptDecoratorDescriptor decorator = TypeScriptDecoratorExtractor.read(source, tokens, 0);

        assertEquals("Component", decorator.name());
        assertEquals("'app-demo'", decorator.arguments().get("selector"));
        assertEquals("true", decorator.arguments().get("standalone"));
        assertEquals("[CommonModule, RouterLink]", decorator.arguments().get("imports"));
        assertTrue(decorator.arguments().get("providers").contains("useValue: 'x,y'"));
        assertTrue(decorator.rawText().startsWith("@Component("));
    }
}
