import React, {useContext} from 'react';
import {useTranslation} from 'react-i18next';
import {ComponentRendererContext} from '@jahia/ui-extender';
import {RequestAssistedTranslation, type RequestAssistedTranslationProps} from './RequestAssistedTranslation';
import {useContentEditorContext, useContentEditorConfigContext} from '@jahia/jcontent';
import {useNodeChecks} from '@jahia/data-helper';
import {useFormikContext} from 'formik';
import type {ActionComponentProps} from './types';

export const RequestAssistedTranslationComponent = ({
    render: Render,
    loading: Loading,
    ...others
}: ActionComponentProps) => {
    const editorContext = useContentEditorContext();
    const formikContext = useFormikContext<unknown>();
    const componentRenderer = useContext(ComponentRendererContext);
    const editorConfigContext = useContentEditorConfigContext();
    // Load namespace
    useTranslation('ai-assisted-translations');

    const res = useNodeChecks(
        {path: editorContext.nodeData.path},
        {
            requireModuleInstalledOnSite: ['ai-assisted-translations']
        }
    );

    if (res.loading) {
        return (Loading && <Loading {...others}/>) || false;
    }

    if (!res.checksResult || editorContext.siteInfo.languages.length <= 1) {
        return false;
    }

    const sourceLanguage = editorConfigContext?.sideBySideContext?.lang || editorContext.nodeData?.translationLanguages?.find(lang => lang !== editorContext.lang);
    const enabled = !editorContext.nodeData?.lockedAndCannotBeEdited && sourceLanguage !== undefined;

    return (
        <Render
            {...others}
            isVisible
            enabled={enabled}
            onClick={() => {
                componentRenderer.render?.<RequestAssistedTranslationProps>('requestTranslationAiAssistedForAllLanguages', RequestAssistedTranslation, {
                    path: editorContext.nodeData.path,
                    sourceLanguage: sourceLanguage ?? '',
                    targetLanguage: editorContext.lang,
                    siteLanguages: editorContext.siteInfo.languages,
                    availableSourceLanguages: editorContext.nodeData?.translationLanguages,
                    showDropdown: editorConfigContext?.sideBySideContext?.lang === undefined,
                    isOpen: true,
                    formik: formikContext,
                    onClose: () => {
                        componentRenderer.setProperties?.<Partial<RequestAssistedTranslationProps>>('requestTranslationAiAssistedForAllLanguages', {isOpen: false});
                    },
                    onExited: () => {
                        componentRenderer.destroy?.('requestTranslationAiAssistedForAllLanguages');
                    }
                });
            }}
        />
    );
};
