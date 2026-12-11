package org.jahia.community.translation.assisted.service;

import org.jahia.services.content.JCRNodeWrapper;
import org.jahia.services.content.JCRSessionFactory;
import org.jahia.services.content.JCRSessionWrapper;
import org.jahia.services.content.JCRWorkspaceWrapper;
import org.junit.Test;
import org.mockito.MockedStatic;

import javax.jcr.ItemNotFoundException;
import javax.jcr.RepositoryException;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class TranslationAccessTest {

    private static final String NODE_ID = "4b0c5f2e-node";
    private static final String EDIT_WORKSPACE = "default";
    private static final String EDIT_FR = "jcr:modifyProperties_default_fr";

    @Test
    public void grantsWhenTheUserMayModifyTheLanguage() throws RepositoryException {
        JCRNodeWrapper node = nodeIn(EDIT_WORKSPACE);
        when(node.hasPermission(EDIT_FR)).thenReturn(true);

        assertTrue(TranslationAccess.canEdit(node, "fr"));
    }

    @Test
    public void refusesWhenTheUserMayNotModifyTheLanguage() throws RepositoryException {
        JCRNodeWrapper node = nodeIn(EDIT_WORKSPACE);
        when(node.hasPermission(EDIT_FR)).thenReturn(false);
        when(node.hasPermission("jcr:modifyProperties_default_de")).thenReturn(true);

        assertFalse(TranslationAccess.canEdit(node, "fr"));
        assertTrue(TranslationAccess.canEdit(node, "de"));
    }

    @Test
    public void acceptsALanguageWithACountry() throws RepositoryException {
        JCRNodeWrapper node = nodeIn(EDIT_WORKSPACE);
        when(node.hasPermission("jcr:modifyProperties_default_fr_CA")).thenReturn(true);

        assertTrue(TranslationAccess.canEdit(node, "fr_CA"));
    }

    @Test
    public void refusesAValueThatIsNotALanguageCode() throws RepositoryException {
        JCRNodeWrapper node = nodeIn(EDIT_WORKSPACE);
        when(node.hasPermission(anyString())).thenReturn(true);

        assertFalse(TranslationAccess.canEdit(node, null));
        assertFalse(TranslationAccess.canEdit(node, ""));
        assertFalse(TranslationAccess.canEdit(node, "fr/x"));
        assertFalse(TranslationAccess.canEdit(node, "fr,de"));
        verify(node, never()).hasPermission(anyString());
    }

    @Test
    public void refusesWithoutANode() {
        assertFalse(TranslationAccess.canEdit(null, "fr"));
    }

    @Test
    public void readsTheEditWorkspaceForANodeOfAnotherWorkspace() throws RepositoryException {
        JCRNodeWrapper liveNode = nodeIn("live");
        when(liveNode.hasPermission(anyString())).thenReturn(true);
        JCRNodeWrapper editNode = mock(JCRNodeWrapper.class);
        when(editNode.hasPermission(EDIT_FR)).thenReturn(false);
        JCRSessionWrapper editSession = mock(JCRSessionWrapper.class);
        when(editSession.getNodeByIdentifier(NODE_ID)).thenReturn(editNode);
        JCRSessionFactory factory = mock(JCRSessionFactory.class);
        when(factory.getCurrentUserSession(EDIT_WORKSPACE)).thenReturn(editSession);

        try (MockedStatic<JCRSessionFactory> sessions = mockStatic(JCRSessionFactory.class)) {
            sessions.when(JCRSessionFactory::getInstance).thenReturn(factory);

            assertFalse(TranslationAccess.canEdit(liveNode, "fr"));
            when(editNode.hasPermission(EDIT_FR)).thenReturn(true);
            assertTrue(TranslationAccess.canEdit(liveNode, "fr"));
        }
        verify(liveNode, never()).hasPermission(anyString());
    }

    @Test
    public void refusesANodeThatTheUserCannotReadInTheEditWorkspace() throws RepositoryException {
        JCRNodeWrapper liveNode = nodeIn("live");
        JCRSessionWrapper editSession = mock(JCRSessionWrapper.class);
        when(editSession.getNodeByIdentifier(NODE_ID)).thenThrow(new ItemNotFoundException(NODE_ID));
        JCRSessionFactory factory = mock(JCRSessionFactory.class);
        when(factory.getCurrentUserSession(EDIT_WORKSPACE)).thenReturn(editSession);

        try (MockedStatic<JCRSessionFactory> sessions = mockStatic(JCRSessionFactory.class)) {
            sessions.when(JCRSessionFactory::getInstance).thenReturn(factory);

            assertFalse(TranslationAccess.canEdit(liveNode, "fr"));
        }
    }

    @Test
    public void refusesWhenTheEditWorkspaceCannotBeRead() throws RepositoryException {
        JCRNodeWrapper liveNode = nodeIn("live");
        when(liveNode.getPath()).thenReturn("/sites/acme/home");
        JCRSessionFactory factory = mock(JCRSessionFactory.class);
        when(factory.getCurrentUserSession(EDIT_WORKSPACE)).thenThrow(new RepositoryException("unavailable"));

        try (MockedStatic<JCRSessionFactory> sessions = mockStatic(JCRSessionFactory.class)) {
            sessions.when(JCRSessionFactory::getInstance).thenReturn(factory);

            assertFalse(TranslationAccess.canEdit(liveNode, "fr"));
        }
    }

    private static JCRNodeWrapper nodeIn(String workspaceName) throws RepositoryException {
        JCRWorkspaceWrapper workspace = mock(JCRWorkspaceWrapper.class);
        when(workspace.getName()).thenReturn(workspaceName);
        JCRSessionWrapper session = mock(JCRSessionWrapper.class);
        when(session.getWorkspace()).thenReturn(workspace);
        JCRNodeWrapper node = mock(JCRNodeWrapper.class);
        when(node.getSession()).thenReturn(session);
        when(node.getIdentifier()).thenReturn(NODE_ID);
        return node;
    }
}
