package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlVisibility;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class Tanda070ProfessionalUmlV2LayoutTest {

    @Test
    void classifierUsesExplicitEvidenceAndKeepsUnknownWhenEvidenceIsInsufficient() {
        UmlClassSemanticRoleClassifier classifier = new UmlClassSemanticRoleClassifier();

        assertEquals(UmlClassSemanticRole.CONTROLLER,
                classifier.classify(node("controller", "OrderController", UmlClassKind.CLASS, "com.acme.web")));
        assertEquals(UmlClassSemanticRole.REPOSITORY,
                classifier.classify(node("repository", "Orders", UmlClassKind.REPOSITORY, "com.acme")));
        assertEquals(UmlClassSemanticRole.UNKNOWN,
                classifier.classify(node("mystery", "Mystery", UmlClassKind.CLASS, "com.acme.misc")));
    }

    @Test
    void strongestUmlRelationsDefineBackboneBeforeDependencies() {
        UmlClassProfessionalRelationPolicy policy = new UmlClassProfessionalRelationPolicy();
        UmlClassBackboneSelection selection = policy.backboneSelection(List.of(
                relation("weak", "service", "repository", UmlRelationKind.DEPENDENCY),
                relation("strong", "impl", "contract", UmlRelationKind.IMPLEMENTATION)));

        assertEquals(UmlClassStructuralRelationTier.HIERARCHY, selection.tier());
        assertEquals(List.of("strong"), selection.relations().stream().map(UmlClassRelation::id).toList());
    }

    @Test
    void hierarchyRemainsSkeletonAndSecondaryFamiliesDoNotDistortIt() {
        List<UmlClassNode> nodes = List.of(
                node("contract", "PaymentPort", UmlClassKind.INTERFACE, "com.acme.payments"),
                node("impl", "PaymentService", UmlClassKind.SERVICE, "com.acme.payments"),
                node("controller", "PaymentController", UmlClassKind.CONTROLLER, "com.acme.payments"),
                node("repository", "PaymentRepository", UmlClassKind.REPOSITORY, "com.acme.payments"));
        List<UmlClassRelation> relations = List.of(
                relation("implementation", "impl", "contract", UmlRelationKind.IMPLEMENTATION),
                relation("controller-service", "controller", "impl", UmlRelationKind.DEPENDENCY),
                relation("service-repository", "impl", "repository", UmlRelationKind.DEPENDENCY));

        UmlClassScalablePackingPlan plan = new UmlClassSubgraphPackingPolicy()
                .plan(nodes, relations, metrics(nodes));

        assertEquals(0, plan.placementByClassId().get("contract").hierarchyLevel());
        assertEquals(1, plan.placementByClassId().get("impl").hierarchyLevel());
        assertTrue(plan.placementByClassId().get("controller").hierarchyLevel() > 1);
        assertTrue(plan.placementByClassId().get("repository").hierarchyLevel() > 1);
        assertEquals(4, plan.placementByClassId().size());
    }

    @Test
    void disconnectedClassesInSamePackageArePackedBySemanticFamilyNotIdentifier() {
        List<UmlClassNode> nodes = List.of(
                node("a-repository", "OrderRepository", UmlClassKind.REPOSITORY, "com.acme.orders"),
                node("z-controller", "OrderController", UmlClassKind.CONTROLLER, "com.acme.orders"),
                node("m-service", "OrderService", UmlClassKind.SERVICE, "com.acme.orders"));

        UmlClassScalablePackingPlan plan = new UmlClassSubgraphPackingPolicy()
                .plan(nodes, List.of(), metrics(nodes));

        List<String> visualOrder = plan.components().stream()
                .flatMap(component -> component.classIds().stream())
                .toList();
        assertEquals(List.of("z-controller", "m-service", "a-repository"), visualOrder);
    }

    private static Map<String, UmlClassBoxMetrics> metrics(List<UmlClassNode> nodes) {
        Map<String, UmlClassBoxMetrics> metrics = new HashMap<>();
        nodes.forEach(node -> metrics.put(node.id(), new UmlClassBoxMetrics(220.0, 140.0, 0, 0)));
        return metrics;
    }

    private static UmlClassNode node(String id, String name, UmlClassKind kind, String packageName) {
        return new UmlClassNode(id, "m", name, packageName, kind,
                UmlVisibility.PUBLIC, "", "", List.of(), "");
    }

    private static UmlClassRelation relation(String id, String source, String target, UmlRelationKind kind) {
        return new UmlClassRelation(id, source, target, kind, "", "", "");
    }
}
