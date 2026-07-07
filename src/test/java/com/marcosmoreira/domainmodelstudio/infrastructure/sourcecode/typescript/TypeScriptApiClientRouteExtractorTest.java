package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class TypeScriptApiClientRouteExtractorTest {

    @Test
    void shouldResolveDirectConstantsTemplatesAxiosAndFetchRoutes() {
        String source = """
                const API_ROOT = '/api';
                export class ProductoGateway {
                    private readonly baseUrl = '/api/productos';
                    listar() { return this.http.get<Producto[]>(this.baseUrl); }
                    obtener(id: string) { return this.http.get<Producto>(`${this.baseUrl}/${id}`); }
                    guardar(p: Producto) { return axios.post(API_ROOT + '/productos', p); }
                    borrar(id: string) { return fetch(`${API_ROOT}/productos/${id}`, { method: 'DELETE' }); }
                }
                """;
        List<TypeScriptToken> tokens = TypeScriptLexicalSanitizer.tokenize(source);
        int bodyStart = indexOf(tokens, "{");
        int bodyEnd = matchingBrace(tokens, bodyStart);

        String routes = TypeScriptApiClientRouteExtractor.apiClientRoutesFor(source, tokens, "ProductoGateway",
                bodyStart, bodyEnd);

        assertTrue(routes.contains("GET /api/productos"), routes);
        assertTrue(routes.contains("GET /api/productos/{id}"), routes);
        assertTrue(routes.contains("POST /api/productos"), routes);
        assertTrue(routes.contains("DELETE /api/productos/{id}"), routes);
    }

    @Test
    void shouldKeepUnknownEnvironmentPrefixAuditableInsteadOfDroppingTheRoute() {
        String source = """
                export class OrdersClient {
                    listar() { return this.http.get(environment.apiUrl + '/orders'); }
                }
                """;
        List<TypeScriptToken> tokens = TypeScriptLexicalSanitizer.tokenize(source);
        int bodyStart = indexOf(tokens, "{");
        int bodyEnd = matchingBrace(tokens, bodyStart);

        String routes = TypeScriptApiClientRouteExtractor.apiClientRoutesFor(source, tokens, "OrdersClient",
                bodyStart, bodyEnd);

        assertTrue(routes.contains("GET {environment.apiUrl}/orders"), routes);
    }

    private static int indexOf(List<TypeScriptToken> tokens, String value) {
        for (int index = 0; index < tokens.size(); index++) {
            if (tokens.get(index).is(value)) {
                return index;
            }
        }
        return -1;
    }

    private static int matchingBrace(List<TypeScriptToken> tokens, int start) {
        int depth = 0;
        for (int index = start; index < tokens.size(); index++) {
            if (tokens.get(index).is("{")) {
                depth++;
            } else if (tokens.get(index).is("}") && --depth == 0) {
                return index;
            }
        }
        return -1;
    }
}
