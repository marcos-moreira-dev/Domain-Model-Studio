package com.marcosmoreira.domainmodelstudio.presentation.sidedock;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.presentation.workspace.WorkspaceKind;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Catálogo de ayuda operativa por tipo/familia real de workspace. */
final class OperationalHelpCatalog {

    private OperationalHelpCatalog() {
    }

    static OperationalHelpProfile profile(WorkspaceKind kind, String title, String subtitle) {
        Objects.requireNonNull(kind, "kind");
        return switch (kind) {
            case DATA_DICTIONARY_DOCUMENT -> dataDictionary(title, subtitle);
            case LOGICAL_BUSINESS_DOCUMENT -> logicalBusiness(title, subtitle);
            case ROLES_PERMISSIONS_MATRIX -> rolesPermissions(title, subtitle);
            case WIREFRAME_DIAGRAM -> wireframes(title, subtitle);
            case MODULE_MAP_DIAGRAM -> moduleMap(title, subtitle);
            case UML_CLASS_DIAGRAM -> umlClass(title, subtitle);
            case SCREEN_FLOW_DIAGRAM -> screenFlow(title, subtitle);
            case ARCHITECTURE_DIAGRAM -> architecture(title, subtitle);
            case BEHAVIOR_DIAGRAM -> behavior(title, subtitle);
            case FREE_GRAPH_DIAGRAM -> freeGraph(title, subtitle);
            case LOGICAL_BUSINESS_GRAPH_DIAGRAM -> logicalBusinessGraph(title, subtitle);
            default -> generic(title, subtitle);
        };
    }

    /** Perfil de ayuda del tipo de diagrama activo: no mezcla láminas de otros tipos de la misma familia. */
    static OperationalHelpProfile profile(
            WorkspaceKind kind, DiagramTypeId diagramTypeId, String title, String subtitle) {
        Objects.requireNonNull(kind, "kind");
        if (diagramTypeId != null) {
            if (kind == WorkspaceKind.BEHAVIOR_DIAGRAM) {
                return behaviorForType(diagramTypeId, title, subtitle);
            }
            if (kind == WorkspaceKind.ARCHITECTURE_DIAGRAM) {
                return architectureForType(diagramTypeId, title, subtitle);
            }
        }
        return profile(kind, title, subtitle);
    }

    /** Añade la barra de herramientas real del tipo activo; vacío si no hay tipo identificado. */
    static OperationalHelpProfile withToolbarHelp(OperationalHelpProfile profile, DiagramTypeId diagramTypeId) {
        if (diagramTypeId == null) {
            return profile;
        }
        List<String> toolbar = new ToolbarActionHelpFormatter().describeToolbar(diagramTypeId);
        if (toolbar.isEmpty()) {
            return profile;
        }
        List<OperationalHelpSection> sections = new ArrayList<>(profile.sections());
        sections.add(new OperationalHelpSection("Barra de herramientas", toolbar));
        sections.add(OperationalHelpSection.of("Recorrido guiado",
                "1. Elige en la parte superior el diagrama que quieras revisar; si hay varios del mismo tipo, aparece una pestaña por cada uno.",
                "2. Haz clic en una figura para revisarla en Estructura y Propiedades.",
                "3. Edita con la barra de herramientas y observa el resultado en el lienzo.",
                "4. Guarda el proyecto o expórtalo con las acciones de la barra superior."));
        return new OperationalHelpProfile(profile.title(), profile.subtitle(), sections);
    }

    private static OperationalHelpProfile dataDictionary(String title, String subtitle) {
        return profile(title, subtitle,
                OperationalHelpSection.of("Uso operativo",
                        "Revisa entidades, campos, nombres técnicos, restricciones y descripciones.",
                        "Completa los datos generales del documento cuando prepares una entrega para el cliente.",
                        "Exporta el diccionario solo después de revisar entidades y campos."),
                OperationalHelpSection.of("Límites del módulo",
                        "No es un diagrama entidad-relación ni un modelo físico de base de datos.",
                        "No representa relaciones visuales; documenta el vocabulario de datos."),
                OperationalHelpSection.of("IA y revisión",
                        "Los recursos de IA pueden proponer un primer borrador estructurado del diccionario.",
                        "Importa solo documentos que respeten la plantilla de diccionario de datos."));
    }

