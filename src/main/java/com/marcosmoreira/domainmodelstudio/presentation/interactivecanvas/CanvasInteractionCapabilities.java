package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

/** Capacidades efectivas del canvas activo, independientes de decoradores técnicos. */
public record CanvasInteractionCapabilities(
        NodeDragMode nodeDragMode,
        PreviewMode previewMode,
        CommitMode commitMode,
        ConnectorPickMode connectorPickMode,
        boolean connectorMove
) {
    public CanvasInteractionCapabilities {
        nodeDragMode = nodeDragMode == null ? NodeDragMode.NONE : nodeDragMode;
        previewMode = previewMode == null ? PreviewMode.NONE : previewMode;
        commitMode = commitMode == null ? CommitMode.ON_RELEASE : commitMode;
        connectorPickMode = connectorPickMode == null ? ConnectorPickMode.GEOMETRIC_BACKGROUND : connectorPickMode;
    }

    public boolean nodeDragging() { return nodeDragMode != NodeDragMode.NONE; }
    public boolean livePreview() { return previewMode == PreviewMode.LIVE; }
    public boolean deferredCommit() { return commitMode == CommitMode.ON_RELEASE; }

    public enum NodeDragMode { NONE, FREE, HORIZONTAL_ONLY, VERTICAL_ONLY, HANDLE_ONLY }
    public enum PreviewMode { NONE, GHOST, LIVE }
    public enum CommitMode { ON_RELEASE, CONTINUOUS }
    public enum ConnectorPickMode { GEOMETRIC_BACKGROUND, DIRECT_LINE }
}
