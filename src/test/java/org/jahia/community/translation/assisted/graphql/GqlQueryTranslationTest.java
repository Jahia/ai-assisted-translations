package org.jahia.community.translation.assisted.graphql;

import org.jahia.community.translation.assisted.service.TranslatorService;
import org.jahia.modules.graphql.provider.dxm.DataFetchingException;
import org.jahia.modules.graphql.provider.dxm.node.GqlJcrNode;
import org.jahia.osgi.BundleUtils;
import org.jahia.services.content.JCRNodeWrapper;
import org.jahia.services.content.JCRSessionWrapper;
import org.jahia.services.content.JCRWorkspaceWrapper;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import javax.jcr.RepositoryException;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

public class GqlQueryTranslationTest {

    private JCRNodeWrapper node;
    private TranslatorService translatorService;
    private MockedStatic<BundleUtils> bundleUtils;
    private GqlQueryTranslation query;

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

        translatorService = mock(TranslatorService.class);
        when(translatorService.isAvailable()).thenReturn(true);
        bundleUtils = mockStatic(BundleUtils.class);
        bundleUtils.when(() -> BundleUtils.getOsgiService(TranslatorService.class, null)).thenReturn(translatorService);
        query = new GqlQueryTranslation(gqlNode);
    }

    @After
    public void tearDown() {
        bundleUtils.close();
    }

    @Test
    public void suggestsForAUserWhoMayEditTheTargetLanguage() throws Exception {
        when(node.hasPermission("jcr:modifyProperties_default_fr")).thenReturn(true);
        TranslatedField field = mock(TranslatedField.class);
        List<TranslatedField> suggestions = Collections.singletonList(field);
        when(translatorService.suggestTranslationForNode(node, "en", "fr")).thenReturn(suggestions);

        assertEquals(suggestions, query.translationSuggestions("en", "fr"));
    }

    @Test
    public void answersWithAnErrorForAUserWhoMayNotEditTheTargetLanguage() {
        when(node.hasPermission("jcr:modifyProperties_default_fr")).thenReturn(false);

        assertThrows(DataFetchingException.class, () -> query.translationSuggestions("en", "fr"));
        verifyNoInteractions(translatorService);
    }
}
