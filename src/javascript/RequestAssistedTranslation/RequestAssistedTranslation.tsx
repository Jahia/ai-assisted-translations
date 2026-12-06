import React, {useEffect, useState} from 'react';
import {Button, Dropdown, Loader, Modal, ModalBody, ModalFooter, ModalHeader, Typography} from '@jahia/moonstone';
import {useTranslation, Trans} from 'react-i18next';
import {useApolloClient, type ApolloClient} from '@apollo/client';
import type {FormikContextType} from 'formik';
import {getMutationTranslateNode, suggestTranslationForLanguage} from './RequestAssistedTranslation.gql';
import styles from './RequestAssistedTranslation.module.scss';
import {registry} from '@jahia/ui-extender';
import type {SiteLanguage} from './types';

type TranslationSuggestion = {fieldName: string; translatedValue: string | null};
type TranslateNodeResult = {message?: string | null; successful: boolean};
type ErrorState = string | false;

type CallbackProps = {
    setErrorState: (state: ErrorState) => void;
    setIsLoading: (isLoading: boolean) => void;
    setErrorMessage: (message: string) => void;
    onClose: () => void;
};

// This function find all the refetch registered in JContent to refetch the content once the translation is done to refresh the view
const triggerRefetchAll = () => {
    registry.find({type: 'refetcher'}).forEach(refetch => triggerRefetch(refetch.key as string));
};

const triggerRefetch = (name: string) => {
    const refetcher = registry.get('refetcher', name) as {refetch?: () => void} | undefined;
    if (!refetcher?.refetch) {
        return;
    }

    refetcher.refetch();
};

const findLanguageObject = (siteLanguages: SiteLanguage[], sourceLanguage: string) => {
    return siteLanguages.find(siteLanguage => siteLanguage.language === sourceLanguage);
};

const handleSuggestionCall = ({suggestTranslation, formik, setErrorState, setIsLoading, onClose, setErrorMessage}: CallbackProps & {
    suggestTranslation: () => Promise<TranslationSuggestion[]>;
    formik: FormikContextType<unknown>;
}) => {
    suggestTranslation().then(data => {
        // First we transform data as some fields are multivalued and in this case the fieldname contains the index at the end fieldname___index___, we need to group the values per firld name amnd use an array for multivalued ones
        const fields: Record<string, string | null | (string | null)[]> = {};
        data.forEach(suggestion => {
            const key = suggestion.fieldName;
            // Detect if it is a multiple field
            const value = suggestion.translatedValue;
            if (key.match(/___\d+___$/)) {
                const fieldName = key.replace(/___\d+___$/, '');
                // Keep the original index
                const index = Number(key.match(/___\d+___$/)![0].replaceAll('___', ''));
                const values = Array.isArray(fields[fieldName]) ? fields[fieldName] : [];
                values[index] = value;
                fields[fieldName] = values;
            } else {
                fields[key] = value;
            }
        });

        Object.keys(fields).forEach(key => {
            const value = fields[key];
            // Find the field corresponding to the key, inside the dom a div with data-sel-content-editor-field="fieldName" is generated, we can use this to find the field and set the value in formik
            // Getting the field with data-sel-content-editor-field="fieldName" and data-sel-i18n="true"
            const initialField = document.querySelector<HTMLElement>(`[data-sel-content-editor-field$="_${key}"][data-sel-i18n="true"][data-sel-content-editor-field-readonly="false"]`)?.dataset.selContentEditorField;

            // <div class="src-javascript-ContentEditor-editorTabs-EditPanelContent-FormBuilder-Field-Field__formControl--MdZFr" data-first-field="false" data-sel-content-editor-field="jdnt:company_headline" data-sel-content-editor-field-type="RichText" data-sel-content-editor-field-readonly="false" data-sel-content-editor-field-ismultiple="false" data-sel-i18n="true"></div>
            if (initialField) {
                // Set to empty string if value is null or undefined to ensure field is cleared
                // This is necessary to avoid issues with formik not updating the field if the value is null
                // or undefined, as it will not trigger a change event
                formik.setFieldValue(initialField, value || '');
            }
        });
        setIsLoading(false);
        onClose();
    }).catch((err: Error) => {
        console.error(err);
        setErrorState('translation_error');
        setErrorMessage(err?.message || '');
    });
};

const handleTreeTranslationCall = ({translateTreeMutation, setErrorState, setIsLoading, onClose, client, setErrorMessage}: CallbackProps & {
    translateTreeMutation: () => Promise<TranslateNodeResult | undefined>;
    client: ApolloClient<unknown>;
}) => {
    translateTreeMutation().then(result => {
        if (!result?.successful) {
            setErrorState('translation_error');
            setErrorMessage(result?.message || '');
            return;
        }

        client.reFetchObservableQueries();
        triggerRefetchAll();
        setIsLoading(false);
        onClose();
    }).catch((err: Error) => {
        console.error(err);
        setErrorState('translation_error');
        setErrorMessage(err?.message || '');
    });
};

const LoaderOverlay = () => {
    return (
        <div className="flexFluid flexCol_center alignCenter" style={{backgroundColor: 'var(--color-light)'}}>
            <Loader size="big"/>
        </div>
    );
};

export type RequestAssistedTranslationProps = {
    path: string;
    sourceLanguage: string;
    targetLanguage: string;
    siteLanguages: SiteLanguage[];
    // The content editor gives language codes, and the page action gives site languages.
    availableSourceLanguages?: (string | SiteLanguage)[];
    showDropdown?: boolean;
    formik?: FormikContextType<unknown>;
    isTranslateTree?: boolean;
    isOpen?: boolean;
    onExited?: () => void;
    onClose: () => void;
};