    private static OperationalHelpProfile logicalBusiness(String title, String subtitle) {
        return profile(title, subtitle,
                OperationalHelpSection.of("Uso operativo",
                        "Navega reglas, precondiciones, invariantes, acciones, entidades y preguntas pendientes.",
                        "Corrige el expediente importado antes de usarlo como fuente revisable.",
                        "Usa la validación para detectar vacíos o referencias pendientes."),
                OperationalHelpSection.of("Artefactos compatibles",
                        "El levantamiento puede servir como fuente para otros documentos, pero la selección, generación y revisión corresponden al usuario y a la IA.",
                        "Exporta el documento canónico del levantamiento y úsalo como insumo cuando decidas construir otros artefactos compatibles."),
                OperationalHelpSection.of("Criterio de uso",
                        "Este módulo es la fuente lógica; otros artefactos pueden reutilizar sus IDs, nombres y reglas bajo revisión del usuario y la IA.",
                        "La guía académica explica teoría; esta ayuda explica cómo operar la herramienta."));
    }

    private static OperationalHelpProfile rolesPermissions(String title, String subtitle) {
        return profile(title, subtitle,
                OperationalHelpSection.of("Uso operativo",
                        "Revisa roles, permisos y asignaciones desde la matriz central.",
                        "Usa las secciones laterales para localizar roles, permisos y decisiones específicas.",
                        "Edita condiciones o alcances antes de exportar la matriz."),
                OperationalHelpSection.of("Límites del módulo",
                        "No conviertas esta matriz en un grafo; su lectura principal es rol contra permiso.",
                        "Para matrices grandes, revisa por módulos o bloques de permisos."),
                OperationalHelpSection.of("Exportación",
                        "La exportación visual sirve como respaldo documental de la matriz.",
                        "La exportación de texto conserva una estructura revisable e importable."));
    }

    private static OperationalHelpProfile wireframes(String title, String subtitle) {
        return profile(title, subtitle,
                OperationalHelpSection.of("Uso operativo",
                        "Selecciona una pantalla o componente antes de editar propiedades.",
                        "Mantén los wireframes como maquetas estructurales de campos, botones, tablas y estados.",
                        "Usa la lámina general para revisar composición y navegación administrativa."),
                OperationalHelpSection.of("Alcance conservador",
                        "No es Figma, no es prototipado interactivo y no promete diseño visual final.",
                        "Prioriza claridad de estructura sobre decoración."),
                OperationalHelpSection.of("Exportación",
                        "Exporta la vista general cuando necesites respaldar las pantallas.",
                        "Revisa el resultado antes de compartirlo como documento de entrega."));
    }

    private static OperationalHelpProfile moduleMap(String title, String subtitle) {
        return profile(title, subtitle,
                OperationalHelpSection.of("Uso operativo",
                        "Revisa módulos, submódulos y dependencias como arquitectura funcional de alto nivel.",
                        "Usa la sección Dependencias para revisar qué módulos se necesitan entre sí.",
                        "Edita responsabilidades, estado y observaciones antes de exportar."),
                OperationalHelpSection.of("Lectura del diagrama",
                        "Cada caja representa un módulo o submódulo operativo.",
                        "Cada conector representa uso, dependencia o relación funcional."));
    }

    private static OperationalHelpProfile umlClass(String title, String subtitle) {
        return profile(title, subtitle,
                OperationalHelpSection.of("Uso operativo",
                        "Revisa clases, interfaces, atributos, métodos y relaciones estructurales.",
                        "Usa filtros y estructura lateral para no saturar diagramas importados desde código.",
                        "Exporta vistas revisadas, no necesariamente el universo completo del código."),
                OperationalHelpSection.of("Criterio técnico",
                        "La vista activa puede ser un subconjunto filtrado para documentación.",
                        "El proyecto guardado conserva el diagrama editable completo."));
    }

