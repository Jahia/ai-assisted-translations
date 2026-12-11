package org.jahia.community.translation.assisted.service.impl.deepl;

import org.jahia.community.translation.assisted.graphql.TranslatedField;
import org.jahia.community.translation.assisted.service.TranslationServicesManager;
import org.jahia.community.translation.assisted.service.glossary.GlossaryService;
import org.jahia.services.content.JCRSessionWrapper;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import javax.jcr.RepositoryException;
import java.util.Collections;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class DeepLSaveTranslationsTest {

    private static final String TITLE = "jcr:title";

    private final Map<String, TranslatedField> translations =
            Collections.singletonMap(TITLE, new TranslatedField(TITLE, "Accueil"));

    @Mock
    private TranslationServicesManager translationServicesManager;
    @Mock
    private GlossaryService glossaryService;
    @Mock
    private DeepLGlossaryManager deepLGlossaryManager;
    @Mock
    private JCRSessionWrapper session;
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
    public void savesTheTranslationsItWrote() throws RepositoryException {
        when(session.hasPendingChanges()).thenReturn(true);

        assertTrue(service.saveTranslations(session, translations));
        verify(translationServicesManager).copyFieldValue(translations.get(TITLE), session);
        verify(session).save();
    }

    @Test
    public void reportsNothingSavedWhenNoValueChanged() throws RepositoryException {
        when(session.hasPendingChanges()).thenReturn(false);

        assertFalse(service.saveTranslations(session, translations));
        verify(session, never()).save();
    }

    @Test
    public void reportsNothingSavedWhenTheSaveFails() throws RepositoryException {
        when(session.hasPendingChanges()).thenReturn(true);
        doThrow(new RepositoryException("refused")).when(session).save();

        assertFalse(service.saveTranslations(session, translations));
    }
}