export const RequestAssistedTranslation = ({
    path,
    sourceLanguage,
    targetLanguage,
    siteLanguages,
    availableSourceLanguages,
    showDropdown,
    formik,
    isTranslateTree,
    isOpen,
    onExited,
    onClose
}: RequestAssistedTranslationProps) => {
    const {t} = useTranslation('ai-assisted-translations');
    const [selected, setSelected] = useState(findLanguageObject(siteLanguages, sourceLanguage));
    const [errorState, setErrorState] = useState<ErrorState>(false);
    const [errorMessage, setErrorMessage] = useState('');
    const [isLoading, setIsLoading] = useState(false);

    const client = useApolloClient();

    // A Moonstone modal closes with no transition, so the caller can drop it as soon as it is closed.
    useEffect(() => {
        if (!isOpen) {
            onExited?.();
        }
    }, [isOpen, onExited]);

    const suggestTranslation = async () => {
        const {data} = await client.query({
            query: suggestTranslationForLanguage,
            variables: {path, sourceLanguage: selected?.language, targetLanguage}
        });
        return data.jcr.nodeByPath.translationSuggestions as TranslationSuggestion[];
    };

    const translateTreeMutation = async () => {
        const {data} = await client.mutate({
            mutation: getMutationTranslateNode,
            variables: {path, sourceLanguage: selected?.language, targetLanguage}
        });
        return data?.jcr.mutateNode.translateNode as TranslateNodeResult | undefined;
    };

    const handleClickDialog = () => {
        setIsLoading(true);
        if (formik !== undefined) {
            handleSuggestionCall({suggestTranslation, formik, setErrorState, setIsLoading, onClose, setErrorMessage});
        } else if (isTranslateTree === true) {
            handleTreeTranslationCall({translateTreeMutation, setErrorState, setIsLoading, onClose, client, setErrorMessage});
        }
    };

    const siteLanguageMap = new Map(siteLanguages.map(l => [l.language, l]));
    const sourceLanguageObject = siteLanguageMap.get(sourceLanguage);
    const targetLanguageObject = siteLanguageMap.get(targetLanguage);
    const translationLanguages = {
        sourceLanguage: sourceLanguageObject?.displayName,
        sourceLanguageUI: sourceLanguageObject?.uiLanguageDisplayName,
        targetLanguage: targetLanguageObject?.displayName,
        targetLanguageUI: targetLanguageObject?.uiLanguageDisplayName
    };
    const closeError = () => {
        setErrorState(false);
        setIsLoading(false);
        onClose();
    };

    return (
        <>
            <Modal isOpen={Boolean(isOpen)}
                   data-sel-role="translate-language-dialog"
                   onOpenChange={open => {
                       if (!open && !isLoading) {
                           onClose();
                       }
                   }}
            >
                <>
                    <ModalHeader title={t('ai-assisted-translations:label.dialogTitleAllProperties', translationLanguages)}/>
                    <ModalBody>
                        {showDropdown &&
                            <>
                                <Typography variant="subheading">
                                    {t('ai-assisted-translations:label.translateFrom')}
                                </Typography>
                                <Dropdown
                                    className={styles.language}
                                    value={selected?.language ?? ''}
                                    size="medium"
                                    isDisabled={isLoading}
                                    data-sel-role="from-language-selector"
                                    data={(availableSourceLanguages ?? []).flatMap(element => {
                                        const optionLanguage = siteLanguageMap.get(typeof element === 'string' ? element : element.language);
                                        // Get rid of the language in the dropdown if the language is not available in siteLanguages, as it means that the language is not available for translation
                                        if (!optionLanguage) {
                                            return [];
                                        }

                                        return [{
                                            value: optionLanguage.language,
                                            label: `${optionLanguage.displayName}`
                                        }];
                                    }).filter(element => element.value !== targetLanguage)}
                                    onChange={(e, item) => setSelected(findLanguageObject(siteLanguages, item.value ?? ''))}
                                />
                            </>}
                        {!showDropdown &&
                            <Typography variant="subheading">
                                <Trans i18nKey="ai-assisted-translations:label.dialogDescriptionAllProperties"
                                       values={translationLanguages}
                                       components={{strong: <strong/>}}
                                />
                            </Typography>}
                        {isLoading &&
                            <LoaderOverlay/>}
                    </ModalBody>
                    <ModalFooter>
                        <Button size="big"
                                color="accent"
                                data-sel-role="translate-button"
                                label={t('ai-assisted-translations:label.translate')}
                                disabled={isLoading}
                                onClick={handleClickDialog}
                        />
                        <Button size="big"
                                label={t('ai-assisted-translations:label.cancel')}
                                data-sel-role="cancel-button"
                                disabled={isLoading}
                                onClick={onClose}/>
                    </ModalFooter>
                </>
            </Modal>

            <Modal isOpen={Boolean(errorState)}
                   size="large"
                   onOpenChange={open => {
                       if (!open) {
                           closeError();
                       }
                   }}
            >
                <>
                    <ModalHeader title={t('ai-assisted-translations:label.errorTitle')}/>
                    <ModalBody>
                        <Typography data-sel-role="translation-error-message">
                            {t('ai-assisted-translations:label.errorContentAllProperties')}
                        </Typography>
                        {errorMessage &&
                            <Typography data-sel-role="translation-error-detail">{errorMessage}</Typography>}
                    </ModalBody>
                    <ModalFooter>
                        <Button label={t('ai-assisted-translations:label.cancel')}
                                color="accent"
                                size="big"
                                onClick={closeError}
                        />
                    </ModalFooter>
                </>
            </Modal>
        </>
    );
};
