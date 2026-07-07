package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModifier;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PythonDjangoOrmSemanticEnricherTest {

    @TempDir
    Path tempDir;

    @Test
    void enrichesModelsFieldsRelationsAndAbstractMetaWithoutImportingDjango() throws Exception {
        Path file = Files.writeString(tempDir.resolve("models.py"), """
                from django.db import models

                class Customer(models.Model):
                    name = models.CharField(max_length=120)

                class Tag(models.Model):
                    label = models.CharField(max_length=50)

                class Order(models.Model):
                    customer = models.ForeignKey(Customer, on_delete=models.CASCADE, related_name="orders")
                    approver = models.OneToOneField("Customer", on_delete=models.PROTECT, null=True)
                    tags = models.ManyToManyField("Tag", related_name="orders")

                    class Meta:
                        abstract = True
                """);

        var project = parse(file);
        var order = project.types().stream().filter(type -> type.simpleName().equals("Order"))
                .findFirst().orElseThrow();

        assertTrue(order.hasFrameworkFacet("django-orm", "model"));
        assertTrue(order.hasStereotype("django:model"));
        assertTrue(order.modifiers().contains(ParsedCodeModifier.ABSTRACT));
        assertEquals("true", order.metadata().get("django.abstractModel"));

        var customerField = order.members().stream().filter(member -> member.name().equals("customer"))
                .findFirst().orElseThrow();
        assertEquals("ForeignKey", customerField.metadata().get("django.fieldKind"));
        assertEquals("orders", customerField.metadata().get("django.relatedName"));
        assertEquals("models.CASCADE", customerField.metadata().get("django.onDelete"));

        var foreignKey = project.relations().stream().filter(relation -> relation.id().contains("#django:customer:"))
                .findFirst().orElseThrow();
        assertEquals("Customer", foreignKey.targetTypeName());
        assertEquals("1", foreignKey.targetMultiplicity().label());
        assertEquals("FRAMEWORK_API", foreignKey.metadata().get(ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND));
        assertEquals("CONFIRMED", foreignKey.metadata().get(ParsedCodeMetadataKeys.SEMANTIC_ASSERTION_STATUS));

        var oneToOne = project.relations().stream().filter(relation -> relation.id().contains("#django:approver:"))
                .findFirst().orElseThrow();
        assertEquals("0..1", oneToOne.targetMultiplicity().label());

        var manyToMany = project.relations().stream().filter(relation -> relation.id().contains("#django:tags:"))
                .findFirst().orElseThrow();
        assertEquals("0..*", manyToMany.sourceMultiplicity().label());
        assertEquals("0..*", manyToMany.targetMultiplicity().label());
    }

    @Test
    void rejectsSameNamedCustomOrmWhenImportProvenanceIsNotDjango() throws Exception {
        Path file = Files.writeString(tempDir.resolve("custom.py"), """
                from custom_orm import models

                class Customer:
                    pass

                class Order(models.Model):
                    customer = models.ForeignKey(Customer)
                """);

        var project = parse(file);
        var order = project.types().stream().filter(type -> type.simpleName().equals("Order"))
                .findFirst().orElseThrow();

        assertFalse(order.hasFrameworkFacet("django-orm", "model"));
        assertFalse(project.relations().stream().anyMatch(relation -> relation.id().contains("#django:")));
    }

    @Test
    void keepsSymbolicSettingsTargetUnresolvedInsteadOfInventingAClass() throws Exception {
        Path file = Files.writeString(tempDir.resolve("auth_models.py"), """
                from django.conf import settings
                from django.db import models

                class Audit(models.Model):
                    actor = models.ForeignKey(settings.AUTH_USER_MODEL, on_delete=models.PROTECT)
                """);

        var project = parse(file);
        var audit = project.types().stream().filter(type -> type.simpleName().equals("Audit"))
                .findFirst().orElseThrow();
        var actor = audit.members().stream().filter(member -> member.name().equals("actor"))
                .findFirst().orElseThrow();

        assertEquals("settings.AUTH_USER_MODEL", actor.metadata().get("django.targetRaw"));
        assertFalse(project.relations().stream().anyMatch(relation -> relation.id().contains("#django:actor:")));
    }

    @Test
    void acceptsAliasedDjangoImportsAndStringTargets() throws Exception {
        Path file = Files.writeString(tempDir.resolve("aliases.py"), """
                from django.db import models as djmodels
                from django.db.models import ForeignKey as FK

                class Customer(djmodels.Model):
                    pass

                class Order(djmodels.Model):
                    customer = FK("Customer", on_delete=djmodels.CASCADE, null=True)
                """);

        var project = parse(file);
        var order = project.types().stream().filter(type -> type.simpleName().equals("Order"))
                .findFirst().orElseThrow();
        assertTrue(order.hasFrameworkFacet("django-orm", "model"));
        var relation = project.relations().stream().filter(value -> value.id().contains("#django:customer:"))
                .findFirst().orElseThrow();
        assertEquals("Customer", relation.targetTypeName());
        assertEquals("0..1", relation.targetMultiplicity().label());
    }

    private com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject parse(Path file) {
        var version = SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.13");
        var root = new SourceRoot("py", "Python", tempDir, SourceRootKind.BACKEND, List.of(version));
        return new PythonEngineContractSourceCodeParserAdapter().parse(new SourceCodeParseRequest(
                root, version, List.of(new SourceFileCandidate(
                        file, tempDir.relativize(file), SourceLanguage.PYTHON, root.id()))));
    }
}