    private static OperationalHelpProfile screenFlow(String title, String subtitle) {
        return profile(title, subtitle,
                OperationalHelpSection.of("Uso operativo",
                        "Revisa pantallas, rutas y transiciones de navegación administrativa.",
                        "Selecciona pantallas o conectores desde el lienzo o estructura lateral.",
                        "Agrupa rutas por módulo cuando el flujo crezca."),
                OperationalHelpSection.of("Lectura del flujo",
                        "Una pantalla representa una vista o formulario del sistema.",
                        "Una transición representa navegación, acción o cambio de estado de interfaz."));
    }

    private static OperationalHelpProfile architecture(String title, String subtitle) {
        return profile(title, subtitle,
                c4ContextSection(), c4ContainersSection(), deploymentSection(), architectureExportSection());
    }

    private static OperationalHelpProfile architectureForType(
            DiagramTypeId diagramTypeId, String title, String subtitle) {
        if (DiagramTypeId.C4_CONTEXT.equals(diagramTypeId)) {
            return profile(title, subtitle, c4ContextSection(), architectureExportSection());
        }
        if (DiagramTypeId.C4_CONTAINERS.equals(diagramTypeId)) {
            return profile(title, subtitle, c4ContainersSection(), architectureExportSection());
        }
        if (DiagramTypeId.TECHNICAL_DEPLOYMENT.equals(diagramTypeId)) {
            return profile(title, subtitle, deploymentSection(), architectureExportSection());
        }
        return architecture(title, subtitle);
    }

    private static OperationalHelpSection c4ContextSection() {
        return OperationalHelpSection.of("C4 contexto",
                "Revisa personas, sistemas externos y el sistema principal.",
                "Comprueba que las relaciones expliquen quién usa o intercambia información.");
    }

    private static OperationalHelpSection c4ContainersSection() {
        return OperationalHelpSection.of("C4 contenedores",
                "Documenta aplicaciones, servicios, bases de datos y responsabilidades principales.",
                "Evita prometer nivel de componente si el diagrama solo muestra contenedores.");
    }

    private static OperationalHelpSection deploymentSection() {
        return OperationalHelpSection.of("Despliegue técnico",
                "Registra nodos de ejecución, entornos, servicios y dependencias de infraestructura.",
                "Usa relaciones para explicar comunicación técnica, no decoración.");
    }

    private static OperationalHelpSection architectureExportSection() {
        return OperationalHelpSection.of("Exportación",
                "La exportación vectorial es documental; puede no coincidir exactamente con lo que ves en pantalla.");
    }

    private static OperationalHelpProfile behavior(String title, String subtitle) {
        return profile(title, subtitle,
                bpmnAndOperationalFlowSection(), umlActivitySection(), umlSequenceSection(),
                umlStatesSection(), umlUseCaseSection());
    }

    private static OperationalHelpProfile behaviorForType(
            DiagramTypeId diagramTypeId, String title, String subtitle) {
        if (DiagramTypeId.BPMN_BASIC.equals(diagramTypeId)
                || DiagramTypeId.OPERATIONAL_FLOW.equals(diagramTypeId)) {
            return profile(title, subtitle, bpmnAndOperationalFlowSection());
        }
        if (DiagramTypeId.UML_ACTIVITY.equals(diagramTypeId)) {
            return profile(title, subtitle, umlActivitySection());
        }
        if (DiagramTypeId.UML_SEQUENCE.equals(diagramTypeId)) {
            return profile(title, subtitle, umlSequenceSection());
        }
        if (DiagramTypeId.UML_STATE.equals(diagramTypeId)) {
            return profile(title, subtitle, umlStatesSection());
        }
        if (DiagramTypeId.UML_USE_CASE.equals(diagramTypeId)) {
            return profile(title, subtitle, umlUseCaseSection());
        }
        return behavior(title, subtitle);
    }

