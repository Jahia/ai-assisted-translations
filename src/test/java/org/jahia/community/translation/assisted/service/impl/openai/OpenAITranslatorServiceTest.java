package org.jahia.community.translation.assisted.service.impl.openai;

import org.jahia.community.translation.assisted.service.TranslationServicesManager;
import org.jahia.community.translation.assisted.service.glossary.GlossaryService;
import org.jahia.community.translation.assisted.service.impl.TranslationData;
import org.jahia.services.content.JCRNodeWrapper;
import org.jahia.services.content.JCRSessionFactory;
import org.jahia.services.content.JCRSessionWrapper;
import org.jahia.services.content.JCRWorkspaceWrapper;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;

import javax.jcr.RepositoryException;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class OpenAITranslatorServiceTest {

    private static final String PAGE_ID = "page-id";

    @Mock
    private TranslationServicesManager translationServicesManager;
    @Mock
    private GlossaryService glossaryService;
    @InjectMocks
    private OpenAITranslatorService service;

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
        JCRNodeWrapper page = mock(JCRNodeWrapper.class);
        when(page.getSession()).thenReturn(pageSession);
        when(page.getIdentifier()).thenReturn(PAGE_ID);
        JCRNodeWrapper sourcePage = mock(JCRNodeWrapper.class);
        JCRSessionWrapper userSession = mock(JCRSessionWrapper.class);
        when(userSession.getNodeByIdentifier(PAGE_ID)).thenReturn(sourcePage);
        JCRSessionFactory factory = mock(JCRSessionFactory.class);
        when(factory.getCurrentUserSession(anyString(), any(Locale.class))).thenReturn(userSession);
        doThrow(new RepositoryException("stop")).when(translationServicesManager)
                .buildDataToTranslate(any(JCRNodeWrapper.class), any(TranslationData.class), anyBoolean(), anyBoolean());

        try (MockedStatic<JCRSessionFactory> sessions = mockStatic(JCRSessionFactory.class)) {
            sessions.when(JCRSessionFactory::getInstance).thenReturn(factory);
            assertThrows(RepositoryException.class, () -> service.translateNode(page, "en", "fr"));
        }

        ArgumentCaptor<TranslationData> data = ArgumentCaptor.forClass(TranslationData.class);
        verify(translationServicesManager).buildDataToTranslate(eq(sourcePage), data.capture(), eq(true), eq(true));
        assertEquals("fr", data.getValue().getTargetLanguage());
    }
}
