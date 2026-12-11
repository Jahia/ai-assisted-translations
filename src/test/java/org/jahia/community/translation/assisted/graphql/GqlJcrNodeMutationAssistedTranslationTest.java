package org.jahia.community.translation.assisted.graphql;

import org.jahia.community.translation.assisted.service.AssistedTranslationResponse;
import org.jahia.community.translation.assisted.service.TranslatorService;
import org.jahia.modules.graphql.provider.dxm.DataFetchingException;
import org.jahia.modules.graphql.provider.dxm.node.GqlJcrNode;
import org.jahia.modules.graphql.provider.dxm.node.GqlJcrNodeMutation;
import org.jahia.osgi.BundleUtils;
import org.jahia.services.content.JCRNodeWrapper;
import org.jahia.services.content.JCRSessionWrapper;
import org.jahia.services.content.JCRWorkspaceWrapper;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import javax.jcr.RepositoryException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

public class GqlJcrNodeMutationAssistedTranslationTest {

    private static final String EDIT_FR = "jcr:modifyProperties_default_fr";
    private static final String TITLE = "jcr:title";

    private JCRNodeWrapper node;
    private TranslatorService translatorService;
    private MockedStatic<BundleUtils> bundleUtils;
    private GqlJcrNodeMutationAssistedTranslation translation;

    @Before
    public void setUp() throws RepositoryException {
        JCRWorkspaceWrapper workspace = mock(JCRWorkspaceWrapper.class);
        when(workspace.getName()).thenReturn("default");
        JCRSessionWrapper session = mock(JCRSessionWrapper.class);
        when(session.getWorkspace()).thenReturn(workspace);
        node = mock(JCRNodeWrapper.class);
        when(node.getSession()).thenReturn(session);
        GqlJcrNode gqlNode = mock(GqlJcrNode.class);
        when(gqlNode.getNode()).thenReturn(node);
        GqlJcrNodeMutation nodeMutation = mock(GqlJcrNodeMutation.class);
        when(nodeMutation.getNode()).thenReturn(gqlNode);

        translatorService = mock(TranslatorService.class);
        bundleUtils = mockStatic(BundleUtils.class);
        bundleUtils.when(() -> BundleUtils.getOsgiService(TranslatorService.class, null)).thenReturn(translatorService);
        translation = new GqlJcrNodeMutationAssistedTranslation(nodeMutation);
    }

    @After
    public void tearDown() {
        bundleUtils.close();
    }

    @Test
    public void translatesTheNodeForAUserWhoMayEditTheTargetLanguage() throws Exception {
        when(node.hasPermission(EDIT_FR)).thenReturn(true);
        AssistedTranslationResponse response = mock(AssistedTranslationResponse.class);
        when(response.isSuccessful()).thenReturn(true);
        when(translatorService.translateNode(node, "en", "fr")).thenReturn(response);

        assertTrue(translation.translateNode("en", "fr").isSuccessful());
        verify(translatorService).translateNode(node, "en", "fr");
    }

    @Test
    public void translatesThePropertyForAUserWhoMayEditTheTargetLanguage() throws Exception {
        when(node.hasPermission(EDIT_FR)).thenReturn(true);
        AssistedTranslationResponse response = mock(AssistedTranslationResponse.class);
        when(translatorService.translateProperty(node, TITLE, "en", "fr")).thenReturn(response);

        translation.translateProperty(TITLE, "en", "fr");

        verify(translatorService).translateProperty(node, TITLE, "en", "fr");
    }

    @Test
    public void refusesTheNodeForAUserWhoMayNotEditTheTargetLanguage() {
        when(node.hasPermission(EDIT_FR)).thenReturn(false);

        assertThrows(DataFetchingException.class, () -> translation.translateNode("en", "fr"));
        verifyNoInteractions(translatorService);
        bundleUtils.verify(() -> BundleUtils.getOsgiService(any(Class.class), any()), never());
    }

    @Test
    public void refusesThePropertyForAUserWhoMayNotEditTheTargetLanguage() {
        when(node.hasPermission(EDIT_FR)).thenReturn(false);

        assertThrows(DataFetchingException.class, () -> translation.translateProperty(TITLE, "en", "fr"));
        verifyNoInteractions(translatorService);
    }

    @Test
    public void namesAValueThatIsNotALanguageCode() {
        DataFetchingException error = assertThrows(DataFetchingException.class, () -> translation.translateNode("en", "fr/../de"));

        assertEquals("The target language is not a language code", error.getMessage());
        verifyNoInteractions(translatorService);
    }
}