    private static OperationalHelpSection bpmnAndOperationalFlowSection() {
        return OperationalHelpSection.of("BPMN básico y flujo operativo",
                "Usa inicio, actividades, decisiones, eventos finales y flujos claros.",
                "Mantén el alcance básico: documentación de proceso, no BPMN industrial completo.");
    }

    private static OperationalHelpSection umlActivitySection() {
        return OperationalHelpSection.of("UML actividad",
                "Revisa acciones, decisiones y continuidad del procedimiento.",
                "Comprueba que cada bifurcación tenga sentido operativo.");
    }

    private static OperationalHelpSection umlSequenceSection() {
        return OperationalHelpSection.of("UML secuencia",
                "Verifica participantes, mensajes y orden temporal.",
                "Un mensaje ilegible o fuera de orden daña la lectura del diagrama.");
    }

    private static OperationalHelpSection umlStatesSection() {
        return OperationalHelpSection.of("UML estados",
                "Revisa estados, transiciones, eventos y condiciones de cambio.",
                "Las transiciones son tan importantes como los estados.");
    }

    private static OperationalHelpSection umlUseCaseSection() {
        return OperationalHelpSection.of("UML casos de uso",
                "Comprueba actores, casos de uso y asociaciones funcionales.",
                "Usa include/extend solo cuando esté justificado por la historia funcional.");
    }

    private static OperationalHelpProfile freeGraph(String title, String subtitle) {
        return profile(title, subtitle,
                OperationalHelpSection.of("Uso operativo",
                        "Crea nodos y relaciones libres para explorar dependencias o asociaciones.",
                        "Usa nombres cortos y conectores claros para evitar que el grafo se vuelva ambiguo.",
                        "Ordena el grafo antes de exportar."),
                OperationalHelpSection.of("Límites del módulo",
                        "No sustituye UML, BPMN, C4 ni modelo conceptual.",
                        "Úsalo cuando la relación no encaje todavía en una notación formal."));
    }


    private static OperationalHelpProfile logicalBusinessGraph(String title, String subtitle) {
        return profile(title, subtitle,
                OperationalHelpSection.of("Uso operativo",
                        "Selecciona nodos o relaciones desde el lienzo o desde Estructura.",
                        "Edita título, descripción, estado y referencias desde Propiedades.",
                        "Mueve los nodos en el lienzo para ordenar macroflujos, microflujos, casos de uso y elementos lógicos."),
                OperationalHelpSection.of("Leyenda y códigos",
                        "La sección Leyenda explica MF, FL, CU, ACC, RN, PRE, INV, POST, ENT, EST, REP, RISK y PEND.",
                        "Usa códigos estables para mantener trazabilidad con el Levantamiento lógico del negocio."),
                OperationalHelpSection.of("Relaciones y validación",
                        "Revisa relaciones como contiene, usa, ejecuta, requiere, protege, garantiza, crea, consulta y bloquea.",
                        "La validación de la sección lateral avisa cuando una relación no es semánticamente esperada."),
                OperationalHelpSection.of("Alcance de herramienta",
                        "Este proyecto es una vista visual compatible con la lógica del negocio, no un grafo libre genérico.",
                        "La guía académica explica los conceptos; esta ayuda explica cómo operar el proyecto."));
    }

    private static OperationalHelpProfile generic(String title, String subtitle) {
        return profile(title, subtitle,
                OperationalHelpSection.of("Uso operativo",
                        "Revisa el artefacto activo desde su vista principal.",
                        "Usa las secciones laterales disponibles según el tipo de diagrama.",
                        "Guarda o exporta cuando el contenido esté revisado."),
                OperationalHelpSection.of("Capas de ayuda",
                        "La guía académica explica teoría y notación.",
                        "Esta ayuda explica uso de herramienta y operación del módulo."));
    }

    private static OperationalHelpProfile profile(
            String title,
            String subtitle,
            OperationalHelpSection first,
            OperationalHelpSection... rest
    ) {
        List<OperationalHelpSection> sections = new java.util.ArrayList<>();
        sections.add(first);
        sections.addAll(List.of(rest));
        return new OperationalHelpProfile(title, subtitle, sections);
    }
}
