import React, {useContext} from 'react';
import {RequestAssistedTranslation, type RequestAssistedTranslationProps} from './RequestAssistedTranslation';
import {useNodeChecks, useNodeInfo, useSiteInfo} from '@jahia/data-helper';
import {useSelector} from 'react-redux';
import {ComponentRendererContext} from '@jahia/ui-extender';
import type {ActionComponentProps} from './types';

type JContentState = {language: string; site: string; uilang: string};

export const RequestAssistedTranslationForTreeComponent = ({
    path,
    render: Render,
    loading: Loading,
    ...others
}: ActionComponentProps & {path: string}) => {
    const {language, site, uiLanguage} = useSelector((state: JContentState) => ({language: state.language, site: state.site, uiLanguage: state.uilang}));
    const {siteInfo, loading} = useSiteInfo({siteKey: site, displayLanguage: language, uiLanguage});
    const componentRenderer = useContext(ComponentRendererContext);
    const {node, loading: nodeLoading} = useNodeInfo({path: path, language: language}, {getDisplayName: true});
    const res = useNodeChecks(
        {path: path},
        {
            requireModuleInstalledOnSite: ['ai-assisted-translations']
        }
    );

    if (loading || !siteInfo || !('defaultLanguage' in siteInfo) || nodeLoading || !node) {
        return null;
    }

    if (res.loading) {
        return (Loading && <Loading {...others}/>) || null;
    }

    if (!res.checksResult || siteInfo.languages.length <= 1) {
        return null;
    }

    const enabled = node.hasWritePermission && !node.lockedAndCannotBeEdited;

    return (
        <Render
            {...others}
            isVisible
            enabled={enabled}
            onClick={() => {
                componentRenderer.render?.<RequestAssistedTranslationProps>('requestTranslationAiAssistedForAllLanguages', RequestAssistedTranslation, {
                    path: path,
                    sourceLanguage: language === siteInfo.defaultLanguage ? siteInfo.languages.find(lang => lang.language !== language)?.language ?? language : siteInfo.defaultLanguage,
                    targetLanguage: language,
                    siteLanguages: siteInfo.languages,
                    availableSourceLanguages: siteInfo.languages,
                    showDropdown: true,
                    isOpen: true,
                    isTranslateTree: true,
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
