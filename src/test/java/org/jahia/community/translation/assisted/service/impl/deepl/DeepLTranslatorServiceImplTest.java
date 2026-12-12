package org.jahia.community.translation.assisted.service.impl.deepl;

import org.jahia.community.translation.assisted.service.TranslationServicesManager;
import org.jahia.community.translation.assisted.service.glossary.GlossaryService;
import org.jahia.community.translation.assisted.service.impl.TranslationData;
import org.jahia.services.content.JCRNodeWrapper;
import org.jahia.services.content.JCRSessionFactory;
import org.jahia.services.content.JCRSessionWrapper;
import org.jahia.services.content.JCRWorkspaceWrapper;
import org.jahia.services.content.decorator.JCRSiteNode;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;

import javax.jcr.RepositoryException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class DeepLTranslatorServiceImplTest {

    private static final String PATH = "/sites/acme/home";

    @Mock
    private TranslationServicesManager translationServicesManager;
    @Mock
    private GlossaryService glossaryService;
    @Mock
    private DeepLGlossaryManager deepLGlossaryManager;
    @InjectMocks
    private DeepLTranslatorServiceImpl service;

    private AutoCloseable mocks;

    @Before
    public void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
    }

    @After
    public void tearDown() throws Exception {
        mocks.close();
    }

    @Test
    public void readsThePageForTheTargetLanguage() throws RepositoryException {
        JCRWorkspaceWrapper workspace = mock(JCRWorkspaceWrapper.class);
        when(workspace.getName()).thenReturn("default");
        JCRSessionWrapper pageSession = mock(JCRSessionWrapper.class);
        when(pageSession.getWorkspace()).thenReturn(workspace);
        JCRSiteNode site = mock(JCRSiteNode.class);
        when(site.getLanguages()).thenReturn(new HashSet<>(Arrays.asList("en", "fr")));
        JCRNodeWrapper page = mock(JCRNodeWrapper.class);
        when(page.getSession()).thenReturn(pageSession);
        when(page.getResolveSite()).thenReturn(site);
        when(page.getPath()).thenReturn(PATH);
        JCRNodeWrapper sourcePage = mock(JCRNodeWrapper.class);
        JCRSessionWrapper sourceSession = mock(JCRSessionWrapper.class);
        when(sourceSession.nodeExists(PATH)).thenReturn(true);
        when(sourceSession.getNode(PATH)).thenReturn(sourcePage);
        JCRSessionFactory factory = mock(JCRSessionFactory.class);
        when(factory.getCurrentUserSession(eq("default"), any(Locale.class))).thenReturn(sourceSession);
        doThrow(new RepositoryException("stop")).when(translationServicesManager)
                .buildDataToTranslate(any(JCRNodeWrapper.class), any(TranslationData.class), anyBoolean(), anyBoolean());

        try (MockedStatic<JCRSessionFactory> sessions = mockStatic(JCRSessionFactory.class)) {
            sessions.when(JCRSessionFactory::getInstance).thenReturn(factory);
            assertThrows(RepositoryException.class, () -> service.translateNode(page, "en", "fr"));
        }

        ArgumentCaptor<TranslationData> data = ArgumentCaptor.forClass(TranslationData.class);
        verify(translationServicesManager).buildDataToTranslate(eq(sourcePage), data.capture(), eq(false), eq(true));
        assertEquals("fr", data.getValue().getTargetLanguage());
    }
}
