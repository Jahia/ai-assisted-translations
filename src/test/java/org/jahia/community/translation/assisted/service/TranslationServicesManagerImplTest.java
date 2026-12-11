package org.jahia.community.translation.assisted.service;

import org.jahia.community.translation.assisted.service.impl.TranslationData;
import org.jahia.services.content.JCRNodeWrapper;
import org.jahia.services.content.JCRPublicationService;
import org.jahia.services.content.JCRSessionWrapper;
import org.jahia.services.content.JCRWorkspaceWrapper;
import org.jahia.services.content.PublicationInfo;
import org.junit.Before;
import org.junit.Test;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

import javax.jcr.PropertyIterator;
import javax.jcr.RepositoryException;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import static org.jahia.community.translation.assisted.AssistedTranslationsConstants.DEEPL_API_KEY;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class TranslationServicesManagerImplTest {

    private TranslationServicesManagerImpl manager;
    private JCRPublicationService publicationService;
    private JCRSessionWrapper session;

    @Before
    public void setUp() throws IOException, RepositoryException {
        ConfigurationAdmin configurationAdmin = mock(ConfigurationAdmin.class);
        Configuration configuration = mock(Configuration.class);
        when(configurationAdmin.getConfiguration(anyString())).thenReturn(configuration);
        publicationService = mock(JCRPublicationService.class);

        manager = new TranslationServicesManagerImpl();
        manager.setConfigurationAdmin(configurationAdmin);
        manager.setPublicationService(publicationService);
        Map<String, String> properties = new HashMap<>();
        properties.put(DEEPL_API_KEY, "test-key");
        manager.activate(properties);

        JCRWorkspaceWrapper workspace = mock(JCRWorkspaceWrapper.class);
        when(workspace.getName()).thenReturn("default");
        session = mock(JCRSessionWrapper.class);
        when(session.getWorkspace()).thenReturn(workspace);
        when(session.getLocale()).thenReturn(Locale.ENGLISH);
    }

    @Test
    public void readsOnlyTheSubtreeNodesTheUserMayEditInTheTargetLanguage() throws RepositoryException {
        JCRNodeWrapper page = content("page-id", true);
        JCRNodeWrapper editable = content("editable-id", true);
        JCRNodeWrapper readOnly = content("read-only-id", false);
        subtreeOf(page, "page-id", "editable-id", "read-only-id");

        manager.buildDataToTranslate(page, new TranslationData("fr"), false, true);

        verify(page).getProperties();
        verify(editable).getProperties();
        verify(readOnly, never()).getProperties();
    }

    @Test
    public void readsNoSubtreeNodeWithoutATargetLanguage() throws RepositoryException {
        JCRNodeWrapper page = content("page-id", true);
        JCRNodeWrapper editable = content("editable-id", true);
        subtreeOf(page, "page-id", "editable-id");

        manager.buildDataToTranslate(page, new TranslationData(), false, true);

        verify(page, never()).getProperties();
        verify(editable, never()).getProperties();
    }

    private void subtreeOf(JCRNodeWrapper root, String... uuids) throws RepositoryException {
        String rootId = root.getIdentifier();
        PublicationInfo info = mock(PublicationInfo.class);
        when(info.getAllUuids(false, true)).thenReturn(Arrays.asList(uuids));
        when(publicationService.getPublicationInfo(eq(rootId), anySet(), anyBoolean(), anyBoolean(), anyBoolean(), anyString(), anyString()))
                .thenReturn(Collections.singletonList(info));
    }

    private JCRNodeWrapper content(String uuid, boolean editableInFrench) throws RepositoryException {
        PropertyIterator noProperty = mock(PropertyIterator.class);
        JCRNodeWrapper node = mock(JCRNodeWrapper.class);
        when(node.getIdentifier()).thenReturn(uuid);
        when(node.getSession()).thenReturn(session);
        when(node.hasI18N(Locale.ENGLISH)).thenReturn(true);
        when(node.isNodeType("jnt:content")).thenReturn(true);
        when(node.hasPermission("jcr:modifyProperties_default_fr")).thenReturn(editableInFrench);
        when(node.getProperties()).thenReturn(noProperty);
        when(session.getNodeByIdentifier(uuid)).thenReturn(node);
        return node;
    }
}
