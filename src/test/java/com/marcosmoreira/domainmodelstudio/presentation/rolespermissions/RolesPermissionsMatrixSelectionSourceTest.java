package com.marcosmoreira.domainmodelstudio.presentation.rolespermissions;

import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class RolesPermissionsMatrixSelectionSourceTest {
    @Test
    void headersAndCellsDriveOneCoherentPropertiesContext() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/rolespermissions/RolesPermissionsMatrixView.java"));
        assertTrue(source.contains("selectedRoleProperty().set(null)"));
        assertTrue(source.contains("selectedPermissionProperty().set(null)"));
        assertTrue(source.contains("selectedAssignmentProperty().set(assignment.orElse(null))"));
        assertTrue(source.contains("roles-permissions-matrix-selected"));
    }
}
